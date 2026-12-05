# Validación Banana0.93

84 suites host aprobadas (las 82 de 0.92 más `Stage99FastCheck`, 37 comprobaciones, y `Stage100ReadMoreCheck`, 28; `Stage98` sube a 24). APK firmada con el mismo certificado. **No se ejecutó en emulador de Android ni en dispositivo.**

## Código nativo

| qué | cómo se probó | resultado |
|---|---|---|
| Núcleo numérico (`native/kernel.h`, axpy de Eigen) en ARM64 y ARM32 | ejecutable estático del NDK (`native/kernel_test.cpp`) corrido con `qemu-aarch64` y `qemu-arm`: 17 largos × 4 desalineaciones, 38.592 números contra código escalar | diferencia máxima 0; no escribe fuera del final |
| Ídem x86_64 y x86 | mismo ejecutable, nativo | diferencia máxima 0 |
| Puente JNI (`native/fast.cpp`) | compilado para la PC y cargado en la JVM por `Stage99FastCheck` | 7.643 sumas iguales a las de Java en 9 formas; formas erróneas y `null` devuelven código de error sin tocar la salida |
| Modelo completo (Lengua 1, 16 tokens) con y sin nativo | misma prueba | misma predicción; diferencia máxima de salida < 0,001 |
| Tiempo en la PC (x86_64, HotSpot) | misma prueba, una medición | Java 38 ms, nativo 15 ms |
| Las cuatro `.so` de la APK | cabecera ELF, símbolo exportado, bytes iguales a los del repositorio | correcto; 3,6–5,6 KB cada una |

**No probado**: la carga de la `.so` por Android (`System.loadLibrary`), el puente JNI sobre ART, y la velocidad en un teléfono. Si la carga o la autoprueba fallan, `Fast.ready` queda en falso y corre el bucle Java de siempre.

## Lo demás

- `ReadingKnowledge`: «¿Dónde murió Tomás Rivel?» → «Murió en 1923 en Tindal.»; «¿Qué estudió Rivel?» → la oración de Belorado; «¿Quién fue el presidente de Quirema?» ya no devuelve la oración del ingeniero como respuesta exacta. Las suites anteriores de lectura siguen pasando sin cambios.
- `.pptx` (orden numérico de diapositivas, entidades), `.xlsx` (textos compartidos, en línea, números, lógicos, resultado de fórmulas, celdas vacías, dos hojas con nombre, hoja vacía avisada), `.ods` nombrada como planilla, Word como antes.
- 18 preguntas de fecha con reloj fijo (sábado 5/12/2026) y 4 frases que no son preguntas de fecha.
