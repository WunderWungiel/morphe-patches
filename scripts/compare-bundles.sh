#!/usr/bin/env bash
# Patches an app with two bundles and lists the APK entries that differ, to check that a refactoring changes nothing.
# Usage: compare-bundles.sh <old.mpp> <new.mpp> <original archive> <patch name>...
set -euo pipefail
if (( $# < 4 )); then
    sed -n '2,3p' "${BASH_SOURCE[0]}" >&2
    exit 2
fi
old=$(realpath -- "$1") new=$(realpath -- "$2") archive=$(realpath -- "$3")
shift 3
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
./scripts/setup-tools.sh >&2

patches=()
for name in "$@"; do patches+=(-e "$name"); done
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
for bundle in old new; do
    mkdir "$work/$bundle"
    # Desktop writes next to its input, so give it a copy.
    cp -- "$archive" "$work/$bundle/input.${archive##*.}"
    if ! java -jar .cache/morphe/morphe-desktop.jar patch -p "${!bundle}" --exclusive "${patches[@]}" \
        -t "$work/$bundle/tmp" -r "$work/$bundle/result.json" -o "$work/$bundle/patched.apk" \
        "$work/$bundle/input.${archive##*.}" > "$work/$bundle/log" 2>&1; then
        cat "$work/$bundle/log" >&2
        exit 1
    fi
done
python3 -I - "$work/old/patched.apk" "$work/new/patched.apk" <<'P'
import sys, zipfile
old, new = ({i.filename: i.CRC for i in zipfile.ZipFile(p).infolist()} for p in sys.argv[1:])
different = [name for name in sorted(old | new) if old.get(name) != new.get(name)]
print(f"{len(old)} and {len(new)} entries, {len(different)} different")
print("\n".join(different))
sys.exit(bool(different))
P
