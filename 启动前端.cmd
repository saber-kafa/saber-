@echo off
chcp 65001 >nul
title 学生公寓寝室分配管理系统 - 前端 (5173)
cd /d "%~dp0frontend"

echo ============================================================
echo   学生公寓寝室分配管理系统 - 前端启动
echo   访问地址: http://localhost:5173
echo   请先在另一个窗口启动后端 (8080)
echo ============================================================
echo.

where node >nul 2>nul
if errorlevel 1 (
    echo [错误] 未找到 node 命令，请安装 Node.js 18+ (https://nodejs.org)
    pause
    exit /b 1
)

if not exist "node_modules" (
    echo 未检测到 node_modules，正在执行 npm install ...
    call npm install
    if errorlevel 1 (
        echo [错误] 依赖安装失败，请检查网络或换用国内镜像:
        echo        npm config set registry https://registry.npmmirror.com
        pause
        exit /b 1
    )
)

echo 正在启动 Vite 开发服务器...
call npm run dev

echo.
echo 前端进程已退出
pause
