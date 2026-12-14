#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 21)}"
rm -rf target/macos-input
mkdir -p target/macos-input
maven_flags=()
if [[ "${SKIP_TESTS:-false}" == "true" ]]; then
  maven_flags+=(-DskipTests)
fi
mvn "${maven_flags[@]}" -q package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/macos-input
version="$(python3 -c 'import xml.etree.ElementTree as ET; print(ET.parse("pom.xml").getroot().findtext("{http://maven.apache.org/POM/4.0.0}version"))')"
jar="king-pr-${version}.jar"
cp "target/${jar}" target/macos-input/
iconset=target/KingPR.iconset
mkdir -p "$iconset"
for size in 16 32 128 256 512; do
  sips -z "$size" "$size" src/main/resources/app/kingpr/ui/icon-512.png --out "$iconset/icon_${size}x${size}.png" >/dev/null
  doubled=$((size * 2))
  sips -z "$doubled" "$doubled" src/main/resources/app/kingpr/ui/icon-512.png --out "$iconset/icon_${size}x${size}@2x.png" >/dev/null
done
iconutil -c icns "$iconset" -o target/KingPR.icns
# Each build gets its own directory so an existing app is never overwritten while running.
output="target/macos-$(date +%Y%m%d-%H%M%S)"
"$JAVA_HOME/bin/jpackage" --type app-image --name "King PR" --app-version 1.0.0 \
  --input target/macos-input --main-jar "$jar" --main-class app.kingpr.Launcher \
  --dest "$output" --icon target/KingPR.icns --mac-package-identifier app.kingpr.desktop \
  --mac-package-name "King PR"
printf '\nBuilt %s/King PR.app\n' "$output"
