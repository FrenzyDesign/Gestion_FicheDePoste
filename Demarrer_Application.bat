@echo off
setlocal EnableDelayedExpansion
title Gestion des fiches de poste

REM ============================================================
REM  Tout se lance dans CETTE seule fenetre.
REM  A placer dans le dossier "Memoire Licence 3", a cote de
REM  Frontend-Gestion-fiche-poste et Gestion_FicheDePoste.
REM  Modifier XAMPP si XAMPP n'est pas installe dans C:\xampp
REM ============================================================
set "XAMPP=C:\xampp"
set "RACINE=%~dp0"
set "FRONT=%RACINE%Frontend-Gestion-fiche-poste"
set "BACK=%RACINE%Gestion_FicheDePoste"
set "LOGS=%RACINE%logs"
set "JVM_RAPIDE=-XX:TieredStopAtLevel=1 -Dspring.main.lazy-initialization=true -Dspring.jmx.enabled=false"
set "NG_CLI_ANALYTICS=false"

if not exist "%FRONT%\package.json" for /d %%D in ("%FRONT%\*") do if exist "%%D\package.json" set "FRONT=%%D"
if not exist "%BACK%\pom.xml" for /d %%D in ("%BACK%\*") do if exist "%%D\pom.xml" set "BACK=%%D"
if not exist "%XAMPP%\mysql\bin\mysqld.exe" (echo [ERREUR] XAMPP introuvable dans %XAMPP% & pause & exit /b 1)
if not exist "%FRONT%\package.json" (echo [ERREUR] Frontend introuvable : %FRONT% & pause & exit /b 1)
if not exist "%BACK%\pom.xml" (echo [ERREUR] Backend introuvable : %BACK% & pause & exit /b 1)
if not exist "%LOGS%" mkdir "%LOGS%"

cls
echo.
echo  ============================================
echo   Gestion des fiches de poste - demarrage
echo  ============================================
echo.

REM ---------- 1. MySQL et Apache (en arriere-plan, sans fenetre) ----------
set "MYSQL_LANCE=0" & set "APACHE_LANCE=0"
call :ecoute 3306
if errorlevel 1 (
    echo  [1/4] MySQL ........ demarrage
    start "" /b "%XAMPP%\mysql\bin\mysqld.exe" --defaults-file="%XAMPP%\mysql\bin\my.ini" --standalone > "%LOGS%\mysql.log" 2>&1
    set "MYSQL_LANCE=1"
) else echo  [1/4] MySQL ........ deja demarre
tasklist /fi "imagename eq httpd.exe" | find /i "httpd.exe" >nul
if errorlevel 1 (
    start "" /b "%XAMPP%\apache\bin\httpd.exe" > "%LOGS%\apache.log" 2>&1
    set "APACHE_LANCE=1"
)

REM ---------- 2. Compilation du backend si le code a change ----------
set "JAR="
for %%J in ("%BACK%\target\*.jar") do set "JAR=%%~fJ"
set "COMPILER=1"
if defined JAR (
    powershell -NoProfile -Command "$j=(Get-Item -LiteralPath $env:JAR).LastWriteTime; $s=Get-ChildItem -LiteralPath (Join-Path $env:BACK 'src'),(Join-Path $env:BACK 'pom.xml') -Recurse -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1; if ($s.LastWriteTime -gt $j) { exit 1 } else { exit 0 }"
    if not errorlevel 1 set "COMPILER=0"
)
set "MODE=jar"
if "%COMPILER%"=="1" (
    echo  [2/4] Backend ...... compilation, une seule fois apres chaque modification
    pushd "%BACK%"
    call mvnw.cmd -o -q package -DskipTests > "%LOGS%\compilation.log" 2>&1
    if errorlevel 1 call mvnw.cmd -U -q package -DskipTests > "%LOGS%\compilation.log" 2>&1
    if errorlevel 1 set "MODE=run"
    popd
    set "JAR="
    for %%J in ("%BACK%\target\*.jar") do set "JAR=%%~fJ"
    if not defined JAR set "MODE=run"
) else echo  [2/4] Backend ...... deja compile
if "%MODE%"=="run" echo         ^(compilation impossible, demarrage avec Maven : plus lent - voir logs\compilation.log^)

call :attendre 3306 60 || (echo  [ERREUR] MySQL ne demarre pas - voir logs\mysql.log & goto erreur)

REM ---------- 3. Backend d'abord ----------
call :ecoute 8080
if errorlevel 1 (
    echo  [3/4] Backend ...... demarrage sur le port 8080
    if "%MODE%"=="jar" (
        start "" /b /d "%BACK%" java %JVM_RAPIDE% -jar "!JAR!" > "%LOGS%\backend.log" 2>&1
    ) else (
        start "" /b /d "%BACK%" cmd /c mvnw.cmd spring-boot:run > "%LOGS%\backend.log" 2>&1
    )
) else echo  [3/4] Backend ...... deja demarre
call :attendre 8080 240 || (echo  [ERREUR] Le backend ne demarre pas : & call :fin_log backend & goto erreur)
echo         backend pret

REM ---------- 4. Frontend ensuite ----------
call :ecoute 4200
if errorlevel 1 (
    if not exist "%FRONT%\node_modules" (
        echo         premier lancement : installation des dependances npm...
        pushd "%FRONT%" & call npm install > "%LOGS%\npm-install.log" 2>&1 & popd
    )
    echo  [4/4] Frontend ..... demarrage sur le port 4200
    start "" /b /d "%FRONT%" cmd /c npm start > "%LOGS%\frontend.log" 2>&1
) else echo  [4/4] Frontend ..... deja demarre
call :attendre 4200 180 || (echo  [ERREUR] Le frontend ne demarre pas : & call :fin_log frontend & goto erreur)

start "" http://localhost:4200
echo.
echo  ============================================
echo   Application ouverte : http://localhost:4200
echo  ============================================
echo.
echo   Journaux : dossier logs  ^(backend.log, frontend.log^)
echo.
echo   Laisse cette fenetre ouverte pendant l'utilisation.
echo   Appuie sur une touche pour TOUT ARRETER...
pause >nul
goto arret

:erreur
echo.
echo  Appuie sur une touche pour arreter ce qui a ete lance...
pause >nul

:arret
echo.
echo  Arret en cours...
for %%P in (4200 8080) do (
    for /f "tokens=5" %%I in ('netstat -ano ^| find ":%%P " ^| find "LISTENING"') do taskkill /f /t /pid %%I >nul 2>&1
)
if "%APACHE_LANCE%"=="1" taskkill /f /im httpd.exe >nul 2>&1
if "%MYSQL_LANCE%"=="1" (
    "%XAMPP%\mysql\bin\mysqladmin.exe" -u root shutdown >nul 2>&1 || taskkill /f /im mysqld.exe >nul 2>&1
)
echo  Tout est arrete.
timeout /t 2 >nul
exit /b 0

:fin_log
echo  ---- dernieres lignes de logs\%1.log ----
powershell -NoProfile -Command "Get-Content -LiteralPath (Join-Path $env:LOGS '%1.log') -Tail 15"
exit /b 0

:ecoute
netstat -ano | find ":%1 " | find "LISTENING" >nul
exit /b %errorlevel%

:attendre
set /a "_n=0"
:boucle
netstat -ano | find ":%1 " | find "LISTENING" >nul && exit /b 0
set /a "_n+=1"
if !_n! geq %2 exit /b 1
timeout /t 1 /nobreak >nul
goto boucle
