$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSCommandPath
Set-Location -LiteralPath (Join-Path $projectRoot "backend-springboot")

Write-Host "正在启动 Spring Boot 后端..." -ForegroundColor Cyan
Write-Host "接口地址: http://127.0.0.1:8080" -ForegroundColor Green
Write-Host "按 Ctrl+C 可以停止服务。" -ForegroundColor Yellow

& mvn -q package -DskipTests
if ($LASTEXITCODE -ne 0) {
    throw "Maven 打包失败。"
}

& java -jar "target/legal-assistant-backend-1.0.0.jar"
