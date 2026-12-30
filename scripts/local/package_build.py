"""只封装本轮验收通过的文件，不执行上传和部署。"""
from datetime import datetime, timezone
import hashlib
import json
import re
import shutil
import subprocess
import zipfile

from stack import ROOT, require
from build import BACK, FRONTS


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT).decode("utf8").strip()


def candidate():
    require(not git("status", "--porcelain", "--untracked-files=all"), "生成候选包前请先提交工作区变更")
    version = (ROOT / "VERSION").read_text("utf8").strip()
    require(re.fullmatch(r"\d+\.\d+\.\d+(?:-[a-zA-Z0-9.-]+)?", version), "请检查 VERSION")
    commit = git("rev-parse", "HEAD")
    dest = ROOT / "releases" / f"XBlog-{version}-{commit[:12]}.zip"
    require(not dest.exists(), f"同一版本的候选包已存在  {dest}")
    return version, commit, dest


def archive(root, identity, version_db):
    require(candidate() == identity, "验收期间工作区或提交发生变化，请重新验收")
    version, commit, target = identity
    files = {"database/migration/V001__initial_schema.sql": ROOT / "init_db.sql"}
    for path in (ROOT / "database/migration").glob("*.sql"):
        files[path.relative_to(ROOT).as_posix()] = path
    for folder, name in zip(FRONTS, ("admin", "web")):
        files[f"backend/blog-{name}.jar"] = next((root / BACK / ("blog-" + name) / "target").glob("*.jar"))
        dist = root / folder / "dist"
        for path in dist.rglob("*"):
            if path.is_file():
                files[f"frontend/{name}/" + path.relative_to(dist).as_posix()] = path
    metadata = dict(version=version, gitCommit=commit, databaseVersion=version_db,
                    builtAt=datetime.now(timezone.utc).isoformat(), java=21)
    checksums = []
    tmp = root / "candidate.zip"
    with zipfile.ZipFile(tmp, "x", zipfile.ZIP_DEFLATED) as z:
        for name, path in sorted(files.items()):
            z.write(path, name)
            with path.open("rb") as stream:
                checksums.append(hashlib.file_digest(stream, "sha256").hexdigest() + "  " + name)
        info = json.dumps(metadata, indent=2).encode()
        z.writestr("version.json", info)
        checksums.append(hashlib.sha256(info).hexdigest() + "  version.json")
        z.writestr("checksums.sha256", "\n".join(checksums) + "\n")
    target.parent.mkdir(exist_ok=True)
    with tmp.open("rb") as src, target.open("xb") as dest:
        shutil.copyfileobj(src, dest)
    print("已保存本地候选包", target)
