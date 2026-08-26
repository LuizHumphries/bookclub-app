@rem Gradle wrapper launcher for Windows.
@if "%DEBUG%"=="" @echo off
@setlocal

set APP_HOME=%~dp0
if "%APP_HOME%"=="" set APP_HOME=.
set APP_BASE_NAME=%~n0

if defined JAVA_HOME goto findJavaFromJavaHome
set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if %ERRORLEVEL% equ 0 goto execute
echo Java was not found. Set JAVA_HOME to a JDK 17 installation. 1>&2
goto fail

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%\bin\java.exe
if exist "%JAVA_EXE%" goto execute
echo JAVA_HOME does not point to a valid JDK: %JAVA_HOME% 1>&2
goto fail

:execute
"%JAVA_EXE%" %JAVA_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -classpath "%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
if %ERRORLEVEL% equ 0 goto end

:fail
exit /b 1

:end
@endlocal
