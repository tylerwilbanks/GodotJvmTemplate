#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
godot_bin="${GODOT_BIN:-}"

if [[ -z "$godot_bin" ]]; then
    if [[ -x "$HOME/dev/godot/Godot_v4.7.2-stable_linux.x86_64" ]]; then
        godot_bin="$HOME/dev/godot/Godot_v4.7.2-stable_linux.x86_64"
    else
        godot_bin="$(command -v godot || command -v godot4 || true)"
    fi
fi

if [[ -z "${JAVA_HOME:-}" ]] && ! command -v java >/dev/null 2>&1; then
    for jdk in "$HOME"/.jdks/*; do
        if [[ -x "$jdk/bin/java" && -x "$jdk/bin/javac" ]]; then
            export JAVA_HOME="$jdk"
            break
        fi
    done
fi

if [[ ! -x "$godot_bin" ]]; then
    printf 'Godot executable not found: %s\n' "$godot_bin" >&2
    exit 1
fi
if [[ -n "${JAVA_HOME:-}" ]]; then
    if [[ ! -x "$JAVA_HOME/bin/javac" ]]; then
        printf 'JDK 17 or newer is required. Set JAVA_HOME to a JDK installation.\n' >&2
        exit 1
    fi
elif ! command -v javac >/dev/null 2>&1; then
    printf 'JDK 17 or newer is required. Set JAVA_HOME to a JDK installation.\n' >&2
    exit 1
fi

cd "$project_root"
if [[ -f "$project_root/app/addons/jvm/jvm.gdextension" ]]; then
    ./gradlew :app:build
else
    ./gradlew :app:installAddon :app:build
fi
exec "$godot_bin" --path "$project_root/app" "$@"
