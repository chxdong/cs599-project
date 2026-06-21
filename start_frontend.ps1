$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSCommandPath
Set-Location -LiteralPath (Join-Path $projectRoot "frontend-vue")

Write-Host "正在启动 Vue 前端..." -ForegroundColor Cyan
Write-Host "页面地址: http://127.0.0.1:5173" -ForegroundColor Green
Write-Host "按 Ctrl+C 可以停止服务。" -ForegroundColor Yellow

& npm run dev -- --host 127.0.0.1
