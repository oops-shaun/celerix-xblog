# XBlog 开发、验收与发布手册

在一台 Windows 笔记本上开发，使用本地 Git 管版本，Xftp 传文件，Xshell 操作服务器。所有步骤都能单独执行。Windows 命令在工程根目录的 PowerShell 运行，标有 Bash 的命令只在服务器执行。每段看到报错就停下，先解决当前步骤。

| 今天要做什么 | 从哪里开始 | 做到哪一步可以结束 |
|---|---|---|
| 第一次在笔记本跑起来 | [准备环境](#prepare) → [初始化](#init) → [启动应用](#apps) | 首页能看文章，管理端可以登录 |
| 日常改页面或修问题 | [日常循环](#daily) | 复现、修改、验证、提交，停机保留开发数据 |
| 改表、权限、缓存或跨端功能 | [数据库变更](#schema) → [独立验收](#qa) | 新库、旧数据升级和回归都通过 |
| 准备上线 | [构建候选版本](#build) → [手动发布](#release) | 上传已测试的同一批文件，核对线上结果 |
| 上线后异常 | [回滚与记录](#rollback) | 恢复服务，确认数据，记下实际运行版本 |
| Docker 连接失败或测试中断 | [排障和清理](#cleanup) | 引擎可访问，清理范围已核对 |

**先分清三套数据。** 开发和验收使用不同的 Docker 项目、卷和密码。为简化 IDEA 配置，两套环境使用相同端口，一次只开一套。线上使用服务器原有配置，绝不把生产连接、导出数据或密码带进本机开发配置。

| 用途 | Compose 项目 | Spring Profile | 本机凭据 | 数据处理 |
|---|---|---|---|---|
| 日常开发 | `xblog-dev` | `dev` | `.env.dev.local` | 保留，反复使用 |
| 发版验收 | `xblog-qa` | `test` | `.env.qa.local` | 单独建库，测完删卷 |
| 线上 | 已有服务器 | 核对当前服务配置 | 保持服务器原值 | 先备份，再考虑升级 |

<a id="prepare"></a>
## 1. 本机准备

### 1.1 每次打开管理终端

先启动 Docker Desktop，等 Linux 引擎就绪。打开一个专门用于本项目的 PowerShell，保持窗口打开。以下用 `$dc` 保存 Compose 的公共参数，之后每条 `docker @dc ...` 都可以单独运行。切换验收时把第一行的 `dev` 改为 `qa` 并重跑整段。

```powershell
$mode = 'dev'
Set-Location -LiteralPath 'C:\projects\XBlog'
if ($mode -notin 'dev','qa') { throw '环境名应为 dev 或 qa' }
$project = "xblog-$mode"
$cfg = ".env.$mode.local"
$dc = @('--context','desktop-linux','compose','-p',$project,'--env-file',$cfg,'-f','docker/compose.yaml')
$project
git status -sb
docker context inspect desktop-linux --format '{{.Endpoints.docker.Host}}'
docker --context desktop-linux info --format '{{.ServerVersion}}'
```

只在端点是本机 `npipe:////./pipe/…` 且最后能看到服务端版本时继续。若只有 Compose 版本或提示找不到管道，先看第 9 节。使用干净的终端，勿继承其他项目的 `XB_*`、`COMPOSE_*` 或生产连接变量，以免覆盖文件中的配置。

### 1.2 Java 和前端工具

本机已有 JDK 8、21。IDEA 项目 SDK、Maven 导入器和运行 JRE 都选 21。命令行可以沿用桌面的切换程序，也可以只在这个窗口选 21，关闭窗口即恢复。以下使用本机已有 Maven 3.9.11 缓存。

```powershell
$env:JAVA_HOME = $env:JAVA21_HOME
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$mvn = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
if (!$mvn) {
    $mvn = (Get-ChildItem "$HOME\.m2\wrapper\dists\apache-maven-3.9.11-bin\*\*\bin\mvn.cmd" | Select-Object -First 1).FullName
}
& $mvn -v
node -v
npm.cmd -v
git --version
```

确认 Maven 输出 Java 21。示例使用 Node 22.13、npm 11。找不到 Maven 时，在 IDEA 的 Maven 面板运行相同生命周期，或配置 Maven 3.9 的 bin 后重新打开终端。

<a id="init"></a>
## 2. 初始化本地依赖

### 2.1 每套环境只创建一次凭据

先执行 1.1。已有凭据文件就沿用。若文件丢失但同名卷还在，先找回原文件，新密码无法自动修改旧库。可以用 `docker --context desktop-linux volume ls --filter "label=com.docker.compose.project=$project"` 检查。

仅在**没有同名数据卷且没有配置文件**时运行下面这段。它只生成本机随机值。格式见 [.env.example](.env.example)。

```powershell
if (Test-Path -LiteralPath $cfg) { throw '已存在，请沿用原文件' }
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$keys = [ordered]@{XB_MYSQL_ROOT=24; XB_DB_PASSWORD=24; XB_REDIS_PASSWORD=24; XB_JWT=48; XB_STORAGE_PASSWORD=24; XB_USER_PASSWORD=10}
$lines = foreach ($key in $keys.Keys) {
    $bytes = [byte[]]::new($keys[$key])
    $rng.GetBytes($bytes)
    $key + '=' + [BitConverter]::ToString($bytes).Replace('-','').ToLowerInvariant()
}
$rng.Dispose()
New-Item -Path $cfg -ItemType File -Value ($lines -join [Environment]::NewLine) -ErrorAction Stop | Out-Null
git check-ignore $cfg
```

最后应显示当前文件名。只保存到本机，别提交或截图。`XB_USER_PASSWORD` 是你在第 3 节手工设置初始管理员密码时要用的值，应用不会自动读它来重置密码。

### 2.2 启动并迁移

```powershell
docker @dc up -d --wait mysql redis storage
docker @dc ps
docker @dc --profile tools run --rm --no-deps flyway info
docker @dc --profile tools run --rm --no-deps flyway migrate
docker @dc --profile tools run --rm --no-deps flyway validate
```

三个服务应为 healthy。MySQL 8.4.6 使用 `127.0.0.1:13306`，库名 `xblog_db`，用户 `xblog_local`，密码取 `XB_DB_PASSWORD`。Redis 7 使用 `16379`，库 0。Flyway 首次执行 [V001](database/migration/V001__initial_schema.sql)，之后只应用待执行版本。出现失败或校验不一致时不要继续启动应用。

### 2.3 准备本地图片桶

首次使用或重新创建存储容器后执行。MinIO 只绑定 `127.0.0.1:19000`。样例桶允许本机匿名读取，只放测试文件。

```powershell
docker @dc exec -T storage sh -ec 'mc alias set local http://127.0.0.1:9000 $MINIO_ROOT_USER $MINIO_ROOT_PASSWORD >/dev/null'
docker @dc exec -T storage mc mb --ignore-existing local/xblog-local
docker @dc exec -T storage mc anonymous set download local/xblog-local
docker @dc cp database/test/local.svg storage:/tmp/sample.svg
docker @dc exec -T storage mc cp --attr 'Content-Type=image/svg+xml' /tmp/sample.svg local/xblog-local/sample.svg
```

访问 [样例图片](http://127.0.0.1:19000/xblog-local/sample.svg) 应能显示。上传和读取均走本机，无需真实 R2 密钥。

<a id="apps"></a>
## 3. 手动启动四个应用

### 3.1 先启动管理端

用 IDEA 打开 [父 POM](后端工程/pom.xml)，等待 Maven 导入。创建两项运行配置，分别选择各自模块。`blog-core` 是共享库，不单独启动。

| 顺序 | 模块 / 启动类 | 地址 |
|---|---|---|
| 1 | blog-admin · AdminWebApplication | 127.0.0.1:7777 |
| 2 | blog-web · BlogWebApplication | 127.0.0.1:8888 |

两项配置都选 JDK 21。日常使用程序参数 `--spring.profiles.active=dev --spring.config.location=classpath:/`，验收将 `dev` 换成 `test`。在环境变量中加载相应的本机文件，若 IDE 没有文件导入选项，就手动填入同名变量。两端都要有 `XB_DB_PASSWORD`、`XB_REDIS_PASSWORD`、`XB_JWT`、`XB_STORAGE_PASSWORD`。默认不启用搜索。清掉运行配置中旧的 `SPRING_*` 连接覆盖值。确认控制台显示选中的 Profile。

首次启动 Admin 时，控制台会等待输入密码。输入本机文件里的 `XB_USER_PASSWORD` 对应值，等到 admin 初始化成功。IDEA 控制台可能回显。发现已有 admin 时会跳过，后续改配置文件不会更改账号密码。

### 3.2 可选，给新库填入样例

打算自己从空库录数据可以跳过。要跑第 6 节的测试，则必须在新验收库上完成此步。先停止刚才的 Admin，保留 Docker 依赖。在数据库客户端连接上面的本机 MySQL，逐项检查。

```sql
SELECT DATABASE(), @@hostname, @@port;
SELECT id, user_name FROM sys_user;
SELECT (SELECT COUNT(*) FROM blog_article) AS articles,
       (SELECT COUNT(*) FROM blog_category) AS categories,
       (SELECT COUNT(*) FROM blog_tag) AS tags,
       (SELECT COUNT(*) FROM blog_comment) AS comments,
       (SELECT COUNT(*) FROM blog_link) AS links;
```

确认连接目标是本机 13306 映射的库，容器内端口返回 3306 正常。只有 id 为 1 的 admin 且五项均为 0 时才继续。已有任何业务数据就跳过。使用管理终端从根目录导入一次，图片地址和 SQL 必须在同一个 MySQL 会话中执行。

```powershell
$OutputEncoding = [Text.UTF8Encoding]::new($false)
$seed = Get-Content -LiteralPath 'database/test/sample.sql' -Raw -Encoding UTF8
"SET @sample_url='http://127.0.0.1:19000/xblog-local/sample.svg';`n$seed" |
    docker @dc exec -T mysql sh -ec 'MYSQL_PWD=$MYSQL_PASSWORD exec mysql -u$MYSQL_USER --default-character-set=utf8mb4 xblog_db'
```

重新查询应有 60 篇文章（50 发布、10 草稿）、8 分类、20 标签、200 评论、15 友链。样例账号复用导入时 admin 的密码。用 `manager` 做日常管理，用 `reader1` 体验读者功能，`admin` 用于系统管理和全站图片域名替换。若已缓存旧站点信息，可只清除下面两个本机键。

```powershell
docker @dc exec -T redis sh -ec 'REDISCLI_AUTH=$REDIS_PASSWORD redis-cli DEL xblog:site:config xblog:site:stats'
```

### 3.3 启动两个后端和两个前端

在 IDEA 依次启动 Admin 和 Web。访问 [站点接口](http://127.0.0.1:8888/site/info) 确认返回本地站点信息。另开两个 PowerShell 窗口，各执行一组。`npm.cmd ci` 仅首次安装、锁文件变化或需要干净构建时执行。

```powershell
Set-Location -LiteralPath 'C:\projects\XBlog\前台前端'
npm.cmd ci
npm.cmd run dev -- --host 127.0.0.1 --port 5173 --strictPort
```

```powershell
Set-Location -LiteralPath 'C:\projects\XBlog\后台前端'
npm.cmd ci
npm.cmd run dev -- --host 127.0.0.1 --port 5174 --strictPort
```

打开 [博客](http://localhost:5173) 和 [管理后台](http://localhost:5174/login)。保持浏览器使用同一主机名。前台 `/api` 代理到 8888，管理端 `/prod-api` 代理到 7777。登录后刷新仍可访问，才算基本跑通。

### 3.4 需要全文搜索时

本机使用 Elasticsearch 8.12.0 和匹配的 IK，线上版本尚未核对。先执行 `docker --context desktop-linux image inspect xblog-local-es:8.12.0-ik --format '{{.Id}}'`。若已有镜像，直接执行下一段的启动命令。仅在缺失镜像时，按 [Dockerfile](docker/elasticsearch/Dockerfile) 准备临时构建目录。

```powershell
$ik = New-Item -ItemType Directory -Path (Join-Path $env:TEMP ("xblog-ik-" + [guid]::NewGuid()))
Copy-Item -LiteralPath 'docker/elasticsearch/Dockerfile' -Destination $ik.FullName
$zip = Join-Path $ik.FullName 'ik.zip'
curl.exe -fsSL -o $zip https://get.infini.cloud/elasticsearch/analysis-ik/8.12.0
if ((Get-FileHash -LiteralPath $zip).Hash -ne '1bc0d5161130440a0bc3ab10b3226e9d3835cf8031785d645d2e2713b16bd040') { throw 'IK 校验不通过' }
docker --context desktop-linux build -t xblog-local-es:8.12.0-ik $ik.FullName
$ik.FullName
```

构建后只删除最后显示的临时目录。启动搜索服务。

```powershell
docker @dc --profile full up -d --wait search
```

在两个 IDEA 配置里都加 `XB_SEARCH=true` 并重启。登录本地管理端后，访问 [本机全量同步入口](http://localhost:5174/prod-api/content/article/sync-es) 会触发写入索引，只在需要时执行一次。稍后搜索已发布文章的关键词，确认草稿不出现。切回轻量开发时移除变量并重启两个应用。

<a id="daily"></a>
## 4. 日常开发循环

1. **开始**。切到工程根目录，检查 `git status -sb` 和 `git log -5 --oneline --decorate`。有未提交内容先辨认归属。日常在 `dev`，大改从干净的 dev 执行 `git switch -c feature/article-editor` 等，分支名按实际功能取。
2. **开环境**。执行 1.1 和 2.2，已有数据不用再导入。若存储容器重建就执行 2.3。按 3.3 启动所需应用。
3. **动手前**。写下重现路径、预期结果、影响的角色和数据。先重现一次，修复后用相同输入重试，并检查一个相邻场景。比如管理端把文章转为草稿后，前台详情、列表、搜索和统计都要核对。
4. **提交**。检查 `git diff` 和新文件。用 `git add -p` 分块暂存，新增文件用 `git add -- 文件路径` 逐个加入。运行 `git diff --cached --check` 和 `git diff --cached`。确认没有密码、日志或导出库，再用 `git commit -m "fix: 修复文章转草稿后首页统计未更新"`，提交说明按实际改动写。功能分支完成后回到 dev，用 `git merge --ff-only feature/article-editor` 合入，无法快进先检查分叉。
5. **收工**。两个前端窗口按 Ctrl+C，停掉 IDEA 的两个应用，再在管理终端执行以下命令。保留开发卷和凭据。

```powershell
$project
docker @dc --profile full stop
docker @dc --profile full ps -a
git status -sb
```

只改文案或样式，可以只构建受影响的前端并检查相关页面。涉及接口、鉴权、数据库、上传、搜索或多个模块时，先做第 5–7 节。单机 Git 只能恢复提交，建议定期在工程外的备份位置创建历史副本（如 `git bundle create ..\XBlog.bundle --all`），用 `git bundle verify ..\XBlog.bundle` 核对后另存到独立设备。数据库和上传文件另外备份。

<a id="schema"></a>
## 5. 数据库和样例怎样维护

| 文件 | 用途 | 何时执行 |
|---|---|---|
| [database/migration](database/migration) | V001 新库基线及后续结构、必要业务字典变更 | 本机 Flyway 按顺序执行 |
| [database/test](database/test) | 样例 SQL 和图片 | 仅本机新库，建好管理员后手动导入一次 |
| [database/legacy](database/legacy) | 旧版站点设置、图片域名补丁 | 仅用于比对旧库，不能整批重放 |

**例子**。下次加字段，在迁移目录新增 `V002__add_article_field.sql`，按实际含义改名。先加可兼容旧程序的字段，验证存量数据和默认值，再让新程序使用。删列、改名、收紧约束放到旧版本退出之后。已应用的脚本保持原样，修正用下一个版本。SQL 与使用它的代码一起提交。

大改要验两条路径。新库从 V001 迁到最新，确认能首次安装。升级演练则在独立 QA 空库先用 `docker @dc --profile tools run --rm --no-deps flyway -target=1 migrate` 替代 2.2 的首次 migrate（数字按旧版实际版本替换），用匹配的旧版初始化并录入代表数据，再停应用、迁到最新版、校验、核对行数和旧记录可读性。用 SQL 客户端查看历史。

```sql
SELECT installed_rank, version, description, success
FROM flyway_schema_history ORDER BY installed_rank;
```

线上已有表且未确认迁移历史时，先比对表、索引、角色与已有补丁。不要在已有库执行 V001、样例 SQL、自动基线或清库。没有明确的旧库起点和恢复办法，就暂停含数据库变更的发布。

<a id="qa"></a>
## 6. 大改验收和清理

先把开发环境按第 4 节停止。另开管理终端，按 1.1 设置 `$mode = 'qa'`，核对输出为 `xblog-qa`。按第 2–3 节准备独立样例库，IDEA 使用 `test` 和 `.env.qa.local`。若要严格核对发版文件，使用第 7 节的 JAR 和前端预览代替 IDE 进程。**先做自动检查，再手动改样例**。

| 检查 | 通过条件 |
|---|---|
| 访客与读者 | 首页、分类、详情能刷新，注册、登录、评论、点赞、取消、登出符合预期 |
| 日常管理员 | manager 可发文、改站名与头像，看不到系统管理和全站图片域名替换，绕过页面调用也被拒绝 |
| 超级管理员 | admin 可管理系统。仅在 QA 用虚构域名验证替换范围及重复执行 |
| 状态变化 | 发布、编辑、转草稿后列表与计数更新。等待至少一次分钟级任务，再检查持久化和重启结果 |
| 文件与搜索 | 上传返回本机 MinIO 地址，图片可读。启用搜索后新文章可查，转草稿后不再可查 |

**可选的独立测试源码**。在新 QA 环境，先确认本机 Edge 已安装、两个前端和两个后端已启动，QA 的初始密码与文件一致。第一组只检查浏览器。第二组使用 Python 3.11+，会修改站点、域名和业务数据，只跑在一次性 QA 库。重复执行需重建 QA 样例。

```powershell
if ($project -ne 'xblog-qa') { throw '请切换到 QA 终端' }
$env:XB_USER_PASSWORD = (ConvertFrom-StringData (Get-Content .env.qa.local -Raw)).XB_USER_PASSWORD
$env:XB_STORAGE_PORT = '19000'
npm.cmd --prefix tests/e2e ci
node tests/e2e/smoke.mjs 5174 5173
Remove-Item Env:XB_USER_PASSWORD, Env:XB_STORAGE_PORT
```

```powershell
python -X utf8 -B tests/acceptance.py
```

若已启动搜索且两端都设为 true，改为 `python -X utf8 -B tests/acceptance.py --search`，两条选一条。测试失败先记下失败步骤和必要日志，再清理。

**本次验收结束**。先停所有本次应用，再核对 QA 容器和卷。下列命令指定 QA 项目，不使用开发环境变量拼项目名。

```powershell
docker --context desktop-linux compose -p xblog-qa --env-file .env.qa.local -f docker/compose.yaml --profile full ps -a
docker --context desktop-linux volume ls --filter label=com.docker.compose.project=xblog-qa
```

确定 QA 数据可以丢弃后才运行。最后两条应查不到 QA 容器和卷。

```powershell
docker --context desktop-linux compose -p xblog-qa --env-file .env.qa.local -f docker/compose.yaml --profile full --profile tools down --volumes
docker --context desktop-linux ps -a --filter label=com.docker.compose.project=xblog-qa
docker --context desktop-linux volume ls --filter label=com.docker.compose.project=xblog-qa
```

确认卷已删除后，可删除 `.env.qa.local` 和本轮临时日志。保留开发凭据和开发卷。镜像、Maven 仓库和 npm 缓存可以复用，无需全局清理。

<a id="build"></a>
## 7. 一次构建，验收后上传同一份文件

选定 dev 上的提交，工作区应干净。`main` 最初指向本地整理基线 `edad00e`，不能据此判断线上版本。每次候选用完整提交号追溯，正式上线成功后再打本地标签。

在根目录执行 1.2 后构建。先暂停占用 JAR 或 node_modules 的进程。逐条确认退出码为 0，后端看测试汇总和 BUILD SUCCESS，前端看类型检查和构建结果。不要跳过失败的测试。

```powershell
git status --porcelain
git rev-parse HEAD
& $mvn -f 后端工程/pom.xml clean verify
npm.cmd --prefix 前台前端 ci
npm.cmd --prefix 前台前端 run build
npm.cmd --prefix 后台前端 ci
npm.cmd --prefix 后台前端 run build
git status --porcelain
```

两次 Git 状态都应为空。保留一份以版本和短提交号命名的候选目录，放在工程外。可用资源管理器按下表复制，两个 dist 分开。包含数据库增量时单独列出要执行的版本。

| 构建输出 | 候选目录中的相对位置 |
|---|---|
| `后端工程/blog-admin/target/blog-admin-1.0-SNAPSHOT.jar` | `blog-admin.jar` |
| `后端工程/blog-web/target/blog-web-1.0-SNAPSHOT.jar` | `blog-web.jar` |
| `前台前端/dist/` 内全部内容 | `web/`，直接包含 index.html |
| `后台前端/dist/` 内全部内容 | `admin/`，直接包含 index.html |

不要拿 `.jar.original`、blog-core、开发凭据、样例或整个源码目录发布。版本号改变时按实际 JAR 文件名选取。

**核对构建物**。按第 6 节准备 QA 数据。停掉 IDEA 和 Vite 开发服务，保留 QA 容器。另开两个后端 PowerShell 终端，在工程根目录分别执行下段，第二个把 `blog-admin` 改成 `blog-web`。如需搜索，在运行前设置 `$env:XB_SEARCH='true'`。

```powershell
$qa = ConvertFrom-StringData (Get-Content .env.qa.local -Raw)
foreach ($key in $qa.Keys) { Set-Item -Path "Env:$key" -Value $qa[$key] }
$module = 'blog-admin'
& "$env:JAVA21_HOME\bin\java.exe" -jar "后端工程/$module/target/$module-1.0-SNAPSHOT.jar" --spring.profiles.active=test --spring.config.location=classpath:/
```

在两个前端终端分别运行下面的一行，按第 6 节复测。通过后不要重新编译。退出测试窗口以释放本机变量。

```powershell
npm.cmd --prefix 前台前端 run preview -- --host 127.0.0.1 --port 5173 --strictPort
npm.cmd --prefix 后台前端 run preview -- --host 127.0.0.1 --port 5174 --strictPort
```

**校验传输**。在候选目录中执行以下命令，校验清单也一起上传。只在已备齐本次文件后生成。

```powershell
$base = (Get-Location).Path
$hashes = Get-ChildItem -File -Recurse | Where-Object Name -ne 'checksums.sha256' | ForEach-Object {
    $relative = $_.FullName.Substring($base.Length + 1).Replace('\','/')
    (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + $relative
}
[IO.File]::WriteAllText((Join-Path $base 'checksums.sha256'), ($hashes -join "`n") + "`n", [Text.UTF8Encoding]::new($false))
```

<a id="release"></a>
## 8. Xftp + Xshell 手动发布

### 8.1 先弄清服务器实际怎么跑

以下只读命令用来核对服务、目录与启动方式。请将示例替换为实际值，并在本地保管结果。

```bash
docker ps --format 'table {{.Names}}\t{{.Image}}\t{{.Ports}}'
systemctl list-units --type=service --all | grep -Ei 'blog|java|nginx'
systemctl show blog-admin blog-web -p WorkingDirectory -p FragmentPath -p EnvironmentFiles
nginx -T 2>&1 | grep -E 'server_name |root |alias |proxy_pass '
df -h
```

核对服务实际使用的 JAR 路径、Java 21、配置来源、运行用户、两个静态目录、域名、代理路径和原有启动命令。若由其他进程管理器托管，按原方式操作。先打开线上博客、详情和后台，记录发布前的正常状态。

### 8.2 上传、备份、切换

1. **上传到临时目录**。Xftp 用二进制传输，把这一版传到服务器单独的版本目录，不覆盖当前运行目录。Xshell 进入该目录执行 `sha256sum -c checksums.sha256`。任何一项失败都先重传。
2. **保留退路**。记下当前版本、时间和目录。把旧 JAR、两套完整静态文件、服务配置和反向代理配置备份到非公开目录，保留文件属主与权限。检查是否有软链接、外置配置、上传文件或持久化目录，避免随程序一起替换。
3. **备份数据库**。涉及数据写入或结构变更，先暂停写入及定时任务。确认库名后再按下例操作。备份文件应保存在受限目录，不能放在网站根目录。

以下示例只适用于已核实容器名为 `example-mysql`、库为 `xblog_db`、可交互使用 MySQL root 的情况。每条成功再继续。密码在提示时输入。

```bash
umask 077
backup="$HOME/xblog-backups/$(date +%Y%m%d-%H%M%S)"
mkdir -p "$backup"
dump="/tmp/xblog-$(date +%Y%m%d-%H%M%S).sql"
docker exec -it example-mysql mysqldump -uroot -p --single-transaction --no-tablespaces --routines --events --triggers --set-gtid-purged=OFF --result-file="$dump" xblog_db
docker cp "example-mysql:$dump" "$backup/xblog_db.sql"
test -s "$backup/xblog_db.sql" && tail -n 2 "$backup/xblog_db.sql"
sha256sum "$backup/xblog_db.sql"
```

确认导出返回成功、文件大小合理、有完成标记，在同一终端核对 `echo "$dump"` 后用 `docker exec example-mysql rm -- "$dump"` 清除本次容器内的临时副本。重要变更前在隔离环境试恢复，核对关键表、文章数量和登录。数据库备份不含对象存储文件，涉及图片删除或迁移要单独备份对象。

4. **处理增量**。只执行本次明确需要、已演练过且可兼容旧程序的 SQL。先确认备份和恢复路径。若无法兼容旧程序，安排维护窗口并提前写好数据回退步骤。
5. **切换应用**。服务备份和替换命令见 8.3。仅改前端时切换对应静态目录，无需重启 Java。后端变更先停止受影响服务，再替换对应 JAR，保持属主和权限，按原方式启动。共享模块变化要同时验证两个应用。前端先备齐所有静态资源，最后切换入口，保留上一版资源以照顾已打开的页面。
6. **确认上线**。下例仅在服务名和端口均已核实后使用。服务正常还需在真实域名打开首页、文章详情、后台登录、刷新和搜索，检查接口响应和图片。避免在生产做批量域名替换等写入测试。验证完成后恢复写入并观察日志。

```bash
systemctl is-active blog-admin blog-web
journalctl -u blog-admin -u blog-web --since '10 minutes ago' --no-pager -n 100
curl -fsS http://127.0.0.1:8888/site/info
```

### 8.3 常用的服务器命令

下面以两个 systemd 服务、普通 JAR 文件和两个普通静态目录为例。**只有这些路径与服务名已经核实、目录内没有软链接和持久化上传文件时才照用**。保持在同一个 Xshell 会话，沿用上面的 `$backup`。如果这次没有导出数据库，先单独执行 8.2 中创建备份目录的前三行。

```bash
test -d "$backup" && ls -ld /srv/example/app/blog-{admin,web}.jar /srv/example/sites/{web,admin}
```

先备份程序，再执行 8.2 第 5 步的替换操作。若创建目录失败或复制报错就停止，另查原因。

```bash
mkdir "$backup/app"
cp -a /srv/example/app/blog-admin.jar /srv/example/app/blog-web.jar "$backup/app/"
cp -a /srv/example/sites/web /srv/example/sites/admin "$backup/app/"
ls -lah "$backup/app"
```

例如这次只改管理端后端。在已校验的候选目录内执行第一行，确认服务已停。执行第二行复制文件，检查文件归属、权限与备份一致后再启动。其他模块同理，未变更的服务不用停。

```bash
systemctl stop blog-admin
cp -- ./blog-admin.jar /srv/example/app/blog-admin.jar
ls -l /srv/example/app/blog-admin.jar "$backup/app/blog-admin.jar"
systemctl start blog-admin
systemctl is-active blog-admin
journalctl -u blog-admin -n 60 --no-pager
```

该服务若启动失败且旧程序与当前数据库兼容，执行以下回退。若已断开重连，先重新指定并核实 `$backup` 是这次切换之前的备份目录。

```bash
test -s "$backup/app/blog-admin.jar" && systemctl stop blog-admin &&
  cp -a -- "$backup/app/blog-admin.jar" /srv/example/app/blog-admin.jar &&
  systemctl start blog-admin
systemctl is-active blog-admin
```


<a id="rollback"></a>
### 8.4 回滚与版本记录

| 异常 | 优先动作 |
|---|---|
| 静态资源 404、白屏 | 恢复对应版本完整静态目录，核对 index.html 与资源版本，检查缓存 |
| 接口报错、启动失败 | 保存错误日志，停受影响服务，恢复上版 JAR 和配套配置，按原方式启动并复查 |
| 数据迁移出错 | 暂停写入，保存当前状态，确认已生效的语句。能兼容则先回退程序，不能兼容则按演练方案修复或恢复，核对备份后新增的数据，避免直接覆盖 |
| 前后端协议不兼容 | 前端、后端按同一套已验证版本一起回退，再做域名和接口检查 |

上线成功后，在**笔记本工程根目录**记录准确的发布提交。下面的版本号仅作示例，替换成实际值。若 main 无法快进，不要强推或重置。仅发布某个前端时单独记录该组件的提交，不把整套工程标记为已发布。

```powershell
$released = Read-Host '输入已上线候选的完整 Git 提交号'
git show -s --oneline $released
git switch main
git merge --ff-only $released
git tag -a v1.0.0 $released -m 'XBlog v1.0.0'
git switch dev
```

每次在工程外的发布记录里留一行，后续从实际在线版本排查。只维护本地 Git，不自动推送。

| 日期 | 版本 / 提交 | 变更组件 | 数据库版本与备份位置 | 上一版位置 | 验证结果 / 是否回退 |
|---|---|---|---|---|---|
| 待填 | 完整提交号 | web / admin / JAR | 迁移编号、路径 | 目录或标签 | 结果与时间 |

<a id="cleanup"></a>
## 9. 排障和清理

**这次日志**里 Maven 已显示 BUILD SUCCESS，Vite 也已构建完成。大文件提示是构建警告。阻断测试的是 `open //./pipe/dockerDesktopLinuxEngine: The system cannot find the file specified`。当时 CLI 找不到本机 Linux 引擎的管道，随后的容器清理也无法连接。仅凭这段日志无法区分 Desktop 未启动、启动未完成或引擎异常。

1. 打开 Docker Desktop，确认在 Linux 容器模式。重跑 1.1 的两条 Docker 检查，有服务端版本再继续。仍失败时检查 `docker context ls` 和 Desktop 状态，先别删镜像、重装 JDK 或清库。
2. 假设旧任务名称为 `xblog-test-example`。先关闭旧工具，确认没有该任务在运行。以下检查只读。

```powershell
$old = 'xblog-test-example'
docker --context desktop-linux ps -a --filter "label=com.docker.compose.project=$old"
docker --context desktop-linux volume ls --filter "label=com.docker.compose.project=$old"
docker --context desktop-linux network ls --filter "label=com.docker.compose.project=$old"
$folder = Join-Path $env:TEMP $old
Get-Content -LiteralPath (Join-Path $folder 'xblog.owner') -Encoding UTF8
```

3. 若三项都为空，跳过容器操作。若存在资源，只在核对标签与任务名完全一致、确属这次临时任务后，在工程根目录使用已准备好的本机变量文件执行 `docker --context desktop-linux compose -p xblog-test-example --env-file .env.dev.local -f docker/compose.yaml --profile full --profile tools down --volumes`。复查三项均为空。
4. 若临时目录仍在，确认 `xblog.owner` 指向 `C:\projects\XBlog`，再用资源管理器仅删除 `%TEMP%\xblog-test-example`。目录不存在就跳过。不要通配删除临时目录或清空整个 Docker。

| 其他现象 | 先检查 |
|---|---|
| MySQL 拒绝连接或密码错误 | Docker 健康状态、是否选错 dev/qa、凭据文件是否与原卷配套 |
| 管理端似乎卡住 | 看控制台是否在等待第一次设置 admin 密码 |
| 页面打开但接口 502 / 登录后掉线 | 两个 Java 端口和代理前缀、前后台主机名、两端是否使用相同的 XB_JWT |
| 样例图不显示 | 重查 2.3 的桶策略、对象是否存在、导入时的图片地址 |
| 新文章搜不到 | 两端搜索开关、IK 版本、索引同步及文章发布状态 |
| 切换验收报端口占用 | 先关原来的四个应用，用原环境的管理终端停对应容器，别结束其他项目进程 |
