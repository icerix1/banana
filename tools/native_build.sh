#!/bin/sh
# Builds the native libraries under native/lib/<abi>/ with the Android NDK. The results are kept in the repository, so build.sh needs none of this.
#   libbananafast.so    native/fast.cpp + Eigen 3.4.0 (MPL-2.0, headers only)                       EIGEN_DIR=.../eigen-3.4.0
#   libbananaspell.so   native/spell.cpp + Hunspell 1.7.2 (MPL 1.1), C++ runtime linked statically  HUNSPELL_DIR=.../hunspell-1.7.2
#   libbananasyntax.so  native/syntax.c + Tree-sitter 0.24.7 and the Python 0.23.6, JavaScript 0.23.1 and C 0.23.5 grammars (MIT)
#                       TS_CORE=.../tree-sitter-0.24.7  TS_PYTHON, TS_JAVASCRIPT, TS_C = each grammar's folder (the one holding src/)
#   libbananallm.so     native/llm.cpp + llama.cpp (MIT) with its mtmd and common libraries, linked statically. 64-bit only, Android 9+.
#   libbananallm82.so   the same for arm64 phones with dot product and half floats (ARMv8.2); Llm.java picks it at run time.
#                       LLAMA_DIR=.../llama.cpp at commit 5b65817405ba90eb27bc3cea37b6ac96aa0f84a1; needs cmake and ninja.
# NDK_DIR=.../android-ndk-r27c. A library whose sources are not given is left as it is.
# The spelling and syntax libraries are not built for 32-bit x86 (no phone uses it; the app works without them there), to keep the installer small.
set -eu
cd "$(dirname "$0")/.."
: "${NDK_DIR:?Ruta al Android NDK r27c}"
BIN="$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin"
LINK="-Wl,--gc-sections -Wl,-z,max-page-size=16384 -Wl,--build-id=none -Wl,-s"
for pair in arm64-v8a:aarch64-linux-android23 armeabi-v7a:armv7a-linux-androideabi23 x86_64:x86_64-linux-android23 x86:i686-linux-android23; do
 abi=${pair%%:*}; target=${pair##*:}; mkdir -p native/lib/$abi
 if [ -n "${EIGEN_DIR:-}" ]; then
  "$BIN/clang++" --target=$target -O3 -fPIC -shared -fno-exceptions -fno-rtti -fvisibility=hidden -ffunction-sections -fdata-sections \
   -I"$EIGEN_DIR" native/fast.cpp -o native/lib/$abi/libbananafast.so -nostdlib++ $LINK
 fi
 if [ -n "${HUNSPELL_DIR:-}" ] && [ $abi != x86 ]; then
  "$BIN/clang++" --target=$target -Oz -flto -fPIC -shared -fvisibility=hidden -fvisibility-inlines-hidden -ffunction-sections -fdata-sections -DHUNSPELL_STATIC -w \
   -I"$HUNSPELL_DIR/src/hunspell" native/spell.cpp "$HUNSPELL_DIR"/src/hunspell/*.cxx -o native/lib/$abi/libbananaspell.so -static-libstdc++ -Wl,--icf=all -Wl,--exclude-libs,ALL $LINK
 fi
 if [ -n "${TS_CORE:-}" ] && [ $abi != x86 ]; then
  "$BIN/clang" --target=$target -Os -fPIC -shared -std=c11 -fvisibility=hidden -ffunction-sections -fdata-sections -w \
   -I"$TS_CORE/include" -I"$TS_CORE/src" native/syntax.c "$TS_CORE/src/lib.c" \
   "$TS_PYTHON/src/parser.c" "$TS_PYTHON/src/scanner.c" "$TS_JAVASCRIPT/src/parser.c" "$TS_JAVASCRIPT/src/scanner.c" "$TS_C/src/parser.c" \
   -o native/lib/$abi/libbananasyntax.so $LINK
 fi
 ls -l native/lib/$abi/
done
if [ -n "${LLAMA_DIR:-}" ]; then
 for job in arm64-v8a:aarch64:base arm64-v8a:aarch64:v82 x86_64:x86_64:base; do
  abi=${job%%:*}; rest=${job#*:}; arch=${rest%%:*}; kind=${rest##*:}; extra=""; name=libbananallm.so
  if [ $kind = v82 ]; then extra="-march=armv8.2-a+dotprod+fp16"; name=libbananallm82.so; fi
  work="${LLAMA_BUILD:-$LLAMA_DIR}/build-android-$abi-$kind"
  cmake -S "$LLAMA_DIR" -B "$work" -G Ninja -DCMAKE_TOOLCHAIN_FILE="$NDK_DIR/build/cmake/android.toolchain.cmake" -DANDROID_ABI=$abi -DANDROID_PLATFORM=android-28 \
   -DCMAKE_BUILD_TYPE=Release -DCMAKE_C_FLAGS="$extra" -DCMAKE_CXX_FLAGS="$extra" -DBUILD_SHARED_LIBS=OFF -DCMAKE_POSITION_INDEPENDENT_CODE=ON \
   -DLLAMA_BUILD_TESTS=OFF -DLLAMA_BUILD_EXAMPLES=OFF -DLLAMA_BUILD_SERVER=OFF -DLLAMA_BUILD_APP=OFF -DLLAMA_BUILD_TOOLS=OFF -DLLAMA_BUILD_COMMON=ON -DLLAMA_BUILD_MTMD=ON \
   -DLLAMA_OPENSSL=OFF -DLLAMA_SUBPROCESS=OFF -DGGML_OPENMP=OFF -DGGML_NATIVE=OFF -DGGML_LLAMAFILE=OFF
  ninja -C "$work"
  "$BIN/clang++" --target=$arch-linux-android28 -std=c++17 -O2 $extra -fPIC -shared -fvisibility=hidden -ffunction-sections -fdata-sections \
   -I"$LLAMA_DIR/include" -I"$LLAMA_DIR/ggml/include" -I"$LLAMA_DIR/common" -I"$LLAMA_DIR/tools/mtmd" -I"$LLAMA_DIR/vendor" native/llm.cpp -o native/lib/$abi/$name \
   -Wl,--start-group $(find "$work" -name '*.a') -Wl,--end-group -static-libstdc++ -llog -landroid -Wl,--exclude-libs,ALL $LINK
  ls -l native/lib/$abi/$name
 done
fi
