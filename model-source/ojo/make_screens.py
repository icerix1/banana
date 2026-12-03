"""Capturas de pantalla sintéticas de un editor con código, para medir CodeEye de punta a punta (grilla + letras).
Usa tipografías que el entrenamiento no vio, salvo que se pida lo contrario.
Uso: make_screens.py carpeta_tipografias carpeta_fuentes_java salida/ cantidad [semilla] [todas]"""
import sys,os,io,glob,random,json
from PIL import Image,ImageDraw,ImageFont,ImageFilter
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import ojo_data as D
SNIPPETS=['public class Contador {\n    private int valor = 0;\n\n    public void sumar(int n) {\n        valor += n;\n    }\n\n    public int total() {\n        return valor;\n    }\n}','static int factorial(int n) {\n    if (n <= 1) return 1;\n    return n * factorial(n - 1);\n}\n\nstatic boolean esPar(int x) {\n    return x % 2 == 0;\n}','public static String invertir(String s) {\n    StringBuilder out = new StringBuilder();\n    for (int i = s.length() - 1; i >= 0; i--) {\n        out.append(s.charAt(i));\n    }\n    return out.toString();\n}','import java.util.*;\n\npublic class Lista {\n    public static int maximo(int[] v) {\n        int m = v[0];\n        for (int x : v) if (x > m) m = x;\n        return m;\n    }\n\n    public static double promedio(int[] v) {\n        double s = 0;\n        for (int x : v) s += x;\n        return s / v.length;\n    }\n}','public class Persona {\n    private final String nombre;\n    private int edad;\n\n    public Persona(String nombre, int edad) {\n        this.nombre = nombre;\n        this.edad = edad;\n    }\n\n    public String saludo() {\n        return "Hola, " + nombre + "!";\n    }\n\n    public boolean esMayor() {\n        return edad >= 18;\n    }\n}','static int contarVocales(String texto) {\n    int n = 0;\n    for (char c : texto.toLowerCase().toCharArray()) {\n        if ("aeiou".indexOf(c) >= 0) n++;\n    }\n    return n;\n}','public static int fibonacci(int n) {\n    int a = 0, b = 1;\n    while (n-- > 0) {\n        int t = a + b;\n        a = b;\n        b = t;\n    }\n    return a;\n}\n\n// Devuelve true si el numero es primo\npublic static boolean primo(int n) {\n    if (n < 2) return false;\n    for (int d = 2; d * d <= n; d++) {\n        if (n % d == 0) return false;\n    }\n    return true;\n}']
KEYWORDS=set('public private static final class int double boolean String void return if for while new import char this else'.split())
def screen(rng,font_path,code,size=None,quality=None,scale=None,theme=None,numbers=False):
    size=size or rng.randint(15,30);font=ImageFont.truetype(font_path,size);adv=font.getlength('M');asc,desc=font.getmetrics();P=(asc+desc)*rng.uniform(1.05,1.35);bg,fgs=theme or rng.choice(D.THEMES);lines=code.split('\n');gutter=4 if numbers else 0
    cols=max(len(l) for l in lines)+gutter;mx,my=rng.randint(10,40),rng.randint(10,40);im=Image.new('RGB',(int(mx*2+adv*cols+8),int(my*2+P*len(lines)+8)),bg);d=ImageDraw.Draw(im);top=(P-(asc+desc))/2
    for li,line in enumerate(lines):
        if numbers:
            for k,ch in enumerate('%3d'%(li+1)):
                if ch!=' ':d.text((mx+k*adv,my+li*P+top),ch,font=font,fill=fgs[-1])
        k=0
        import re
        for tok in re.findall(r'\s+|\w+|"[^"]*"|//.*|.',line):
            col=fgs[1%len(fgs)] if tok in KEYWORDS else fgs[2%len(fgs)] if tok.startswith('"') else fgs[3%len(fgs)] if tok.startswith('//') else fgs[4%len(fgs)] if tok[0].isdigit() else fgs[0]
            for ch in tok:
                if ch!=' ':d.text((mx+(k+gutter)*adv,my+li*P+top),ch,font=font,fill=col)
                k+=1
    scale=scale if scale is not None else rng.choice([1,1,rng.uniform(.7,1.0)])
    if scale!=1:im=im.resize((int(im.width*scale),int(im.height*scale)),Image.LANCZOS)
    quality=quality if quality is not None else rng.choice([None,90,75,60,45])
    if quality:
        b=io.BytesIO();im.save(b,'JPEG',quality=quality);im=Image.open(io.BytesIO(b.getvalue())).convert('RGB')
    truth='\n'.join((('%3d '%(i+1)) if numbers else '')+l for i,l in enumerate(lines))
    return im,truth,dict(font=os.path.basename(font_path),size=size,cell=round(P*scale,1),quality=quality,scale=round(scale,2),dark=sum(bg)<380,numbers=numbers)
if __name__=='__main__':
    fontdir,srcdir,out,count=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]);rng=random.Random(int(sys.argv[5]) if len(sys.argv)>5 else 7);os.makedirs(out,exist_ok=True);allf=D.fonts(fontdir);fs=allf if len(sys.argv)>6 else [f for f in allf if any(h in f for h in D.HELD)];meta=[]
    for i in range(count):
        im,truth,info=screen(rng,rng.choice(fs),rng.choice(SNIPPETS),numbers=rng.random()<.25);im.save(os.path.join(out,'s%03d.png'%i));open(os.path.join(out,'s%03d.txt'%i),'w',encoding='utf-8').write(truth);info['file']='s%03d'%i;meta.append(info)
    json.dump(meta,open(os.path.join(out,'meta.json'),'w'));print('screens',count)
