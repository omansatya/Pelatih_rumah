#!/bin/bash
# Ubuntu: apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
set -e; cd "$(dirname "$0")"
J=/usr/lib/android-sdk/platforms/android-23/android.jar; rm -rf out; mkdir -p out/gen out/cls
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -A assets -I $J -0 arsc -F out/a.apk
javac -nowarn -source 8 -target 8 -bootclasspath $J -encoding UTF-8 -d out/cls $(find src out/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=23 --output=out/classes.dex out/cls
(cd out && aapt add a.apk classes.dex)
[ -f kunci.jks ] || keytool -genkeypair -keystore kunci.jks -alias pelatih -storepass pelatih-rumah -keypass pelatih-rumah -keyalg RSA -keysize 2048 -validity 10950 -dname "CN=Pelatih Rumah"
zipalign -f -p 4 out/a.apk out/b.apk
apksigner sign --ks kunci.jks --ks-pass pass:pelatih-rumah --out Pelatih-Rumah.apk out/b.apk
