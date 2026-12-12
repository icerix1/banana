#!/bin/bash
set -euo pipefail
dest=out/full-experimental
setfile="$dest/Banana-Full-12.apks"
work=out/setup
mkdir -p "$work/assets" "$work/classes" "$work/dex"
python3 - "$setfile" "$work/assets/parts.tsv" <<'PY'
import hashlib,sys,zipfile
from pathlib import Path
with zipfile.ZipFile(sys.argv[1]) as z,open(sys.argv[2],'w') as f:
    seen=set()
    for e in z.infolist():
        if not e.filename.endswith('.apk'):continue
        if e.filename in seen or e.compress_type!=zipfile.ZIP_STORED:raise ValueError(e.filename)
        seen.add(e.filename)
        h=hashlib.sha256()
        with z.open(e) as part:
            for b in iter(lambda:part.read(1024*1024),b''):h.update(b)
        f.write(f'{e.filename}\t{e.file_size}\t{h.hexdigest()}\n')
    for ident in ['deepseek','mistral','llama','qwen','coder','gemma','math','smol','whisper','e5','vision','projector','function']:
        if f'config.banana_{ident}_0.apk' not in seen:raise RuntimeError('Missing model '+ident)
PY
javac -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" -d "$work/classes" installer/*.java
javac -encoding UTF-8 -cp "$work/classes" -d "$work/check" tests/InstallerReadCheck.java
java -cp "$work/classes:$work/check" com.bananalab.setup12.InstallerReadCheck "$work/assets/parts.tsv" "$setfile"
"$ANDROID_TOOLS/aapt2" link -o "$work/app.apk" -I "$ANDROID_JAR" --manifest installer/AndroidManifest.xml -A "$work/assets"
"$ANDROID_TOOLS/d8" --release --min-api 23 --lib "$ANDROID_JAR" --output "$work/dex" "$work"/classes/com/bananalab/setup12/*.class
zip -jq "$work/app.apk" "$work/dex/classes.dex"
"$ANDROID_TOOLS/zipalign" -P 16 -f 4 "$work/app.apk" "$work/aligned.apk"
"$ANDROID_TOOLS/apksigner" sign --ks out/ci-debug.p12 --ks-key-alias androiddebugkey --ks-pass env:BANANA_SPLIT_KEYPASS --key-pass env:BANANA_SPLIT_KEYPASS --out "$dest/Instalar-Banana.apk" "$work/aligned.apk"
"$ANDROID_TOOLS/apksigner" verify --verbose "$dest/Instalar-Banana.apk"
rm -f "$dest/Instalar-Banana.apk.idsig"
cp installer/LEEME.txt "$dest/"
