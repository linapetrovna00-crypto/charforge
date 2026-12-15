@rem
@rem Gradle startup script for Windows (упрощённая совместимая версия).
@rem
@rem ВАЖНО: бинарный файл gradle\wrapper\gradle-wrapper.jar не включён в репозиторий.
@rem Один раз выполните: gradle wrapper --gradle-version 8.7
@rem (или откройте проект в Android Studio — она создаст jar автоматически).
@rem

@if "%DEBUG%"=="" @echo off
setlocal

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar

@rem Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome
set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if %ERRORLEVEL% equ 0 goto execute
echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.
goto fail

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%/bin/java.exe
if exist "%JAVA_EXE%" goto execute
echo ERROR: JAVA_HOME is set to an invalid directory: %JAVA_HOME%
goto fail

:execute
if not exist "%CLASSPATH%" (
    echo gradle-wrapper.jar not found. Run once: gradle wrapper --gradle-version 8.7
    goto fail
)

"%JAVA_EXE%" -Xmx64m -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*

:end
endlocal

:fail
exit /b 1
