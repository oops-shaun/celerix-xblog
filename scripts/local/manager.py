"""XBlog 本地入口。只管理本机专用 Compose 项目，不提供远端命令。"""
import argparse
import contextlib
import msvcrt
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import time

from stack import ROOT, Stack, local_docker, require
from build import BACK, FRONTS, applications, build, java_env, maven
from acceptance import exercise
from package_build import archive, candidate

TEMP = Path(tempfile.gettempdir()).resolve()
MARKER = "xblog.owner"
ACTIONS = {
    "doctor": "检查开发工具", "start": "启动开发依赖", "run": "运行前后台（轻量）",
    "full": "运行前后台（含搜索）", "status": "查看开发服务", "init": "初始化样例数据",
    "stop": "停止开发环境并保留数据", "reset": "重建开发库和存储（删除本地数据）",
    "check": "快速检查与前端构建", "test": "独立业务测试", "accept": "完整验收（含搜索）",
    "package": "验收并保留本地候选包（须干净提交）",
    "clean": "清理中断的验收任务", "history": "查看本地版本记录",
}


@contextlib.contextmanager
def locked(path):
    with path.open("a+b") as handle:
        handle.seek(0)
        try:
            msvcrt.locking(handle.fileno(), msvcrt.LK_NBLCK, 1)
        except OSError as error:
            raise RuntimeError("已有任务在运行，请先结束该任务") from error
        yield


def remove_job(path):
    require(path.parent == TEMP and path.resolve() == path and
            re.fullmatch(r"xblog-test-[0-9a-f]{12}", path.name) and
            (path / MARKER).read_text("utf8") == str(ROOT), "跳过非本项目目录")
    shutil.rmtree(path)


def clean():
    for path in TEMP.glob("xblog-test-????????????"):
        marker = path / MARKER
        if not marker.is_file() or marker.read_text("utf8") != str(ROOT) or path.resolve() != path:
            continue
        with locked(path / "running"):
            Stack(path.name).down(destroy=True)
        remove_job(path)
        print("已清理", path.name)


def browser_test(path, stack, console, public):
    test = path / "e2e"
    shutil.copytree(ROOT / "tests/e2e", test, ignore=shutil.ignore_patterns("node_modules"))
    subprocess.run(["npm.cmd", "ci", "--prefer-offline", "--ignore-scripts", "--no-fund", "--no-audit"],
                   cwd=test, check=True)
    env = dict(os.environ, XB_USER_PASSWORD=stack.env["XB_USER_PASSWORD"],
               XB_STORAGE_PORT=stack.env["XB_STORAGE_PORT"])
    subprocess.run(["node.exe", "smoke.mjs", str(console), str(public)], cwd=test, env=env, check=True)


def verify(action):
    identity = candidate() if action == "package" else None
    if action != "check":
        local_docker()
    path = TEMP / ("xblog-test-" + secrets.token_hex(6))
    path.mkdir()
    (path / MARKER).write_text(str(ROOT), encoding="utf8")
    print("临时任务", path.name)
    stack = Stack(path.name, action in ("accept", "package"))
    remove = True
    old_temp = {key: os.environ.get(key) for key in ("TEMP", "TMP")}
    os.environ.update(TEMP=str(path), TMP=str(path))
    try:
        with locked(path / "running"):
            for folder in [BACK, *FRONTS]:
                shutil.copytree(ROOT / folder, path / folder, ignore=shutil.ignore_patterns(
                    "target", "node_modules", "dist", "logs", ".git", ".idea", ".env*", "*.log"))
            build(path, check=action == "check")
            if action != "check":
                try:
                    stack.up()
                    stack.migrate("migrate")
                    with applications(path, stack) as (console, public, _):
                        if stack.full:
                            browser_test(path, stack, console, public)
                        exercise(stack, console, public)
                    if identity:
                        schema = stack.sql("SELECT version FROM flyway_schema_history WHERE success=1 "
                                           "AND version IS NOT NULL ORDER BY installed_rank DESC LIMIT 1")
                        archive(path, identity, schema)
                finally:
                    remove = False
                    stack.down(destroy=True)
                    remove = True
    except Exception:
        for log in (path / ".xblog").glob("*.log"):
            lines = log.read_text("utf8", errors="replace").splitlines()
            print(log.stem, *[line[:220] for line in lines if
                  ("ERROR" in line or "Caused by:" in line) and
                  not re.search("secret|password|token", line, re.I)][-4:], sep="\n")
        raise
    finally:
        for key, previous in old_temp.items():
            if previous is None:
                os.environ.pop(key, None)
            else:
                os.environ[key] = previous
        if remove:
            remove_job(path)
            print("本轮临时文件已清理")
        else:
            print("清理未完成，请在 Docker 可用时执行 clean")
    print("检查通过", action)


def manage(action, full):
    if action == "history":
        subprocess.run(["git", "status", "--short", "--branch"], cwd=ROOT, check=True)
        subprocess.run(["git", "log", "-12", "--oneline", "--decorate"], cwd=ROOT, check=True)
        return
    if action == "doctor":
        print("XBlog", (ROOT / "VERSION").read_text("utf8").strip())
        subprocess.run([maven(), "-v"], env=java_env(), check=True)
        for cli in (["node", "-v"], ["npm.cmd", "-v"], ["git", "--version"], ["docker", "compose", "version"]):
            subprocess.run(cli, check=True)
        local_docker()
        return
    if action in ("check", "test", "accept", "package"):
        verify(action)
        return
    local_docker()
    if action == "clean":
        clean()
        return
    folder = ROOT / ".xblog"
    folder.mkdir(exist_ok=True)
    signal = folder / "stop"
    if action == "status":
        Stack().compose("--profile", "full", "ps", "-a")
        return
    if action == "stop":
        signal.touch()
        for _ in range(45):
            try:
                with locked(folder / "dev.lock"):
                    Stack().down()
                    signal.unlink(missing_ok=True)
                    return
            except RuntimeError:
                time.sleep(1)
        raise RuntimeError("正在构建或启动，已请求退出，稍后再执行 stop")
    with locked(folder / "dev.lock"):
        signal.unlink(missing_ok=True)
        stack = Stack(full=full or action == "full")
        if action == "reset":
            require(input("将删除 xblog-dev 的数据库、Redis、图片和索引，输入 RESET 确认：") == "RESET", "已取消")
            stack.down(destroy=True)
        stack.up()
        if action == "start":
            print("依赖已就绪。可执行 run 启动应用，或用 IDE 调试。")
            return
        seed_only = action in ("reset", "init")
        build(ROOT, frontend=not seed_only)
        with applications(ROOT, stack, seed_only) as running:
            print("开发账号 admin / manager / reader1，本机初始密码见 .env.dev.local 的 XB_USER_PASSWORD")
            if seed_only:
                return
            print("按 Ctrl+C 退出应用，依赖保留；执行 stop 可一并停止依赖。")
            while not signal.exists():
                require(all(p.poll() is None for p in running[2]), "子进程退出，检查 .xblog 日志")
                time.sleep(1)


def main():
    parser = argparse.ArgumentParser(description="XBlog 本地开发管理")
    parser.add_argument("action", nargs="?", choices=list(ACTIONS))
    parser.add_argument("--full", action="store_true", help="启动开发依赖时启用搜索")
    args = parser.parse_args()
    if args.action:
        manage(args.action, args.full)
        return
    while True:
        print("\n  XBlog  ·  本地开发与验收\n")
        for n, (key, title) in enumerate(ACTIONS.items(), 1):
            print(f"  {n:02}   {key:10} {title}")
        entry = input("\n输入编号或命令，0 退出 > ").strip()
        if entry == "0":
            return
        if entry.isdigit() and 1 <= int(entry) <= len(ACTIONS):
            entry = list(ACTIONS)[int(entry)-1]
        if entry in ACTIONS:
            try:
                manage(entry, False)
            except (KeyboardInterrupt, OSError, RuntimeError, subprocess.CalledProcessError) as err:
                print("已中断或失败", err)


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        sys.exit(130)
    except (OSError, RuntimeError, subprocess.CalledProcessError) as err:
        sys.exit(f"操作失败  {err}")
