"""仅对已手动启动的本机 xblog-qa 样例库执行写入测试。"""
import argparse
import base64
import json
from pathlib import Path
import subprocess
import time
from urllib.error import HTTPError
from urllib.request import ProxyHandler, Request, build_opener

ROOT = Path(__file__).resolve().parents[1]
HTTP = build_opener(ProxyHandler({}))
COMPOSE = ["docker", "--context", "desktop-linux", "compose", "-p", "xblog-qa",
           "--env-file", ".env.qa.local", "-f", "docker/compose.yaml"]


def require(ok, reason):
    if not ok:
        raise RuntimeError(reason)


def sql(statement):
    command = [*COMPOSE, "exec", "-T", "mysql", "sh", "-ec",
               'MYSQL_PWD=$MYSQL_PASSWORD exec mysql -u"$MYSQL_USER" --default-character-set=utf8mb4 -BN xblog_db']
    return subprocess.check_output(command, cwd=ROOT, input=statement.encode("utf8")).decode("utf8").strip()


def exercise(search):
    endpoint = subprocess.check_output(["docker", "context", "inspect", "desktop-linux",
                                        "--format", "{{.Endpoints.docker.Host}}"], text=True)
    require(endpoint.startswith("npipe:////./pipe/"), "请使用本机 Docker Desktop")
    for service, port, local in [("mysql", 3306, 13306), ("redis", 6379, 16379), ("storage", 9000, 19000)]:
        address = subprocess.check_output([*COMPOSE, "port", service, str(port)], cwd=ROOT, text=True).strip()
        require(address == f"127.0.0.1:{local}", "请先启动本机 xblog-qa 环境")
    env = dict(line.split("=", 1) for line in (ROOT / ".env.qa.local").read_text("utf-8-sig").splitlines()
               if line and not line.startswith("#"))
    admin = "http://127.0.0.1:5174/prod-api"
    web = "http://127.0.0.1:5173/api"
    png = base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR6kAAAAASUVORK5CYII=")

    def api(route, data=None, cookie="", method=None, expected=200, front=False):
        headers = {"Accept": "application/json", "Content-Type": "application/json"}
        if cookie:
            headers["Cookie"] = cookie
        if data is png:
            headers["Content-Type"] = "multipart/form-data; boundary=sample"
            body = (b'--sample\r\nContent-Disposition: form-data; name="file"; filename="test.png"\r\n'
                    b'Content-Type: image/png\r\n\r\n' + png + b'\r\n--sample--\r\n')
        else:
            body = json.dumps(data).encode() if data is not None else None
        req = Request((web if front else admin) + route, body, headers, method=method)
        try:
            response = HTTP.open(req, timeout=30)
        except HTTPError as err:
            response = err
        with response:
            result = json.load(response)
            code = result.get("code", response.status)
            require(code == expected, f"{route} 预期 {expected} 实际 {code}")
            if route in ("/register", "/admin/login") and expected == 200:
                token = response.headers.get("Set-Cookie", "")
                require("HttpOnly" in token and "Secure" in token, "登录 Cookie 属性异常")
                return token.split(";")[0]
            return result.get("data")

    def visitor(route, **kwargs):
        return api(route, front=True, **kwargs)

    for port in (5174, 5173):
        with HTTP.open(f"http://127.0.0.1:{port}/", timeout=10) as response:
            require(b'type="module"' in response.read(), "前端入口缺失")
    require(sql("SELECT COUNT(*) FROM sys_role_menu WHERE role_id=3") == "19", "角色绑定错误")
    password = env["XB_USER_PASSWORD"]
    root = api("/admin/login", {"userName": "admin", "passWord": password})
    mgr = api("/admin/login", {"userName": "manager", "passWord": password})
    require("blog_manager" in api("/admin/userPerms", cookie=mgr)["roles"], "管理员角色错误")
    require(api("/admin/userRouters", cookie=mgr), "后台路由为空")
    api("/system/user/list?pageNum=1&pageSize=10", cookie=mgr, expected=403)
    api("/site/image-domain", {"imageDomain": "blocked.example.test"}, mgr, "PUT", 403)
    api("/site/config", {"siteName": "QA", "imageDomain": "blocked.example.test"}, mgr, "PUT")
    info = visitor("/site/info")
    require(info["siteName"] == "QA" and info["imageDomain"] == "images.example.test", "站点编辑越界")
    require(info["articleCount"] == 50 and info["tagCount"] == 20, "样例统计错误")
    print("通过  角色、菜单、权限隔离和站点设置")

    img = api("/admin/upload/site-logo", png, mgr)
    prefix = "http://127.0.0.1:19000/xblog-local/"
    require(img.startswith(prefix + "site/"), "上传地址不是本机测试桶")
    with HTTP.open(img, timeout=10) as response:
        require(response.read() == png, "MinIO 文件回读不一致")
    old = "https://images.example.test/sample.png"
    item = dict(title="AcceptanceExample", content=f"![图]({old}) {old}", thumbnail=old,
                categoryId=1, tags=[1, 2], status="0", isTop="0", isComment="1")
    api("/content/article", item, mgr)
    article = int(sql("SELECT id FROM blog_article WHERE title='AcceptanceExample'"))
    require(visitor("/site/info")["articleCount"] == 51, "文章统计未失效")
    for n in (1, 2):
        require(visitor(f"/article/detail?id={article}")["viewCount"] == n, "实时浏览量错误")
    require(len(visitor("/article/hotArticleList")) == 5, "热门文章缓存异常")
    if search:
        for _ in range(25):
            result = visitor("/article/search?keyword=AcceptanceExample")
            if any(row["id"] == article for row in result["rows"]):
                break
            time.sleep(1)
        else:
            raise RuntimeError("ES 索引未更新")
        print("通过  Elasticsearch 搜索与索引同步")
    for n in (1, 0):
        changed = api("/site/image-domain", {"imageDomain": "new.example.test"}, root, "PUT")
        require(changed == n, "图片替换不幂等")
    content = sql(f"SELECT content FROM blog_article WHERE id={article}")
    require(content == item["content"].replace("images.", "new.", 1), "图片替换误改普通文本")
    print("通过  本机图片上传与回读、域名替换、文章发布及浏览量")

    guest = visitor("/register", data={"userName": "guestQA", "passWord": password})
    visitor("/comment", data=dict(type="0", articleId=article, rootId=-1, toCommentId=-1,
                                   toCommentUserId=-1, content="example"), cookie=guest)
    cid = int(sql(f"SELECT id FROM blog_comment WHERE article_id={article}"))
    listing = f"/comment/rootArticleCommentList?articleId={article}&pageNum=1&pageSize=10"
    for n in (1, 0, 1):
        visitor(f"/comment/like?commentId={cid}", data={}, cookie=guest)
        row = visitor(listing, cookie=guest)["rows"][0]
        require(row["likeCount"] == n and row["isLiked"] == bool(n), "点赞读写不一致")
    anon = visitor(listing)["rows"][0]
    require(not anon["isLiked"] and anon["likeCount"] == 1, "匿名点赞状态错误")
    visitor("/logout", data={}, cookie=guest)
    visitor("/user/userInfo", cookie=guest, expected=401)
    print("通过  注册、评论、点赞与注销，等待分钟级定时任务", flush=True)
    for _ in range(70):
        if sql(f"SELECT count(*) FROM blog_comment_like WHERE comment_id={cid}") == "1":
            break
        time.sleep(1)
    else:
        raise RuntimeError("点赞关系未持久化")
    api("/content/article", dict(item, id=article, status="1"), mgr, "PUT")
    require(visitor("/site/info")["articleCount"] == 50, "草稿统计错误")
    api(f"/content/article/{article}", cookie=mgr, method="DELETE")
    require(sql(f"SELECT del_flag FROM blog_article WHERE id={article}") == "1", "删除失败")
    api("/admin/logout", {}, mgr)
    api("/admin/userPerms", cookie=mgr, expected=401)
    print("通过  定时任务、转草稿、逻辑删除、管理端退出")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--search", action="store_true", help="同时验证 Elasticsearch 索引")
    exercise(parser.parse_args().search)
