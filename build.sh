#!/bin/sh
# Builds aura-widgets.apk on Ubuntu: apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
set -eu
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/gen build/classes build/test
javac --release 8 -d build/test src/com/aura/widgets/Days.java test/DaysTest.java
java -cp build/test DaysTest
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I $JAR -F build/unsigned.apk
javac -source 8 -target 8 -Xlint:-options -bootclasspath $JAR -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --output=build/classes.dex build/classes
(cd build && zip -q unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk
# Personal signing key. Keep it: updates only install over the app if signed with the same key.
[ -f personal.keystore ] || keytool -genkeypair -keystore personal.keystore -storepass android -keypass android \
  -alias aura -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Aura"
apksigner sign --ks personal.keystore --ks-pass pass:android --out aura-widgets.apk build/aligned.apk
