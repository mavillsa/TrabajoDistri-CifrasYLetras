@echo off
cd /d "%~dp0"
chcp 65001 >nul
title Servidor Cifras y Letras
java -jar Servidor.jar
pause