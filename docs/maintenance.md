# XBlog 开发、验收与发布手册

[返回项目首页](../README.md)

在一台 Windows 笔记本上开发，使用本地 Git 管版本，Xftp 传文件，Xshell 操作服务器。所有步骤都能单独执行。Windows 命令在工程根目录的 PowerShell 运行，标有 Bash 的命令只在服务器执行。每段看到报错就停下，先解决当前步骤。通过 ZIP 下载时，跳过需要 Git 历史的命令。第 8 节使用虚构的部署示例，在自己的服务器上操作前请替换目录、域名、服务名和备份日期。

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
| 线上 | 已有服务器 | 两个服务均用 prod | 保持服务器原值 | 先备份，再考虑升级 |

<a id="prepare"></a>
## 1. 本机准备

### 1.1 每次打开管理终端

先启动 Docker Desktop，等 Linux 引擎就绪。打开一个专门用于本项目的 PowerShell，保持窗口打开。以下用 `$dc` 保存 Compose 的公共参数，之后每条 `docker @dc ...` 都可以单独运行。切换验收时把第一行的 `dev` 改为 `qa` 并重跑整段。

```powershell
$mode = 'dev'
if (!(Test-Path -LiteralPath 'docker/compose.yaml')) { throw '请先进入 XBlog 仓库根目录' }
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

IDEA 项目 SDK、Maven 导入器和运行 JRE 都选 21。确保 JAVA_HOME 或 JAVA21_HOME 指向 JDK 21。下面的命令只影响当前窗口，先查找 PATH 中的 Maven，再尝试已有的 Maven 3.9.11 缓存。

```powershell
if ($env:JAVA21_HOME) { $env:JAVA_HOME = $env:JAVA21_HOME }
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

仅在**没有同名数据卷且没有配置文件**时运行下面这段。它只生成本机随机值。格式见 [.env.example](../.env.example)。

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

**已有本地库升级提示**。公开版 V001 把新站的图片域名初始值改为 NULL，表结构没有变化。旧版 Flyway 已登记过 V001 的库会出现校验和不一致。若有需要保留的数据，先备份，核对迁移记录与库结构，确认只有这项差异后再单独处理校验和。不要在现有库重跑 V001，也不要直接执行 repair。无需保留数据时可另建独立开发卷。详见 [Flyway 校验说明](https://documentation.red-gate.com/flyway/reference/commands/validate)。

### 2.2 启动并迁移

```powershell
docker @dc up -d --wait mysql redis storage
docker @dc ps
docker @dc --profile tools run --rm --no-deps flyway info
docker @dc --profile tools run --rm --no-deps flyway migrate
docker @dc --profile tools run --rm --no-deps flyway validate
```

三个服务应为 healthy。MySQL 8.4.6 使用 `127.0.0.1:13306`，库名 `xblog_db`，用户 `xblog_local`，密码取 `XB_DB_PASSWORD`。Redis 7 使用 `16379`，库 0。Flyway 首次执行 [V001](../database/migration/V001__initial_schema.sql)，之后只应用待执行版本。出现失败或校验不一致时不要继续启动应用。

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

用 IDEA 打开 [父 POM](../后端工程/pom.xml)，等待 Maven 导入。创建两项运行配置，分别选择各自模块。`blog-core` 是共享库，不单独启动。

| 顺序 | 模块 / 启动类 | 地址 |
|---|---|---|
| 1 | blog-admin · AdminWebApplication | 127.0.0.1:7777 |
| 2 | blog-web · BlogWebApplication | 127.0.0.1:8888 |

两项配置都选 JDK 21。日常使用程序参数 `--spring.profiles.active=dev --spring.config.location=classpath:/`，验收将 `dev` 换成 `test`。也可以在 IDEA 的“有效配置文件”中只填 `dev` 或 `test`，程序实参仅保留 `--spring.config.location=classpath:/`。在环境变量中加载相应的本机文件，若 IDE 没有文件导入选项，就手动填入同名变量。两端都要有 `XB_DB_PASSWORD`、`XB_REDIS_PASSWORD`、`XB_JWT`、`XB_STORAGE_PASSWORD`。默认不启用搜索。清掉运行配置中旧的 `SPRING_*` 连接覆盖值。确认控制台显示选中的 Profile。

首次启动 Admin 时，控制台会等待输入密码。日常开发可自行设置密码并妥善保管。要使用独立验收测试时，在 QA 库输入 `.env.qa.local` 里的 `XB_USER_PASSWORD` 对应值，等到 admin 初始化成功。IDEA 控制台可能回显。发现已有 admin 时会跳过，后续改配置文件不会更改账号密码。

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

在 IDEA 依次启动 Admin 和 Web。访问 [站点接口](http://127.0.0.1:8888/site/info) 确认返回本地站点信息。从工程根目录另开两个 PowerShell 窗口，各执行一组。`npm.cmd ci` 仅首次安装、锁文件变化或需要干净构建时执行。

```powershell
Set-Location -LiteralPath '.\前台前端'
npm.cmd ci
npm.cmd run dev -- --host 127.0.0.1 --port 5173 --strictPort
```

```powershell
Set-Location -LiteralPath '.\后台前端'
npm.cmd ci
npm.cmd run dev -- --host 127.0.0.1 --port 5174 --strictPort
```

打开 [博客](http://localhost:5173) 和 [管理后台](http://localhost:5174/login)。保持浏览器使用同一主机名。前台 `/api` 代理到 8888，管理端 `/prod-api` 代理到 7777。登录后刷新仍可访问，才算基本跑通。

### 3.4 需要全文搜索时

本机使用 Elasticsearch 8.12.0 和匹配的 IK。生产环境应核对 Elasticsearch、IK 和 Java 客户端的版本。变更搜索逻辑后要单独验证线上查询。先执行 `docker --context desktop-linux image inspect xblog-local-es:8.12.0-ik --format '{{.Id}}'`。若已有镜像，直接执行下一段的启动命令。仅在缺失镜像时，按 [Dockerfile](../docker/elasticsearch/Dockerfile) 准备临时构建目录。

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
| [database/migration](../database/migration) | V001 新库基线及后续结构、必要业务字典变更 | 本机 Flyway 按顺序执行 |
| [database/test](../database/test) | 样例 SQL 和图片 | 仅本机新库，建好管理员后手动导入一次 |
| [database/legacy](../database/legacy) | 旧版站点设置、图片域名补丁 | 仅用于比对旧库，不能整批重放 |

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

选定 dev 上的提交，工作区应干净。main 跟踪最近一次完整发布。记录真实运行版本时同时保存提交号和发布清单摘要，回退也要单独记下。正式上线成功后再打本地标签。

<a id="domains"></a>
### 发布前配置域名

以下配置适用于当前分支。示例值仅供演示，真实值保存在仓库外。使用旧版标签时，前台的 robots.txt 仍需在构建前手动配置。

| 配置 | 在哪里设置 | 用途 |
|---|---|---|
| `XB_SITE_URL` | 构建前台的 PowerShell 和运行 blog-web 的环境 | 两处保持一致，例如 `https://blog.example.com`。不带路径或末尾斜杠。分别用于生成 robots.txt 和 sitemap.xml |
| `XB_GOOGLE_SITE_VERIFICATION` | 构建前台的 PowerShell，可选 | 填写 Google 提供的公开验证字符串，未设置时不输出验证标签 |
| `OSS_DOMAIN` | 两个后端 | 图片访问域名，例如 `images.example.com`。新库未设置图片域名时使用它，已有库优先采用站点设置中的值 |
| `XB_LAUNCH_DATE` | 两个后端 | 站点统计起始日期，例如 `2026-01-01` |
| `OSS_LEGACY_DOMAINS` | 管理端，可选 | 参与全站替换的其他旧图片域名，英文逗号分隔，例如 `old.example.org,cdn.example.org`。仅填写自己控制的历史来源 |
| `OSS_LEGACY_AVATAR_URL` | 管理端，可选 | 旧默认头像完整地址。全站替换时仅将完全相同的地址迁移到新域名下的 `avatar/default-avatar.png` |

切换地址前先备份，确认目标存储桶和图片已就绪。修改环境变量不会重写已有记录。只有超级管理员在后台执行全站图片替换时才会迁移旧链接。前台构建只传公开值，不传后端密钥。

### 构建和验收

在根目录执行 1.2 后构建。先暂停占用 JAR 或 node_modules 的进程。逐条确认退出码为 0，后端看测试汇总和 BUILD SUCCESS，前端看类型检查和构建结果。不要跳过失败的测试。

```powershell
git status --porcelain
git rev-parse HEAD
& $mvn -f 后端工程/pom.xml clean verify
npm.cmd --prefix 前台前端 ci
$env:XB_SITE_URL = Read-Host '输入本次发布的博客地址，例如 https://blog.example.com'
npm.cmd --prefix 前台前端 run build
Get-Content -LiteralPath "前台前端/dist/robots.txt"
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
if ($env:JAVA21_HOME) { $env:JAVA_HOME = $env:JAVA21_HOME }
& "$env:JAVA_HOME\bin\java.exe" -jar "后端工程/$module/target/$module-1.0-SNAPSHOT.jar" --spring.profiles.active=test --spring.config.location=classpath:/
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

下表仅为示例。请在仓库外记录自己的部署路径、服务名、域名和备份时间，执行命令前逐项替换。

| 项目 | 示例 |
|---|---|
| 后端 | /srv/example/app，包含 blog-admin.jar 和 blog-web.jar |
| 管理后台 | admin.example.com → /srv/example/sites/admin |
| 博客 | blog.example.com → /srv/example/sites/web |
| 数据库容器 | example-mysql |

每次用新的候选目录、备份时间和标签。只发单个组件时只切对应组件，并单独记录它的版本。下列命令在同一个 Xshell Bash 会话分段运行，遇错就停。中途重连要重新确认变量值，避免把旧备份当成本次备份。

### 8.1 上传和上线前检查

用 Xftp 二进制传输至 `/srv/example/app/releases/新候选目录名/`，直接包含 `admin`、`web`、两个 JAR 和 `checksums.sha256`。在终端进入该目录。核对清单自身的摘要与笔记本 `Get-FileHash .\checksums.sha256` 一致，再检查所有文件。

```bash
RELEASE_DIR=$(pwd -P)
APP_DIR=/srv/example/app
printf '%s\n' "$RELEASE_DIR"
sha256sum checksums.sha256
sha256sum -c checksums.sha256 --quiet && echo '候选文件通过校验'
systemctl is-active blog-admin blog-web nginx
docker ps --format 'table {{.Names}}\t{{.Status}}'
free -m
df -h "$APP_DIR" /srv/example/sites
```

先看现网首页、后台和已知关键词的搜索结果，记录原有问题。用 `docker exec -it example-mysql mysql --default-character-set=utf8mb4 -uroot -p xblog_db` 在生产库检查第 5 节涉及的结构差异，记录业务数量。不要把用户明细、数据库文件、密码或完整启动日志贴到聊天里。

```sql
SELECT ENGINE, COUNT(*) FROM information_schema.TABLES
WHERE TABLE_SCHEMA='xblog_db' AND TABLE_TYPE='BASE TABLE' GROUP BY ENGINE;
SELECT COUNT(*) AS all_articles,
       SUM(status='0' AND del_flag=0) AS published FROM blog_article;
SELECT COUNT(*) AS all_users, SUM(del_flag=0) AS current_users,
       SUM(user_name='admin' AND status='0' AND del_flag=0) AS active_admin FROM sys_user;
```

注意区分原始行数与前台显示数量。前台统计排除逻辑删除的记录，文章还要求已发布，部分统计有缓存。若 active_admin 不为 1，先检查账号初始化，避免后台服务启动时等待输入密码。

### 8.2 备份程序、配置和 MySQL

在服务器执行以下命令，记下输出目录。服务主文件和补充配置要一起备份。服务若另有外置配置、证书或图片存储，也要单独确认恢复来源。

```bash
umask 077
BACKUP_DIR="/srv/example/app/backup/$(date +%Y%m%d_%H%M%S)"
(
set -eu
mkdir "$BACKUP_DIR"
mkdir "$BACKUP_DIR"/{backend,frontend,database,config}
cp -a /srv/example/app/blog-{admin,web}.jar "$BACKUP_DIR/backend/"
cp -a /srv/example/sites/{admin,web} "$BACKUP_DIR/frontend/"
cp -a /etc/systemd/system/blog-{admin,web}.service{,.d} /etc/nginx "$BACKUP_DIR/config/"
du -sh "$BACKUP_DIR"/*
)
echo "$BACKUP_DIR"
```

已确认全部为 InnoDB 时可按下面的方法在线导出。导出中不要改表。若有破坏性变更，先暂停写入和相关任务，安排恢复演练。MySQL 密码在提示时输入。

```bash
(
set -eu
cd "$BACKUP_DIR/database"
test ! -e xblog_db.sql
tmp=$(docker exec example-mysql mktemp /tmp/xblog-db.XXXXXXXX)
trap 'docker exec example-mysql rm -f -- "$tmp"' EXIT
docker exec -it example-mysql mysqldump -uroot -p \
  --default-character-set=utf8mb4 --single-transaction --quick \
  --routines --triggers --events --no-tablespaces --set-gtid-purged=OFF \
  --result-file="$tmp" xblog_db
docker cp "example-mysql:$tmp" ./xblog_db.sql
chmod 600 xblog_db.sql
test -s xblog_db.sql
grep -c '^CREATE TABLE' xblog_db.sql
tail -1 xblog_db.sql | grep '^-- Dump completed'
sha256sum xblog_db.sql > xblog_db.sql.sha256
sha256sum -c xblog_db.sql.sha256
)
```

建表数应与当前生产库一致（v1.0.0 为 15）。用 Xftp 下载整个时间目录到本机 `XBlog-backups`，核对数据库文件摘要。校验只能发现文件变化，恢复能力须在隔离库试导入后确认。旧库不运行 V001 或样例 SQL。只按演练结果执行当前版本所需的增量变更。

### 8.3 逐个切换后端

先换 `blog-admin`，验证后改第一行换 `blog-web`，一次只停一个。确认两个服务均使用 prod 配置。调整服务配置后才需要 `systemctl daemon-reload`。

```bash
svc=blog-admin
(
set -eu
case "$svc" in blog-admin|blog-web) ;; *) exit 1 ;; esac
cd "$APP_DIR"
cmp "$svc.jar" "$BACKUP_DIR/backend/$svc.jar"
install -o root -g root -m 644 "$RELEASE_DIR/$svc.jar" "$svc.jar.new"
cmp "$RELEASE_DIR/$svc.jar" "$svc.jar.new"
)
```

确认上段成功再停止。检查 MainPID 为 0，状态 inactive，目标端口已经释放。遇到 failed 先查退出原因。结合日志确认是否超时或被强制终止。

```bash
systemctl stop "$svc"
systemctl show "$svc" -p MainPID -p ActiveState -p Result -p ExecMainStatus
ss -lntp | grep -E ':7777 |:8888 '
free -m
```

只在目标服务停止后切换。启动后等待约 30 秒，再查看状态和日志。

```bash
mv -fT "$APP_DIR/$svc.jar.new" "$APP_DIR/$svc.jar" && systemctl start "$svc"
```

```bash
systemctl show "$svc" -p MainPID -p ActiveState -p SubState -p NRestarts
journalctl -u "$svc" --since '5 minutes ago' --no-pager |
  grep -Ei 'profile is active|Started (Admin|Blog)WebApplication|Application run failed|Tomcat started'
free -m
```

管理端匿名请求应返回 JSON 业务码 401，随后用浏览器登录验证。博客端站点信息与搜索应返回业务码 200，用已知关键词复核真实结果。

```bash
curl -sS --max-time 10 http://127.0.0.1:7777/admin/userPerms
curl -fsS --max-time 10 http://127.0.0.1:8888/site/info
curl -fsS --max-time 10 'http://127.0.0.1:8888/article/search?keyword=Java&pageNum=1&pageSize=5'
```

### 8.4 逐个切换前端

先设 `app=admin`，验证管理后台后以 `app=web` 重复。当前构建的 assets 是单层目录，均使用带哈希的文件名。旧资源保留到缓存过期和回退期结束。若同名资源内容不同，或以后构建新增子目录，先核查差异。以下操作显式指定权限，避免前面设置的 umask 影响 Nginx 读取。

```bash
app=admin
(
set -euo pipefail
case "$app" in admin|web) ;; *) exit 1 ;; esac
src="$RELEASE_DIR/$app"
dst="/srv/example/sites/$app"
cmp "$dst/index.html" "$BACKUP_DIR/frontend/$app/index.html"
install -d -o www-data -g www-data -m 755 "$dst/assets"
for f in "$src"/assets/*; do
    test -f "$f"
    target="$dst/assets/$(basename "$f")"
    if test -e "$target"; then
        cmp "$f" "$target"
    else
        install -o www-data -g www-data -m 644 "$f" "$target"
    fi
done
for name in favicon.ico robots.txt index.html; do
    if [ "$app" = admin ] && [ "$name" = robots.txt ]; then continue; fi
    install -o www-data -g www-data -m 644 "$src/$name" "$dst/$name.new"
    cmp "$src/$name" "$dst/$name.new"
    mv -fT "$dst/$name.new" "$dst/$name"
done
cd /srv/example/sites
grep "  $app/" "$RELEASE_DIR/checksums.sha256" | sha256sum -c - --quiet
echo "$app 文件校验通过"
)
```

仅替换静态文件不用重启 Nginx。逐站比较公网 HTML 的入口脚本和样式文件名与候选包是否相同。若不一致先排查浏览器、代理或 CDN 缓存。无痕窗口验证登录、刷新、文章详情、图片、站点设置和搜索。生产验收不要批量替换图片或删除真实数据。

```bash
curl -fsS --max-time 15 https://admin.example.com/ | grep -E 'script|stylesheet'
curl -fsS --max-time 15 https://blog.example.com/ | grep -E 'script|stylesheet'
curl -fsS --max-time 15 https://blog.example.com/api/site/info
curl -fsS --max-time 15 https://blog.example.com/robots.txt
curl -fsS --max-time 15 https://blog.example.com/sitemap.xml | sed -n '1,12p'
systemctl is-active blog-admin blog-web nginx
free -m
```

<a id="rollback"></a>
### 8.5 回退、归档和清理

**回退前先确认备份日期**。重新登录后要给 BACKUP_DIR 赋值为出问题那次切换之前的目录。前端若旧资源仍在，可先从 `$BACKUP_DIR/frontend/对应应用/` 恢复入口、图标和 robots.txt。旧资源已清理时，先恢复对应 assets。可复用 8.4 的分段复制方法，把来源改为备份，略过旧入口一致性检查并改用备份文件比对。不要把 backup 子目录复制到网站根目录。

若仅一个后端异常且旧程序与数据库兼容，先保留错误摘要，再按实际服务名单独恢复。若服务配置也改过，先恢复匹配的配置并重新加载 systemd，再启动服务。

```bash
svc=blog-admin
(
set -eu
case "$svc" in blog-admin|blog-web) ;; *) exit 1 ;; esac
cd /srv/example/app
test -s "$BACKUP_DIR/backend/$svc.jar"
cp -a "$BACKUP_DIR/backend/$svc.jar" "$svc.jar.rollback"
cmp "$BACKUP_DIR/backend/$svc.jar" "$svc.jar.rollback"
systemctl stop "$svc"
mv -fT "$svc.jar.rollback" "$svc.jar"
systemctl start "$svc"
)
```

按 8.3、8.4 重验。接口不兼容时前后端成套回退。数据库迁移异常时暂停写入，核对已执行语句及备份后新增的数据，不能直接用旧库覆盖线上。

**本地 Git 归档**。在笔记本工程根目录用实际验收的提交号。只有整套已上线、工作区干净且 main 可以快进才继续。每条执行后核对结果。标签已存在时先检查历史，不覆盖或移动旧标签。

```powershell
$released = Read-Host '已验收的完整提交号'
$tag = Read-Host '新版本标签，例如 v1.0.1'
git status -sb
git show -s --oneline $released
git switch main
git merge --ff-only $released
git tag -a $tag $released -m "XBlog $tag"
git switch dev
git log -3 --decorate --oneline
```

**清理顺序**。备份只放在非公开目录。先比对站点根目录下的旧 backup 与本次备份，确认没有独立用途后移到受限目录。旧静态文件需考虑浏览器打开的旧页面和动态加载的组件。保留当前与上一版完整文件，观察访问日志，确认超出缓存期和回退期后再处理。仅凭文件日期不能判定可删。下面只列出当前清单外的文件，不能把结果直接交给删除命令。

```bash
(
set -eo pipefail
export LC_ALL=C
cd /srv/example/sites
comm -23 <(find admin/assets web/assets -type f | sort) \
         <(cut -c 67- "$RELEASE_DIR/checksums.sha256" | sort)
)
```


<a id="cleanup"></a>
## 9. 排障和清理

**Docker 引擎连接故障**。如果日志出现 `open //./pipe/dockerDesktopLinuxEngine: The system cannot find the file specified`，说明 CLI 找不到本机 Linux 引擎管道，先检查 Desktop 是否已启动。

打开 Docker Desktop，确认在 Linux 容器模式。重跑 1.1 的两条 Docker 检查，有服务端版本再继续。仍失败时检查 `docker context ls` 和 Desktop 状态，先别删镜像、重装 JDK 或清库。

| 其他现象 | 先检查 |
|---|---|
| MySQL 拒绝连接或密码错误 | Docker 健康状态、是否选错 dev/qa、凭据文件是否与原卷配套 |
| 管理端似乎卡住 | 看控制台是否在等待第一次设置 admin 密码 |
| 页面打开但接口 502 / 登录后掉线 | 两个 Java 端口和代理前缀、前后台主机名、两端是否使用相同的 XB_JWT |
| 样例图不显示 | 重查 2.3 的桶策略、对象是否存在、导入时的图片地址 |
| 新文章搜不到 | 两端搜索开关、IK 版本、索引同步及文章发布状态 |
| 切换验收报端口占用 | 先关原来的四个应用，用原环境的管理终端停对应容器，别结束其他项目进程 |
