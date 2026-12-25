@echo off
setlocal
title Captures de l'application
cd /d "%~dp0"

REM --- L'application doit tourner ---
netstat -ano | find ":4200 " | find "LISTENING" >nul || (echo [ERREUR] L'application n'est pas demarree : lance d'abord Demarrer_Application.bat & pause & exit /b 1)
netstat -ano | find ":8080 " | find "LISTENING" >nul || (echo [ERREUR] Le backend n'est pas demarre : lance d'abord Demarrer_Application.bat & pause & exit /b 1)

REM --- Comptes a renseigner une fois (fichier local, jamais publie sur GitHub) ---
if not exist comptes_captures.json copy comptes_captures.exemple.json comptes_captures.json >nul
findstr /c:"...@bhs.sn" comptes_captures.json >nul && (
    echo Renseigne d'abord les comptes de test dans comptes_captures.json, puis relance.
    start "" notepad comptes_captures.json
    pause & exit /b 1
)

REM --- Installation unique de l'outil (quelques Mo, utilise Edge deja installe) ---
if not exist "captures_outil\node_modules\playwright-core" (
    echo Installation de l'outil de capture ^(une seule fois^)...
    pushd captures_outil
    call npm init -y >nul 2>&1
    call npm install playwright-core --no-audit --no-fund --loglevel=error
    popd
)

echo Captures en cours ^(environ 1 minute^)...
node captures_outil\captures.js
echo.
start "" "%~dp0captures"
pause
