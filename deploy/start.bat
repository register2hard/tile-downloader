@echo off

set JAVA_HOME=D:\Program Files\Java\jdk-21
set PATH=%JAVA_HOME%\bin;%PATH%

start javaw -jar tile-downloader-0.0.1.jar
echo 程序已启动！请检查当前目录/logs下的日志
timeout /t 3