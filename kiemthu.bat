@echo off
setlocal EnableDelayedExpansion
chcp 65001 >nul

set "JAVAC_EXE="
set "JAVA_EXE="

where javac >nul 2>nul
if not errorlevel 1 (
    set "JAVAC_EXE=javac"
    set "JAVA_EXE=java"
    goto :found_jdk
)

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JAVAC_EXE=%JAVA_HOME%\bin\javac.exe"
        set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
        goto :found_jdk
    )
)

for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-21*" "C:\Program Files\Java\jdk-21*") do (
    if exist "%%~fD\bin\javac.exe" (
        set "JAVAC_EXE=%%~fD\bin\javac.exe"
        set "JAVA_EXE=%%~fD\bin\java.exe"
        goto :found_jdk
    )
)

echo [LOI] Khong tim thay JDK 21. Vui long cai JDK 21 hoac dat bien moi truong JAVA_HOME.
exit /b 1

:found_jdk
echo === KIEM TRA PHIEN BAN JAVA ===
"%JAVA_EXE%" -version
if errorlevel 1 (
    echo [LOI] Khong chay duoc Java tai %JAVA_EXE%.
    exit /b 1
)

pushd "%~dp0" >nul
if not exist out mkdir out
if exist sources_tmp.txt del /q sources_tmp.txt

dir /s /b src\*.java > sources_tmp.txt
dir /s /b test\*.java >> sources_tmp.txt

echo.
echo === BIEN DICH TOAN BO PROJECT ===
"%JAVAC_EXE%" -encoding UTF-8 -d out @sources_tmp.txt
set "COMPILE_RC=%ERRORLEVEL%"
if exist sources_tmp.txt del /q sources_tmp.txt

if not "%COMPILE_RC%"=="0" (
    echo [LOI] Bien dich that bai!
    popd >nul
    exit /b %COMPILE_RC%
)
echo Bien dich thanh cong!

echo.
echo === CHAY BO KIEM THU TU DONG (CN01 - CN11) ===
"%JAVA_EXE%" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -ea -cp out vn.dau.cntt.diem.KiemThuTatCa
set "TEST_RC=%ERRORLEVEL%"
popd >nul

if not "%TEST_RC%"=="0" (
    echo.
    echo [KET QUA] Co test that bai! (Ma thoat: %TEST_RC%)
    exit /b %TEST_RC%
)

echo.
echo [KET QUA] Tat ca kiem thu da dat!
exit /b 0
