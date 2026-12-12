#!/bin/sh
# Codigo fuente privado: keys/ contiene la firma de esta app. No publicar.
set -eu
cd "$(dirname "$0")"
: "${ANDROID_TOOLS:?Ruta a Android Build Tools 35.0.0}"
: "${ANDROID_JAR:?Ruta a android.jar API 35}"
: "${ECJ_JAR:?Ruta a Eclipse ECJ 3.38.0}"
if [ "${BUILD_OFFLINE_LLM:-0}" = 1 ]; then sh tools/build_offline_llm.sh; fi
if [ "${BANANA_MEDIA:-OFF}" = ON ]; then sh tools/build_specialists.sh android; fi
python3 tools/index_sources.py
python3 tools/project_api.py
python3 tools/java_corpus.py
rm -rf classes out/dex
mkdir -p classes out/dex
java -jar "$ECJ_JAR" -8 -encoding UTF-8 -classpath "$ANDROID_JAR" -d classes src/com/bananalab/lite/*.java
python3 tools/app_api.py
python3 tools/pack_assets.py assets out/assets-packed
python3 tools/verify_packed_assets.py assets out/assets-packed
set --
if [ "${BANANA_MEDIA:-OFF}" = ON ]; then
  cp "$BANANA_WEIGHTS/e5.vocab" out/assets-packed/e5.vocab
  javac -source 8 -target 8 -encoding UTF-8 -cp out/ort/classes.jar -d classes native/assistants/E5Runtime.java
  set -- out/ort/classes.jar
fi
"$ANDROID_TOOLS/aapt2" compile --dir res -o out/resources.zip
"$ANDROID_TOOLS/aapt2" link -o out/base.apk -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A out/assets-packed -0 .xz out/resources.zip
"$ANDROID_TOOLS/d8" --release --min-api 23 --lib "$ANDROID_JAR" --output out/dex classes/com/bananalab/lite/*.class tools/vendor/xz-1.9.jar "$@"
python3 - <<'PY'
import shutil,zipfile
shutil.copy('out/base.apk','out/joined.apk')
import glob,os
abi=os.environ.get('BANANA_TARGET_ABI','universal')
if abi not in ('universal','arm64-v8a','armeabi-v7a','x86','x86_64'):raise ValueError('Unsupported ABI: '+abi)
with zipfile.ZipFile('out/joined.apk','a',zipfile.ZIP_DEFLATED) as z:
    z.write('out/dex/classes.dex','classes.dex')
    for so in sorted(glob.glob('native/lib/*/*.so')):
        if abi=='universal' or so.split('/')[2]==abi:z.write(so,so[len('native/'):])
PY
python3 tools/tighten_apk.py out/joined.apk out/unsigned.apk
"$ANDROID_TOOLS/zipalign" -P 16 -f 4 out/unsigned.apk out/aligned.apk
if [ "${BANANA_CI_DEBUG_SIGN:-0}" = 1 ]; then
  mkdir -p out
  if [ ! -f out/ci-debug.p12 ]; then
    keytool -genkeypair -keystore out/ci-debug.p12 -storetype PKCS12 -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Banana CI Debug,O=Banana,C=AR"
  fi
  "$ANDROID_TOOLS/apksigner" sign --ks out/ci-debug.p12 --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out out/BananaLab-Lite.apk out/aligned.apk
else
  IFS= read -r BANANA_LITE_KEYPASS < keys/release-password.txt || true
  export BANANA_LITE_KEYPASS
  "$ANDROID_TOOLS/apksigner" sign --ks keys/release.p12 --ks-key-alias bananalab-lite --ks-pass env:BANANA_LITE_KEYPASS --key-pass env:BANANA_LITE_KEYPASS --out out/BananaLab-Lite.apk out/aligned.apk
fi
"$ANDROID_TOOLS/apksigner" verify --verbose out/BananaLab-Lite.apk
