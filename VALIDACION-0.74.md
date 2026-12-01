# Validación Banana0.74

68 suites host aprobadas sobre esta compilación (62 de etapa, con la nueva `Stage84ExperimentsCheck`, y 6 generales). APK firmada con el mismo certificado. **Nada se ejecutó en emulador ni en dispositivo.**

## Qué se probó de la literatura y qué dio

Conjunto difícil: 40 preguntas de plantilla, cada una con unas 22 oraciones candidatas del mismo artículo de Wikipedia (`test/LectorExperimentReport.java`, resultado en `test/resources/lector-experiments-report.json`).

| Variante | Aciertos de 40 | Segundos por pregunta (JVM de PC, CPU compartida) |
|---|---|---|
| Lector 3.2 sin cambios | 30 | 5,9 |
| Estudiar antes de responder, plantillas, 1 pasada | 30 | 8,4 |
| Ídem, 4 pasadas | 30 | 14,6 |
| Ídem con preguntas escritas por el propio modelo, 4 pasadas | 30 | 25,5 |
| Ídem continuando el texto, 4 pasadas | 30 | 17,6 |
| Memoria de vecinos llenada con el estudio del artículo, peso 0,3 | 30 | 11,8 |
| Ídem, peso 0,6 | 30 | 11,8 |

Ninguna variante cambió una sola respuesta. En las preguntas donde el lector daba menos de 0,9 a la oración correcta, estudiar con plantillas subió esa seguridad en promedio unas 3 centésimas (4 pasadas); con preguntas propias la bajó. Conclusión: con este lector y este tipo de pregunta, ni el estudio previo (TTT, arXiv 2305.18466) ni la memoria de vecinos (kNN-LM, arXiv 1911.00172) mejoran la elección. Son 40 preguntas: alcanza para descartar una mejora grande, no una de uno o dos puntos.

Qué se incluyó igual, y por qué:
- «Pensalo mejor» queda como comando a pedido, no automático: puede rescatar respuestas que quedaron apenas debajo del umbral y muestra el antes y el después. No modifica el lector publicado (comprobado byte a byte en la suite).
- La memoria se usa sólo con las calificaciones del usuario, con un criterio de parecido mucho más estricto (coseno 0,97). En la suite: una oración marcada «mal» deja de darse con seguridad para esa pregunta, otra pregunta sobre el mismo texto no cambia más de 0,05, y al marcarla «bien» vuelve. Esto es una prueba de funcionamiento con un caso, no una medición de calidad.

## Narrador 1

2 275 328 parámetros, inicio aleatorio, 160 minutos de CPU. Pérdida en 300 cuentos apartados: 1,291 (era 1,923 a los 15 minutos). Paridad Python↔Java comprobada en las primeras 24 palabras de un pedido fijo. En la JVM de PC escribe un cuento en 0,3–0,5 s; en un teléfono no se midió.

Calidad, leída a mano en una decena de muestras: oraciones gramaticales y simples, con inicio de cuento reconocible. Sigue el tema con palabras frecuentes (gato, pelota, perro) y lo ignora con otras (dragón, luna). Pierde el hilo, mezcla personajes y a veces escribe frases absurdas o fuera de tono. No hay una medida automática de calidad ni filtro de contenido.

Los datos de entrenamiento fueron generados por GPT-3.5/GPT-4 y traducidos por otro modelo (ver `INDEPENDENCIA.txt`).

## Sin probar

La instalación en un dispositivo, el tiempo real de «pensalo mejor» y del narrador en un teléfono, el consumo de memoria al cargar un segundo modelo, y la actualización sobre una0.72 (misma advertencia que en0.73).
