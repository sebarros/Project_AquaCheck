#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
# Usa un JDK completo, no el JRE incluido en la extensión Java de VS Code.
validar_jdk() {
  local p="$1"
  [[ -n "$p" && ( -f "$p/bin/jlink.exe" || -x "$p/bin/jlink" ) && ( -f "$p/bin/javac.exe" || -x "$p/bin/javac" ) ]] || return 1
  local v
  v=$("$p/bin/java" -version 2>&1 | head -n 1)
  [[ "$v" =~ \"21([.\"-]) ]]
}
normalizar() {
  if command -v cygpath >/dev/null 2>&1; then cygpath -u "$1"; else printf '%s\n' "$1"; fi
}
jdk=""
if [[ -n "${AQUACHECK_JDK_HOME:-}" ]]; then
  jdk=$(normalizar "$AQUACHECK_JDK_HOME")
  if ! validar_jdk "$jdk"; then echo 'AQUACHECK_JDK_HOME debe apuntar a un JDK 21 completo con javac y jlink.' >&2; exit 1; fi
else
  candidatos=()
  [[ -z "${JAVA_HOME:-}" ]] || candidatos+=("$(normalizar "$JAVA_HOME")")
  if command -v cygpath >/dev/null 2>&1; then
    shopt -s nullglob
    for p in /c/Program\ Files/Eclipse\ Adoptium/jdk-21* /c/Program\ Files/Java/jdk-21* /c/Program\ Files/Microsoft/jdk-21* /c/Program\ Files/Android/Android\ Studio/jbr "$HOME"/scoop/apps/temurin21-jdk/current "$HOME"/scoop/apps/openjdk21/current "$HOME"/.jdks/*; do candidatos+=("$p"); done
  fi
  if command -v javac >/dev/null 2>&1; then
    j=$(command -v javac)
    if command -v readlink >/dev/null 2>&1; then j=$(readlink -f "$j" 2>/dev/null || printf '%s' "$j"); fi
    candidatos+=("$(dirname "$(dirname "$j")")")
  fi
  for p in "${candidatos[@]}"; do if validar_jdk "$p"; then jdk="$p"; break; fi; done
fi
if [[ -z "$jdk" ]]; then
  echo 'No se encontró JDK 21 completo. Instala Eclipse Temurin 21 JDK o indica AQUACHECK_JDK_HOME.' >&2
  exit 1
fi
export PATH="$jdk/bin:$PATH"
if command -v cygpath >/dev/null 2>&1; then export JAVA_HOME=$(cygpath -m "$jdk"); else export JAVA_HOME="$jdk"; fi
printf 'JDK seleccionado: %s\n' "$JAVA_HOME"
"$jdk/bin/java" -version
"$jdk/bin/jlink" --version
if [[ ! -f local.properties && -z "${ANDROID_HOME:-}" && -n "${LOCALAPPDATA:-}" ]]; then
  sdk="$(normalizar "$LOCALAPPDATA")/Android/Sdk"
  if [[ -d "$sdk/platforms" ]]; then printf 'sdk.dir=%s\n' "$(cygpath -m "$sdk")" > local.properties; fi
fi
# Fuerza el JDK del daemon aunque VS Code haya seleccionado otro.
if [[ $# -eq 0 ]]; then set -- :app:testDebugUnitTest :app:logicCoverageCheck; fi
bash ./gradlew "-Dorg.gradle.java.home=$JAVA_HOME" --stop
bash ./gradlew "-Dorg.gradle.java.home=$JAVA_HOME" "$@"
