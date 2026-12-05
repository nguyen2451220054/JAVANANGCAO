@echo off
setlocal
chcp 65001 >nul

set "JAVA_EXE="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
    goto :found_java
)
for /d %%D in ("C:\Program Files\Java\jdk-*" "C:\Program Files\Eclipse Adoptium\jdk-*") do (
    if exist "%%~fD\bin\java.exe" (
        set "JAVA_EXE=%%~fD\bin\java.exe"
        goto :found_java
    )
)
where java >nul 2>nul
if not errorlevel 1 (
    set "JAVA_EXE=java"
    goto :found_java
)

echo [LOI] Khong tim thay Java 17+.
exit /b 1

:found_java
if not exist "%~dp0QuanLyDiemServer.jar" (
    call "%~dp0donggoi.bat"
    if errorlevel 1 exit /b 1
)

echo Khoi dong QuanLyDiemServer...
"%JAVA_EXE%" -Dfile.encoding=UTF-8 -jar "%~dp0QuanLyDiemServer.jar" %*
