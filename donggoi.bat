@echo off
setlocal
chcp 65001 >nul

set "JAVAC_EXE="
set "JAR_EXE="

if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" (
    set "JAVAC_EXE=%JAVA_HOME%\bin\javac.exe"
    set "JAR_EXE=%JAVA_HOME%\bin\jar.exe"
    goto :found_jdk
)
for /d %%D in ("C:\Program Files\Java\jdk-*" "C:\Program Files\Eclipse Adoptium\jdk-*") do (
    if exist "%%~fD\bin\javac.exe" (
        set "JAVAC_EXE=%%~fD\bin\javac.exe"
        set "JAR_EXE=%%~fD\bin\jar.exe"
        goto :found_jdk
    )
)
where javac >nul 2>nul
if not errorlevel 1 (
    set "JAVAC_EXE=javac"
    set "JAR_EXE=jar"
    goto :found_jdk
)

echo [LOI] Khong tim thay JDK 17+.
exit /b 1

:found_jdk
if exist bin rmdir /s /q bin
mkdir bin
"%JAVAC_EXE%" -encoding UTF-8 -d bin src\module-info.java src\exceptions\*.java src\models\*.java src\server\*.java src\client\*.java src\tests\*.java
if errorlevel 1 (
    echo [LOI] Bien dich that bai.
    exit /b 1
)

"%JAR_EXE%" cfe QuanLyDiemServer.jar server.QuanLyDiemServer -C bin .
if errorlevel 1 exit /b 1
"%JAR_EXE%" cfe TeacherClient.jar client.TeacherClient -C bin .
if errorlevel 1 exit /b 1

echo Da dong goi thanh cong QuanLyDiemServer.jar va TeacherClient.jar
exit /b 0
