#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT to your Android SDK path}"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 17+ installation}"
build_tools="$ANDROID_SDK_ROOT/build-tools/${ANDROID_BUILD_TOOLS_VERSION:-35.0.0}"
android_jar="$ANDROID_SDK_ROOT/platforms/${ANDROID_PLATFORM:-android-36}/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"

build="build"
mkdir -p "$build"
scratch="$(mktemp -d "$build/work.XXXXXXXX")"
trap 'rm -rf "$scratch"' EXIT
mkdir -p "$scratch/generated" "$scratch/classes" "$scratch/dex"

"$build_tools/aapt2" compile --dir src/main/res -o "$scratch/resources.zip"
"$build_tools/aapt2" link -I "$android_jar" --manifest src/main/AndroidManifest.xml \
  --java "$scratch/generated" -o "$scratch/unsigned.apk" "$scratch/resources.zip"
sources=()
while IFS= read -r -d '' source; do
  sources+=("$source")
done < <(find src/main/java "$scratch/generated" -name '*.java' -print0)
javac -encoding UTF-8 -Xlint:-options --release 8 -classpath "$android_jar" -d "$scratch/classes" "${sources[@]}"
jar cf "$scratch/classes.jar" -C "$scratch/classes" .
"$build_tools/d8" --min-api 26 --lib "$android_jar" --output "$scratch/dex" "$scratch/classes.jar"
(cd "$scratch/dex" && zip -q ../unsigned.apk classes.dex)
"$build_tools/zipalign" -f 4 "$scratch/unsigned.apk" "$scratch/aligned.apk"

keystore="${HOROF_DEBUG_KEYSTORE:-$build/debug.keystore}"
if [[ ! -f "$keystore" ]]; then
  keytool -genkeypair -storetype JKS -keystore "$keystore" -storepass android \
    -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi
"$build_tools/apksigner" sign --ks "$keystore" --ks-pass pass:android \
  --key-pass pass:android --ks-key-alias androiddebugkey --out "$scratch/horof-debug.apk" "$scratch/aligned.apk"
"$build_tools/apksigner" verify "$scratch/horof-debug.apk"
mv "$scratch/horof-debug.apk" "$build/horof-debug.apk"
echo "$PWD/$build/horof-debug.apk"
