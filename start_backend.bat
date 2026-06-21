@echo off
cd /d %~dp0\backend-springboot
echo 正在启动 Spring Boot 后端...
echo 接口地址: http://127.0.0.1:8080
mvn -q package -DskipTests
if errorlevel 1 goto fail
java -jar target\legal-assistant-backend-1.0.0.jar
goto end

:fail
echo Maven 打包失败，请检查 JDK 和 Maven 环境。

:end
