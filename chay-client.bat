@echo off
setlocal
chcp 65001 >nul

set "JAVA_EXE="
where java >nul 2>nul
if not errorlevel 1 (
    set "JAVA_EXE=java"
    goto :found_java
)
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
    goto :found_java
)
for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-21*" "C:\Program Files\Java\jdk-21*") do (
    if exist "%%~fD\bin\java.exe" (
        set "JAVA_EXE=%%~fD\bin\java.exe"
        goto :found_java
    )
)
echo [LOI] Khong tim thay Java 21.
exit /b 1

:found_java
pushd "%~dp0" >nul
if not exist "dist\may-khach-giang-vien.jar" (
    call "%~dp0donggoi.bat"
    if errorlevel 1 (
        popd >nul
        exit /b 1
    )
)

echo Khoi dong May khach Giang vien...
"%JAVA_EXE%" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar "dist\may-khach-giang-vien.jar" %*
set "RUN_RC=%ERRORLEVEL%"
popd >nul
exit /b %RUN_RC%
