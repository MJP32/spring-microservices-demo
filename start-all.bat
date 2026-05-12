@echo off
start "product-service" cmd /k "cd /d %~dp0product-service && mvn spring-boot:run"
start "order-service"   cmd /k "cd /d %~dp0order-service   && mvn spring-boot:run"
