#!/bin/sh
set -eu
dir="$RUNNER_TEMP/banana-deps"
mkdir -p "$dir"
git clone --depth 1 --branch v1.8.2 https://github.com/ggml-org/whisper.cpp.git "$dir/whisper.cpp"
test "$(git -C "$dir/whisper.cpp" rev-parse HEAD)" = 4979e04f5dcaccb36057e059bbaed8a2f5288315
echo "WHISPER_DIR=$dir/whisper.cpp" >> "$GITHUB_ENV"
url="https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime"
for version in 1.22.0 1.23.2 1.21.0; do
  ok=1
  for pkg in onnxruntime-android:aar onnxruntime:jar; do
    name=$(echo "$pkg" | cut -d: -f1)
    ext=$(echo "$pkg" | cut -d: -f2)
    dir_url="$url/$name/$version"
    src="$dir_url/$name-$version.$ext"
    echo "Checking $src"
    if ! curl -fsSL --retry 3 "$src.sha1" -o "$dir/ort.$ext.sha1"; then
      curl -fsSL "$dir_url/" | grep -F "$version.$ext" | head -6
      ok=0
      break
    fi
    curl -fsSL --retry 3 "$src" -o "$dir/ort.$ext"
    test "$(cut -c1-40 < "$dir/ort.$ext.sha1")" = "$(sha1sum "$dir/ort.$ext" | cut -c1-40)"
    sha256sum "$dir/ort.$ext"
  done
  if [ "$ok" = 1 ]; then break; fi
done
test "$ok" = 1
echo "ORT_AAR=$dir/ort.aar" >> "$GITHUB_ENV"
echo "ORT_JAR=$dir/ort.jar" >> "$GITHUB_ENV"
