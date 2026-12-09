"""Builds the assets folder that goes into the installer from the plain one of the source tree, without losing a byte:
   - folders with many small files become one XZ bundle each (less ZIP and signature overhead, and similar files compress together);
   - a file that XZ makes at least 3 % smaller than the installer's own compression is stored as «name.xz»;
   - a file that is a copy of another one is not stored twice;
   - everything else is copied. «packed.idx.xz» lists what was packed; com.bananalab.lite.Packed reads it.
   Usage: pack_assets.py assets out/assets-packed"""
import sys,os,lzma,zlib,shutil,hashlib
src,dst=sys.argv[1:3]
SKIP=('java-tools/xz.jar','java-tools/xz-provenance.json');BUNDLE_AT=100
MAX_MODE=os.environ.get('BANANA_MAX_COMPRESSION','0')=='1'
BUNDLE_SHAPES=None
SHAPES=({},{'lc':0,'lp':2,'pb':2},{'lc':0,'lp':0,'pb':0},{'lc':4,'lp':0,'pb':0})
BUNDLE_SHAPES=SHAPES if MAX_MODE else SHAPES[:1]
def xz(data,shapes=SHAPES):
    d=1<<16;best=None
    while d<len(data) and d<(1<<24):d<<=1
    for shape in shapes:
        got=lzma.compress(data,format=lzma.FORMAT_XZ,check=lzma.CHECK_CRC32,filters=[dict({'id':lzma.FILTER_LZMA2,'preset':9|lzma.PRESET_EXTREME,'dict_size':d},**shape)])
        if best is None or len(got)<len(best):best=got
    return best
if os.path.isdir(dst):shutil.rmtree(dst)
os.makedirs(dst);index=[];singles=[];stats=[0,0,0,0];seen={}
def put(rel,data):
    p=os.path.join(dst,rel);os.makedirs(os.path.dirname(p),exist_ok=True);open(p,'wb').write(data)
bundle=0
# Files that resemble each other are compressed one after the other in one stream; the app reads through it up to the one it wants.
GROUPS=(('java-tools/boot.jar','java-tools/android-api.jar'),('java-tools/compiler.jar','java-tools/compiler16.jar'))
grouped=set()
for group in GROUPS:
    parts=[open(os.path.join(src,g),'rb').read() for g in group];whole=b''.join(parts);together=xz(whole,BUNDLE_SHAPES)
    if len(together)<.99*sum(len(xz(d,SHAPES[:1])) for d in parts):
        name='bundle-%d.xz'%bundle;bundle+=1;put(name,together);index.append('b\t'+name+'\tstream');at=0
        for g,d in zip(group,parts):index.append('f\t%s\t%d\t%d'%(g,at,len(d)));at+=len(d);grouped.add(g)
        stats[0]+=len(group)
for folder,dirs,files in sorted(os.walk(src)):
    dirs.sort();rel=os.path.relpath(folder,src).replace(os.sep,'/');rel='' if rel=='.' else rel;files=sorted(files)
    if len(files)>=BUNDLE_AT:
        name='bundle-%d.xz'%bundle;bundle+=1;whole=b'';rows=[]
        for f in files:
            d=open(os.path.join(folder,f),'rb').read();rows.append('f\t%s/%s\t%d\t%d'%(rel,f,len(whole),len(d)));whole+=d
        put(name,xz(whole,BUNDLE_SHAPES));index.append('b\t'+name);index.extend(rows);stats[0]+=len(files);continue
    for f in files:
        path=(rel+'/'+f) if rel else f;d=open(os.path.join(folder,f),'rb').read()
        if path in grouped:continue
        if path in SKIP or path.endswith('.xz') or len(d)<4096:put(path,d);continue
        mark=hashlib.sha256(d).hexdigest()
        if mark in seen:singles.append('d\t%s\t%s'%(path,seen[mark]));stats[3]+=len(d);continue
        seen[mark]=path;packed=xz(d);usual=min(len(d),len(zlib.compress(d,9)))
        if len(packed)<=.995*usual:put(path+'.xz',packed);singles.append('x\t'+path);stats[1]+=1;stats[2]+=usual-len(packed)
        else:put(path,d)
put('packed.idx.xz',xz(('\n'.join(singles+index)+'\n').encode('utf-8')))
print('pack_assets: %d files in %d bundles, %d files as .xz (%.2f MB less than deflate), %.2f MB of repeated files left out'%(stats[0],bundle,stats[1],stats[2]/1e6,stats[3]/1e6))
