"""Pasa las tablas bajadas con wikidata.py a un texto que la app lee entero:
  P<TAB>país<TAB>capitales (|)<TAB>habitantes<TAB>moneda<TAB>idiomas (|)<TAB>continente<TAB>km²
  C<TAB>ciudad<TAB>habitantes<TAB>país
  E<TAB>elemento<TAB>símbolo<TAB>número atómico
Uso: datos.py carpeta_json salida.txt"""
import sys,os,json
def num(s):
    try:return str(int(round(float(s))))
    except Exception:return ''
def ok(label):return bool(label) and not (label[0]=='Q' and label[1:].isdigit()) and '\t' not in label
folder,out=sys.argv[1:3];rows=[]
for r in json.load(open(os.path.join(folder,'paises.json'),encoding='utf-8')):
    if ok(r.get('pLabel')):rows.append('\t'.join(['P',r['pLabel'],r.get('capital',''),num(r.get('poblacion','')),r.get('moneda',''),'|'.join(r.get('idiomas','').split('|')[:6]),r.get('continente',''),num(r.get('superficie',''))]))
seen=set()
for r in sorted(json.load(open(os.path.join(folder,'ciudades.json'),encoding='utf-8')),key=lambda r:-float(r['poblacion'])):
    if ok(r.get('cLabel')) and (r['cLabel'],r.get('pais')) not in seen:seen.add((r['cLabel'],r.get('pais')));rows.append('\t'.join(['C',r['cLabel'],num(r['poblacion']),r.get('pais','')]))
seen=set()
for r in sorted(json.load(open(os.path.join(folder,'elementos.json'),encoding='utf-8')),key=lambda r:int(r['numero'])):
    if ok(r.get('eLabel')) and r['numero'] not in seen:seen.add(r['numero']);rows.append('\t'.join(['E',r['eLabel'],r['simbolo'],r['numero']]))
open(out,'w',encoding='utf-8',newline='\n').write('\n'.join(rows)+'\n');print('filas',len(rows))
