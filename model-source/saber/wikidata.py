"""Baja de Wikidata (CC0) tres tablas de datos exactos con el servicio público de consultas (query.wikidata.org) y las deja en JSON.
Uso: wikidata.py carpeta_salida"""
import sys,os,json,time,urllib.request,urllib.parse
QUERIES={
'paises':'''SELECT ?p ?pLabel (GROUP_CONCAT(DISTINCT ?capL;separator="|") AS ?capital) (MAX(?pop) AS ?poblacion) (SAMPLE(?monL) AS ?moneda) (GROUP_CONCAT(DISTINCT ?idiL;separator="|") AS ?idiomas) (SAMPLE(?contL) AS ?continente) (MAX(?area) AS ?superficie) WHERE {
 ?p wdt:P31 wd:Q3624078. FILTER NOT EXISTS{?p wdt:P576 ?fin} FILTER NOT EXISTS{?p wdt:P31 wd:Q3024240}
 OPTIONAL{?p wdt:P36 ?cap. ?cap rdfs:label ?capL FILTER(LANG(?capL)="es")} OPTIONAL{?p wdt:P1082 ?pop} OPTIONAL{?p wdt:P38 ?mon. ?mon rdfs:label ?monL FILTER(LANG(?monL)="es")}
 OPTIONAL{?p wdt:P37 ?idi. ?idi rdfs:label ?idiL FILTER(LANG(?idiL)="es")} OPTIONAL{?p wdt:P30 ?cont. ?cont rdfs:label ?contL FILTER(LANG(?contL)="es")} OPTIONAL{?p wdt:P2046 ?area}
 SERVICE wikibase:label{bd:serviceParam wikibase:language "es"} } GROUP BY ?p ?pLabel''',
'ciudades':'''SELECT ?c ?cLabel (MAX(?pop) AS ?poblacion) (SAMPLE(?paisL) AS ?pais) WHERE {
 ?c wdt:P31/wdt:P279* wd:Q515; wdt:P1082 ?pop. FILTER(?pop>=200000) ?c wdt:P17 ?pais. ?pais rdfs:label ?paisL FILTER(LANG(?paisL)="es") FILTER NOT EXISTS{?pais wdt:P576 ?fin}
 SERVICE wikibase:label{bd:serviceParam wikibase:language "es"} } GROUP BY ?c ?cLabel''',
'elementos':'''SELECT ?e ?eLabel ?simbolo ?numero WHERE { ?e wdt:P31 wd:Q11344; wdt:P246 ?simbolo; wdt:P1086 ?numero. SERVICE wikibase:label{bd:serviceParam wikibase:language "es"} } ORDER BY ?numero'''}
if __name__=='__main__':
    out=sys.argv[1];os.makedirs(out,exist_ok=True)
    for name,q in QUERIES.items():
        for attempt in range(4):
            try:
                req=urllib.request.Request('https://query.wikidata.org/sparql?format=json&query='+urllib.parse.quote(q),headers={'User-Agent':'banana-build/0.89 (offline facts table)','Accept':'application/sparql-results+json'})
                data=json.load(urllib.request.urlopen(req,timeout=120));rows=[{k:v['value'] for k,v in b.items()} for b in data['results']['bindings']]
                json.dump(rows,open(os.path.join(out,name+'.json'),'w',encoding='utf-8'),ensure_ascii=False,indent=0);print(name,len(rows));break
            except Exception as e:print(name,'falló',e);time.sleep(20)
