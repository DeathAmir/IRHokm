#!/bin/bash
set -eu
: "${ANDROID_JAR:?}" "${BT:?}" "${KEYSTORE:?}" "${KS_PASS:?}"
out=$(mktemp -d)
mkdir "$out/classes"
"$BT/aapt" package -f -M android/AndroidManifest.xml -I "$ANDROID_JAR" -S android/res -A android/assets -F "$out/base.apk"
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -1.8 -proc:none -classpath "$ANDROID_JAR:${JSON_JAR:-}" -d "$out/classes" android/*.java
else
 javac -source 8 -target 8 -classpath "$ANDROID_JAR:${JSON_JAR:-}" -d "$out/classes" android/*.java
fi
"$BT/d8" --min-api 26 --lib "$ANDROID_JAR" --output "$out" "$out/classes/ir/deathamir/hokm/"*.class
(cd "$out" && zip -q base.apk classes.dex)
"$BT/zipalign" 4 "$out/base.apk" "$out/aligned.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out IRHokm.apk "$out/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs IRHokm.apk
