# Narrador 1: entrenamiento reproducible

Modelo propio que escribe cuentos cortos en español sencillo. Inicio aleatorio; no usa pesos, profesores ni APIs de otros modelos. Sigue la idea de TinyStories (Eldan y Li, arXiv 2305.07759): un modelo muy chico puede escribir texto fluido si el texto de entrenamiento es de vocabulario simple.

**El texto de entrenamiento no es propio ni humano.** Es `igorshilov/tinystories_spanish` (licencia CDLA-Sharing-1.0), archivo `data/train-00000-of-00008.parquet` (264 965 cuentos): cuentos generados por GPT-3.5/GPT-4 y traducidos automáticamente al español. Los cuentos apartados para medir salen del archivo de validación del mismo conjunto.

- `train_narrador.py`: mismo Transformer y mismo tokenizador (4096 piezas) que el lector (`../lector/lector_model.py`, `lector_tok.py`); 6 capas, ancho 128, 4 cabezas, contexto 256: 2 275 328 parámetros. Cada ejemplo es `[2,3] "cuento : tema" [4] cuento [5]`, donde el tema son una a tres palabras del propio cuento.
- `export_fixture.py`: primeras palabras elegidas sin azar para un pedido fijo; `Stage84ExperimentsCheck` comprueba que Java elige las mismas.
- `training-log.txt`, `model-card.json`: los de la corrida que produjo `assets/narrador1/narrador1.bin`.

```sh
venv/bin/python train_narrador.py train-00000-of-00008.parquet validation.parquet tokenizer.json salida/ 160 3
venv/bin/python export_fixture.py salida/ narrador1-parity.json tokenizer.json
```

Corrida incluida: 160 minutos en 3 hilos de CPU, 13 521 pasos, 115 millones de tokens (unas dos pasadas y media por el archivo). Pérdida en 300 cuentos apartados: 1,923 a los 15 minutos, 1,402 a los 90, 1,291 al final.

Límites observados en las muestras: sigue el tema cuando la palabra es frecuente en los cuentos (gato, pelota, perro, parque) y lo ignora cuando no (con «dragón» y «luna» escribió sobre otra cosa); confunde personajes, repite y a veces escribe frases sin sentido o fuera de tono para un cuento infantil. No se filtró el contenido.

## Narrador 2: charla simple (0.75)

`train_charla.py` continúa Narrador 1. Saca pares frase → respuesta de dos citas seguidas de un cuento cuando la narración entre ambas anuncia que otro contesta, descarta las respuestas que nombran a un personaje, y sigue entrenando cuentos para no perderlos. Ejemplo: `[2,3] "charla : por que estas triste" [4] mi ala está herida y no puedo volar [5]`.

```sh
venv/bin/python train_charla.py train-00000-of-00008.parquet validation.parquet tokenizer.json salida/ 160 narrador1-state.pt 1
venv/bin/python ../lector/quantize.py salida/state.pt tokenizer.json narrador2.bin salida-q/state.pt narrador
venv/bin/python export_fixture.py salida-q/ narrador2-parity.json tokenizer.json
```

`narrador2-training-log.txt` y `narrador2-model-card.json` son los de la corrida incluida. `training-log.txt` y `model-card.json` siguen siendo los de Narrador 1.

## Narrador 3: intento descartado (0.76)

`subtitulos.py` extrae intercambios de subtítulos de películas y `train_charla2.py` continúa Narrador 2 con ellos y con la línea anterior. Empeoró cuentos y charla (`VALIDACION-0.76.md`, `narrador3-descartado-training-log.txt`); la app sigue con Narrador 2.
