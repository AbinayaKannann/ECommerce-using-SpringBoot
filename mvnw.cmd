@echo off
setlocal
if not exist "%JAVA_HOME%\bin\java.exe" (
    if exist "C:\Program Files\Java\latest\jdk-21\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\latest\jdk-21"
)
where mvn >nul 2>&1
if %ERRORLEVEL%==0 (
    mvn %*
    exit /b %ERRORLEVEL%
)
set "CACHED_MVN=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd"
if exist "%CACHED_MVN%" (
    call "%CACHED_MVN%" %*
    exit /b %ERRORLEVEL%
)
echo Maven not found. Please install Maven or set PATH.
exit /b 1
