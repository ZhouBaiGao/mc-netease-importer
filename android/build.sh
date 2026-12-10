#!/usr/bin/env bash
# 构建「建筑导入器」APK（无 Gradle，aapt2 + javac + d8 + apksigner）
set -e
cd "$(dirname "$0")"

SDK=${ANDROID_SDK:-$HOME/android-sdk}
BT=$SDK/build-tools/${BT_VERSION:-33.0.2}
AJAR=$SDK/platforms/android-33/android.jar
JDK=${JAVA_HOME:-$HOME/jdk17}/bin
OUT=build
APK_NAME=${APK_NAME:-建筑导入器-1.0.0.apk}

rm -rf $OUT
mkdir -p $OUT/gen $OUT/classes $OUT/dex

echo "[0/6] 同步网页"
mkdir -p assets/www
cp ../docs/index.html assets/www/index.html

echo "[1/6] 编译资源"
$BT/aapt2 compile --dir res -o $OUT/res.zip

echo "[2/6] 链接资源"
$BT/aapt2 link -o $OUT/base.apk \
  -I $AJAR \
  --manifest AndroidManifest.xml \
  -A assets \
  --java $OUT/gen \
  --min-sdk-version 21 \
  --target-sdk-version 33 \
  --version-code 1 \
  --version-name 1.0.0 \
  $OUT/res.zip

echo "[3/6] 编译 Java"
find java $OUT/gen -name "*.java" > $OUT/sources.txt
$JDK/javac -source 8 -target 8 -encoding UTF-8 \
  -bootclasspath $AJAR -classpath $AJAR \
  -d $OUT/classes @$OUT/sources.txt 2>&1 | grep -v "^注:" || true

echo "[4/6] 转 dex"
find $OUT/classes -name "*.class" > $OUT/classes.txt
$BT/d8 --lib $AJAR --min-api 21 --release --output $OUT/dex @$OUT/classes.txt

echo "[5/6] 合并 APK"
cp $OUT/base.apk $OUT/app.apk
cd $OUT/dex && zip -q ../app.apk classes.dex && cd ../..

echo "[6/6] 对齐 + 签名"
$BT/zipalign -f 4 $OUT/app.apk $OUT/aligned.apk
$JDK/java -jar $BT/lib/apksigner.jar sign \
  --ks "${KEYSTORE:?请设置 KEYSTORE 环境变量指向你的签名证书}" \
  --ks-pass "pass:${KS_PASS:?请设置 KS_PASS}" \
  --ks-key-alias "${KS_ALIAS:-release}" --key-pass "pass:${KS_PASS}" \
  --out "$APK_NAME" $OUT/aligned.apk
$BT/apksigner verify --print-certs "$APK_NAME" | head -4

ls -lh "$APK_NAME"
