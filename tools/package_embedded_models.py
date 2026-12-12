#!/usr/bin/env python3
"""Create an offline, signed APK set with the selected GGUFs as asset-only splits.

Run locally with the model files and the SAME signing key as the base APK.
This is not a conventional single APK. The output ZIP64 .apks can be extracted
and installed in one transaction with adb install-multiple. No redistribution
or network access is performed by this script; review the model licenses first.
"""
import argparse
import hashlib
import lzma
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile
import full_experimental as full
import specialists

ROOT=Path(__file__).resolve().parents[1]
CHUNK=512*1024*1024
ANDROID='http://schemas.android.com/apk/res/android'

def sha_file(path):
    with path.open('rb') as f:
        h=hashlib.sha256()
        for b in iter(lambda:f.read(1024*1024),b''): h.update(b)
        return h.hexdigest()

def run(*args):
    subprocess.run([str(x) for x in args],check=True)

def cert(apksigner,apk):
    text=subprocess.check_output([str(apksigner),'verify','--print-certs',str(apk)],text=True)
    hashes=re.findall(r'Signer #\d+ certificate SHA-256 digest: ([a-fA-F0-9]+)',text)
    if not hashes: raise RuntimeError('No signing certificate in '+str(apk))
    return sorted(x.lower() for x in hashes)

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--base',type=Path,required=True)
    p.add_argument('--models',type=Path,required=True,help='Directory with the exact catalog GGUF filenames')
    p.add_argument('--out',type=Path,required=True)
    p.add_argument('--keystore',type=Path,required=True)
    p.add_argument('--alias',required=True)
    p.add_argument('--experimental',action='store_true',help='Use matching experimental base and catalog')
    p.add_argument('--compress',action='store_true',help='Try reversible XZ for each model part')
    p.add_argument('--max-bytes',type=int,default=0,help='Hard maximum output size; 0 disables limit')
    p.add_argument('--notices',type=Path,help='Directory containing model license and attribution files')
    a=p.parse_args()
    if a.out.exists():p.error('Output already exists')
    if a.experimental and (a.notices is None or not a.notices.is_dir() or not any(a.notices.iterdir())):p.error('Full Experimental requires reviewed model licenses and notices')
    if not os.environ.get('BANANA_SPLIT_KEYPASS'):p.error('Set BANANA_SPLIT_KEYPASS securely in environment')
    tools=Path(os.environ['ANDROID_TOOLS'])
    jar=Path(os.environ['ANDROID_JAR'])
    signer=tools/'apksigner'
    baseline=cert(signer,a.base)
    if a.experimental:
        if 'static final boolean ENABLED=true;' not in full.CAT.read_text():
            p.error('Select the experimental profile before building the base APK')
        if full.extended() and not all((a.notices/name).is_file() for name in
                                      ('Notice.txt','Gemma-Terms.html','Gemma-Prohibited-Use.html')):
            p.error('Missing Gemma terms or notice')
        packs=[(ident,fname,sha,size) for ident,_,_,fname,sha,size in full.catalog()]
        limit=full.target()
        if specialists.enabled():
            if not full.extended():
                p.error('Specialists require the extended profile')
            packs.extend((ident,fname,sha,size) for ident,_,_,fname,sha,size in specialists.assets())
            limit=specialists.TARGET
        a.max_bytes=min(a.max_bytes or limit,limit)
    else:
        source=(ROOT/'src/com/bananalab/lite/OfflineModels.java').read_text()
        packs=re.findall(r'new Pack\("([^"]+)","[^"]+","[^"]+","([^"]+)","([a-f0-9]{64})",(\d+)L\)',source)
        if len(packs)!=4:raise RuntimeError('Invalid Hybrid catalog')
    manifest=ET.parse(ROOT/'AndroidManifest.xml').getroot()
    pkg=manifest.attrib['package'];version=manifest.attrib['{'+ANDROID+'}versionCode']
    for model,filename,sha,approx in packs:
        f=a.models/filename
        if model in {r[0] for r in specialists.assets()}:
            specialists.verify(f,sha,approx)
        else:
            full.verify(f,sha,approx)
    out=a.out.resolve()
    out.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(dir=out.parent) as directory:
        d=Path(directory)
        base=d/'base.apk';shutil.copyfile(a.base,base)
        tmp=d/'offline.apks'
        with zipfile.ZipFile(tmp,'w',compression=zipfile.ZIP_STORED,allowZip64=True) as z:
            z.write(base,base.name)
            for model,filename,sha,approx in packs:
                f=a.models/filename;size=f.stat().st_size
                model_hash=hashlib.sha256()
                with f.open('rb') as stream:
                    remaining=size;part=0
                    while remaining:
                        name='config.banana_'+model+'_'+str(part)
                        manifest_path=d/'split.xml';unsigned=d/'split-unsigned.apk';aligned=d/'split-aligned.apk'
                        signed=d/(name+'.apk')
                        manifest_path.write_text(
                            '<manifest xmlns:android="'+ANDROID+'" package="'+pkg+
                            '" split="'+name+'" android:versionCode="'+version+'">'+
                            '<uses-sdk android:minSdkVersion="23" android:targetSdkVersion="35"/>'+
                            '<application android:hasCode="false"/></manifest>')
                        run(tools/'aapt2','link','-I',jar,'--manifest',manifest_path,'-o',unsigned)
                        take=min(CHUNK,remaining)
                        prefix='assets/embedded-models/'+model+'/'
                        raw=d/'part.bin';packed=d/'part.bin.xz'
                        with raw.open('wb') as dst:
                            left=take
                            while left:
                                b=stream.read(min(left,1024*1024))
                                if not b:raise EOFError(filename)
                                model_hash.update(b);dst.write(b);left-=len(b)
                        selected=raw;suffix=''
                        if a.compress:
                            with raw.open('rb') as src,lzma.open(packed,'wb',preset=4) as dst:
                                shutil.copyfileobj(src,dst,1024*1024)
                            if packed.stat().st_size<take:
                                with lzma.open(packed,'rb') as check:
                                    h=hashlib.sha256()
                                    for block in iter(lambda:check.read(1024*1024),b''):h.update(block)
                                if h.hexdigest()!=sha_file(raw):raise RuntimeError('XZ integrity check failed')
                                selected=packed;suffix='.xz'
                        with zipfile.ZipFile(unsigned,'a',compression=zipfile.ZIP_STORED,allowZip64=False) as split:
                            if part==0:split.writestr(prefix+'index.txt',sha+'\n'+str(size)+'\n')
                            split.write(selected,prefix+f'part{part:03d}.bin'+suffix)
                        print(model,part,take,'->',selected.stat().st_size,flush=True)
                        raw.unlink()
                        packed.unlink(missing_ok=True)
                        run(tools/'zipalign','-P','16','-f','4',unsigned,aligned)
                        run(signer,'sign','--ks',a.keystore,'--ks-key-alias',a.alias,
                            '--ks-pass','env:BANANA_SPLIT_KEYPASS','--key-pass','env:BANANA_SPLIT_KEYPASS',
                            '--out',signed,aligned)
                        if cert(signer,signed)!=baseline:raise RuntimeError('Split certificate differs from base APK')
                        unsigned.unlink();aligned.unlink()
                        z.write(signed,signed.name);signed.unlink();part+=1;remaining-=take
                    if stream.read(1) or model_hash.hexdigest()!=sha:raise RuntimeError('Model changed during build')
            if a.notices:
                for notice in sorted(a.notices.iterdir()):
                    if notice.is_file():z.write(notice,'licenses/'+notice.name)
        # Validate the archive listing and CRCs; all individual APKs were signature-verified above.
        with zipfile.ZipFile(tmp) as z:
            if z.testzip() is not None:raise RuntimeError('Invalid APK set archive')
        if a.max_bytes and tmp.stat().st_size>a.max_bytes:
            raise RuntimeError(f'Budget exceeded: {tmp.stat().st_size} > {a.max_bytes} bytes; no Full package published')
        os.link(tmp,out)
    print('Offline APK set:',out,out.stat().st_size,'bytes')
    print('Extract the .apks into an empty directory and run adb install-multiple base.apk config.banana_*.apk')
if __name__=='__main__':main()
