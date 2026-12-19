#!/usr/bin/env sh
set -e
cd "$(dirname "$0")/src"
javac Main.java
java Main
