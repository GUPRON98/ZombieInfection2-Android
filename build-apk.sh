#!/bin/sh
set -eu
cd "$(dirname "$0")"
android_jar="${ANDROID_JAR:-$PREFIX/share/android-sdk/android.jar}"
keystore="${ANDROID_DEBUG_KEYSTORE:-/data/data/com.termux/files/home/debug.keystore}"
build_dir="$(mktemp -d "$PWD/build.XXXXXXXX")"
trap 'python -c "import shutil, sys; shutil.rmtree(sys.argv[1])" "$build_dir"' EXIT
mkdir -p "$build_dir/classes" "$build_dir/game" "$build_dir/dex" "$build_dir/tools" "$build_dir/assets" "$build_dir/res/drawable"
cp -r app/src/main/res/* "$build_dir/res/"
python - "$build_dir" <<'PY'
from pathlib import Path
import sys
from zipfile import ZipFile

build = Path(sys.argv[1])
with ZipFile('game/original.jar') as source:
    for item in source.infolist():
        if item.is_dir() or item.filename.startswith('META-INF/'):
            continue
        name = Path(item.filename)
        if name.suffix == '.class':
            dest = build / 'game' / name.name
        else:
            dest = build / 'assets' / name
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_bytes(source.read(item))
    (build / 'res/drawable/icon.png').write_bytes(source.read('icon.png'))
PY
asm_export=java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED
javac --add-exports "$asm_export" -d "$build_dir/tools" tools/PatchResources.java
java --add-exports "$asm_export" -cp "$build_dir/tools" PatchResources "$build_dir/game"
find app/src/main/java -name '*.java' > "$build_dir/sources"
javac --release 8 -cp "$android_jar" -d "$build_dir/classes" @"$build_dir/sources"
jar cf "$build_dir/classes.jar" -C "$build_dir/classes" . -C "$build_dir/game" .
d8 --lib "$android_jar" --min-api 21 --output "$build_dir/dex" "$build_dir/classes.jar"
aapt package -f -M app/src/main/AndroidManifest.xml -S "$build_dir/res" -A "$build_dir/assets" \
    -I "$android_jar" -F "$build_dir/unsigned.apk"
(cd "$build_dir/dex" && aapt add "$build_dir/unsigned.apk" classes.dex)
zipalign -f 4 "$build_dir/unsigned.apk" "$build_dir/aligned.apk"
apksigner sign --ks "$keystore" --ks-pass pass:android --key-pass pass:android \
    --v4-signing-enabled false --out ZombieInfection2.apk "$build_dir/aligned.apk"
apksigner verify ZombieInfection2.apk
