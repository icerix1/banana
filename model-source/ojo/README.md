# Ojo 1: lector de código en imágenes

Red convolucional propia, inicio aleatorio, que reconoce un carácter por celda de una grilla de texto monoespaciado mirando la celda y sus dos vecinas (ventana de 48×24). La usa `CodeEye.java`.

- `ojo_data.py`: dibuja líneas de código con PIL (tipografía, tamaño, interlineado, tema de colores, reescalado, desenfoque, JPEG y ruido al azar) y recorta las celdas con la misma aritmética que `CodeEye.cell` y `CodeEye.band`.
- `train_ojo.py`: entrena generando datos nuevos en cada ronda; deja `ojo1.bin`, `parity.json` (64 celdas y la clase que elige, para `Stage91CodeEyeCheck`) y `model-card.json`.
- `make_screens.py`: capturas sintéticas de un editor para medir de punta a punta con `test/CodeEyeReport.java`.

```sh
# tipografías: archivos .ttf monoespaciados de github.com/google/fonts (ofl/, apache/, ufl/) en una carpeta, más las del sistema
python train_ojo.py tipografias/ fuentes_java/ salida/ 55 2
python make_screens.py tipografias/ fuentes_java/ capturas/ 80 11
java … com.bananalab.lite.CodeEyeReport salida/ojo1.bin capturas/ informe.json
```

Corrida incluida (`training-log.txt`, `model-card.json`): 55 minutos de CPU, 8,96 millones de celdas, 25 archivos de tipografía; Source Code Pro y Ubuntu Mono apartadas. Por celda: 96,8% en tipografías vistas y 94,8% en las apartadas. De punta a punta, con grilla estimada y corrección por palabras: 97,1% de caracteres en 80 capturas con las tipografías apartadas y 98,1% con las vistas.

Tres corridas anteriores se descartaron y explican el diseño: con la celda sola confundía mayúsculas y minúsculas de igual forma (82% de punta a punta); con ventana de tres celdas pero normalizando el contraste por línea entera leía mal las palabras de color tenue; y el código compacto de Banana como único texto no enseñaba llaves solas en una línea.

## Ojo 2 (0.82)

`train_ojo.py` entrena ahora la red ancha (12/24/48 canales, 128 unidades, 137 288 parámetros) y escribe el formato con tamaños en la cabecera. Corrida incluida: 80 minutos, 9,6 millones de celdas, 47 archivos de tipografía; 97,0% por celda tanto en tipografías vistas como en las dos apartadas. `training-log.txt` y `model-card.json` son los de esta corrida (los de Ojo 1 quedaron en el historial de git).

`make_grams.py carpeta_java salida.txt 3` produce la tabla de secuencias que usa `CodeGrams.java`.

Capturas enteras sin error con `CodeEyeReport` (lecturas triples, tabla con peso 0,1 y reglas de `CodeWords`): 72/80 en tipografías vistas, 52/80 en las apartadas, 59/80 en siete nuevas, 60/60 en Roboto Mono y Cousine. Detalle en `test/resources/ojo2-report.json`.

## Ventanas de editor (0.83)

`make_frames.py tipografias/ salida/ 70 5` dibuja cuadros de 1280×720 con barra de título, pestañas, panel lateral, barra de estado y a veces un recuadro de cámara. Con `CodeEye.region`: 56 de 70 cuadros sin error (antes 4, y 40 sin grilla). El modelo no cambió.
