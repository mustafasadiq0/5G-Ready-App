#!/bin/sh
# Build Ready5G.apk without Gradle. Needs: android-sdk-platform-23 aapt apksigner zipalign dalvik-exchange, JDK.
# Signing: set READY5G_KEYSTORE and READY5G_KS_PASS (the keystore is never kept in this folder).
set -e
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/gen build/classes
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$SDK" -F build/res.apk
javac -nowarn -source 8 -target 8 -bootclasspath "$SDK" -classpath "$SDK" -d build/classes build/gen/org/ready5g/app/R.java src/org/ready5g/app/*.java 2>&1 | grep -v "warning" || true
dalvik-exchange --dex --output=build/classes.dex build/classes
cp build/res.apk build/unsigned.apk && (cd build && zip -q unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks "$READY5G_KEYSTORE" --ks-pass env:READY5G_KS_PASS --out Ready5G.apk build/aligned.apk
apksigner verify Ready5G.apk && echo "Built Ready5G.apk"
