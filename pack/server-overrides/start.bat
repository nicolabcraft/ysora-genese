@echo off
rem Galactic Science : Genese - demarrage du serveur (Windows).
rem Installe NeoForge au premier lancement, puis demarre avec user_jvm_args.txt.
set NEOFORGE_VERSION=21.1.268
cd /d "%~dp0"
if not exist "libraries\net\neoforged\neoforge\%NEOFORGE_VERSION%\win_args.txt" (
  echo Installation de NeoForge %NEOFORGE_VERSION%...
  powershell -NoProfile -Command "Invoke-WebRequest -Uri https://maven.neoforged.net/releases/net/neoforged/neoforge/%NEOFORGE_VERSION%/neoforge-%NEOFORGE_VERSION%-installer.jar -OutFile neoforge-installer.jar"
  java -jar neoforge-installer.jar --install-server .
  del neoforge-installer.jar run.bat run.sh 2>nul
)
if not exist eula.txt (
  echo Lisez https://aka.ms/MinecraftEULA puis ecrivez eula=true dans eula.txt.
  pause
  exit /b 1
)
java @user_jvm_args.txt @libraries/net/neoforged/neoforge/%NEOFORGE_VERSION%/win_args.txt nogui %*
pause
