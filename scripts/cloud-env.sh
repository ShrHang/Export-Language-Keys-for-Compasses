# Source this file from the repository root in Codex Cloud (Linux x86_64).
elkfc_setup() {
    local home="${ELKFC_HOME:-/workspace/elkfc-tools}"
    local archive="$home/temurin.tar.gz"
    local proxy
    export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$home/gradle}"
    if [[ ! -x "$home/jdk/bin/javac" ]]; then
        mkdir -p "$home/jdk" || return 1
        curl -fL --retry 3 -o "$archive" \
          'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_linux_hotspot_21.0.13.1_2.tar.gz' || return 1
        echo "bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e  $archive" | sha256sum -c - || return 1
        tar -xzf "$archive" --strip-components=1 -C "$home/jdk" || return 1
    fi
    export JDK17="${JDK17:-$home/jdk17}"
    if [[ ! -x "$JDK17/bin/javac" && "$JDK17" == "$home/jdk17" ]]; then
        archive="$home/temurin17.tar.gz"
        mkdir -p "$JDK17" || return 1
        curl -fL --retry 3 -o "$archive" \
          'https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk_x64_linux_hotspot_17.0.21.1_2.tar.gz' || return 1
        echo "0b0ac5eab6db6abaec68c9913bcddb31321e5da411c45073d520d9c125e6f7b4  $archive" | sha256sum -c - || return 1
        tar -xzf "$archive" --strip-components=1 -C "$JDK17" || return 1
    fi
    "$JDK17/bin/javac" -version || return 1
    export JAVA_HOME="$home/jdk"
    export PATH="$JAVA_HOME/bin:$PATH"
    if [[ -n "${HTTPS_PROXY:-}" ]]; then
        proxy=$(python3 -c 'import os, urllib.parse
p = urllib.parse.urlsplit(os.environ["HTTPS_PROXY"])
print(" ".join(f"-D{s}.proxyHost={p.hostname} -D{s}.proxyPort={p.port or 80}" for s in ("http", "https")))') || return 1
        export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} $proxy"
        if [[ -r /etc/ssl/certs/java/cacerts ]]; then
            export JAVA_TOOL_OPTIONS="$JAVA_TOOL_OPTIONS -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts"
        fi
    fi
    javac -version && ./gradlew --version
}

elkfc_setup
