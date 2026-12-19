#!/usr/bin/env bash
# WebGo — 最小 WebView 浏览器，手工工具链构建（无 Gradle/AGP）
# 依赖：/root/android-sdk（build-tools 34 + platforms android-34）、JDK17、
#       qemu-x86_64 + /opt/x86_64-libs（跑 x86_64 的 aapt2/zipalign）
set -e
SDK=/root/android-sdk
BT=$SDK/build-tools/34.0.0
AJAR=$SDK/platforms/android-34/android.jar
SYS=/opt/x86_64-libs
Q="qemu-x86_64 -L $SYS"
P=com.dsh.webgo
ROOT=$(cd "$(dirname "$0")" && pwd)
OUT=$ROOT/out
rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/dex"

echo "[1/6] aapt2 compile res + link：生成二进制 manifest + resources.arsc (base.apk)"
$Q $BT/aapt2 compile --dir "$ROOT/res" -o "$OUT/res.zip"
$Q $BT/aapt2 link \
  -o "$OUT/base.apk" -I "$AJAR" \
  --manifest "$ROOT/AndroidManifest.xml" \
  --min-sdk-version 29 --target-sdk-version 34 \
  "$OUT/res.zip" 2>&1 | tail -3

echo "[2/6] javac：编译 MainActivity -> class"
javac -source 8 -target 8 \
  -encoding UTF-8 \
  -bootclasspath "$AJAR" -classpath "$AJAR" \
  -d "$OUT/classes" $(find "$ROOT/src" -name '*.java')

echo "[3/6] d8：dex"
$BT/d8 --lib "$AJAR" --min-api 29 \
  $(find "$OUT/classes" -name '*.class') --output "$OUT/dex"

echo "[4/6] 打包 classes.dex 进 base.apk"
( cd "$OUT/dex" && jar uf "$OUT/base.apk" classes.dex )

echo "[5/6] zipalign 对齐"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
$Q $BT/zipalign -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[6/6] 生成 keystore + apksigner 签名"
if [ ! -f "$ROOT/webgo.keystore" ]; then
  keytool -genkeypair -keystore "$ROOT/webgo.keystore" \
    -storepass android -keypass android -alias webgo \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=WebGo, O=DSH-Go"
fi
$BT/apksigner sign \
  --ks "$ROOT/webgo.keystore" --ks-pass pass:android \
  --key-pass pass:android --ks-key-alias webgo \
  --out "$OUT/WebGo.apk" "$OUT/aligned.apk"

echo "=== 验证 ==="
$BT/apksigner verify --print-certs "$OUT/WebGo.apk" 2>&1 | head -3
echo "--- 包内容 ---"
jar tf "$OUT/WebGo.apk"
echo "--- 尺寸 ---"
ls -l "$OUT/WebGo.apk"
echo "BUILD OK: $OUT/WebGo.apk"
