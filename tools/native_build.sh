#!/bin/sh
# Builds the native libraries under native/lib/<abi>/ with the Android NDK. The results are kept in the repository, so build.sh needs none of this.
#   libbananafast.so    native/fast.cpp + Eigen 3.4.0 (MPL-2.0, headers only)                       EIGEN_DIR=.../eigen-3.4.0
#   libbananaspell.so   native/spell.cpp + Hunspell 1.7.2 (MPL 1.1), C++ runtime linked statically  HUNSPELL_DIR=.../hunspell-1.7.2
#   libbananasyntax.so  native/syntax.c + Tree-sitter 0.24.7 and the Python 0.23.6, JavaScript 0.23.1 and C 0.23.5 grammars (MIT)
#                       TS_CORE=.../tree-sitter-0.24.7  TS_PYTHON, TS_JAVASCRIPT, TS_C = each grammar's folder (the one holding src/)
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
