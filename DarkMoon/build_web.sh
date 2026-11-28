#!/bin/sh
# Builds web/darkmoon.jar for the browser version (see index.html and README).
# --release 17 = make class files Java 17 can run (the browser runs Java 17).
cd "$(dirname "$0")"
rm -rf web/classes && mkdir -p web/classes
javac -encoding UTF-8 --release 17 -cp lib/jlayer-1.0.1.jar -d web/classes src/darkmoon/*.java || exit 1
jar --create --file web/darkmoon.jar --main-class darkmoon.DarkMoon -C web/classes . || exit 1
rm -rf web/classes
echo "Built web/darkmoon.jar. Push it to GitHub to update the web version."
