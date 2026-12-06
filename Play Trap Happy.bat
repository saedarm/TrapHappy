@echo off
setlocal
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if "%JAVA%"=="java" if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA=C:\Program Files\Android\Android Studio\jbr\bin\java.exe"
if not exist "lwjgl3\build\libs\TrapHappy.jar" (
  echo Building Trap Happy the first time, this takes a minute...
  call gradlew.bat lwjgl3:dist
  if errorlevel 1 goto fail
)
"%JAVA%" -jar lwjgl3\build\libs\TrapHappy.jar %*
if errorlevel 1 goto fail
exit /b 0
:fail
echo.
echo Something went wrong. Make sure Java 17+ is installed.
pause
