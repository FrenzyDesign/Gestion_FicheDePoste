@echo off
setlocal
title Tests unitaires - Gestion des fiches de poste

REM A placer a cote de Demarrer_Application.bat
set "XAMPP=C:\xampp"
set "BACK=%~dp0Gestion_FicheDePoste"
if not exist "%BACK%\pom.xml" for /d %%D in ("%BACK%\*") do if exist "%%D\pom.xml" set "BACK=%%D"
if not exist "%BACK%\pom.xml" (echo [ERREUR] Backend introuvable : %BACK% & pause & exit /b 1)

REM Le backend en cours d'execution bloque le .jar : on l'arrete avant "clean"
netstat -ano | find ":8080 " | find "LISTENING" >nul
if not errorlevel 1 (
    echo Le backend est en cours d'execution : arret avant les tests...
    for /f "tokens=5" %%I in ('netstat -ano ^| find ":8080 " ^| find "LISTENING"') do taskkill /f /t /pid %%I >nul 2>&1
    timeout /t 3 /nobreak >nul
)

REM Le test de demarrage du contexte Spring a besoin de MySQL
set "MYSQL_LANCE=0"
netstat -ano | find ":3306 " | find "LISTENING" >nul
if errorlevel 1 (
    echo Demarrage de MySQL pour les tests...
    start "" /b "%XAMPP%\mysql\bin\mysqld.exe" --defaults-file="%XAMPP%\mysql\bin\my.ini" --standalone >nul 2>&1
    set "MYSQL_LANCE=1"
    timeout /t 6 /nobreak >nul
)

cls
cd /d "%BACK%"
echo.
echo  =====================================================
echo   Execution des tests unitaires : mvnw clean test
echo   Projet : Gestion_FicheDePoste (JUnit 5 + Mockito)
echo  =====================================================
echo.
call mvnw.cmd clean test
set "RESULTAT=%errorlevel%"

if "%MYSQL_LANCE%"=="1" "%XAMPP%\mysql\bin\mysqladmin.exe" -u root shutdown >nul 2>&1

echo.
if "%RESULTAT%"=="0" (echo  ==^> Tous les tests sont passes. Fais ta capture maintenant.) else (echo  ==^> Echec : envoie-moi cette fenetre.)
echo.
pause
