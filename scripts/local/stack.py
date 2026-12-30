"""本机 XBlog 依赖。测试项目与开发项目绝不共享卷和凭据。"""
import hashlib
import os
from pathlib import Path
import re
import secrets
import shutil
import socket
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
DOCKER = ["docker", "--context", "desktop-linux"]
ES_IMAGE = "xblog-local-es:8.12.0-ik"
PORTS = {"MYSQL": 13306, "REDIS": 16379, "STORAGE": 19000, "ES": 19200}
KEYS = {"XB_MYSQL_ROOT": 24, "XB_DB_PASSWORD": 24, "XB_REDIS_PASSWORD": 24,
        "XB_JWT": 48, "XB_STORAGE_PASSWORD": 24, "XB_USER_PASSWORD": 10}


def require(ok, reason):
    if not ok:
        raise RuntimeError(reason)


def local_docker():
    endpoint = subprocess.check_output(
        ["docker", "context", "inspect", "desktop-linux", "--format", "{{.Endpoints.docker.Host}}"],
        text=True).strip()
    require(endpoint.startswith("npipe:////./pipe/"), "只支持本机 Docker Desktop Linux 引擎")
    subprocess.run([*DOCKER, "info", "--format", "{{.ServerVersion}}"], check=True)


def ports(count):
    sockets = []
    try:
        for _ in range(count):
            s = socket.socket()
            sockets.append(s)
            s.bind(("127.0.0.1", 0))
        return [s.getsockname()[1] for s in sockets]
    finally:
        for s in sockets:
            s.close()


def credentials():
    return {key: secrets.token_hex(n) for key, n in KEYS.items()}


def dev_credentials():
    path = ROOT / ".env.dev.local"
    if not path.exists():
        with path.open("x", encoding="utf8") as out:
            for key, value in credentials().items():
                print(key + "=" + value, file=out)
    values = dict(line.split("=", 1) for line in path.read_text("utf8").splitlines()
                  if line and not line.startswith("#"))
    require(values.keys() == KEYS.keys() and all(re.fullmatch("[a-f0-9]{%d}" % (n * 2), values[k])
            for k, n in KEYS.items()), "开发凭据格式不正确，请检查 .env.dev.local")
    return values


def build_search():
    if not subprocess.run([*DOCKER, "image", "inspect", ES_IMAGE],
                          stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode:
        return
    with tempfile.TemporaryDirectory(prefix="xblog-ik-") as temp:
        dest = Path(temp)
        shutil.copyfile(ROOT / "docker/elasticsearch/Dockerfile", dest / "Dockerfile")
        plugin = dest / "ik.zip"
        subprocess.run(["curl.exe", "-fsSL", "--max-time", "120", "-o", str(plugin),
                        "https://get.infini.cloud/elasticsearch/analysis-ik/8.12.0"], check=True)
        require(hashlib.sha256(plugin.read_bytes()).hexdigest() ==
                "1bc0d5161130440a0bc3ab10b3226e9d3835cf8031785d645d2e2713b16bd040", "IK 校验失败")
        subprocess.run([*DOCKER, "build", "-t", ES_IMAGE, str(dest)], check=True)


class Stack:
    def __init__(self, project="xblog-dev", full=False):
        require(re.fullmatch(r"xblog-(dev|test-[0-9a-f]{12})", project), "项目名无效")
        self.project = project
        self.test = project != "xblog-dev"
        self.full = full
        self.env = credentials() if self.test else dev_credentials()
        self.env["XB_SEARCH"] = str(full).lower()
        for key, value in zip(PORTS, ports(len(PORTS)) if self.test else PORTS.values()):
            self.env[f"XB_{key}_PORT"] = str(value)

    def compose(self, *args, data=None, capture=False):
        # 禁止继承 Docker 远端、Compose 配置或与本地实例同名的应用配置。
        env = {k: v for k, v in os.environ.items() if not k.upper().startswith(("DOCKER_", "COMPOSE_", "XB_"))}
        env.update(self.env, COMPOSE_DISABLE_ENV_FILE="1")
        cmd = [*DOCKER, "compose", "-p", self.project, "-f", str(ROOT / "docker/compose.yaml")]
        ret = subprocess.run([*cmd, *args], cwd=ROOT, env=env, check=True, input=data,
                             stdout=subprocess.PIPE if capture else None)
        if capture:
            return ret.stdout.decode("utf8").strip()

    def sql(self, statement):
        return self.compose("exec", "-T", "mysql", "sh", "-ec",
                            'MYSQL_PWD=$MYSQL_PASSWORD exec mysql -u"$MYSQL_USER" --default-character-set=utf8mb4 -BN xblog_db',
                            data=statement.encode("utf8"), capture=True)

    def migrate(self, *args):
        self.compose("run", "--rm", "--no-deps", "-T", "flyway", *args)

    def up(self):
        services = ["mysql", "redis", "storage"]
        if self.full:
            build_search()
            services.append("search")
        self.compose("up", "-d", "--wait", "--wait-timeout", "180", *services)
        if self.test:
            self.migrate("-target=1", "migrate")
        self.migrate("migrate")
        self.migrate("validate")
        self.compose("exec", "-T", "storage", "sh", "-ec",
                     'mc alias set local http://127.0.0.1:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD" >/dev/null; '
                     'mc mb --ignore-existing local/xblog-local; mc anonymous set download local/xblog-local')

    def seed(self):
        # 不覆盖已有数据，不向主迁移目录注入测试数据。
        if self.sql("SELECT COUNT(*) FROM sys_user") != "1":
            return False
        require(self.sql("SELECT user_name FROM sys_user WHERE id=1") == "admin", "等待超级管理员初始化")
        for table in ("blog_article", "blog_category", "blog_tag", "blog_comment", "blog_link"):
            require(self.sql("SELECT COUNT(*) FROM " + table) == "0", "已有业务数据，跳过样例写入")
        self.compose("exec", "-T", "storage", "mc", "pipe", "--attr", "Content-Type=image/svg+xml",
                     "local/xblog-local/sample.svg", data=(ROOT / "database/test/local.svg").read_bytes())
        base = "http://127.0.0.1:" + self.env["XB_STORAGE_PORT"] + "/xblog-local/"
        self.sql(f"SET @sample_url = '{base}sample.svg';\n" + (ROOT / "database/test/sample.sql").read_text("utf8"))
        self.compose("exec", "-T", "redis", "sh", "-ec",
                     'REDISCLI_AUTH=$REDIS_PASSWORD redis-cli DEL xblog:site:config xblog:site:stats')
        return True

    def down(self, destroy=False):
        self.compose("--profile", "full", "--profile", "tools", "down", *(["--volumes"] if destroy else []))
