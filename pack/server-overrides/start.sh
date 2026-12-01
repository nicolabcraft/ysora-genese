#!/usr/bin/env sh
# Galactic Science : Genèse - démarrage du serveur (Linux, macOS).
# Installe NeoForge au premier lancement, puis démarre avec user_jvm_args.txt.
set -e
NEOFORGE_VERSION=21.1.268
cd "$(dirname "$0")"
if [ ! -f "libraries/net/neoforged/neoforge/$NEOFORGE_VERSION/unix_args.txt" ]; then
  echo "Installation de NeoForge $NEOFORGE_VERSION..."
  curl -fL -o neoforge-installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$NEOFORGE_VERSION/neoforge-$NEOFORGE_VERSION-installer.jar"
  java -jar neoforge-installer.jar --install-server .
  rm -f neoforge-installer.jar run.sh run.bat
fi
[ -f eula.txt ] || { echo "Lisez https://aka.ms/MinecraftEULA puis écrivez eula=true dans eula.txt."; exit 1; }
exec java @user_jvm_args.txt "@libraries/net/neoforged/neoforge/$NEOFORGE_VERSION/unix_args.txt" nogui "$@"
