#!/usr/bin/env bash
# Run MavReserve's automated tests (macOS or Linux).
#
#   ./run-tests.sh                    business-rule checks (tests/ServiceTest.java)
#   ./run-tests.sh --ui               also click through every JavaFX screen (tests/.../UiTour.java)
#   ./run-tests.sh /path/to/javafx-sdk [--ui]
#
# Uses its own data folders under build/, so your demo data in data/ is not touched.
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
  echo "JavaFX SDK not found. Run: ./run-tests.sh /path/to/javafx-sdk-21.x.x"; exit 1
fi

DERBY=lib/derby-10.14.2.0.jar
rm -rf build/test-classes build/test-data build/ui-tour build/ui-tour-data
mkdir -p build/test-classes
javac -encoding UTF-8 -d build/test-classes --module-path "$FX" --add-modules javafx.controls,javafx.swing -cp "$DERBY" \
  src/main/java/edu/uta/mavreserve/*.java src/main/java/edu/uta/mavreserve/db/*.java \
  src/main/java/edu/uta/mavreserve/model/*.java src/main/java/edu/uta/mavreserve/service/*.java \
  src/main/java/edu/uta/mavreserve/ui/*.java tests/ServiceTest.java tests/edu/uta/mavreserve/ui/UiTour.java
cp -R src/main/resources/. build/test-classes/

echo "== Business-rule checks"
java -cp "build/test-classes:$DERBY" ServiceTest

if [ "$1" = "--ui" ]; then
  echo "== Screen walkthrough (screenshots go to build/ui-tour/)"
  mkdir -p build/ui-tour
  java --module-path "$FX" --add-modules javafx.controls,javafx.swing -cp "build/test-classes:$DERBY" edu.uta.mavreserve.ui.UiTour
fi
