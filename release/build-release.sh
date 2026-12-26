#!/bin/bash
# Build the unsigned release candidate, keeping production signing separate.
set -e
cd "$(dirname "$0")/.."
SDK="$PWD/sdk"; BT="$SDK/android-15"; AJ="$SDK/android-36/android.jar"
mkdir -p build/releaseclasses build/releasedex release-base/manifest release-base/dex
java -jar "$SDK/ecj.jar" -source 8 -target 8 -proc:none -nowarn -classpath "$AJ" -d build/releaseclasses $(find release-src -name '*.java')
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link --proto-format -I "$AJ" --manifest AndroidManifest-Play.xml --min-sdk-version 28 --target-sdk-version 36 -A assets -R build/res.zip -o build/proto.apk
"$BT/d8" --min-api 28 --lib "$AJ" --output build/releasedex $(find build/releaseclasses -name '*.class')
unzip -qo build/proto.apk -d release-base
mv release-base/AndroidManifest.xml release-base/manifest/AndroidManifest.xml
cp build/releasedex/classes.dex release-base/dex/
rm -f build/base.zip Awaken-Voice-1.0.1-UNSIGNED.aab
(cd release-base && zip -q -r ../build/base.zip manifest dex res assets resources.pb)
java -jar sdk/bundletool.jar build-bundle --modules=build/base.zip --output=Awaken-Voice-1.0.1-UNSIGNED.aab
java -jar sdk/bundletool.jar validate --bundle=Awaken-Voice-1.0.1-UNSIGNED.aab
