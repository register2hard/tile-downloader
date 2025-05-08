@echo off

set JAVA_HOME=D:\Program Files\Java\jdk-21
set PATH=%JAVA_HOME%\bin;%PATH%
 
set port=8080
for /f "tokens=1-5" %%i in ('netstat -ano^|findstr ":%port%"') do (
    echo kill the process %%m who use the port %port%
    taskkill /pid %%m -t -f
)