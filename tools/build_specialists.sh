#!/bin/sh
set -eu
target=$1
root="$PWD"
out="$root/out/speech-$target"
set -- -DCMAKE_BUILD_TYPE=Release -DWHISPER_DIR="$WHISPER_DIR" -DCMAKE_LIBRARY_OUTPUT_DIRECTORY="$out/lib"
if [ "$target" = android ]; then
  set -- "$@" -DCMAKE_TOOLCHAIN_FILE="$NDK_DIR/build/cmake/android.toolchain.cmake" \
     -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-23 -DANDROID_STL=c++_static -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON
fi
cmake -S native/assistants/whisper -B "$out" "$@"
cmake --build "$out" --target bananaspeech --parallel 4
if [ "$target" = android ]; then
  mkdir -p native/lib/arm64-v8a out/ort
  cp "$out/lib/libbananaspeech.so" native/lib/arm64-v8a/
  unzip -oq "$ORT_AAR" 'classes.jar' 'jni/arm64-v8a/*.so' -d out/ort
  cp out/ort/jni/arm64-v8a/*.so native/lib/arm64-v8a/
fi
