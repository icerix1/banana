"""Packs the sorted text made by wikipedia.py into the files the app reads (Saber.java):
   art-NN.xz  articles, one «Title<TAB>text» per line, in the order of their keys (the key is computed from the title, so it is not stored);
   nom-NN.xz  other names, one «key<TAB>n|n…» per line, where n is the number of the article's line in base 36;
   indice.txt which file holds which range. Each file is a whole XZ stream of about `size` bytes of text, cut at a line end,
   so that the app decompresses only the piece it needs.
   Usage: empaquetar.py salida.txt assets/saber [size=4194304]"""
import sys,os,lzma
src,dst=sys.argv[1:3];size=int(sys.argv[3]) if len(sys.argv)>3 else 4<<20
def b36(n):
    s=''
    while True:
        s='0123456789abcdefghijklmnopqrstuvwxyz'[n%36]+s;n//=36
        if not n:return s
def xz(data):return lzma.compress(data,format=lzma.FORMAT_XZ,check=lzma.CHECK_CRC32,filters=[{'id':lzma.FILTER_LZMA2,'preset':9|lzma.PRESET_EXTREME,'dict_size':max(1<<16,size),'lc':4,'lp':0,'pb':0}])
articles=[];names=[];number={}
for line in open(src,encoding='utf-8'):
    key,title,text=line.rstrip('\n').split('\t',2)
    if title:number[title]=len(articles);articles.append((key,title+'\t'+text))
    else:names.append((key,text))
index=[];total=0
def pieces(rows,prefix,kind):
    global total
    part=[];held=0;first=0;n=0
    def flush():
        nonlocal part,held,first,n
        if not part:return
        name='%s-%02d.xz'%(prefix,n);data=xz(''.join(r[1]+'\n' for r in part).encode('utf-8'));open(os.path.join(dst,name),'wb').write(data)
        index.append('%s\t%s\t%s\t%d\t%d'%(kind,name,part[0][0],first,len(part)));first+=len(part);n+=1;part=[];held=0
        globals()['total']+=len(data)
    for r in rows:
        w=len(r[1].encode('utf-8'))+1
        if part and held+w>size:flush()
        part.append(r);held+=w
    flush()
pieces(articles,'art','A')
rows=[];dropped=0  # a name that points to an article that is not among the kept ones is left out
for key,targets in names:
    known=[t for t in targets.split('|') if t in number];dropped+=len(targets.split('|'))-len(known)
    if key and known:rows.append((key,key+'\t'+'|'.join(b36(number[t]) for t in known)))
pieces(rows,'nom','N')
open(os.path.join(dst,'indice.txt'),'w',encoding='utf-8').write('\n'.join(index)+'\n')
print('artículos',len(articles),'otros nombres',len(names),'sin artículo',dropped,'archivos',len(index),'bytes',total)
