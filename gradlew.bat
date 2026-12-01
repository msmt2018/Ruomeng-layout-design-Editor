@echo off
setlocal

set "APP_HOME=%~dp0"
set "WRAPPER_DIR=%APP_HOME%gradle\wrapper"
set "WRAPPER_JAR=%WRAPPER_DIR%gradle-wrapper.jar"
set "WRAPPER_B64=%WRAPPER_JAR%.base64"

if not exist "%WRAPPER_JAR%" (
    if not exist "%WRAPPER_B64%" (
        echo Missing Gradle wrapper payload: %WRAPPER_B64%
        exit /b 1
    )
    powershell -NoProfile -ExecutionPolicy Bypass -Command "[IO.File]::WriteAllBytes('%WRAPPER_JAR%', [Convert]::FromBase64String([IO.File]::ReadAllText('%WRAPPER_B64%')))"
    if errorlevel 1 exit /b 1
)

if defined JAVA_HOME (
    set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVA_EXE=java.exe"
)

"%JAVA_EXE%" %JAVA_OPTS% %GRADLE_OPTS% -Dorg.gradle.appname=gradlew -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
exit /b %ERRORLEVEL%
