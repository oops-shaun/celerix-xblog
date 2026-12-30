# XBlog

单机开发、隔离验收和版本管理。工程包含博客前台、管理后台及两个 Spring Boot 应用。

## 第一次运行

1. 启动 Docker Desktop，使用本机 Linux 容器引擎。
2. 双击 `XBlog管理工具.bat`，执行 `doctor`，确认 JDK 21、Maven、Node、npm、Git、Docker 都可用。
3. 输入 `run`。首次启动会拉取缺少的镜像、构建两个 JAR、按锁文件安装前端依赖，然后初始化开发库。需要全文搜索时改用 `full`。
4. 保持窗口打开，访问 [博客](http://localhost:5173) 和 [管理后台](http://localhost:5174/login)。初始账号为 `admin`、`manager` 和 `reader1`。密码取本机生成的 `.env.dev.local` 中的 `XB_USER_PASSWORD`。仅在本机使用。
5. 按 Ctrl+C 退出应用。执行 `stop` 停止依赖并保留数据。启动后也可以在第二个窗口执行 `.\xblog.ps1 stop`。

命令行与菜单使用同一个入口。例如在工程根目录运行

```powershell
.\xblog.ps1 doctor
.\xblog.ps1 run
```

如果本机脚本执行策略限制 PowerShell，请使用批处理入口。不要在没有明确选择 dev/test 配置时通过 IDE 启动线上配置。

## 开发与验收

| 命令 | 工作范围 |
|---|---|
| `doctor` | 检查本机工具、Java 版本及 Docker 引擎 |
| `start`、`start --full` | 只启动依赖，执行并校验 Flyway 迁移 |
| `init` | 启动依赖，运行管理端初始化用户，空库填入样例 |
| `run`、`full` | 运行本地服务与支持热更新的两个前端，full 加载 ES 及 IK |
| `status`、`stop` | 查看开发容器、停止应用及依赖并保留数据 |
| `reset` | 输入 RESET 才删除开发项目的四类数据卷并重建样例。无法撤销 |
| `check` | 在副本内执行后端测试、两端类型检查和生产构建，无需 Docker |
| `test` | 独立临时库，运行真实 JAR 和前端预览，验证常用业务 |
| `accept` | 完整验收，增加 ES/IK 和本机 Edge 浏览器测试 |
| `package` | 工作区干净时，完整验收后保留本地候选 ZIP |
| `clean` | 清理意外中断且归属本工程的临时验收任务，不清空开发库 |
| `history` | 当前分支、工作区状态和近期提交 |

## 维护指南

- [开发配置和常见问题](docs/本地开发.md)
- [数据库、测试数据和验收](docs/数据库与验收.md)
- [分支和本地候选版本](docs/版本管理.md)
- [更新记录](CHANGELOG.md)

当前阶段只提供本地命令。旧 `发布.bat`、`deploy.ps1`、`deploy.sh` 不接入本工具，仍会直接覆盖服务器文件，勿用它们试运行。服务器改造、正式发布和生产回滚另行安排。
