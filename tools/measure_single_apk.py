"""Read-only size survey for a single classic-ZIP Android APK. Do not change the catalog."""
import concurrent.futures as cf
import json
import os
from pathlib import Path
import subprocess
import urllib.request

import full_experimental as full
import specialists

CANDIDATES = {
    'math': ['mradermacher/Qwen2.5-Math-1.5B-Instruct-i1-GGUF', 'bartowski/Qwen2.5-Math-1.5B-Instruct-GGUF'],
    'coder': ['mradermacher/Qwen2.5-Coder-0.5B-Instruct-i1-GGUF', 'bartowski/Qwen2.5-Coder-0.5B-Instruct-GGUF', 'unsloth/Qwen2.5-Coder-0.5B-Instruct-GGUF'],
    'smol': ['mradermacher/SmolLM2-360M-Instruct-i1-GGUF', 'bartowski/SmolLM2-360M-Instruct-GGUF'],
    'llama': ['mradermacher/Llama-3.2-1B-Instruct-i1-GGUF', 'unsloth/Llama-3.2-1B-Instruct-GGUF'],
    'gemma': ['unsloth/gemma-3-270m-it-GGUF','mradermacher/gemma-3-270m-it-i1-GGUF'],
    'function': ['unsloth/functiongemma-270m-it-GGUF'],
    'vision': ['Mungert/SmolVLM-256M-Instruct-GGUF'],
}


def sizes():
    for ident, repos in CANDIDATES.items():
        for repo in repos:
            try:
                url = 'https://huggingface.co/api/models/'+repo+'/tree/main'
                with urllib.request.urlopen(url,timeout=18) as response:
                    files = json.load(response)
                eligible = sorted((r['size'],r['path'],r['lfs']['oid']) for r in files
                                  if r['path'].endswith('.gguf') and 'lfs' in r)
                for size, name, sha in eligible[:7]:
                    print('OPTION',ident,repo,name,size,sha,flush=True)
            except Exception as e:
                print('Not listed:',repo,str(e),flush=True)


def measure(row):
    ident, _, repo, filename, sha, approx = row
    f = specialists.get(repo, filename, sha, approx, Path(os.environ['RUNNER_TEMP'])/'weights')
    # XZ samples at different offsets estimate potential savings without a full rebuild.
    total = 0
    packed = 0
    with f.open('rb') as stream:
        for i in range(6):
            stream.seek(i*(f.stat().st_size//6))
            data = stream.read(6*1024*1024)
            total += len(data)
            packed += len(subprocess.check_output(['xz','-c','-2'],input=data))
    estimated = round(f.stat().st_size * min(1,packed/total))
    print('SIZE',ident,f.stat().st_size,estimated,flush=True)
    return estimated


if __name__ == '__main__':
    sizes()
    if not full.extended():
        raise RuntimeError('Select extended in the temporary checkout first')
    with cf.ThreadPoolExecutor(max_workers=4) as pool:
        print('ESTIMATED weights:',sum(pool.map(measure,full.catalog()+specialists.assets())))
