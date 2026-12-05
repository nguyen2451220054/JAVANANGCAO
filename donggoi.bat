@echo off
setlocal
chcp 65001 >nul

set "JAVAC_EXE="
set "JAR_EXE="

where javac >nul 2>nul
if not errorlevel 1 (
    set "JAVAC_EXE=javac"
    set "JAR_EXE=jar"
    goto :found_jdk
)

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JAVAC_EXE=%JAVA_HOME%\bin\javac.exe"
        set "JAR_EXE=%JAVA_HOME%\bin\jar.exe"
        goto :found_jdk
    )
)

for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-21*" "C:\Program Files\Java\jdk-21*") do (
    if exist "%%~fD\bin\javac.exe" (
        set "JAVAC_EXE=%%~fD\bin\javac.exe"
        set "JAR_EXE=%%~fD\bin\jar.exe"
        goto :found_jdk
    )
)

echo [LOI] Khong tim thay JDK 21.
exit /b 1

:found_jdk
pushd "%~dp0" >nul
if not exist out-app mkdir out-app
if not exist dist mkdir dist
if exist app_sources_tmp.txt del /q app_sources_tmp.txt

dir /s /b src\*.java > app_sources_tmp.txt
"%JAVAC_EXE%" -encoding UTF-8 -d out-app @app_sources_tmp.txt
set "RC=%ERRORLEVEL%"
if exist app_sources_tmp.txt del /q app_sources_tmp.txt
if not "%RC%"=="0" (
    echo [LOI] Bien dich src that bai.
    popd >nul
    exit /b %RC%
)

"%JAR_EXE%" --create --file dist\may-chu-diem.jar --main-class vn.dau.cntt.diem.mang.MayChuDiem -C out-app .
if errorlevel 1 (
    popd >nul
    exit /b 1
)

"%JAR_EXE%" --create --file dist\may-khach-giang-vien.jar --main-class vn.dau.cntt.diem.giaodien.MayKhachGiangVien -C out-app .
if errorlevel 1 (
    popd >nul
    exit /b 1
)

popd >nul
echo Da dong goi thanh cong:
echo   - dist\may-chu-diem.jar
echo   - dist\may-khach-giang-vien.jar
exit /b 0
