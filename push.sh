#!/usr/bin/env bash
# RTGP-HighWorld —— 一键推送到 GitHub
#
# 用法：
#   1. 先在 GitHub 网页上建一个空仓库（Private 或 Public 都行），不要勾选任何初始化文件
#   2. 把下面的 USERNAME/REPO 改成你的
#   3. 在项目根目录执行：  bash push.sh
#
# 认证：会走 git 自带的 HTTPS 凭据流程，第一次会问用户名和 PAT。
# 用户名填你的 GitHub 账号，密码填 Personal Access Token（scope 需要 repo）。

set -euo pipefail

USERNAME="${1:-YOUR_NAME}"
REPO="${2:-RTGP-HighWorld}"

if [ "$USERNAME" = "YOUR_NAME" ]; then
    echo "请先修改脚本里的 USERNAME，或这样调用： bash push.sh <你的用户名> [仓库名]"
    exit 1
fi

cd "$(dirname "$0")"

if [ ! -d .git ]; then
    git init
    git branch -M main
fi

git add -A
git -c user.name="${GIT_AUTHOR_NAME:-RTGP-HighWorld}" \
    -c user.email="${GIT_AUTHOR_EMAIL:-noreply@example.com}" \
    commit -m "RTGP-HighWorld: height extension over CaveBiomesAPI" || echo "(nothing to commit)"

git remote remove origin 2>/dev/null || true
git remote add origin "https://github.com/${USERNAME}/${REPO}.git"

echo
echo "即将推送到 https://github.com/${USERNAME}/${REPO}"
echo "用户名填 ${USERNAME}，密码填 PAT"
echo
git push -u origin main

echo
echo "推送完成。打开 https://github.com/${USERNAME}/${REPO}/actions 看构建，"
echo "跑完后在 Actions -> 对应 run -> Artifacts 里下载 RTG-1.12.2-highworld。"
