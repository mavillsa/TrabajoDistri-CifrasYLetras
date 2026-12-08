@echo off
cd /d "%~dp0"
chcp 65001 >nul
title Cliente Cifras y Letras
java -jar Cliente.jar
pause