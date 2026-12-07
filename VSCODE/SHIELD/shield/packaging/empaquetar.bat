@echo off
rem ============================================================
rem  Crea el ejecutable de Shield (carpeta dist\Shield con Shield.exe)
rem  Requisitos: JDK 21 (con jpackage) y Maven en el PATH.
rem  Uso:   packaging\empaquetar.bat            -> carpeta portable
rem         packaging\empaquetar.bat instalador -> ademas, instalador .exe
rem                                                (necesita WiX Toolset 3.x)
rem ============================================================
setlocal
cd /d "%~dp0.."

where jpackage >nul 2>&1
if errorlevel 1 (
    echo [ERROR] No se encuentra jpackage. Instala el JDK 21 y ponlo en el PATH.
    goto :error
)

echo.
echo === 1/4 Compilando y creando target\shield.jar ===
call mvn -q -DskipTests clean package
if errorlevel 1 goto :error

echo.
echo === 2/4 Preparando carpeta de entrada ===
if exist target\entrada rmdir /s /q target\entrada
mkdir target\entrada
copy /y target\shield.jar target\entrada\shield.jar >nul
if errorlevel 1 goto :error
if exist dist\Shield rmdir /s /q dist\Shield

echo.
echo === 3/4 Creando Shield.exe con jpackage ===
call jpackage --type app-image --name Shield --dest dist ^
  --input target\entrada --main-jar shield.jar --main-class com.shield.Lanzador ^
  --icon packaging\shield.ico --app-version 1.1.0 ^
  --vendor "Rodrigo Monterrubio Castro" --description "Shield - gestion de activos y ciberseguridad" ^
  --add-modules java.se,jdk.unsupported,jdk.localedata ^
  --java-options "-Dfile.encoding=UTF-8"
if errorlevel 1 goto :error

echo.
echo === 4/4 Copiando la configuracion de la base de datos ===
if exist src\main\resources\config.properties (
    copy /y src\main\resources\config.properties dist\Shield\app\config.properties >nul
) else (
    copy /y src\main\resources\config_example.properties dist\Shield\app\config.properties >nul
    echo [AVISO] No hay config.properties: se ha copiado el de ejemplo. Editalo en dist\Shield\app\
)

if /i "%~1"=="instalador" (
    echo.
    echo === Extra: instalador .exe ===
    call jpackage --type exe --name Shield --dest dist ^
      --input target\entrada --main-jar shield.jar --main-class com.shield.Lanzador ^
      --icon packaging\shield.ico --app-version 1.1.0 ^
      --vendor "Rodrigo Monterrubio Castro" ^
      --add-modules java.se,jdk.unsupported,jdk.localedata ^
      --java-options "-Dfile.encoding=UTF-8" ^
      --win-menu --win-shortcut --win-dir-chooser
    if errorlevel 1 echo [AVISO] No se pudo crear el instalador (falta WiX Toolset?). La carpeta portable si esta lista.
)

echo.
echo Listo: dist\Shield\Shield.exe
echo (la base de datos MySQL debe estar en marcha; la configuracion esta en dist\Shield\app\config.properties)
endlocal
exit /b 0

:error
echo.
echo [ERROR] El empaquetado ha fallado. Revisa los mensajes de arriba.
endlocal
exit /b 1
