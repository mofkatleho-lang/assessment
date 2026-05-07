@echo off
setlocal

rem ---- Locate Maven ----
set MVN_CMD=%USERPROFILE%\.m2\wrapper\apache-maven-3.9.6\bin\mvn.cmd
if not exist "%MVN_CMD%" (
    echo Maven not found at %MVN_CMD%
    echo Run: setup\install-maven.cmd
    exit /b 1
)

rem ---- Locate Java 17 if JAVA_HOME not already set to 17+ ----
if exist "C:\tools\jdk17" (
    for /d %%D in ("C:\tools\jdk17\jdk-*") do set "JAVA_HOME=%%D"
)

"%MVN_CMD%" %*
endlocal
