#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mvn -B -DskipTests package
mkdir -p deploy
cp -f target/adilead-0.1.0-SNAPSHOT.jar deploy/adilead.jar
echo "Updated deploy/adilead.jar ($(du -h deploy/adilead.jar | cut -f1))"
