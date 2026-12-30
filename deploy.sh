#!/usr/bin/env bash
# =====================================================================
# XBlog 后端一键发布脚本（在服务器上运行）
#
# 用法：
#   1) 本地打包：mvn package / npm run build
#   2) 本地上传 jar：
#        scp 后端工程/blog-admin/target/blog-admin-1.0-SNAPSHOT.jar root@服务器:/srv/example/app/blog-admin.jar
#        scp 后端工程/blog-web/target/blog-web-1.0-SNAPSHOT.jar   root@服务器:/srv/example/app/blog-web.jar
#   3) 服务器执行：bash deploy.sh
#
# 脚本流程：备份数据库 → 校验 jar 存在 → 重启服务 → 健康检查
# =====================================================================
set -euo pipefail

# ===================== 配置区（按实际环境改）=====================
DB_NAME="xblog_db"                 # 数据库名
JAR_DIR="/srv/example/app"               # jar 所在目录
BACKUP_DIR="/backup"               # 数据库备份目录
SERVICES=("blog-admin" "blog-web") # systemd 服务名
# mysqldump 免交互密码：把下面 MYSQL_PWD 的注释去掉并填密码
# export MYSQL_PWD="你的数据库密码"
# ================================================================

echo "================ XBlog 发布开始 $(date '+%F %T') ================"

# 1. 备份数据库（安全底线：防止「一键更新图片域名」等操作后无法回退）
echo "[1/3] 备份数据库 $DB_NAME ..."
mkdir -p "$BACKUP_DIR"
BACKUP_FILE="$BACKUP_DIR/${DB_NAME}_$(date +%F_%H%M%S).sql"
if ! mysqldump -uroot -p "$DB_NAME" > "$BACKUP_FILE"; then
  echo "  ✗ 备份失败，已中止（未动任何服务）"
  exit 1
fi
echo "  ✓ 备份完成：$BACKUP_FILE"

# 2. 校验 jar 是否存在（防止 scp 没传成功就重启）
echo "[2/3] 校验 jar 文件..."
for s in "${SERVICES[@]}"; do
  if [ ! -f "$JAR_DIR/$s.jar" ]; then
    echo "  ✗ 缺少 $JAR_DIR/$s.jar，请先上传再发布"
    exit 1
  fi
  echo "  ✓ $JAR_DIR/$s.jar 存在（$(stat -c %y "$JAR_DIR/$s.jar" | cut -d. -f1)）"
done

# 3. 重启服务
echo "[3/3] 重启服务..."
for s in "${SERVICES[@]}"; do
  systemctl restart "$s"
done

# 4. 健康检查
sleep 4
echo "健康检查："
FAIL=0
for s in "${SERVICES[@]}"; do
  if systemctl is-active --quiet "$s"; then
    echo "  ✓ $s active (running)"
  else
    echo "  ✗ $s 启动失败！最近日志："
    journalctl -u "$s" -n 30 --no-pager
    FAIL=1
  fi
done

if [ "$FAIL" -eq 1 ]; then
  echo "================ 发布失败，请查看上方日志 ================"
  exit 1
fi

echo "================ 发布成功 ================"
echo "下一步：登录后台 → 站点设置 → 填图片域名 oss.example.com → 点「一键更新」"
