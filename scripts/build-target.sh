#!/usr/bin/env bash
# Build one primary JAR, then verify its classes against any extra game versions.
set -euo pipefail
loader=$1
primary=$2
shift 2

build_target() {
    ./gradlew "-Ploader=$loader" "-Ptarget=$1" ":${loader}:$1:build"
    python3 scripts/check_jar.py "$loader" "$@"
}

build_target "$primary"
for version in "$@"; do
    build_target "$version" "$primary"
done
