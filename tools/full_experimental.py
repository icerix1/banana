#!/usr/bin/env python3
"""Prepare a Full Experimental build. The normal Q4 edition is unchanged in Git."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess

ROOT=Path(__file__).resolve().parents[1]
CAT=ROOT/'src/com/bananalab/lite/ExperimentalEdition.java'
TARGET=2_500_000_000

def catalog():
    text=CAT.read_text()
    rows=re.findall(r'new OfflineModels\.Pack\("([^"]+)","([^"]+)","([^"]+)","([^"]+)","([a-f0-9]{64})",(\d+)L\)',text)
    if len(rows)!=4 or {r[0] for r in rows}!={'deepseek','mistral','llama','qwen'}:
        raise RuntimeError('Invalid experimental catalog')
    return rows

def sha_file(path):
    h=hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda:f.read(1024*1024),b''):h.update(block)
    return h.hexdigest()

def fetch(directory):
    directory.mkdir(parents=True,exist_ok=True)
    report=[]
    for ident,name,repo,filename,sha,approx in catalog():
        f=directory/filename
        if not f.exists():
            tmp=f.with_suffix('.part')
            url=f'https://huggingface.co/{repo}/resolve/main/{filename}?download=true'
            try:
                subprocess.run(['curl','--fail','--location','--retry','3','--proto','=https','--proto-redir','=https',
                    '--max-filesize',str(int(approx)+100_000_000),'--output',str(tmp),url],check=True)
                if sha_file(tmp)!=sha:raise RuntimeError('SHA-256 mismatch: '+filename)
                tmp.replace(f)
            finally:tmp.unlink(missing_ok=True)
        if sha_file(f)!=sha:raise RuntimeError('SHA-256 mismatch: '+filename)
        with f.open('rb') as stream:
            if stream.read(4)!=b'GGUF':raise RuntimeError('Invalid GGUF: '+filename)
        report.append(dict(id=ident,name=name,repo=repo,filename=filename,sha256=sha,bytes=f.stat().st_size))
    print(json.dumps(dict(target_bytes=TARGET,raw_weight_bytes=sum(x['bytes'] for x in report),models=report),indent=2))
    (directory/'model-report.json').write_text(json.dumps(report,indent=2))

def notices(directory):
    directory.mkdir(parents=True,exist_ok=True)
    urls={
      'Apache-2.0.txt':'https://www.apache.org/licenses/LICENSE-2.0.txt',
      'DeepSeek-MIT.txt':'https://raw.githubusercontent.com/deepseek-ai/DeepSeek-R1/main/LICENSE',
      'Llama-3.2-LICENSE.txt':'https://raw.githubusercontent.com/meta-llama/llama-models/main/models/llama3_2/LICENSE',
      'Llama-3.2-USE-POLICY.md':'https://raw.githubusercontent.com/meta-llama/llama-models/main/models/llama3_2/USE_POLICY.md'
    }
    for name,url in urls.items():
        dest=directory/name
        subprocess.run(['curl','--fail','--location','--retry','3','--proto','=https','--proto-redir','=https','--output',str(dest),url],check=True)
        if dest.stat().st_size<500:raise RuntimeError('License missing or invalid: '+name)
    lines=['Banana Full Experimental — Built with Llama',
           'Llama 3.2 is licensed under the Llama 3.2 Community License, Copyright © Meta Platforms, Inc. All Rights Reserved.',
           'These are third-party quantized derivatives, not original full-precision weights.',
           'DeepSeek R1 Distill Qwen 1.5B: DeepSeek MIT and upstream Qwen2.5 Apache-2.0.',
           'Ministral 3 3B Instruct and Qwen3 1.7B: Apache-2.0.',
           'Review license obligations before further redistribution. Quantization can substantially reduce accuracy.']
    for ident,name,repo,filename,sha,approx in catalog():
        lines.append(f'{name}: https://huggingface.co/{repo}/blob/main/{filename} SHA-256 {sha}')
    (directory/'MODEL-ATTRIBUTIONS.txt').write_text('\n'.join(lines)+'\n',encoding='utf-8')

def enable():
    text=CAT.read_text()
    if 'static final boolean ENABLED=false;' not in text:
        raise RuntimeError('Expected unchanged experimental catalog')
    CAT.write_text(text.replace('static final boolean ENABLED=false;','static final boolean ENABLED=true;',1))

def main():
    p=argparse.ArgumentParser(description=__doc__)
    sub=p.add_subparsers(dest='cmd',required=True)
    f=sub.add_parser('fetch');f.add_argument('directory',type=Path)
    sub.add_parser('enable')
    n=sub.add_parser('notices');n.add_argument('directory',type=Path)
    a=p.parse_args()
    if a.cmd=='fetch':fetch(a.directory)
    elif a.cmd=='notices':notices(a.directory)
    else:enable()
if __name__=='__main__':main()
