#!/bin/bash
# 《墟锋玄械争战》构建脚本（开源版，无 Gradle / Android Studio）
# 依赖：JDK 11+、Android SDK Build-Tools、android.jar（android-34）
#
# 必需环境变量：
#   JAVA_HOME        JDK 安装目录
#   ANDROID_JAR      指向 android.jar（如 $ANDROID_HOME/platforms/android-34/android.jar）
#   BUILD_TOOLS_DIR  指向 Build-Tools 目录（如 $ANDROID_HOME/build-tools/34.0.0）
#
# 签名（可选；不提供则只产出未签名包）：
#   APK_KEYSTORE / APK_KEYSTORE_PASS / APK_KEY_ALIAS / APK_KEY_PASS
#
# 用法：./build.sh
set -e

: "${JAVA_HOME:?请设置 JAVA_HOME}"
: "${ANDROID_JAR:?请设置 ANDROID_JAR 指向 android.jar}"
: "${BUILD_TOOLS_DIR:?请设置 BUILD_TOOLS_DIR}"

PROJ="$(cd "$(dirname "$0")" && pwd)"
OUT="$PROJ/build"
NAME="xufeng-xuanxie.apk"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/6] aapt2 编译资源"
"$BUILD_TOOLS_DIR/aapt2" compile --dir "$PROJ/res" -o "$OUT/res.zip"

echo "[2/6] aapt2 链接清单与 R.java"
"$BUILD_TOOLS_DIR/aapt2" link \
  -o "$OUT/base.apk" -I "$ANDROID_JAR" \
  --manifest "$PROJ/AndroidManifest.xml" \
  -R "$OUT/res.zip" --auto-add-overlay --java "$OUT/gen" \
  --min-sdk-version 21 --target-sdk-version 34 -A "$PROJ/assets"

echo "[3/6] javac 编译 Java"
find "$PROJ/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
"$JAVA_HOME/bin/javac" --release 11 -encoding UTF-8 -nowarn \
  -classpath "$ANDROID_JAR" -d "$OUT/classes" @"$OUT/sources.txt"

echo "[4/6] d8 生成 classes.dex"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BUILD_TOOLS_DIR/d8" --release --min-api 21 --lib "$ANDROID_JAR" \
  --output "$OUT/dex" @"$OUT/classes.txt"

echo "[5/6] 对齐打包"
( cd "$OUT/dex" && zip -q -X "$OUT/base.apk" classes.dex )
"$BUILD_TOOLS_DIR/zipalign" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"

echo "[6/6] 签名"
if [ -n "${APK_KEYSTORE:-}" ]; then
  : "${APK_KEYSTORE_PASS:?请设置 APK_KEYSTORE_PASS}"
  : "${APK_KEY_PASS:?请设置 APK_KEY_PASS}"
  : "${APK_KEY_ALIAS:?请设置 APK_KEY_ALIAS}"
  "$BUILD_TOOLS_DIR/apksigner" sign \
    --ks "$APK_KEYSTORE" --ks-pass "pass:$APK_KEYSTORE_PASS" \
    --key-pass "pass:$APK_KEY_PASS" --ks-key-alias "$APK_KEY_ALIAS" \
    --out "$PROJ/$NAME" "$OUT/aligned.apk"
  echo "完成：$PROJ/$NAME（已签名）"
else
  cp "$OUT/aligned.apk" "$PROJ/$NAME"
  echo "提示：未提供 APK_KEYSTORE，$PROJ/$NAME 为未签名包，需自行签名后安装。"
fi
