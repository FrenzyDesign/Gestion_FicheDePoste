@echo off
title Arret - Gestion des fiches de poste
set "XAMPP=C:\xampp"

echo Arret du frontend (4200) et du backend (8080)...
for %%P in (4200 8080) do (
    for /f "tokens=5" %%I in ('netstat -ano ^| find ":%%P " ^| find "LISTENING"') do taskkill /f /t /pid %%I >nul 2>&1
)
taskkill /fi "windowtitle eq Backend - Spring Boot*" /t /f >nul 2>&1
taskkill /fi "windowtitle eq Frontend - Angular*" /t /f >nul 2>&1

echo Arret d'Apache et de MySQL...
call "%XAMPP%\apache_stop.bat" >nul 2>&1
call "%XAMPP%\mysql_stop.bat" >nul 2>&1

echo Tout est arrete.
timeout /t 3 >nul
