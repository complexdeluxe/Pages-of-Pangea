#!/bin/sh
# Builds and runs Dark Moon on macOS / Linux (needs a JDK on your PATH).
cd "$(dirname "$0")" && mkdir -p out && javac -encoding UTF-8 -cp lib/jlayer-1.0.1.jar -d out src/darkmoon/*.java && java -cp out:lib/jlayer-1.0.1.jar darkmoon.DarkMoon
