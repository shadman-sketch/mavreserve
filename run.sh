#!/usr/bin/env bash
# Build and run MavReserve on macOS or Linux.
#
#   ./run.sh                          finds a JavaFX SDK in your home or Downloads folder
#   ./run.sh ~/javafx-sdk-21.0.5      or give the SDK folder yourself
#   ./run.sh --reset                  wipe the data and reload the demo bookings
#
# Needs: a JDK (17 or newer) and the JavaFX SDK (21 recommended). See README.md.
set -e
cd "$(dirname "$0")"

FX="${PATH_TO_FX:-}"
if [ -n "$1" ] && [ -d "$1" ]; then FX="$1"; shift; fi
if [ -z "$FX" ]; then
  for d in "$HOME"/javafx-sdk* "$HOME"/Downloads/javafx-sdk* "$HOME"/Desktop/javafx-sdk* /opt/javafx-sdk* /usr/share/openjfx; do
    if [ -f "$d/lib/javafx.controls.jar" ]; then FX="$d"; fi
  done
fi
if [ -f "$FX/lib/javafx.controls.jar" ]; then FX="$FX/lib"; fi
if [ ! -f "$FX/javafx.controls.jar" ]; then
  echo "JavaFX SDK not found."
  echo "Download it from https://gluonhq.com/products/javafx/ (SDK, your OS and chip), unzip it,"
  echo "then run:  ./run.sh /path/to/javafx-sdk-21.x.x"
  exit 1
fi
if ! command -v javac >/dev/null 2>&1; then
  echo "javac not found. Install a JDK 17 or newer (for example from https://adoptium.net) and try again."
  exit 1
fi

DERBY=lib/derby-10.14.2.0.jar
echo "Using JavaFX from $FX"
rm -rf build && mkdir -p build/classes
javac -encoding UTF-8 -d build/classes --module-path "$FX" --add-modules javafx.controls -cp "$DERBY" \
  src/main/java/edu/uta/mavreserve/*.java \
  src/main/java/edu/uta/mavreserve/db/*.java \
  src/main/java/edu/uta/mavreserve/model/*.java \
  src/main/java/edu/uta/mavreserve/service/*.java \
  src/main/java/edu/uta/mavreserve/ui/*.java
cp -R src/main/resources/. build/classes/
echo "Starting MavReserve..."
java --module-path "$FX" --add-modules javafx.controls -cp "build/classes:$DERBY" edu.uta.mavreserve.Main "$@"
