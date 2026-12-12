#!/usr/bin/env python3
"""Verified assets for the four extra offline engines, independent of the chat catalog."""
import argparse
import hashlib
import json
import re
import struct
from pathlib import Path
import full_experimental as full

CAT=full.ROOT/'src/com/bananalab/lite/FullExtras.java'
TOKEN_SHA='0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39'
TARGET=5_500_000_000


def enabled():
    return 'static final boolean INCLUDED=true;' in CAT.read_text()


def assets():
    rows=re.findall(r'new OfflineModels\.Pack\("([a-z0-9]+)","([^"]+)","([\w.-]+/[\w.-]+)","((?:onnx/)?[\w.-]+)","([a-f0-9]{64})",(\d+)L\)',CAT.read_text())
    if (tuple(r[0] for r in rows)!=('whisper','e5','vision','projector','function')
            or len(set(r[4] for r in rows))!=5):
        raise ValueError('Specialist catalog invalid')
    return rows


def enable():
    if not full.extended() or enabled():
        raise ValueError('Select a fresh extended profile first')
    assets()
    CAT.write_text(CAT.read_text().replace('static final boolean INCLUDED=false;', 'static final boolean INCLUDED=true;'))
    # Keep test installations separate from the previous package and its local data.
    manifest=full.ROOT/'AndroidManifest.xml'
    src=manifest.read_text().replace('package="com.bananalab.lite"', 'package="com.bananalab.full12"')
    src=src.replace('android:name=".', 'android:name="com.bananalab.lite.').replace('android:label="Banana"', 'android:label="Banana Full"')
    manifest.write_text(src)
    if not enabled():
        raise ValueError('Failed to select the complete profile')


def verify(f,sha,approx):
    if not f.is_file() or abs(f.stat().st_size-int(approx))>10_000_000 or full.sha_file(f)!=sha:
        raise RuntimeError('Missing asset, size or SHA mismatch: '+f.name)


def get(repo,filename,sha,size,folder):
    f=folder/filename
    f.parent.mkdir(parents=True,exist_ok=True)
    if not f.exists():
        temp=f.with_suffix('.part')
        try:
            full.download(f'https://huggingface.co/{repo}/resolve/main/{filename}?download=true',temp,int(size)+10_000_000)
            verify(temp,sha,size)
            temp.replace(f)
        finally:
            temp.unlink(missing_ok=True)
    else:
        verify(f,sha,size)
    print(f'Checked {filename}: {f.stat().st_size} bytes',flush=True)
    return f


def vocab(directory):
    tokenizer=get('Xenova/multilingual-e5-small','tokenizer.json',TOKEN_SHA,17_100_000,directory)
    model=json.loads(tokenizer.read_text())['model']
    if model['type']!='Unigram' or model['unk_id']!=3:
        raise ValueError('Unrecognized E5 tokenizer: '+str((model['type'],model.get('unk_id'))))
    rows=model['vocab']
    if [r[0] for r in rows[:4]]!=['<s>','<pad>','</s>','<unk>']:
        raise ValueError('Unexpected XLM-R specials')
    with (directory/'e5.vocab').open('wb') as dest:
        dest.write(struct.pack('>I',len(rows)))
        for token,score in rows:
            b=token.encode()
            dest.write(struct.pack('>H',len(b))+b+struct.pack('>f',score))


def fetch(folder):
    folder.mkdir(parents=True,exist_ok=True)
    vocab(folder)
    report=folder/'model-report.json'
    records=json.loads(report.read_text()) if report.is_file() else []
    records=[r for r in records if r['id'] not in {a[0] for a in assets()}]
    for ident,name,repo,filename,sha,size in assets():
        f=get(repo,filename,sha,size,folder)
        records.append(dict(id=ident,name=name,repo=repo,filename=filename,sha256=sha,
                            bytes=f.stat().st_size,component_of='vision' if ident=='projector' else ident))
    report.write_text(json.dumps(records,indent=2))


def notices(folder):
    for name,url in {
        'Whisper-MIT.txt':'https://raw.githubusercontent.com/openai/whisper/main/LICENSE',
        'whisper.cpp-MIT.txt':'https://raw.githubusercontent.com/ggml-org/whisper.cpp/v1.8.2/LICENSE',
        'ONNXRuntime-MIT.txt':'https://raw.githubusercontent.com/microsoft/onnxruntime/v1.23.2/LICENSE',
        'E5-MIT.txt':'https://raw.githubusercontent.com/microsoft/unilm/master/LICENSE',
        'llama.cpp-MIT.txt':'https://raw.githubusercontent.com/ggml-org/llama.cpp/b7229/LICENSE',
    }.items():
        full.download(url,folder/name,500000)
    with (folder/'Notice.txt').open('a') as f:
        f.write('The enclosed Gemma terms and restrictions also apply to FunctionGemma 270M IT, quantized to Q4_K_M by Unsloth and reproduced unchanged.\n')
    with (folder/'MODEL-ATTRIBUTIONS.txt').open('a') as f:
        f.write('\nWhisper Base and multilingual-e5-small: MIT. SmolVLM-256M-Instruct: Apache 2.0. FunctionGemma: Gemma Terms.\n')
        for _,name,repo,filename,sha,_ in assets():
            f.write(f'{name} https://huggingface.co/{repo}/blob/main/{filename} SHA-256 {sha}\n')
        f.write('E5 token scores derived from Xenova/multilingual-e5-small tokenizer.json SHA-256 '+TOKEN_SHA+'\n')


if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('action',choices=['enable','fetch','notices'])
    parser.add_argument('folder',type=Path,nargs='?')
    args=parser.parse_args()
    if args.action=='enable':
        enable()
    elif args.action=='fetch':
        fetch(args.folder)
    else:
        notices(args.folder)
