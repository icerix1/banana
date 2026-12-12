"""Check every logical asset against the source tree using Packed.java's existing format."""
import hashlib
import lzma
from pathlib import Path
import sys

source, packed = map(Path, sys.argv[1:3])
mapping, aliases, bundles = {}, {}, []
with lzma.open(packed / 'packed.idx.xz', 'rt', encoding='utf-8') as stream:
    for line in stream:
        p = line.rstrip('\n').split('\t')
        if p[0] == 'b':
            bundles.append(p[1])
        elif p[0] == 'f':
            mapping[p[1]] = (bundles[-1], int(p[2]), int(p[3]))
        elif p[0] == 'x':
            mapping[p[1]] = (p[1] + '.xz', None, None)
        elif p[0] == 'd':
            aliases[p[1]] = p[2]
        else:
            raise ValueError('Unknown index record: ' + line)

def sha_stream(stream, length=None):
    h = hashlib.sha256()
    while length is None or length:
        block = stream.read(1 << 20 if length is None else min(1 << 20, length))
        if not block:
            if length: raise EOFError('Truncated asset')
            break
        h.update(block)
        if length is not None: length -= len(block)
    return h.hexdigest()

def resolve(name):
    visited = set()
    while not (packed / name).is_file() and name in aliases:
        if name in visited: raise ValueError('Alias cycle: ' + name)
        visited.add(name)
        name = aliases[name]
    return name

# Stream each XZ bundle once, in offset order, rather than decompressing it
# again for every logical file. Direct entries retain precedence.
expected, grouped, actual = {}, {}, {}
for path in sorted(source.rglob('*')):
    if not path.is_file(): continue
    original = path.relative_to(source).as_posix()
    with path.open('rb') as f: expected[original] = sha_stream(f)
    name = resolve(original)
    if (packed / name).is_file():
        with (packed / name).open('rb') as f: actual[original] = sha_stream(f)
    else:
        archive, offset, size = mapping[name]
        if offset is None:
            with lzma.open(packed / archive, 'rb') as f: actual[original] = sha_stream(f)
        else:
            grouped.setdefault(archive, []).append((offset, size, original))
for archive, entries in grouped.items():
    with lzma.open(packed / archive, 'rb') as f:
        previous = {}
        for offset, size, original in sorted(entries):
            key = (offset, size)
            if key not in previous:
                f.seek(offset)
                previous[key] = sha_stream(f, size)
            actual[original] = previous[key]
if expected != actual:
    bad = [name for name in expected if expected[name] != actual.get(name)]
    raise SystemExit('Asset verification failed: ' + ', '.join(bad[:20]))
print('Lossless asset verification:', len(expected), 'files, all SHA-256 identical')
