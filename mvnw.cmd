@echo off
setlocal

set "WRAPPER_MVN=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd"
if exist "%WRAPPER_MVN%" (
    call "%WRAPPER_MVN%" %*
    exit /b %ERRORLEVEL%
)

set "WRAPPER_MVN_OLD=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.6.3-bin\1iopthnavndlasol9gbrbg6bf2\apache-maven-3.6.3\bin\mvn.cmd"
if exist "%WRAPPER_MVN_OLD%" (
    call "%WRAPPER_MVN_OLD%" %*
    exit /b %ERRORLEVEL%
)

where mvn.cmd >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    call mvn.cmd %*
    exit /b %ERRORLEVEL%
)

echo [ERROR] No se encontro Maven en el PATH ni en %USERPROFILE%\.m2\wrapper\dists.
exit /b 1
