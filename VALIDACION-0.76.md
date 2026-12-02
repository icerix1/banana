# Validación Banana0.76

69 suites host aprobadas sobre esta compilación. APK firmada con el mismo certificado. **Nada se ejecutó en emulador ni en dispositivo.** Los modelos son los de0.75.

## Nivel de seguridad 0,7 → 0,8 (adoptado)

Lector 4, medición en Python con el mismo procedimiento para todos los niveles. «Con respuesta»: 289 preguntas de prueba de SQAC. «Sin respuesta»: 200 preguntas de SQuAD-es 2.0 que el párrafo no responde (Lector 4 no entrenó con ese tipo de pregunta).

| Nivel | Responde (con respuesta) | Acierta de las que responde | Señala igual una oración (sin respuesta) |
|---|---|---|---|
| 0,5 | 260 de 289 | 57% | 77% |
| 0,7 | 188 | 62% | 48% |
| 0,8 | 129 | 65% | 30% |
| 0,9 | 53 | 77% | 10% |

En XQuAD (291 preguntas que ningún lector vio): 0,7 → 204 respondidas, 62%; 0,8 → 128, 66%. El nivel se eligió mirando estas tablas; las preguntas sin respuesta son traducidas automáticamente y de Wikipedia, no de uso real.

## Lector 5 (descartado)

Desde Lector 4, 40 + 130 minutos (la corrida se cortó por un reinicio del entorno y se retomó del último guardado): 60% preguntas humanas (40% SQAC, 35% SQuAD-es, 10% MLQA, 15% sin respuesta), copia del dato en el 40% de ellas con «ninguno» para oraciones sin el dato, 30% de charla en la parte de plantillas con 4 formas nuevas por respuesta.

| | Lector 4 | Lector 5 |
|---|---|---|
| SQAC prueba, oración correcta (289) | 55,0% | 57,1% |
| XQuAD, oración correcta (291) | 57,7% | 57,7% |
| Plantillas, prueba difícil (150) | 79,3% | 76,7% |
| Sin respuesta: calla a nivel 0,7 (200) | 52% | 85,5% |
| Con respuesta: responde a nivel 0,7 (289) | 188, 62% bien | 127, 64% bien |
| A cantidad de respuestas parecida | 0,7: 188 resp., calla 52% | 0,5: 207 resp., 60% bien, calla 59% |
| Dato con confianza ≥0,5, SQAC | 25 dados, 13 exactos | 40 dados, 22 exactos |
| Dato con confianza ≥0,5, XQuAD | 31 dados, 17 exactos | 29 dados, 17 exactos |
| «Ninguno» con la oración correcta / con otra | — | 50% / 69% (SQAC), 69% / 82% (XQuAD) |
| Banco de charla, mostradas / correctas | 13 / 10 | 14 / 10 |

Lector 5 es sobre todo Lector 4 con la seguridad corrida hacia abajo. Las diferencias a favor (2 puntos en SQAC, 7 en callar a igual cobertura) están dentro del ruido de 200–300 preguntas y hay una en contra del mismo tamaño. No se adoptó.

## Charla con subtítulos (descartada)

`subtitulos.py` sacó 575.953 pares de un archivo de OpenSubtitles v2018 (4,1 M de líneas), tras filtrar groserías, nombres y ruido. `train_charla2.py` continuó Narrador 2 con ellos (40% con la línea anterior). A los 75 minutos de la segunda tanda: pérdida en cuentos 1,30 → 1,41 y en charla de cuentos 1,75 → 2,09 (peor), en subtítulos 3,61 → 2,60; con y sin línea anterior 2,611 contra 2,610 (la memoria no aporta). Respuestas de muestra peores que las de Narrador 2. Se cortó ahí.

## Banco de charla con más formas (descartado)

Con 10 formas por respuesta en vez de 6 en el banco de la app y Lector 4: mismas 13 mostradas y 10 correctas ante las 60 formas apartadas.
