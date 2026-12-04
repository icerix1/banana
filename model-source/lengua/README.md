# Lengua 1 y las listas de palabras

Modelo propio, inicio aleatorio, sin pesos ni profesores ajenos. Texto de entrenamiento escrito por personas.

1. `wikcionario.py` volcado → definiciones (jsonl). `textos.py` Tatoeba / Wikisource / Wikipedia → oraciones y párrafos; aparta una parte por hash para medir.
2. `cortador.py` aprende el BPE de 4096 piezas (`tokenizer.json`) y lo compara con el del lector (`cortador-comparacion.json`).
3. `train_lengua.py carpeta tokenizer.json salida minutos hilos` entrena (usa `../lector/lector_model.py`). Registro: `training-log.txt`, ficha: `model-card.json`.
4. `exportar.py` compacta a un byte por peso, mide antes y después (`export-report.json`), escribe el fixture de paridad y las 150 oraciones apartadas de `test/resources`.
5. `palabras.py` arma `assets/palabras/` (diccionario y ortografía).

Resultado (texto apartado, pérdida por pieza): frases 1,975 · libros 3,771 · wiki 3,347 · definir 2,634; igual tras compactar (±0,001). 1,119 bits por letra en 150 oraciones apartadas de Tatoeba (Narrador 2 en las mismas: 2,620). Los datos crudos no están en el repositorio; se bajan de: downloads.tatoeba.org/exports/per_language/spa/spa_sentences_detailed.tsv.bz2 · dumps.wikimedia.org/eswiktionary/latest/ y /eswikisource/latest/ (pages-articles) · conjunto wikimedia/wikipedia 20231101.es (un archivo parquet) · github.com/LibreOffice/dictionaries (carpeta es).
