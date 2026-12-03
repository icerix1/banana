"""Cuenta secuencias de 1 a 4 caracteres en código Java de formato corriente, para que CodeGrams.java sepa qué letra es más
esperable después de otras (por ejemplo «Str» sigue con «i», no con «j»). Sólo caracteres ASCII imprimibles; «\\n» marca el inicio de línea.
Uso: make_grams.py carpeta_con_java salida.txt [mínimo]"""
import sys,glob,os,collections
src,out=sys.argv[1],sys.argv[2];least=int(sys.argv[3]) if len(sys.argv)>3 else 3;counts=[collections.Counter() for _ in range(4)]
for f in sorted(glob.glob(os.path.join(src,'*.java'))):
    for line in open(f,encoding='utf-8',errors='ignore'):
        line=line.rstrip('\n').replace('\t','    ')
        if not line.strip() or any(ord(c)<32 or ord(c)>126 for c in line):continue
        s='\n'+' '.join(line.split(' ')) if False else '\n'+line
        # la sangría se reduce a un espacio: importa qué empieza la línea, no cuánto está corrida
        body=line.lstrip(' ');s='\n'+(' ' if len(body)<len(line) else '')+body
        for n in range(1,5):
            for i in range(len(s)-n+1):counts[n-1][s[i:i+n]]+=1
with open(out,'w',encoding='utf-8') as w:
    for n in range(4):
        for g,c in sorted(counts[n].items()):
            if c>=(1 if n<2 else least):w.write(g.replace('\\','\\\\').replace('\n','\\n')+'\t'+str(c)+'\n')
print([len(c) for c in counts],os.path.getsize(out))
