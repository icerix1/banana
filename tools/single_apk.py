"""Add authenticated, streaming model assets to one aligned APK, then sign it separately."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
from pathlib import Path
import shutil
import struct
from tempfile import TemporaryDirectory
import zipfile
import zlib

import full_experimental as full
import specialists

CHUNK = 512 * 1024 * 1024
LIMIT = (1 << 32) - 1
RESERVE = 1024 * 1024


def pack_weight(row, weights, scratch):
    ident, name, repo, filename, sha, approx = row
    source = weights / filename
    size = source.stat().st_size
    if abs(size-int(approx)) > 10_000_000:
        raise ValueError('Unexpected size for '+ident)
    digest = hashlib.sha256()
    parts = []
    with source.open('rb') as f:
        remaining = size
        while remaining:
            part = scratch / f'{ident}-{len(parts)}'
            compressed = part.with_suffix('.z')
            encoder = zlib.compressobj(6)
            count = min(CHUNK, remaining)
            left = count
            with part.open('wb') as raw, compressed.open('wb') as out:
                while left:
                    data = f.read(min(1024*1024,left))
                    if not data:
                        raise EOFError(ident)
                    digest.update(data)
                    raw.write(data)
                    out.write(encoder.compress(data))
                    left -= len(data)
                out.write(encoder.flush())
            if compressed.stat().st_size < count:
                part.unlink()
                parts.append(compressed)
            else:
                compressed.unlink()
                parts.append(part)
            remaining -= count
        if f.read(1) or digest.hexdigest() != sha:
            raise ValueError('SHA-256 mismatch for '+ident)
    print('Stored',ident,size,'->',sum(p.stat().st_size for p in parts),flush=True)
    return ident, sha, size, parts


def aligned_entry(z, name, data):
    # Extra field padding keeps uncompressed assets accessible via AssetManager.openFd.
    entry = zipfile.ZipInfo(name)
    pad = (-(z.fp.tell()+30+len(name.encode('utf-8')))) % 4
    if pad:
        entry.extra = struct.pack('<HH',0xcafe,pad)+bytes(pad)
    if isinstance(data, bytes):
        z.writestr(entry,data)
    else:
        entry.file_size=data.stat().st_size
        with data.open('rb') as src, z.open(entry, 'w') as dst:
            shutil.copyfileobj(src, dst, 1024*1024)


def verify(apk, rows):
    if apk.stat().st_size > LIMIT:
        raise ValueError('A single APK cannot require ZIP64')
    with zipfile.ZipFile(apk) as z:
        names = set(z.namelist())
        if len(names) != len(z.namelist()):
            raise ValueError('Duplicate APK entries')
        if 'classes.dex' not in names or 'assets/e5.vocab' not in names:
            raise ValueError('Missing runtime')
        for ident, _, _, _, sha, approx in rows:
            prefix = f'assets/embedded-models/{ident}/'
            actual, n = z.read(prefix+'index.txt').decode().splitlines()
            if actual != sha or abs(int(n)-int(approx)) > 10_000_000:
                raise ValueError('Unexpected index for '+ident)
            digest = hashlib.sha256()
            remaining=int(n)
            i=0
            while remaining:
                key=prefix+f'part{i:03d}.bin'
                compressed=key+'.z' in names
                path=key+'.z' if compressed else key
                if z.getinfo(path).compress_type != zipfile.ZIP_STORED:
                    raise ValueError('Asset must be directly addressable')
                decoder=zlib.decompressobj() if compressed else None
                count=0
                with z.open(path) as source:
                    for block in iter(lambda: source.read(1024*1024),b''):
                        decoded=decoder.decompress(block) if decoder else block
                        digest.update(decoded)
                        count+=len(decoded)
                if decoder and (not decoder.eof or decoder.unused_data):
                    raise ValueError('Invalid deflate stream')
                if count!=min(CHUNK,remaining):
                    raise ValueError('Truncated part for '+ident)
                remaining-=count
                i+=1
            if digest.hexdigest()!=sha:
                raise ValueError('APK restore mismatch for '+ident)
    print('Verified all embedded model files:',len(rows),'APK bytes:',apk.stat().st_size,flush=True)


def build(base, weights, notices, dest, rows):
    with TemporaryDirectory(dir=dest.parent) as tmp:
        scratch=Path(tmp)
        with ThreadPoolExecutor(max_workers=4) as pool:
            assets=list(pool.map(lambda row:pack_weight(row,weights,scratch),rows))
        expected=base.stat().st_size+sum(p.stat().st_size for _,_,_,parts in assets for p in parts)
        print('Projected APK size:',expected,flush=True)
        if expected+RESERVE > LIMIT:
            raise ValueError('Too large for classic ZIP, refusing to omit a model')
        shutil.copyfile(base,dest)
        # Python normally selects ZIP64 at 2 GiB. Classic ZIP offsets are unsigned.
        old_limit=zipfile.ZIP64_LIMIT
        try:
            zipfile.ZIP64_LIMIT=LIMIT
            with zipfile.ZipFile(dest,'a',allowZip64=False) as z:
                for item in sorted(notices.iterdir()):
                    if item.is_file():
                        aligned_entry(z,'assets/licenses/'+item.name,item)
                aligned_entry(z,'assets/model-report.json',weights/'model-report.json')
                for ident,sha,size,parts in assets:
                    root=f'assets/embedded-models/{ident}/'
                    aligned_entry(z,root+'index.txt',f'{sha}\n{size}\n'.encode())
                    for i,part in enumerate(parts):
                        aligned_entry(z,root+f'part{i:03d}.bin'+part.suffix,part)
        finally:
            zipfile.ZIP64_LIMIT=old_limit
    verify(dest,rows)


if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('apk',type=Path)
    parser.add_argument('--base',type=Path)
    parser.add_argument('--weights',type=Path)
    parser.add_argument('--notices',type=Path)
    args=parser.parse_args()
    catalog=full.catalog()+specialists.assets()
    if not specialists.enabled() or not full.extended() or len(catalog)!=13:
        parser.error('Select the complete standalone catalog first')
    if args.base:
        for name in ('Notice.txt','Gemma-Terms.html','Gemma-Prohibited-Use.html','Llama-3.2-LICENSE.txt','MODEL-ATTRIBUTIONS.txt'):
            if not (args.notices/name).is_file():
                raise ValueError('Missing notice '+name)
        build(args.base,args.weights,args.notices,args.apk,catalog)
    else:
        verify(args.apk,catalog)
