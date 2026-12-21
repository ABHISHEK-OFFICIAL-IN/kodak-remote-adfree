#!/usr/bin/env sh
# Phone-local build (Termux, aarch64): aapt2 + javac + D8 + apksigner.
# Tool jars (android.jar, d8.jar, apksigner.jar) live outside the repo in
# $HOME/.phonebuild — download once from Google's SDK repositories.
set -eu

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

PB="${PHONEBUILD:-$HOME/.phonebuild}"
AJAR="$PB/android-35/android.jar"
D8JAR="$PB/android-15/lib/d8.jar"
SIGNJAR="$PB/android-15/lib/apksigner.jar"
KS="$PB/local.jks"
OUT="$PB/out"

for f in "$AJAR" "$D8JAR" "$SIGNJAR"; do
    [ -f "$f" ] || { echo "missing tool jar: $f"; exit 1; }
done
command -v aapt2 >/dev/null || { echo "aapt2 not found: pkg install aapt2"; exit 1; }

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/6] aapt2 compile resources"
aapt2 compile --dir app/src/main/res -o "$OUT/res.zip"

echo "[2/6] aapt2 link apk"
# aapt2 link needs a manifest package attr (AGP injects it from `namespace`):
sed 's/<manifest /<manifest package="com.abhishek.miniremote" /' \
    app/src/main/AndroidManifest.xml > "$OUT/AndroidManifest.xml"
aapt2 link -o "$OUT/app-unsigned.apk" -I "$AJAR" \
    --manifest "$OUT/AndroidManifest.xml" \
    --java "$OUT/gen" \
    --min-sdk-version 21 --target-sdk-version 35 \
    --version-code 5 --version-name 1.4 \
    --auto-add-overlay \
    "$OUT/res.zip"

echo "[3/6] javac"
# shellcheck disable=SC2046
javac -source 17 -target 17 -classpath "$AJAR" -d "$OUT/classes" \
    $(find app/src/main/java "$OUT/gen" -name '*.java')

echo "[4/6] d8 -> dex"
# shellcheck disable=SC2046
java -cp "$D8JAR" com.android.tools.r8.D8 \
    --lib "$AJAR" --min-api 21 --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')

echo "[5/6] package dex"
cp "$OUT/app-unsigned.apk" "$OUT/app-withdex.apk"
(cd "$OUT/dex" && zip -q "$OUT/app-withdex.apk" classes.dex)

echo "[6/6] sign"
if [ ! -f "$KS" ]; then
    keytool -genkeypair -v -keystore "$KS" -storetype JKS \
        -alias aaa -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass aaa12345 -keypass aaa12345 \
        -dname "CN=Mini TV Remote (local build), OU=Build, O=Community, L=NA, ST=NA, C=US" >/dev/null 2>&1
fi
java -jar "$SIGNJAR" sign \
    --ks "$KS" --ks-key-alias aaa \
    --ks-pass pass:aaa12345 --key-pass pass:aaa12345 \
    --out "$OUT/mini-remote.apk" "$OUT/app-withdex.apk"
java -jar "$SIGNJAR" verify --verbose "$OUT/mini-remote.apk" | head -12

echo "DONE: $OUT/mini-remote.apk"
ls -lh "$OUT/mini-remote.apk"
