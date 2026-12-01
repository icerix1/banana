# Validación Banana0.75

69 suites host aprobadas sobre esta compilación (63 de etapa, con la nueva `Stage85HumanCheck`, y 6 generales). APK firmada con el mismo certificado, 46 MB (0.74: 67 MB). **Nada se ejecutó en emulador ni en dispositivo.**

## Lector 4 con preguntas humanas

Entrenamiento: 170 minutos de CPU desde Lector 3.2, 15.850 pasos; 55% de ejemplos con preguntas humanas (45% SQAC nativo, 55% SQuAD-es traducido) y 45% con los ejemplos de plantilla y charla de antes.

Medición con preguntas de SQAC que no se usaron para entrenar. Las de desarrollo se miraron durante el entrenamiento; las de prueba se midieron una sola vez al final.

| Elegir la oración correcta del párrafo | Lector 3.2 | Lector 4 | Lector 4 compacto |
|---|---|---|---|
| SQAC desarrollo, 292 preguntas (8,0 oraciones) | 39,0% | 56,2% | 56,5% |
| SQAC prueba, 289 preguntas (6,4 oraciones) | 38,8% | — | 55,7% |
| Plantillas, prueba difícil (150 preguntas, ~22 oraciones) | 78,0% | — | 79,3% |

Con el código de la app (`LectorHumanReport`, 289 de prueba): 164 correctas (56,7%). Con la seguridad de fábrica (0,7) responde 192 y acierta 118 (61%): en preguntas libres, cuatro de cada diez respuestas dadas con seguridad señalan otra oración. Juzgar todas las oraciones en vez de 10 no cambia nada acá (165).

Costo observado: el banco de charla muestra 13 respuestas ante 60 formas nuevas y 10 son la esperada (Lector 3.2: 11 de 12). 0 de 8 preguntas de conocimiento tomadas por charla, igual que antes.

## Dato exacto

Sobre la oración correcta, 289 preguntas de prueba: da un dato en 286, exacto en 53 (18,5%), F1 medio 0,37. Siempre literal por construcción. Las reglas anteriores (`brief`) dan 79 y aciertan 19. Por confianza del modelo: ≥0,3 → 61 dados, 25 exactos; ≥0,5 → 27 dados, 15 exactos, F1 0,79; ≥0,7 → 14 dados, 7 exactos. La app usa 0,5. El umbral se eligió mirando estas mismas preguntas, así que esos números son optimistas.

Un primer intento restringía la copia pieza por pieza y medía peor (7,7% exacto) por un desajuste entre cómo se parten las palabras dentro de la oración y sueltas; se corrigió restringiendo por palabras.

## Velocidad y tamaño

40 preguntas, JVM de PC de 4 núcleos: 4,37 s por pregunta con un hilo, 1,55 s con tres; mismas 22 correctas. Lector 17.482.542 → 3.770.666 bytes; narrador 9.204.526 → 1.936.170. Paridad Python↔Java comprobada sobre los pesos compactos en ambos modelos. La cuantización no acelera el cálculo en Java.

## Narrador 2

160 minutos en un hilo, 5.065 pasos. Pérdida en cuentos apartados 1,301 (Narrador 1: 1,291: no empeoró de forma apreciable); en diálogos apartados 4,93 → 1,75. Unos 40.000 pares de diálogo, pocos: el modelo los repasa muchas veces.

Borradores, 10 temas × 4 semillas: con 1 borrador el cuento usa todas las palabras pedidas en 10 de 40 (cobertura media 0,53); con 4, en 26 de 40 (0,80). Tiempo 0,38 s → 1,5 s.

Charla libre: no hay medida automática. Leídas a mano 24 respuestas a mensajes comunes, unas 11 vienen al caso. Responde en ~0,2 s en PC.

## Adaptadores

`LectorAdapterReport`, 10 artículos, 2 pasadas por bloque: método completo baja la pérdida en otras formulaciones 0,056 en promedio; adaptador de rango 4 a tasa 0,2 la baja 0,069; deriva en controles ≈ 0 en ambos; 10 de 10 bloques aceptados en ambos; 5,3 s y 5,2 s por bloque. No es más rápido. Son 10 artículos: la diferencia de ganancia puede ser ruido.

## Sin probar

Instalación y tiempos en un dispositivo; consumo de memoria con 2 a 4 hilos de lectura en un teléfono con poca RAM; actualización sobre una0.72 (misma advertencia que en0.73); calidad con preguntas de usuarios reales sobre páginas web (SQAC es Wikipedia y noticias).
