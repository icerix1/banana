#!/bin/bash
set -euo pipefail
out=out/Banana-Full-12.apk
python3 tools/single_apk.py out/one-unsigned.apk --base out/aligned.apk \
  --weights "$BANANA_WEIGHTS" --notices "$RUNNER_TEMP/banana-notices"
"$ANDROID_TOOLS/apksigner" sign --ks out/ci-debug.p12 --ks-key-alias androiddebugkey \
  --ks-pass pass:android --key-pass pass:android --v4-signing-enabled false \
  --out "$out" out/one-unsigned.apk
"$ANDROID_TOOLS/apksigner" verify --verbose "$out"
"$ANDROID_TOOLS/zipalign" -P 16 -c 4 "$out"
python3 tools/single_apk.py "$out"
sha256sum "$out"
