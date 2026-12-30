"""构建和启动。Java 21 只作用于 XBlog 子进程。"""
from contextlib import ExitStack, contextmanager
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import time
import urllib.request

from stack import ROOT, ports, require

BACK = "后端工程"
FRONTS = ("后台前端", "前台前端")
HTTP = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def java_env():
    env = os.environ.copy()
    for name in ("JAVA_HOME", "JAVA21_HOME"):
        if not env.get(name):
            continue
        home = Path(env[name])
        release = home / "release"
        if (home / "bin/javac.exe").is_file() and release.exists() and re.search(
                r'(?m)^JAVA_VERSION="21[."]', release.read_text("utf8")):
            env.update(JAVA_HOME=str(home), PATH=str(home / "bin") + os.pathsep + env["PATH"])
            print(f"JDK 21  {name}  {home}")
            return env
    raise RuntimeError("请检查 JAVA21_HOME 或 JAVA_HOME 是否指向 JDK 21")


def maven():
    cli = shutil.which("mvn.cmd")
    if not cli:
        cache = Path.home() / ".m2/wrapper/dists"
        cli = next(cache.glob("apache-maven-3.9.11-bin/*/*/bin/mvn.cmd"), None)
    require(cli, "未找到 Maven 3.9，请安装后加入 PATH")
    return str(cli)


def build(root, check=False, frontend=True):
    env = java_env()
    phase = "test" if check else "package"
    with tempfile.TemporaryDirectory(prefix="xblog-compile-") as temp:
        subprocess.run([maven(), "-B", "-ntp", phase], cwd=root / BACK,
                       env=dict(env, TEMP=temp, TMP=temp), check=True)
    if not frontend:
        return
    npm = shutil.which("npm.cmd")
    require(npm, "请安装 Node.js 22 和 npm")
    for folder in FRONTS:
        path = root / folder
        if not (path / "node_modules").exists():
            subprocess.run([npm, "ci", "--loglevel=error", "--prefer-offline", "--no-fund", "--no-audit"], cwd=path, check=True)
        if root != ROOT:
            subprocess.run([npm, "run", "build"], cwd=path, check=True)


def stop(proc):
    if proc.poll() is None:
        proc.terminate()
        proc.wait(timeout=20)


def wait_http(proc, url, log):
    for _ in range(120):
        require(proc.poll() is None, f"服务启动失败，检查 {log}")
        try:
            with HTTP.open(url, timeout=2) as response:
                if response.status == 200:
                    return
        except OSError:
            pass
        time.sleep(0.5)
    raise RuntimeError(f"等待服务超时 {url}，检查 {log}")


@contextmanager
def applications(root, stack, seed_only=False):
    logs = root / ".xblog"
    logs.mkdir(exist_ok=True)
    env = java_env()
    # 清除本机可能存在的正式连接覆盖值。JAR 只读取包内配置和本次生成的变量。
    for name in list(env):
        if name.upper().startswith(("SPRING_", "XBLOG_", "XB_", "OSS_", "ES_", "REDIS_", "DB_", "JWT_")):
            del env[name]
    env.update(stack.env, AWS_EC2_METADATA_DISABLED="true")
    profile = "test" if stack.test else "dev"
    admin, web, console, public = ports(4) if stack.test else (7777, 8888, 5174, 5173)
    with ExitStack() as ctx:
        temp = ctx.enter_context(tempfile.TemporaryDirectory(prefix="runtime-", dir=logs))
        env.update(TEMP=temp, TMP=temp)
        def launch(name, args, path, variables):
            log = logs / (name + ".log")
            out = ctx.enter_context(log.open("wb"))
            proc = subprocess.Popen(args, cwd=path, env=variables, stdout=out,
                                    stderr=subprocess.STDOUT, stdin=subprocess.PIPE)
            ctx.callback(stop, proc)
            return proc, log

        processes = []
        for module, port in [("admin", admin), ("web", web)]:
            target = root / BACK / ("blog-" + module) / "target"
            jars = list(target.glob("blog-" + module + "-*.jar"))
            require(len(jars) == 1, f"{target} 需要唯一的可执行 JAR，请检查旧的构建产物")
            args = [str(Path(env["JAVA_HOME"]) / "bin/java.exe"), "-Xmx512m", "-jar", str(jars[0]),
                    "--spring.config.location=classpath:/", "--spring.profiles.active=" + profile,
                    "--server.port=" + str(port), "--xblog.site-url=http://localhost:" + str(public)]
            proc, log = launch(module, args, logs, env)
            processes.append(proc)
            if module == "admin":
                proc.stdin.write((stack.env["XB_USER_PASSWORD"] + "\n").encode())
                proc.stdin.close()
                for _ in range(80):
                    require(proc.poll() is None, f"后台启动失败，检查 {log}")
                    if stack.sql("SELECT COUNT(*) FROM sys_user WHERE id=1 AND user_name='admin'") == "1":
                        break
                    time.sleep(1)
                else:
                    raise RuntimeError("管理员初始化超时")
                if stack.seed():
                    print("本地样例已生成")
                if seed_only:
                    yield None
                    return
            else:
                wait_http(proc, f"http://127.0.0.1:{port}/site/info", log)

        for folder, port, backend in zip(FRONTS, (console, public), (admin, web)):
            args = [shutil.which("node.exe"), "node_modules/vite/bin/vite.js"]
            if stack.test:
                args.append("preview")
            args.extend(["--host", "127.0.0.1", "--strictPort", "--port", str(port)])
            proc, log = launch(folder, args, root / folder, dict(env, XBLOG_API_PORT=str(backend)))
            processes.append(proc)
            wait_http(proc, f"http://127.0.0.1:{port}/", log)
        print(f"管理后台 http://localhost:{console}   博客 http://localhost:{public}", flush=True)
        yield (console, public, processes)
