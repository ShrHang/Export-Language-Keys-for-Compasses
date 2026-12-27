#!/usr/bin/env bash
# Each loader/game pair has a separate production JAR.
set -euo pipefail
loader=$1
game=$2
if [[ $loader == forge ]]; then
    # ForgeGradle 6 needs Gradle 8. Keep Loom and ModDev on the root wrapper.
    gradle=(java -classpath gradle/forge/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain)
else
    gradle=(./gradlew)
fi
"${gradle[@]}" "-Ploader=$loader" "-Ptarget=$game" ":${loader}:$game:build"
python3 scripts/check_jar.py "$loader" "$game"
