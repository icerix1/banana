#!/bin/bash
set -euo pipefail
mkdir -p out/local-check
javac -encoding UTF-8 -cp "$ORT_JAR" -d out/local-check src/com/bananalab/lite/LocalEngines.java native/assistants/E5Runtime.java tests/LocalEngineCheck.java
mapfile -t names < <(PYTHONPATH=tools python3 -c "import specialists;print('\n'.join(row[3] for row in specialists.assets()))")
java -Djava.library.path="$PWD/out/host/lib:$PWD/out/speech-host/lib" -cp "out/local-check:$ORT_JAR" \
  com.bananalab.lite.LocalEngineCheck "$BANANA_WEIGHTS" "$WHISPER_DIR/samples/jfk.wav" "${names[@]}"
