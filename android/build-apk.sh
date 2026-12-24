#!/usr/bin/env bash
# Maven invokes this SDK packaging step, no Gradle.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME}}"
BT="$SDK/build-tools/${ANDROID_BUILD_TOOLS:-34.0.0}"
API="$SDK/platforms/android-${ANDROID_API:-34}/android.jar"
T="$PWD/target"
mkdir -p "$T"/{aar,jars,classes,dex,apkfiles/lib,compiled,generated}
for f in "$T"/deps/*.aar; do
  [ -f "$f" ] || continue
  name="$(basename "$f" .aar)"; dir="$T/aar/$name"; mkdir -p "$dir"; unzip -oq "$f" -d "$dir"
  [ ! -f "$dir/classes.jar" ] || cp "$dir/classes.jar" "$T/jars/$name.jar"
  if [ -d "$dir/libs" ]; then cp "$dir"/libs/*.jar "$T/jars/" || true; fi
  if [ -d "$dir/res" ]; then "$BT/aapt2" compile --dir "$dir/res" -o "$T/compiled/$name.zip"; fi
done
for f in "$T"/deps/*.jar; do
  case "$f" in
    *natives-*.jar)
      abi="${f##*natives-}";abi="${abi%.jar}"
      mkdir -p "$T/apkfiles/lib/$abi"; unzip -jo "$f" '*.so' -d "$T/apkfiles/lib/$abi";;
    *) cp "$f" "$T/jars/";;
  esac
done
# Compile resource IDs for dependency namespaces as needed.
extra=()
for m in "$T"/aar/*/AndroidManifest.xml; do
  [ -f "$m" ] || continue
  pkg=$(sed -nE 's/.*package="([^"]+)".*/\1/p' "$m" | head -1)
  [ -z "$pkg" ] || extra+=("$pkg")
done
args=();for f in "$T"/compiled/*.zip; do [ ! -f "$f" ] || args+=(-R "$f");done
if [ "${#extra[@]}" -gt 0 ]; then args+=(--extra-packages "$(IFS=:; echo "${extra[*]}")");fi
"$BT/aapt2" link -o "$T/base.apk" -I "$API" --manifest src/main/AndroidManifest.xml --java "$T/generated" --auto-add-overlay "${args[@]}"
CP="$API:$(find "$T/jars" -name '*.jar' -printf '%p:' | sed 's/:$//')"
javac -source 8 -target 8 -cp "$CP" -d "$T/classes" $(find src/main/java "$T/generated" -name '*.java')
jar cf "$T/launcher.jar" -C "$T/classes" .
"$BT/d8" --min-api 26 --lib "$API" --output "$T/dex" "$T/launcher.jar" "$T"/jars/*.jar
cp "$T"/dex/classes*.dex "$T/apkfiles/"
mkdir -p "$T/apkfiles/assets"
cp -r ../core/assets/. "$T/apkfiles/assets/"
cp "$T/base.apk" "$T/unaligned.apk"
(cd "$T/apkfiles"; zip -q -r "$T/unaligned.apk" .)
"$BT/zipalign" -f 4 "$T/unaligned.apk" "$T/aligned.apk"
key="$T/debug.keystore"
if [ ! -f "$key" ]; then keytool -genkeypair -keystore "$key" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Android Debug,O=BrachiOrang,C=US'; fi
"$BT/apksigner" sign --ks "$key" --ks-pass pass:android --key-pass pass:android --out "$T/BrachiOrang-debug.apk" "$T/aligned.apk"
"$BT/apksigner" verify "$T/BrachiOrang-debug.apk"
