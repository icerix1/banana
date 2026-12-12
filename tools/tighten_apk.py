"""Rewrites an unsigned APK with every entry compressed as small as Deflate allows (Zopfli when the Python module is installed, zlib -9 otherwise).
   What is already XZ and the resource table are stored as they are. The files inside do not change by a byte.
   Usage: tighten_apk.py in.apk out.apk"""
import sys,zipfile,zlib,struct,os
MAX_MODE=os.environ.get('BANANA_MAX_COMPRESSION','0')=='1'
def zlib_raw(d):
    c=zlib.compressobj(9,zlib.DEFLATED,-15,9)
    return c.compress(d)+c.flush()
try:
    import zopfli.zlib as zopfli
except ImportError:
    zopfli=None
if MAX_MODE and zopfli is None:
    raise SystemExit('Maximum compression requires the Python zopfli package')
def deflate(d):
    baseline=zlib_raw(d)
    if zopfli is None:return baseline
    optimized=zopfli.compress(d,numiterations=30 if MAX_MODE else 15)[2:-4]
    return min((baseline,optimized),key=len)
how='Zopfli + zlib (smallest)' if zopfli is not None else 'zlib -9'
src=zipfile.ZipFile(sys.argv[1]);out=open(sys.argv[2],'wb');central=[];before=after=0
for e in src.infolist():
    if e.is_dir():continue
    data=src.read(e.filename);name=e.filename.encode('utf-8');packed=data;method=0
    if not (e.filename.endswith('.xz') or e.filename=='resources.arsc') and data:
        small=deflate(data)
        if len(small)<len(data):packed=small;method=8
    crc=zlib.crc32(data)&0xffffffff;at=out.tell();before+=e.compress_size;after+=len(packed)
    head=struct.pack('<4sHHHHHIIIHH',b'PK\3\4',20,0x800,method,0,0x21,crc,len(packed),len(data),len(name),0)
    out.write(head+name+packed)
    central.append(struct.pack('<4sHHHHHHIIIHHHHHII',b'PK\1\2',20,20,0x800,method,0,0x21,crc,len(packed),len(data),len(name),0,0,0,0,0,at)+name)
start=out.tell();out.write(b''.join(central));out.write(struct.pack('<4sHHHHIIH',b'PK\5\6',0,0,len(central),len(central),out.tell()-start,start,0));out.close()
# Verify all original entries after recompression; directory entries are intentionally omitted.
import hashlib
with zipfile.ZipFile(sys.argv[2]) as check:
    expected={e.filename for e in src.infolist() if not e.is_dir()}
    if set(check.namelist())!=expected or len(check.namelist())!=len(expected):
        raise RuntimeError('Recompressed APK has a different file inventory')
    for name in sorted(expected):
        if hashlib.sha256(src.read(name)).digest()!=hashlib.sha256(check.read(name)).digest():
            raise RuntimeError('Recompression changed '+name)
src.close()
print('tighten_apk (%s): %d entries, %.3f → %.3f MB'%(how,len(central),before/1e6,after/1e6))
