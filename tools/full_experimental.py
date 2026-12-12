#!/usr/bin/env python3
"""Select, verify and attribute the Full catalog in an isolated build checkout."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1]
CAT = ROOT / 'src/com/bananalab/lite/ExperimentalEdition.java'
COMPACT = ('deepseek', 'mistral', 'llama', 'qwen')
EXTRA = ('coder', 'gemma', 'math', 'smol')
PACK = re.compile(r'new OfflineModels\.Pack\("([a-z][a-z0-9_]*)","([^"]+)","([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)","([A-Za-z0-9_.-]+\.gguf)","([a-f0-9]{64})",(\d+)L\)')


def extended():
    return 'static final boolean EXTENDED=true;' in CAT.read_text()


def target():
    return 5_000_000_000 if extended() else 2_500_000_000


def catalog():
    text = CAT.read_text()
    rows = PACK.findall(text)
    if (tuple(r[0] for r in rows) != COMPACT + EXTRA
            or text.count('new OfflineModels.Pack(') != len(rows)
            or f'static final int COMPACT_COUNT={len(COMPACT)};' not in text
            or any(len(set(r[i] for r in rows)) != len(rows) for i in (3, 4))
            or any(not 4 < int(r[5]) < 2_500_000_000 for r in rows)):
        raise RuntimeError('Invalid experimental catalog')
    return rows if extended() else rows[:len(COMPACT)]


def enable(expanded=False):
    text = CAT.read_text()
    for key, value in [('ENABLED', True), ('EXTENDED', expanded)]:
        original = f'static final boolean {key}=false;'
        if text.count(original) != 1:
            raise RuntimeError('Use a fresh checkout for each profile')
        if value:
            text = text.replace(original, f'static final boolean {key}=true;')
    catalog()
    CAT.write_text(text)
    print(f'Selected {len(catalog())} models. Limit: {target()} bytes.')


def sha_file(path):
    h = hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda: f.read(1024 * 1024), b''):
            h.update(block)
    return h.hexdigest()


def download(url, dest, limit):
    subprocess.run(['curl', '--silent', '--show-error', '--fail', '--location',
                    '--retry', '3', '--proto', '=https', '--proto-redir', '=https',
                    '--max-filesize', str(limit), '--output', str(dest), url], check=True)


def verify(f, sha, approx):
    if not f.is_file() or abs(f.stat().st_size-int(approx)) > 100_000_000:
        raise RuntimeError('Missing or unexpected size: '+f.name)
    with f.open('rb') as stream:
        if stream.read(4) != b'GGUF':
            raise RuntimeError('Invalid GGUF: '+f.name)
    if sha_file(f) != sha:
        raise RuntimeError('SHA-256 mismatch: '+f.name)


def fetch(directory):
    directory.mkdir(parents=True, exist_ok=True)
    report = []
    for ident, name, repo, filename, sha, approx in catalog():
        f = directory / filename
        if not f.exists():
            tmp = f.with_suffix('.part')
            url = f'https://huggingface.co/{repo}/resolve/main/{filename}?download=true'
            try:
                download(url, tmp, int(approx) + 100_000_000)
                verify(tmp, sha, approx)
                tmp.replace(f)
            finally:
                tmp.unlink(missing_ok=True)
        else:
            verify(f, sha, approx)
        report.append(dict(id=ident, name=name, repo=repo, filename=filename,
                           sha256=sha, bytes=f.stat().st_size))
        print(f'Verified {ident}: {filename} ({f.stat().st_size} bytes)', flush=True)
    print(json.dumps(dict(target_bytes=target(), raw_weight_bytes=sum(x['bytes'] for x in report), models=report), indent=2))
    (directory/'model-report.json').write_text(json.dumps(report, indent=2))


def notices(directory):
    directory.mkdir(parents=True, exist_ok=True)
    urls = {
        'Apache-2.0.txt': 'https://www.apache.org/licenses/LICENSE-2.0.txt',
        'DeepSeek-MIT.txt': 'https://raw.githubusercontent.com/deepseek-ai/DeepSeek-R1/main/LICENSE',
        'Llama-3.2-LICENSE.txt': 'https://raw.githubusercontent.com/meta-llama/llama-models/main/models/llama3_2/LICENSE',
        'Llama-3.2-USE-POLICY.md': 'https://raw.githubusercontent.com/meta-llama/llama-models/main/models/llama3_2/USE_POLICY.md',
    }
    if extended():
        urls.update({
            'Gemma-Terms.html': 'https://ai.google.dev/gemma/terms',
            'Gemma-Prohibited-Use.html': 'https://ai.google.dev/gemma/prohibited_use_policy',
        })
    for name, url in urls.items():
        dest = directory / name
        download(url, dest, 5_000_000)
        if dest.stat().st_size < 500:
            raise RuntimeError('License missing or invalid: '+name)
    lines = ['Banana Full Experimental — Built with Llama',
             'Llama 3.2 is licensed under the Llama 3.2 Community License, Copyright © Meta Platforms, Inc. All Rights Reserved.',
             'The GGUF weights are quantized derivatives of the upstream models. Banana repackages them byte-for-byte.',
             'DeepSeek R1 Distill Qwen 1.5B: DeepSeek MIT and upstream Qwen2.5 Apache-2.0.',
             'Ministral 3 3B Instruct and Qwen3 1.7B: Apache-2.0.',
             'Review license obligations before further redistribution. Quantization can substantially reduce accuracy.']
    if extended():
        gemma_quant = next(row[1] for row in catalog() if row[0]=='gemma').split()[-1]
        (directory/'Notice.txt').write_text(
            'Gemma is provided under and subject to the Gemma Terms of Use found at gemma.ai/resources/terms.\n'
            f'Gemma 3 270M IT was quantized to {gemma_quant} by Unsloth. Banana includes this derivative unchanged.\n'
            'Use and redistribution of this model are governed by the enclosed Gemma Terms, including section 3.2. '
            'The restrictions of that section and the Gemma Prohibited Use Policy are binding conditions of use and redistribution. '
            'See Gemma-Terms.html and Gemma-Prohibited-Use.html.\n', encoding='utf-8')
        lines.extend(['Qwen2.5 Coder 0.5B Instruct, Qwen2.5 Math 1.5B Instruct and SmolLM2 360M Instruct: Apache-2.0.',
                      'Gemma 3 270M IT: see Notice.txt and Gemma-Terms.html.'])
    for ident, name, repo, filename, sha, approx in catalog():
        lines.append(f'{name}: https://huggingface.co/{repo}/blob/main/{filename} SHA-256 {sha}')
    (directory/'MODEL-ATTRIBUTIONS.txt').write_text('\n'.join(lines)+'\n', encoding='utf-8')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='cmd', required=True)
    sub.add_parser('fetch').add_argument('directory', type=Path)
    sub.add_parser('notices').add_argument('directory', type=Path)
    sub.add_parser('enable').add_argument('--extended', action='store_true', help='Include all eight models')
    args = parser.parse_args()
    if args.cmd == 'fetch':
        fetch(args.directory)
    elif args.cmd == 'notices':
        notices(args.directory)
    else:
        enable(args.extended)


if __name__ == '__main__':
    main()
