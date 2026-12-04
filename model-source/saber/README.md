# Saber: datos sin conexión

1. `wikipedia.py clickstream/ parquet/ salida.txt 200000 redirecciones/` → texto ordenado con el comienzo de los artículos más leídos y sus otros nombres. Entradas: volcados clickstream de eswiki (tres meses), los 13 parquet de wikimedia/wikipedia 20231101.es, `eswiki-latest-redirect.sql.gz` y `eswiki-latest-page.sql.gz`.
2. `empaquetar.py salida.txt assets/saber` → `art-NN.xz`, `nom-NN.xz` e `indice.txt` (trozos de 4 MiB, cada uno un XZ completo; formato en la cabecera del script). Hasta 0.89 era un solo `saber.xz` en bloques de 256 KB.
3. `wikidata.py carpeta/` baja países, ciudades y elementos del servicio de consultas de Wikidata; `datos.py carpeta/ assets/saber/datos.txt` los pasa a texto.

Licencias y sumas en `assets/saber/PROCEDENCIA.txt`. Los datos crudos no están en el repositorio.
