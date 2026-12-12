#!/bin/sh
set -eu
dir="$RUNNER_TEMP/banana-deps"
mkdir -p "$dir"
git clone --depth 1 --branch v1.8.2 https://github.com/ggml-org/whisper.cpp.git "$dir/whisper.cpp"
test "$(git -C "$dir/whisper.cpp" rev-parse HEAD)" = 4979e04f5dcaccb36057e059bbaed8a2f5288315
echo "WHISPER_DIR=$dir/whisper.cpp" >> "$GITHUB_ENV"
download_runtime() {
  path="com/microsoft/onnxruntime/$1/1.23.2/$1-1.23.2.$2"
  curl -fsSL --retry 3 "https://repo.maven.apache.org/maven2/$path" -o "$dir/ort.$2" ||
    curl -fsSL --retry 3 "https://maven-central.storage-download.googleapis.com/maven2/$path" -o "$dir/ort.$2"
}
download_runtime onnxruntime-android aar
download_runtime onnxruntime jar
echo "82048d1f462218adae4ba76477089ab0ba76093d84f733540066db1a8ba6b827  $dir/ort.aar" | sha256sum -c -
echo "e0ab4a1af57d2da09097202f2dfd691e390c82e81183314788ccde4cf7c3cc38  $dir/ort.jar" | sha256sum -c -
echo "ORT_AAR=$dir/ort.aar" >> "$GITHUB_ENV"
echo "ORT_JAR=$dir/ort.jar" >> "$GITHUB_ENV"
