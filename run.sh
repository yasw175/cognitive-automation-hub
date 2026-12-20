#!/usr/bin/env bash
set -euo pipefail

mkdir -p out
find src -name "*.java" > sources.txt
javac -d out @sources.txt
rm -f sources.txt

if [[ "${1:-}" == "--demo" ]]; then
  java -cp out com.ibmprep.cpa.Main --demo
else
  java -cp out com.ibmprep.cpa.Main
fi
