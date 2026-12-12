#!/usr/bin/env python3
"""Experimental quantization runner. Never overwrites the baseline or installs candidates."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess

def sha(path):
    h=hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda:f.read(1<<20),b''): h.update(block)
    return h.hexdigest()

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--quantize',type=Path,required=True)
    p.add_argument('--perplexity',type=Path,required=True)
    p.add_argument('--source',type=Path,required=True,help='Original F16/BF16/F32 GGUF, not Q4')
    p.add_argument('--baseline',type=Path,required=True,help='Existing trusted Q4_K_M GGUF')
    p.add_argument('--imatrix',type=Path,required=True,help='Importance matrix from separate calibration data')
    p.add_argument('--evaluation',type=Path,required=True,help='Held-out text corpus, distinct from calibration')
    p.add_argument('--out',type=Path,required=True,help='New empty output directory')
    p.add_argument('--type',default='Q3_K_M',choices=['Q3_K_M','Q4_K_M','IQ3_M','IQ2_M'])
    p.add_argument('--tensor',action='append',default=[],help='Explicit tensor=type override; optional')
    p.add_argument('--threads',type=int,default=4)
    p.add_argument('--context',type=int,default=512)
    a=p.parse_args()
    if not 1<=a.threads<=64 or not 128<=a.context<=4096: p.error('Invalid resource limits')
    for path in (a.quantize,a.perplexity,a.source,a.baseline,a.imatrix,a.evaluation):
        if not path.is_file(): p.error('Missing '+str(path))
    if a.source.resolve()==a.baseline.resolve(): p.error('Use original high-precision weights, not baseline')
    a.out.mkdir(parents=True,exist_ok=False)
    candidate=a.out/'candidate.gguf'
    cmd=[str(a.quantize.resolve()),'--imatrix',str(a.imatrix.resolve())]
    for override in a.tensor: cmd += ['--tensor-type',override]
    # No --allow-requantize: quantizing previously quantized tensors is deliberately disallowed.
    cmd += [str(a.source.resolve()),str(candidate.resolve()),a.type,str(a.threads)]
    with (a.out/'quantize.log').open('w') as log:
        subprocess.run(cmd,stdout=log,stderr=subprocess.STDOUT,check=True)
    rows=[]
    for label, model in [('baseline',a.baseline),('candidate',candidate)]:
        log_path=a.out/(label+'-perplexity.log')
        with log_path.open('w') as log:
            subprocess.run([str(a.perplexity.resolve()),'-m',str(model.resolve()),'-f',str(a.evaluation.resolve()),
                '-c',str(a.context),'-t',str(a.threads)],stdout=log,stderr=subprocess.STDOUT,check=True)
        rows.append(dict(label=label,bytes=model.stat().st_size,sha256=sha(model),log=log_path.name))
    report=dict(models=rows,evaluation_sha256=sha(a.evaluation),quantization=a.type,tensor_overrides=a.tensor,
                size_reduction=1-rows[1]['bytes']/rows[0]['bytes'],approved=False,
                note='Inspect perplexity logs and run task-specific Spanish, code, math and dialogue evaluations before approval. No candidate is installed.')
    (a.out/'report.json').write_text(json.dumps(report,indent=2))
    print(json.dumps(report,indent=2))
if __name__=='__main__':main()
