<div align="center">

# XBlog

**一套可以自己部署的个人技术博客系统**

用 Markdown 写作，用分类和标签整理技术笔记，让读者通过中文全文搜索、文章目录和时间归档找到内容。

[下载当前源码](https://github.com/oops-shaun/celerix-xblog/archive/refs/heads/main.zip) · [下载 v1.0.0 源码](https://github.com/oops-shaun/celerix-xblog/archive/refs/tags/v1.0.0.zip) · [部署指南](#deploy) · [开发手册](docs/maintenance.md)

</div>

## 项目介绍

XBlog 将读者使用的博客和作者使用的管理后台分开。两端各有一个 Vue 应用和一个 Spring Boot 服务，共享文章、评论、用户、权限和站点配置等业务代码。

作者可以先保存草稿，给文章添加封面、分类和标签，再发布到博客。读者可以搜索正文中的技术术语，沿着目录跳转到代码示例，也可以在文章下评论、回复和点赞。

| 场景 | 已实现的功能 |
| --- | --- |
| 阅读与浏览 | 文章置顶、阅读时长、文章目录、代码高亮、上下篇导航、主题色切换 |
| 内容发现 | 分类、标签、归档、热门文章、中文全文检索与关键词高亮 |
| 写作与发布 | Markdown 编辑器、本地草稿恢复、保存草稿、图片上传、文章发布与编辑 |
| 读者互动 | 注册登录、个人资料、文章评论、楼中楼回复、评论点赞与取消 |
| 站点运营 | 访问统计、友链管理、站点名称与头像、SEO 信息、Sitemap |
| 权限管理 | 用户、角色、菜单和接口权限。新库中的博客管理员可维护内容与站点，全站图片域名替换仅限超级管理员 |

## 技术栈

| 模块 | 技术选型 |
| --- | --- |
| 前端 | Vue 3 · TypeScript · Vite 8 · Vue Router · Pinia · Naive UI · Axios |
| 编辑与渲染 | md-editor-v3 · markdown-it · highlight.js |
| 后端 | Java 21 · Spring Boot 3.4.1 · Spring Security · JWT · MyBatis-Plus · MapStruct |
| 数据与缓存 | MySQL 8.4 · Redis 7 · Flyway |
| 全文搜索 | Spring Data Elasticsearch · Elasticsearch · IK 中文分词 |
| 图片存储 | AWS SDK for Java S3 · Cloudflare R2，开发环境使用 MinIO |
| 构建与部署 | Maven · npm · Docker Compose · Nginx · systemd |

## 源码下载

| 获取方式 | 适用场景 |
| --- | --- |
| [v1.0.0 源码 ZIP](https://github.com/oops-shaun/celerix-xblog/archive/refs/tags/v1.0.0.zip) | 首个正式版的脱敏源码，使用示例域名 |
| [main 分支 ZIP](https://github.com/oops-shaun/celerix-xblog/archive/refs/heads/main.zip) | 推荐，含可配置域名及最新文档 |
| [dev 分支](https://github.com/oops-shaun/celerix-xblog/tree/dev) | 查看开发中的变更 |

也可以使用 Git 克隆仓库，保留版本历史。

```bash
git clone https://github.com/oops-shaun/celerix-xblog.git XBlog
cd XBlog
```

下载内容为源码。两个后端 JAR 和两套前端静态文件需要自行构建。仓库访问受限时，请先使用有权限的 GitHub 账号登录。

## 工程结构

```text
XBlog/
├── 前台前端/           博客、文章阅读、搜索与读者互动
├── 后台前端/           写作、内容管理、站点设置与权限管理
├── 后端工程/
│   ├── blog-web/      读者接口与站点地图
│   ├── blog-admin/    管理接口与管理员初始化
│   └── blog-core/     共享业务、数据访问、缓存与对象存储
├── database/           版本迁移、旧库补丁与本地样例
├── docker/             本地依赖服务与 IK 镜像构建配置
├── tests/              接口验收与浏览器测试
└── docs/               开发、验收和发布手册
```

<a id="deploy"></a>
## 部署指南

### 1. 选择运行方式

**本地体验**需要 JDK 21、Maven 3.9、Node.js 22.12+、npm 和 Docker Compose。首次启动建议先运行 MySQL、Redis 和 MinIO。需要测试全文搜索时，再启动带 IK 的 Elasticsearch，并给两个后端设置 `XB_SEARCH=true`。

1. 按[本机准备](docs/maintenance.md#prepare)和[初始化依赖](docs/maintenance.md#init)生成本地凭据，启动容器并执行 Flyway 迁移。
2. 使用 `dev` 配置启动 `AdminWebApplication`，按控制台提示设置首个 `admin` 密码。可选导入[本地样例](database/test)，体验 50 篇已发布文章和 10 篇草稿。
3. 启动 `BlogWebApplication` 和两个前端，打开[博客首页](http://localhost:5173/)与[后台登录页](http://localhost:5174/login)。具体参数见[启动应用](docs/maintenance.md#apps)。

[Compose 配置](docker/compose.yaml)负责启动依赖服务。两个 Java 应用和两个前端需分别启动。开发环境默认关闭全文搜索。

### 2. 从源码构建

在仓库根目录执行以下命令。前端使用各自的锁文件安装依赖，后端从父工程统一构建。

```bash
mvn -f 后端工程/pom.xml clean verify
npm --prefix 前台前端 ci
npm --prefix 前台前端 run build
npm --prefix 后台前端 ci
npm --prefix 后台前端 run build
```

| 部署组件 | 构建产物 | 运行方式 |
| --- | --- | --- |
| 博客前台 | `前台前端/dist/` | Nginx 静态站点 |
| 管理后台 | `后台前端/dist/` | 独立的 Nginx 静态站点 |
| 读者服务 | `后端工程/blog-web/target/blog-web-1.0-SNAPSHOT.jar` | Java 21，默认端口 `8888` |
| 管理服务 | `后端工程/blog-admin/target/blog-admin-1.0-SNAPSHOT.jar` | Java 21，默认端口 `7777` |

`blog-core` 是两个后端共用的库，无需单独部署。

### 3. 配置生产环境

```mermaid
flowchart LR
    Reader[读者] --> Blog[博客站点]
    Author[作者] --> Admin[管理站点]
    Blog -->|/api/| Web[blog-web · 8888]
    Blog -->|/sitemap.xml| Web
    Admin -->|/prod-api/| Manage[blog-admin · 7777]
    Web --> Data[("MySQL · Redis")]
    Manage --> Data
    Web --> Search[Elasticsearch + IK]
    Manage --> Search
    Web --> Storage[图片存储]
    Manage --> Storage
```

- **数据库** · 新库从 [V001](database/migration/V001__initial_schema.sql) 开始，按版本执行[迁移脚本](database/migration)。已有库先备份并核对迁移起点。`database/test` 中的样例只供本地使用。
- **后端** · 两个服务均启用 `prod`，通过运行环境注入连接参数和密钥。首次安装先在交互式终端完成管理端初始化，再交给 systemd 托管。
- **静态站点** · 将两个 `dist` 的内容分别放入独立站点目录。Vue Router 使用 History 路由，页面刷新时需回退到该站点的 `index.html`。
- **反向代理** · 博客的 `/api/` 转到 `8888`，后台的 `/prod-api/` 转到 `7777`，均去掉对应前缀。`/sitemap.xml` 原路径转发到 `8888`。两个站点启用 HTTPS，以便浏览器发送登录 Cookie。
- **自有域名** · 在构建前台和运行读者端服务时设置相同的 `XB_SITE_URL`，例如 `https://blog.example.com`。构建后检查 `dist/robots.txt` 与线上 `/sitemap.xml`。详见[域名配置](docs/maintenance.md#domains)。

<details>
<summary>生产环境变量与配置文件</summary>

| 用途 | 环境变量 |
| --- | --- |
| MySQL | `DB_USERNAME`、`DB_PASSWORD` |
| Redis | `REDIS_PASSWORD` |
| 登录凭据签名 | `JWT_SECRET`，使用独立生成的至少 64 字节随机密钥 |
| 搜索服务 | `ES_USERNAME`、`ES_PASSWORD` |
| 对象存储 | `OSS_ENDPOINT`、`OSS_BUCKET`、`OSS_ACCESS_KEY`、`OSS_SECRET_KEY` |
| 图片访问 | 两个后端的 `OSS_DOMAIN`，如 `images.example.com`。数据库已设置的图片域名优先 |
| 博客地址 | `XB_SITE_URL`，包含协议，不带路径和末尾斜杠 |
| 站点统计 | `XB_LAUNCH_DATE`，例如 `2026-01-01` |

默认连接本机的 MySQL、Redis 和 Elasticsearch。分机部署时请核对[读者端配置](后端工程/blog-web/src/main/resources/application.yaml)与[管理端配置](后端工程/blog-admin/src/main/resources/application.yaml)中的地址。根目录的 [环境变量示例](.env.example) 只用于本地开发和验收。请勿提交实际密钥。

</details>

## 测试与维护

- [本地开发和数据库变更](docs/maintenance.md#daily) · 日常调试、测试数据管理与增量迁移
- [独立验收](docs/maintenance.md#qa) · 使用独立数据库运行[接口测试](tests/acceptance.py)与[浏览器测试](tests/e2e/smoke.mjs)
- [发布与回退](docs/maintenance.md#release) · 构建校验、备份、逐个切换服务、验证及回退

## 许可证

后端工程附有 [GNU Affero General Public License v3.0](后端工程/LICENSE)。
