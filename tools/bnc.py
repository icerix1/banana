#!/usr/bin/env python3
"""BNC1: experimental lossless, indexed, multi-file neural archive.
No third-party dependencies. Inputs remain untouched. All offsets are relative
to the payload, and every decoded block and whole file is SHA-256 checked.
"""
import argparse
from collections import Counter
import hashlib
import json
import lzma
import os
from pathlib import Path
import struct
import tempfile
import zlib

MAGIC = b'BNC1'
BLOCK = 1 << 20
MAX_HEADER = 16 << 20
MAX_FILES = 32
MAX_BLOCKS = 32768

def digest(data):
    return hashlib.sha256(data).hexdigest()

def transpose(data):
    # Transpose each group of 8 bytes (8x8 bit matrix); operation is its own inverse.
    n = len(data) // 8 * 8
    if not n:
        return data
    x = int.from_bytes(data[:n], 'little')
    for shift, mask in ((7, 0x00AA00AA00AA00AA),
                        (14, 0x0000CCCC0000CCCC),
                        (28, 0x00000000F0F0F0F0)):
        m = int.from_bytes(mask.to_bytes(8, 'little') * (n // 8), 'little')
        t = (x ^ (x >> shift)) & m
        x ^= t ^ (t << shift)
    return x.to_bytes(n, 'little') + data[n:]

def transform(data, name, inverse=False):
    if name == 'none':
        return data
    if name == 'bits':
        return transpose(data)
    if name == 'delta':
        if not inverse:
            return bytes(a ^ b for a, b in zip(data, b'\0' + data))
        out = bytearray(len(data))
        v = 0
        for i, x in enumerate(data):
            v ^= x
            out[i] = v
        return bytes(out)
    if name == 'shuffle16':
        n = len(data) // 16 * 16
        if not inverse:
            return b''.join(data[i:n:16] for i in range(16)) + data[n:]
        out = bytearray(n)
        stride = n // 16
        for i in range(16):
            out[i:n:16] = data[i*stride:(i+1)*stride]
        return bytes(out) + data[n:]
    raise ValueError('Unknown transform: ' + name)

# Bytewise order-0 rANS with a normalized 12-bit frequency table.
# Experimental: its table costs 516 bytes; raw/zlib/XZ still win when smaller.
RANS_L=1<<23
RANS_SCALE=4096
def rans_encode(data):
    counts=Counter(data); n=len(data); f=[0]*256
    if not n: raise ValueError('Empty rANS block')
    for b,c in counts.items(): f[b]=max(1,c*RANS_SCALE//n)
    total=sum(f)
    while total<RANS_SCALE:
        b=max(counts,key=lambda b:counts[b]*RANS_SCALE-f[b]*n);f[b]+=1;total+=1
    while total>RANS_SCALE:
        b=max((b for b in counts if f[b]>1),key=lambda b:f[b]*n-counts[b]*RANS_SCALE);f[b]-=1;total-=1
    starts=[0]*256;at=0
    for b,v in enumerate(f): starts[b]=at;at+=v
    x=RANS_L;tail=bytearray()
    for b in reversed(data):
        v=f[b];limit=((RANS_L>>12)<<8)*v
        while x>=limit: tail.append(x&255);x>>=8
        x=((x//v)<<12)+(x%v)+starts[b]
    return struct.pack('>256HI',*f,x)+tail[::-1]

def rans_decode(raw,size):
    if len(raw)<516: raise ValueError('Truncated rANS table')
    a=struct.unpack('>256HI',raw[:516]);f=a[:256];x=a[-1];starts=[];table=[]
    if sum(f)!=RANS_SCALE or not RANS_L<=x<RANS_L*256: raise ValueError('Invalid rANS state')
    for b,v in enumerate(f): starts.append(len(table));table.extend([b]*v)
    out=bytearray(size);p=516
    for i in range(size):
        k=x&4095;b=table[k];out[i]=b;x=f[b]*(x>>12)+k-starts[b]
        while x<RANS_L:
            if p>=len(raw): raise ValueError('Truncated rANS block')
            x=(x<<8)|raw[p];p+=1
    if p!=len(raw) or x!=RANS_L: raise ValueError('Invalid final rANS state')
    return bytes(out)

def compress(data, experimental):
    best = (data, 'raw', 'none')
    transforms = ('none', 'delta', 'shuffle16', 'bits') if experimental else ('none',)
    for name in transforms:
        work = transform(data, name)
        choices=[('zlib', zlib.compress(work, 9)),
                 ('xz', lzma.compress(work, format=lzma.FORMAT_XZ, preset=6))]
        if experimental and work: choices.append(('rans',rans_encode(work)))
        for codec,packed in choices:
            if len(packed) < len(best[0]):
                best = packed, codec, name
    return best

def unpack_block(raw, item):
    size = item['size']
    codec = item['codec']
    if codec == 'raw':
        data = raw
    elif codec == 'zlib':
        d = zlib.decompressobj()
        data = d.decompress(raw, size + 1)
        if not d.eof or d.unused_data or d.unconsumed_tail:
            raise ValueError('Invalid zlib block')
    elif codec == 'rans':
        data = rans_decode(raw,size)
    elif codec == 'xz':
        d = lzma.LZMADecompressor(memlimit=64 << 20)
        data = d.decompress(raw, max_length=size + 1)
        if not d.eof or d.unused_data:
            raise ValueError('Invalid XZ block')
    else:
        raise ValueError('Unknown codec')
    if len(data) != size:
        raise ValueError('Wrong block size')
    data = transform(data, item['transform'], True)
    if digest(data) != item['sha256']:
        raise ValueError('Block SHA-256 mismatch')
    return data

def header(fp):
    if fp.read(4) != MAGIC:
        raise ValueError('Not a BNC1 archive')
    size = struct.unpack('>I', fp.read(4))[0]
    if not 0 < size <= MAX_HEADER:
        raise ValueError('Invalid header size')
    manifest = json.loads(fp.read(size))
    if manifest.get('version') != 1 or manifest.get('block_size') != BLOCK:
        raise ValueError('Unsupported BNC version')
    chunks = manifest['chunks']
    files = manifest['files']
    if not 0 < len(files) <= MAX_FILES or len(chunks) > MAX_BLOCKS:
        raise ValueError('Archive exceeds format limits')
    base = fp.tell()
    fp.seek(0, 2)
    end = fp.tell() - base
    at = 0
    for c in chunks:
        if c['offset'] != at or not 0 < c['stored'] <= c['size'] <= BLOCK:
            raise ValueError('Invalid chunk extent')
        if c['codec'] not in ('raw', 'zlib', 'xz', 'rans') or c['transform'] not in ('none','delta','shuffle16','bits'):
            raise ValueError('Unsupported block encoding')
        at += c['stored']
    if at != end:
        raise ValueError('Archive payload size mismatch')
    names = set()
    for f in files:
        name = f['name']
        if not name or name in names or name in ('.','..') or '/' in name or '\\' in name:
            raise ValueError('Unsafe or repeated member name')
        names.add(name)
        if len(f['blocks']) > MAX_BLOCKS or any(not isinstance(i,int) or not 0 <= i < len(chunks) for i in f['blocks']):
            raise ValueError('Invalid block reference')
        if sum(chunks[i]['size'] for i in f['blocks']) != f['size']:
            raise ValueError('Member size mismatch')
    return manifest, base

def restore(fp, manifest, base, member, out=None):
    h = hashlib.sha256()
    for i in member['blocks']:
        c = manifest['chunks'][i]
        fp.seek(base + c['offset'])
        data = unpack_block(fp.read(c['stored']), c)
        h.update(data)
        if out is not None:
            out.write(data)
    if h.hexdigest() != member['sha256']:
        raise ValueError('Whole-file SHA-256 mismatch: ' + member['name'])

def pack(paths, target, experimental):
    paths = [Path(p) for p in paths]
    target = Path(target)
    if target.exists():
        raise FileExistsError(target)
    if not 0 < len(paths) <= MAX_FILES or len({p.name for p in paths}) != len(paths):
        raise ValueError('Use unique member filenames, at most 32')
    manifest = {'version': 1, 'block_size': BLOCK, 'files': [], 'chunks': []}
    seen = {}
    with tempfile.TemporaryFile() as payload:
        for path in paths:
            member = {'name':path.name,'size':0,'blocks':[]}
            h = hashlib.sha256()
            with path.open('rb') as f:
                while True:
                    data = f.read(BLOCK)
                    if not data:
                        break
                    h.update(data)
                    member['size'] += len(data)
                    key = digest(data)
                    if key not in seen:
                        if len(seen) >= MAX_BLOCKS:
                            raise ValueError('Too many distinct chunks')
                        packed, codec, trans = compress(data, experimental)
                        item = dict(offset=payload.tell(),stored=len(packed),size=len(data),
                                    codec=codec,transform=trans,sha256=key)
                        seen[key] = len(manifest['chunks'])
                        manifest['chunks'].append(item)
                        payload.write(packed)
                    member['blocks'].append(seen[key])
                    if len(member['blocks']) > MAX_BLOCKS:
                        raise ValueError('Member exceeds block limit')
            member['sha256'] = h.hexdigest()
            manifest['files'].append(member)
        encoded = json.dumps(manifest,separators=(',',':'),ensure_ascii=True).encode()
        if len(encoded) > MAX_HEADER:
            raise ValueError('Manifest too large')
        with tempfile.NamedTemporaryFile(dir=target.parent,delete=False) as out:
            tmp = Path(out.name)
            try:
                out.write(MAGIC + struct.pack('>I',len(encoded)) + encoded)
                payload.seek(0)
                while True:
                    b = payload.read(BLOCK)
                    if not b: break
                    out.write(b)
                out.flush()
                os.fsync(out.fileno())
                with tmp.open('rb') as check:
                    m, base = header(check)
                    for member in m['files']:
                        restore(check,m,base,member)
                # Do not overwrite an existing archive.
                os.link(tmp,target)
            finally:
                tmp.unlink(missing_ok=True)
    total = sum(f['size'] for f in manifest['files'])
    print(json.dumps({'original_bytes':total,'archive_bytes':target.stat().st_size,
                      'distinct_chunks':len(seen),'member_chunks':sum(len(f['blocks']) for f in manifest['files'])}))

def read_archive(path, command, destination=None):
    with Path(path).open('rb') as fp:
        m, base = header(fp)
        if command == 'info':
            print(json.dumps(m,indent=2))
            return
        for member in m['files']:
            if command == 'verify':
                restore(fp,m,base,member)
                print('Verified:',member['name'])
            else:
                target = Path(destination) / member['name']
                if target.exists(): raise FileExistsError(target)
                with tempfile.NamedTemporaryFile(dir=target.parent,delete=False) as out:
                    tmp = Path(out.name)
                    try:
                        restore(fp,m,base,member,out)
                        out.flush()
                        os.fsync(out.fileno())
                        os.link(tmp,target)
                    finally:
                        tmp.unlink(missing_ok=True)

def main():
    p = argparse.ArgumentParser(description=__doc__)
    sub = p.add_subparsers(dest='cmd',required=True)
    a = sub.add_parser('pack')
    a.add_argument('archive')
    a.add_argument('files',nargs='+')
    a.add_argument('--experimental',action='store_true')
    for name in ('info','verify','unpack'):
        a = sub.add_parser(name)
        a.add_argument('archive')
        if name == 'unpack': a.add_argument('destination')
    a = p.parse_args()
    if a.cmd == 'pack': pack(a.files,a.archive,a.experimental)
    else: read_archive(a.archive,a.cmd,getattr(a,'destination',None))

if __name__ == '__main__':
    main()
