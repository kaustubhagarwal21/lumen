#!/bin/sh
# Compile every .java file under src/ and test/ into out/.
set -e
mkdir -p out
javac -d out $(find src test -name '*.java')
echo "Build complete. Try:  ./run.sh examples/tour.lum"
