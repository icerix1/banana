#!/bin/sh
# Builds native/lib/<abi>/libbananafast.so from native/fast.cpp with the Android NDK and Eigen 3.4.0 (MPL-2.0, headers only).
# The results are kept in the repository, so build.sh needs neither. NDK_DIR=.../android-ndk-r27c EIGEN_DIR=.../eigen-3.4.0
set -eu
cd "$(dirname "$0")/.."
: "${NDK_DIR:?Ruta al Android NDK r27c}"
: "${EIGEN_DIR:?Ruta a eigen-3.4.0}"
BIN="$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin"
for pair in arm64-v8a:aarch64-linux-android23 armeabi-v7a:armv7a-linux-androideabi23 x86_64:x86_64-linux-android23 x86:i686-linux-android23; do
 abi=${pair%%:*}; target=${pair##*:}; mkdir -p native/lib/$abi
 "$BIN/clang++" --target=$target -O3 -fPIC -shared -fno-exceptions -fno-rtti -fvisibility=hidden -ffunction-sections -fdata-sections \
  -I"$EIGEN_DIR" native/fast.cpp -o native/lib/$abi/libbananafast.so -nostdlib++ -Wl,--gc-sections -Wl,-z,max-page-size=16384 -Wl,--build-id=none -Wl,-s
 ls -l native/lib/$abi/libbananafast.so
done
