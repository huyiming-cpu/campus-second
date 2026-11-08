@echo off
chcp 65001 >nul
title Campus Bao - One Click Start

echo ============================================
echo   Campus Bao (campus-second) starter
echo   Run as Administrator to allow MySQL start
echo ============================================
echo.

echo [1/3] Starting MySQL5 service (port 3307)...
net start MySQL5
if errorlevel 1 (
  echo   ! MySQL5 failed to start. It may already be running,
  echo     or you need to run this as Administrator.
) else (
  echo   MySQL5 started.
)
echo.

echo [2/3] Starting backend Spring Boot (port 8080)...
start "campus-backend" cmd /k "cd /d D:\software\myprojects\campus-second\campus-bao && D:\software\Maven\bin\mvn.cmd spring-boot:run"
echo   Backend window opened, waiting for it to boot...
echo.

echo [3/3] Starting frontend Vue (port 5173)...
set "NPM=npm"
if exist "D:\software\nodeis\npm.cmd" set "NPM=D:\software\nodeis\npm.cmd"
start "campus-frontend" cmd /k "cd /d D:\software\myprojects\campus-second\campus-fe && %NPM% run dev"
echo   Frontend window opened.
echo.

echo ============================================
echo   Wait 30-60 seconds, then open:
echo     Frontend : http://localhost:5173
echo     Backend  : http://localhost:8080
echo     Ping test: http://localhost:8080/mp/ping
echo ============================================
echo.
pause
