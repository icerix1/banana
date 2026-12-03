# Validación Banana0.82

75 suites host aprobadas (`Stage91CodeEyeCheck` ampliada). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

## Capturas enteras sin ningún error

Mismo procedimiento que en0.81 (`CodeEyeReport`, capturas sintéticas de un editor con 7 fragmentos de Java).

| Conjunto | 0.81 | 0.82 |
|---|---|---|
| 80 capturas, tipografías vistas al entrenar | 34 · 98,1% de letras · 697/891 líneas | 72 · 99,7% · 871/891 |
| 80 capturas, Source Code Pro y Ubuntu Mono (no vistas; usadas para decidir las mejoras) | 12 · 97,1% · 578/917 | 52 · 99,7% · 868/917 |
| 80 capturas, siete tipografías nuevas | — | 59 · 94,9% · 769/855 |
| 60 capturas, Roboto Mono y Cousine | — | 60 · 100% · 671/671 |

Las siete nuevas, una por una (capturas perfectas / capturas): Fira Mono 12/12, Oxygen Mono 11/11, PT Mono 11/11, Chivo Mono 10/12, Lekton 9/11, B612 Mono 6/12, Nova Mono 0/11 (66,6% de letras: su «i» se lee como «l»).

Qué tan limpio es cada número:
- Las dos primeras filas son las mismas imágenes que en0.81. La segunda guió el trabajo, así que es optimista.
- Las siete nuevas no se usaron para entrenar, pero mirando sus errores escribí dos reglas (paréntesis cuadrados y cero/O). Antes de esas reglas, con el modelo a medio entrenar, daban 44 de 80.
- Roboto Mono y Cousine no se miraron hasta la medición final. Son tipografías corrientes y Cousine es casi igual a Liberation Mono, que sí estaba en el entrenamiento: es el caso favorable, no el típico de un video cualquiera.

## Qué aportó cada cambio (tipografías vistas / no vistas de desarrollo, capturas perfectas de 80)

| Paso | Vistas | No vistas |
|---|---|---|
| 0.81 | 34 | 12 |
| No perder líneas, descartar marcas tenues, la red decide los espacios, nombres iguales | 59 | 26 |
| + tabla de secuencias con peso 0,1 | 66 | 24 |
| + reglas de números, acentos, «;» y «l» suelta | 66 | 26 |
| + tres lecturas por celda | 71 | 34 |
| + Ojo 2 (más ancho, 47 tipografías) y reglas de paréntesis, cero y una letra | 72 | 52 |

Probado y descartado: la tabla de secuencias con peso 0,3, 0,6 y 1,0 baja las capturas perfectas (44, 13 y 12 en vistas); cinco lecturas por celda no mejoran sobre tres.

Costo: 0,61–0,74 s por captura en la JVM de PC (0,14 s en0.81).

## Suite

`Stage91CodeEyeCheck` suma: preferencias de la tabla («Str»+«i», «;» al final), duda del ojo resuelta por la tabla y certeza no tocada; números con dígitos; acentos fuera y dentro de comentarios; «;» final salvo «case»; nombre de una letra; un nombre, una escritura (sin tocar otro nombre parecido); tipografía de paréntesis cuadrados leída como Java conservando arreglos, y corchetes intactos cuando hay paréntesis a la vista; líneas dudosas y llaves solas conservadas. Las tres capturas incluidas dan 8 errores en 1027 caracteres (32 en0.81).

Sin cambios respecto de0.81: no hay cuadros de videos reales ni editores con paneles; `CodeSight.image` y `CodeSight.video` no se ejecutaron en Android.
