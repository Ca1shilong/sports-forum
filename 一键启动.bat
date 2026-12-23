@echo off
setlocal
cd /d "%~dp0"

if exist "C:\Program Files\Java\jdk-23\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-23"
if not defined JAVA_HOME goto nojava
if not exist "%JAVA_HOME%\bin\java.exe" goto nojava
set "PATH=%JAVA_HOME%\bin;%PATH%"

set "MAVEN_CMD=mvn"
if exist "C:\Program Files\JetBrains\IntelliJ IDEA 2025.2.1\plugins\maven\lib\maven3\bin\mvn.cmd" set "MAVEN_CMD=C:\Program Files\JetBrains\IntelliJ IDEA 2025.2.1\plugins\maven\lib\maven3\bin\mvn.cmd"

if exist "target\sports-forum.jar" goto run
echo 首次启动，正在打包项目，请耐心等待……
call "%MAVEN_CMD%" -DskipTests package
if not exist "target\sports-forum.jar" goto buildfail

:run
echo.
echo 正在启动体育论坛，启动成功后浏览器访问：http://localhost:8080
echo 关闭此窗口即可停止网站。
echo.
"%JAVA_HOME%\bin\java.exe" -jar "target\sports-forum.jar"
echo.
echo 网站已停止。如果上方出现错误信息，请截图后排查。
pause
exit /b 0

:buildfail
echo.
echo [错误] 项目打包失败，请向上滚动查看红色 ERROR 信息并截图。
pause
exit /b 1

:nojava
echo.
echo [错误] 未检测到 JDK 17 或更高版本。
echo 请安装 JDK 17+，或把 JAVA_HOME 指向已安装的 JDK 目录。
pause
exit /b 1