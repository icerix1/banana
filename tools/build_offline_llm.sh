#!/bin/sh
# Optional ARM64 inference library; requires NDK r27c+, CMake and a llama.cpp b7229 source tree.
set -eu
cd "$(dirname "$0")/.."
: "${NDK_DIR:?Android NDK path}"
: "${LLAMA_CPP_DIR:?Path to llama.cpp b7229 checkout}"
NDK_DIR=$(cd "$NDK_DIR" && pwd)
LLAMA_CPP_DIR=$(cd "$LLAMA_CPP_DIR" && pwd)
REV=$(git -C "$LLAMA_CPP_DIR" rev-parse HEAD)
case "$REV" in 682e665*) ;; *) echo "Expected llama.cpp b7229 (682e665); got $REV" >&2; exit 1;; esac
ABI=arm64-v8a
BUILD=out/llm-$ABI
cmake -S native/offline_llm -B "$BUILD" \
  -DCMAKE_TOOLCHAIN_FILE="$NDK_DIR/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI="$ABI" -DANDROID_PLATFORM=android-23 -DANDROID_STL=c++_static \
  -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON \
  -DBANANA_MEDIA="${BANANA_MEDIA:-OFF}" -DLLAMA_CPP_DIR="$LLAMA_CPP_DIR" -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_LIBRARY_OUTPUT_DIRECTORY="$(pwd)/$BUILD/lib"
cmake --build "$BUILD" --target bananallm --parallel "${JOBS:-4}"
mkdir -p "native/lib/$ABI"
cp "$BUILD/lib/libbananallm.so" "native/lib/$ABI/libbananallm.so"
printf 'Native engine built. llama.cpp revision: '
git -C "$LLAMA_CPP_DIR" rev-parse HEAD
