# =====================================================================
# XBlog 一键发布脚本（在 Windows 本地执行）
#
# 功能：本地打包（后端 + 两个前端）→ scp 上传 → 服务器执行 deploy.sh
#
# 用法（任选其一）：
#   1) 双击 发布.bat
#   2) 终端执行：  powershell -ExecutionPolicy Bypass -File .\deploy.ps1
#   3) 只上传不编译：  .\deploy.ps1 -SkipBuild
# =====================================================================
param(
    [switch]$SkipBuild   # 已打包过则跳过编译，只上传 + 发布
)

$ErrorActionPreference = "Stop"

# ---------- 配置区（按你的实际环境改，只需改这里）----------
$Server          = "root@你的服务器"      # ← 服务器连接地址（IP 或域名）
$RemoteJarDir    = "/srv/example/app"
$RemoteWebDir    = "/srv/example/sites/web"   # 前台前端目录
$RemoteAdminDir  = "/srv/example/sites/admin" # 后台前端目录
$DbName          = "xblog_db"
$RunRemoteDeploy = $true                  # 上传后自动在服务器执行 deploy.sh（备份+重启）
# ----------------------------------------------------------------

$Root = $PSScriptRoot
if ([string]::IsNullOrEmpty($Root)) { $Root = (Get-Location).Path }

$BackendDir = Join-Path $Root "后端工程"
$AdminDir   = Join-Path $Root "后台前端"
$WebDir     = Join-Path $Root "前台前端"

function Run {
    param(
        [string]$File,
        [string[]]$ArgList,
        [string]$WorkingDir,
        [string]$Label
    )
    Write-Host "`n==> $Label" -ForegroundColor Cyan
    Push-Location $WorkingDir
    try {
        & $File @ArgList
        if ($LASTEXITCODE -ne 0) {
            throw "$Label 失败（退出码 $LASTEXITCODE）"
        }
        Write-Host "    ✓ 完成" -ForegroundColor Green
    }
    finally {
        Pop-Location
    }
}

Write-Host "================ XBlog 发布开始 $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') ================" -ForegroundColor Magenta

# 1. 本地打包
if (-not $SkipBuild) {
    Run -File "mvn" -ArgList @("-q", "-DskipTests", "package") -WorkingDir $BackendDir -Label "后端打包 (mvn package)"
    Run -File "npm" -ArgList @("run", "build")               -WorkingDir $AdminDir   -Label "后台前端打包 (npm run build)"
    Run -File "npm" -ArgList @("run", "build")               -WorkingDir $WebDir     -Label "前台前端打包 (npm run build)"
}
else {
    Write-Host "`n==> 跳过编译（-SkipBuild）" -ForegroundColor Yellow
}

# 2. 上传后端 jar + 发布脚本
Run -File "scp" -ArgList @("blog-admin/target/blog-admin-1.0-SNAPSHOT.jar", "$Server`:$RemoteJarDir/blog-admin.jar") -WorkingDir $BackendDir -Label "上传 blog-admin.jar"
Run -File "scp" -ArgList @("blog-web/target/blog-web-1.0-SNAPSHOT.jar",   "$Server`:$RemoteJarDir/blog-web.jar")   -WorkingDir $BackendDir -Label "上传 blog-web.jar"
Run -File "scp" -ArgList @("deploy.sh", "$Server`:$RemoteJarDir/deploy.sh") -WorkingDir $Root -Label "上传 deploy.sh"

# 3. 上传前端 dist（纯静态，覆盖即生效）
Run -File "scp" -ArgList @("-r", "dist/*", "$Server`:$RemoteAdminDir/") -WorkingDir $AdminDir -Label "上传后台前端 dist"
Run -File "scp" -ArgList @("-r", "dist/*", "$Server`:$RemoteWebDir/")   -WorkingDir $WebDir   -Label "上传前台前端 dist"

# 4. 上传数据库迁移脚本（仅本次图片域名迁移需要，一次性）
$migration = Join-Path $Root "migration_image_domain.sql"
if (Test-Path $migration) {
    Run -File "scp" -ArgList @("migration_image_domain.sql", "$Server`:/tmp/migration_image_domain.sql") -WorkingDir $Root -Label "上传迁移 SQL"
}

# 5. 服务器执行发布（备份数据库 + 重启服务 + 健康检查）
if ($RunRemoteDeploy) {
    Write-Host "`n==> 服务器执行 deploy.sh（备份+重启+健康检查）" -ForegroundColor Cyan
    ssh $Server "sed -i 's/\r`$//' $RemoteJarDir/deploy.sh && bash $RemoteJarDir/deploy.sh"
    if ($LASTEXITCODE -ne 0) { throw "服务器发布失败（退出码 $LASTEXITCODE）" }
    Write-Host "    ✓ 完成" -ForegroundColor Green
}

Write-Host "`n================ 发布完成 ================" -ForegroundColor Magenta
Write-Host "后续手动步骤（仅本次迁移需要）：" -ForegroundColor Yellow
Write-Host "  1. 服务器执行迁移 SQL： mysql -uroot -p $DbName < /tmp/migration_image_domain.sql"
Write-Host "  2. 登录后台 admin.example.com → 站点设置 → 图片域名填 oss.example.com → 点「一键更新」"
