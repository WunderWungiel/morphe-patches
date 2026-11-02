#!/usr/bin/env bash
# Puts the archived Xianyu translation work back into the build. Run from anywhere; it works on the repository root.
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/../.." && pwd)"
cd "$root"
if git diff --quiet -- patches/build.gradle.kts patches/src/main/kotlin/io/github/wunderwungiel/patches/xianyu/XianyuBuild.kt; then :; else
  echo "build.gradle.kts or XianyuBuild.kt already has local changes; commit or stash them first." >&2; exit 1
fi
if [ -e patches/src/main/kotlin/io/github/wunderwungiel/patches/xianyu/TranslateInterfacePatch.kt ]; then
  echo "The translation patch is already restored." >&2; exit 1
fi
git apply --check "$here/build-changes.patch"
cp -r "$here/source/." "$root/"
git apply "$here/build-changes.patch"
echo "Restored. Build with: ./gradlew build --no-daemon"
