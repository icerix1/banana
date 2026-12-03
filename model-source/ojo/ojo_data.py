"""Ojo 1: datos sintéticos para reconocer letras de código en capturas de pantalla.
Renderiza líneas de texto monoespaciado con muchas tipografías, tamaños, temas de color y degradaciones de video (reescalado,
desenfoque, JPEG), y recorta cada celda de la grilla igual que lo hace CodeEye.java en la app."""
import io,os,random,numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter
CHARS=' '+''.join(chr(c) for c in range(33,127))+'ñáéíóúÑ¿¡'
INDEX={c:i for i,c in enumerate(CHARS)}
W,H=48,24  # la celda del carácter más una celda vecina a cada lado: las vecinas dicen si es mayúscula o minúscula
THEMES=[((30,30,30),[(212,212,212),(86,156,214),(206,145,120),(106,153,85),(220,220,170),(78,201,176),(197,134,192)]),((40,44,52),[(171,178,191),(198,120,221),(152,195,121),(229,192,123),(97,175,239),(224,108,117)]),((255,255,255),[(0,0,0),(0,0,255),(163,21,21),(0,128,0),(121,94,38),(38,127,153)]),((0,43,54),[(131,148,150),(133,153,0),(42,161,152),(38,139,210),(203,75,22)]),((39,40,34),[(248,248,242),(249,38,114),(230,219,116),(166,226,46),(102,217,239),(117,113,94)]),((250,250,245),[(56,58,66),(166,38,164),(80,161,79),(1,132,188),(152,104,1)]),((20,20,28),[(230,230,230),(255,121,198),(139,233,253),(80,250,123),(241,250,140)]),((0,0,0),[(0,255,0),(255,255,255),(200,200,200)])]
def band_norm(gray,y0,y1,x0,x1):
    """Fondo (mediana) y escala (percentil 98 del desvío, mínimo 16) de la franja de una línea. Enteros, para que Java dé lo mismo."""
    band=gray[max(0,y0):max(1,y1),max(0,x0):max(1,x1)].astype(np.int32).ravel();hist=np.bincount(band,minlength=256);cum=np.cumsum(hist);bg=int(np.searchsorted(cum,(len(band)+1)//2));dev=np.abs(band-bg);hd=np.bincount(dev,minlength=256);cd=np.cumsum(hd);norm=max(16,int(np.searchsorted(cd,(len(band)*98+99)//100)));return bg,norm
def cells(gray,x0,y0,pitch,height,count,bg,norm):
    """Para cada una de `count` celdas consecutivas de (pitch × height) píxeles desde (x0,y0), recorta la ventana de tres celdas centrada en ella y la lleva a 48×24 por interpolación bilineal."""
    hh,ww=gray.shape;g=gray.astype(np.float32);iy=(np.arange(H,dtype=np.float32)+.5)*np.float32(height)/H-.5+np.float32(y0);fy=np.floor(iy);ty=(iy-fy)[None,:,None];ya=np.clip(fy,0,hh-1).astype(np.int64);yb=np.clip(fy+1,0,hh-1).astype(np.int64)
    k=np.arange(count,dtype=np.float32)[:,None];ix=(np.arange(W,dtype=np.float32)[None,:]+.5)*np.float32(3*pitch)/W-.5+np.float32(x0-pitch)+k*np.float32(pitch);fx=np.floor(ix);tx=(ix-fx)[:,None,:];xa=np.clip(fx,0,ww-1).astype(np.int64);xb=np.clip(fx+1,0,ww-1).astype(np.int64)
    a=g[ya[None,:,None],xa[:,None,:]];b=g[ya[None,:,None],xb[:,None,:]];c=g[yb[None,:,None],xa[:,None,:]];d=g[yb[None,:,None],xb[:,None,:]];v=(a*(1-tx)+b*tx)*(1-ty)+(c*(1-tx)+d*tx)*ty
    # contraste propio de cada ventana (sin amplificar más de ~3 veces): una palabra de color tenue se ve tan nítida como una blanca
    d=np.abs(v-np.float32(bg));scale=np.maximum(d.max(axis=(1,2),keepdims=True),np.float32(max(16.0,0.3*norm)));return np.clip(d/scale,0,1).astype(np.float32)
def fonts(folder,extra=('/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf','/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf','/usr/share/fonts/truetype/liberation/LiberationMono-Regular.ttf','/usr/share/fonts/truetype/liberation/LiberationMono-Bold.ttf','/usr/share/fonts/truetype/freefont/FreeMono.ttf','/usr/share/fonts/truetype/jetbrains-mono/JetBrainsMono-Regular.ttf','/usr/share/fonts/truetype/jetbrains-mono/JetBrainsMono-Medium.ttf','/usr/share/fonts/truetype/jetbrains-mono/JetBrainsMono-Light.ttf','/usr/share/fonts/truetype/jetbrains-mono/JetBrainsMono-Bold.ttf')):
    out=[os.path.join(folder,f) for f in sorted(os.listdir(folder)) if f.endswith('.ttf')]+[f for f in extra if os.path.exists(f)];return out
HELD=('SourceCodePro','UbuntuMono')
def text_line(rng,corpus,n):
    r=rng.random()
    if r<.62:
        s=rng.choice(corpus)
        if len(s)>n:s=s[rng.randrange(len(s)-n):] if rng.random()<.5 else s[:n]
        return ''.join(c if c in INDEX else ' ' for c in s)[:n]
    elif r<.82:s=''.join(rng.choice(CHARS[1:95]) for _ in range(n))
    elif r<.92:s=' '.join(''.join(rng.choice('0123456789abcdefABCDEFxlLOoI1|!ijt;:.,\'"`') for _ in range(rng.randint(1,7))) for _ in range(12))
    else:s=' '.join(rng.choice(['año','más','función','¿cómo?','número','día','¡hola!','está','Ñandú','según','también','línea']) for _ in range(9))
    s=''.join(c if c in INDEX else ' ' for c in s)[:n];return ' '*rng.choice([0,0,2,4,8])+s if rng.random()<.5 else s
def render(rng,font_path,corpus,lines=3,chars=46):
    """Una imagen con `lines` líneas en grilla; devuelve gris degradado, textos y la grilla real (x0,y0,paso,alto)."""
    size=rng.randint(13,38);font=ImageFont.truetype(font_path,size);
    try:
        if rng.random()<.5 and hasattr(font,'get_variation_axes'):
            axes=font.get_variation_axes();font.set_variation_by_axes([rng.choice([300,400,400,500,600,700]) if a.get('name') in(b'Weight','Weight') else a['default'] for a in axes])
    except Exception:pass
    adv=font.getlength('M');asc,desc=font.getmetrics();P=(asc+desc)*rng.uniform(1.0,1.45);bg,fgs=rng.choice(THEMES)
    if rng.random()<.15:bg=tuple(min(255,max(0,c+rng.randint(-18,18))) for c in bg)
    texts=[text_line(rng,corpus,chars) for _ in range(lines)];mx,my=rng.randint(4,30),rng.randint(4,24);wid=int(mx*2+adv*chars+4);hei=int(my*2+P*lines+4);im=Image.new('RGB',(wid,hei),bg);d=ImageDraw.Draw(im);top=(P-(asc+desc))/2
    for li,t in enumerate(texts):
        col=rng.choice(fgs)
        for k,ch in enumerate(t):
            if ch==' ':
                if rng.random()<.3:col=rng.choice(fgs)
                continue
            d.text((mx+k*adv,my+li*P+top),ch,font=font,fill=col)
    scale=rng.choice([1,1,1,rng.uniform(.55,1.0),rng.uniform(1.0,1.5)])
    if rng.random()<.35:im=im.filter(ImageFilter.GaussianBlur(rng.uniform(.2,.9)))
    if scale!=1:im=im.resize((max(8,int(wid*scale)),max(8,int(hei*scale))),rng.choice([Image.BILINEAR,Image.BICUBIC,Image.LANCZOS]))
    if rng.random()<.7:
        b=io.BytesIO();im.save(b,'JPEG',quality=rng.randint(28,95));im=Image.open(io.BytesIO(b.getvalue())).convert('RGB')
    gray=np.asarray(im.convert('L'));
    if rng.random()<.3:gray=np.clip(gray.astype(np.int32)+np.random.default_rng(rng.randrange(1<<30)).integers(-6,7,gray.shape),0,255).astype(np.uint8)
    return gray,texts,(mx*scale,my*scale,adv*scale,P*scale)
def samples(seed,font_paths,corpus,lines_wanted,jitter=True):
    rng=random.Random(seed);xs=[];ys=[]
    while len(xs)<lines_wanted:
        gray,texts,(x0,y0,p,P)=render(rng,rng.choice(font_paths),corpus)
        if p<6.5 or P<11:continue
        li=1;t=texts[li];jx=rng.uniform(-.1,.1)*p if jitter else 0;jy=rng.uniform(-.13,.13)*P if jitter else 0;ps=p*(1+(rng.uniform(-.012,.012) if jitter else 0));yy=y0+li*P+jy;bg,norm=band_norm(gray,int(yy),int(yy+P),int(x0),int(x0+p*len(t)))
        xs.append(cells(gray,x0+jx,yy,ps,P,len(t),bg,norm));ys.append(np.array([INDEX[c] for c in t],dtype=np.int64))
    return np.concatenate(xs),np.concatenate(ys)
