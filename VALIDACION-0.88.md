# Validación Banana0.88

79 suites host aprobadas (las 77 de 0.87 más `Stage94ToolsCheck` y `Stage95LenguaCheck`). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

## Medido en la PC

| | resultado |
|---|---|
| APK | 31,52 MB (0.87: 25,66) |
| Lengua 1, pérdida en texto apartado (float → compacto) | frases 1,975 → 1,975 · libros 3,771 → 3,771 · wiki 3,347 → 3,348 · definir 2,634 → 2,636 |
| 150 oraciones apartadas de Tatoeba, bits por letra | Lengua 1: 1,119 (igual en Python y Java) · Narrador 2: 2,620 |
| Frase que usa la palabra pedida, 12 palabras comunes | 12 de 12 (la prueba exige 10) |
| Cortador nuevo, piezas por palabra (nuevo / el del lector) | frases 1,532 / 1,759 · libros 1,683 / 1,786 · Wikipedia 1,787 / 1,719 (peor) |
| Entrenamiento con 1 y 4 hilos (PC de 4 núcleos) | chat34 10 pasos 750 → 378 ms; lector 3 pasos 761 → 393 ms; pesos idénticos bit a bit |
| Página de prueba con entidades antiguas, texto oculto y enlaces sin comillas | jsoup lee todo; el lector propio deja 14 entidades sin traducir (queda como respaldo) |

## Qué se comprobó

- Calculadora: paréntesis, potencias, raíz, porcentaje, palabras, coma decimal; no toma fechas ni teléfonos.
- Fechas con reloj fijo, unidades, diccionario y ortografía leídos de los archivos de assets.
- Las herramientas entran antes de la búsqueda web y no pisan respuestas del proyecto («qué significa mientras» sigue siendo la del proyecto).
- Paridad Python↔Java de Lengua 1 (24 piezas y bits por letra); misma semilla, misma frase; sin el modelo, el chat sigue por sus otros caminos.
- Borradores en paralelo iguales a los escritos de a uno.

## Calidad de Lengua 1, sin adornos

Oraciones cortas con forma correcta y a menudo sin sentido: «No quiero correr.», «¿Has tenido un paraguas de elefante?», «El profesor de historia es una amistad.». Las definiciones que inventa están mal casi siempre; por eso la app no usa esa tarea y responde definiciones sólo desde el diccionario. Los textos de entrenamiento no se filtraron por contenido.

## Qué no se comprobó

- Nada en Android: carga de page.jar con DexClassLoader, memoria al cargar el diccionario (6,8 MB de texto) y la ortografía, comportamiento y ganancia de los hilos en un teléfono, tiempo de una frase de Lengua 1.
- La ganancia de los borradores en paralelo no se midió por separado (4 borradores de cuento: 751 ms con 3 hilos).
- Ortografía: sólo palabras inexistentes; errores de palabra válida en lugar equivocado no se detectan.

## Qué no se hizo

- SQLite FTS: ya estaba (`NotebookSQLite`, FTS4). Reparto en hilos del lector: ya estaba. Biblioteca de fórmulas externa: no se usó, la calculadora es propia. GPU: no, por pedido.
