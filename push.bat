@echo off
REM RTGP-HighWorld 一键推送（Windows）
REM 用法：
REM   1. 先在 GitHub 网页建一个空仓库，不要勾选初始化文件
REM   2. 把下面的 USERNAME 改成你的
REM   3. 双击本文件，或在项目目录执行：push.bat

setlocal
set USERNAME=YOUR_NAME
set REPO=RTGP-HighWorld

if "%USERNAME%"=="YOUR_NAME" (
    echo 请先用记事本打开 push.bat，把 USERNAME 改成你的 GitHub 用户名
    pause
    exit /b 1
)

cd /d "%~dp0"

if not exist .git (
    git init
    git branch -M main
)

git add -A
git -c user.name="RTGP-HighWorld" -c user.email="noreply@example.com" commit -m "RTGP-HighWorld: height extension over CaveBiomesAPI"
git remote remove origin 2>nul
git remote add origin https://github.com/%USERNAME%/%REPO%.git

echo.
echo 即将推送到 https://github.com/%USERNAME%/%REPO%
echo 用户名填 %USERNAME%，密码填 PAT
echo.
git push -u origin main

echo.
echo 推送完成。打开 https://github.com/%USERNAME%/%REPO%/actions 看构建
pause
