@echo off
chcp 65001 >nul
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0deploy.ps1" %*
echo.
echo ================================================
echo 脚本执行结束（窗口将在按键后关闭）
pause >nul
