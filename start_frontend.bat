@echo off
cd /d %~dp0\frontend-vue
echo 正在启动 Vue 前端...
echo 页面地址: http://127.0.0.1:5173
npm run dev -- --host 127.0.0.1
