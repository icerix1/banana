"""Cuadros sintéticos parecidos a un video de programación: ventana de un editor con barra de título, pestañas, panel lateral
con nombres de archivos (letra de ancho variable), barra de estado y a veces un recuadro de cámara; el código va en la zona central.
Sirve para medir si CodeEye encuentra la zona de código y no lee lo demás. Uso: make_frames.py tipografias/ salida/ cantidad [semilla]"""
import sys,os,io,glob,random,json
from PIL import Image,ImageDraw,ImageFont
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import ojo_data as D,make_screens as M
UI=['/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf','/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf']
FILES=['src','main','java','Contador.java','Persona.java','Lista.java','Util.java','test','README.md','pom.xml','build.gradle','recursos','config.json']
def shade(c,d):return tuple(max(0,min(255,v+d)) for v in c)
def frame(rng,font_path,code,size=(1280,720)):
    Wd,Ht=size;bg,fgs=rng.choice(D.THEMES);dark=sum(bg)<380;side=shade(bg,12 if dark else -14);bar=shade(bg,22 if dark else -26);status=(0,122,204) if rng.random()<.5 else shade(bg,30 if dark else -34);im=Image.new('RGB',size,bg);d=ImageDraw.Draw(im);ui=ImageFont.truetype(rng.choice([f for f in UI if os.path.exists(f)]),rng.randint(13,16));fg=fgs[0]
    title=rng.choice([0,28,32]);tabs=rng.randint(30,40);sidebar=rng.choice([0,rng.randint(180,280)]);stat=rng.choice([0,22,26]);top=title+tabs
    if title:d.rectangle([0,0,Wd,title],fill=shade(bar,8 if dark else -8));d.text((12,6),'Archivo  Editar  Ver  Ejecutar  Terminal  Ayuda',font=ui,fill=fg)
    d.rectangle([sidebar,title,Wd,top],fill=bar);d.rectangle([sidebar,title,sidebar+170,top],fill=bg);d.text((sidebar+14,title+8),rng.choice(FILES[3:8]),font=ui,fill=fg);d.text((sidebar+190,title+8),rng.choice(FILES[3:8]),font=ui,fill=shade(fg,-60 if dark else 60))
    if sidebar:
        d.rectangle([0,title,sidebar,Ht],fill=side);d.text((14,title+8),'EXPLORADOR',font=ui,fill=shade(fg,-40 if dark else 40))
        for i,name in enumerate(rng.sample(FILES,9)):d.text((18+rng.choice([0,14,28]),title+40+i*24),name,font=ui,fill=fg)
    if stat:d.rectangle([0,Ht-stat,Wd,Ht],fill=status);d.text((12,Ht-stat+4),'main    UTF-8    Java    Ln 12, Col 8',font=ui,fill=(255,255,255))
    fsize=rng.randint(17,26);font=ImageFont.truetype(font_path,fsize);adv=font.getlength('M');asc,desc=font.getmetrics();P=(asc+desc)*rng.uniform(1.08,1.35);lines=code.split('\n');numbers=rng.random()<.6;gutter=4 if numbers else 0;mx=sidebar+rng.randint(12,30);my=top+rng.randint(8,20);lines=lines[:int((Ht-stat-my-6)/P)];topm=(P-(asc+desc))/2
    import re
    for li,line in enumerate(lines):
        if numbers:
            for k,ch in enumerate('%3d'%(li+1)):
                if ch!=' ':d.text((mx+k*adv,my+li*P+topm),ch,font=font,fill=fgs[-1])
        k=0
        for tok in re.findall(r'\s+|\w+|"[^"]*"|//.*|.',line):
            col=fgs[1%len(fgs)] if tok in M.KEYWORDS else fgs[2%len(fgs)] if tok.startswith('"') else fgs[3%len(fgs)] if tok.startswith('//') else fgs[0]
            for ch in tok:
                if ch!=' ':d.text((mx+(k+gutter)*adv,my+li*P+topm),ch,font=font,fill=col)
                k+=1
    cam=rng.random()<.3
    if cam:
        cw=rng.randint(180,240);ch_=int(cw*.75);x0=Wd-cw-16;y0=Ht-stat-ch_-16;patch=Image.effect_noise((cw,ch_),60).convert('RGB');im.paste(patch,(x0,y0));d.ellipse([x0+cw*.3,y0+ch_*.15,x0+cw*.7,y0+ch_*.7],fill=(190,150,120))
    scale=rng.choice([1,1,.84,.75])
    if scale!=1:im=im.resize((int(Wd*scale),int(Ht*scale)),Image.LANCZOS)
    q=rng.choice([None,85,70,55])
    if q:
        b=io.BytesIO();im.save(b,'JPEG',quality=q);im=Image.open(io.BytesIO(b.getvalue())).convert('RGB')
    truth='\n'.join((('%3d '%(i+1)) if numbers else '')+l for i,l in enumerate(lines))
    return im,truth,dict(font=os.path.basename(font_path),cell=round(P*scale,1),quality=q,scale=scale,dark=dark,numbers=numbers,sidebar=sidebar>0,camera=cam)
if __name__=='__main__':
    fontdir,out,count=sys.argv[1],sys.argv[2],int(sys.argv[3]);rng=random.Random(int(sys.argv[4]) if len(sys.argv)>4 else 5);os.makedirs(out,exist_ok=True);fs=sorted(glob.glob(os.path.join(fontdir,'*.ttf')));meta=[]
    for i in range(count):
        im,truth,info=frame(rng,fs[i%len(fs)],rng.choice(M.SNIPPETS));im.save(os.path.join(out,'s%03d.png'%i));open(os.path.join(out,'s%03d.txt'%i),'w',encoding='utf-8').write(truth);info['file']='s%03d'%i;meta.append(info)
    json.dump(meta,open(os.path.join(out,'meta.json'),'w'));print('frames',count)
