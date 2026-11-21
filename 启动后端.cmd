@echo off
chcp 65001 >nul
title 学生公寓寝室分配管理系统 - 后端 (8080)
cd /d "%~dp0backend"

echo ============================================================
echo   学生公寓寝室分配管理系统 - 后端启动
echo   端口: 8080    数据库: dorm_db (MySQL 8.0)
echo   请确认 application.yml 中的数据库账号密码正确
echo ============================================================
echo.

where mvn >nul 2>nul
if errorlevel 1 (
    echo [错误] 未找到 mvn 命令，请安装 Maven 或直接用 IntelliJ IDEA 运行 DormApplication
    pause
    exit /b 1
)

where java >nul 2>nul
if errorlevel 1 (
    echo [错误] 未找到 java 命令，请安装 JDK 17 或 21
    pause
    exit /b 1
)

echo 正在启动，首次运行需要下载依赖，请耐心等待...
echo 看到 "Tomcat started on port 8080" 即启动成功
echo.
call mvn spring-boot:run

echo.
echo 后端进程已退出
pause
