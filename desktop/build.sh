#!/usr/bin/env bash
# Compila, prueba y empaqueta la app de escritorio usando solo el JDK (17 o superior).
set -euo pipefail
cd "$(dirname "$0")"
rm -rf build/classes build/test-classes
mkdir -p build/classes build/test-classes dist
javac -encoding UTF-8 --release 17 -Xlint:all,-serial -d build/classes $(find src/main/java -name '*.java')
javac -encoding UTF-8 --release 17 -cp build/classes -d build/test-classes $(find src/test/java -name '*.java')
if [[ -d src/main/resources ]]; then
  cp -R src/main/resources/. build/classes/
fi
# Windows usa ; para separar rutas del classpath; Unix usa :.
if [[ "$(uname -s)" =~ ^(MINGW|MSYS|CYGWIN) ]]; then
  CLASSPATH_SEPARATOR=';'
else
  CLASSPATH_SEPARATOR=':'
fi
java -Dstdout.encoding=UTF-8 -cp "build/classes${CLASSPATH_SEPARATOR}build/test-classes" co.edu.cun.refugio.desktop.DesktopTestSuite
printf 'Main-Class: co.edu.cun.refugio.desktop.Main\n' > build/manifest.txt
jar --create --file dist/refugio-desktop.jar --manifest build/manifest.txt -C build/classes .
echo "Listo: dist/refugio-desktop.jar  (ejecutar con: java -jar dist/refugio-desktop.jar)"
