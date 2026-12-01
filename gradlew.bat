@echo off
setlocal

set "APP_HOME=%~dp0"
set "WRAPPER_DIR=%APP_HOME%gradle\wrapper"
set "WRAPPER_JAR=%WRAPPER_DIR%gradle-wrapper.jar"
set "WRAPPER_B64=%WRAPPER_JAR%.base64"
set "EXPECTED_WRAPPER_SHA256=7a9ce74cff467ca1bf60a4fcd9f05185acceda4d0f382434d393e17864262c5d"

if not exist "%WRAPPER_JAR%" (
    if not exist "%WRAPPER_B64%" (
        echo Missing Gradle wrapper payload: %WRAPPER_B64%
        exit /b 1
    )
    powershell -NoProfile -ExecutionPolicy Bypass -Command "[IO.File]::WriteAllBytes('%WRAPPER_JAR%', [Convert]::FromBase64String([IO.File]::ReadAllText('%WRAPPER_B64%')))"
    if errorlevel 1 exit /b 1
)

for /f %%H in ('powershell -NoProfile -Command "(Get-FileHash -Algorithm SHA256 -LiteralPath '%WRAPPER_JAR%').Hash.ToLowerInvariant()"') do set "ACTUAL_WRAPPER_SHA256=%%H"
if /I not "%ACTUAL_WRAPPER_SHA256%"=="%EXPECTED_WRAPPER_SHA256%" (
    echo Gradle wrapper JAR checksum mismatch.
    del "%WRAPPER_JAR%"
    exit /b 1
)

if defined JAVA_HOME (
    set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVA_EXE=java.exe"
)

"%JAVA_EXE%" -Dorg.gradle.appname=gradlew -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
exit /b %ERRORLEVEL%
