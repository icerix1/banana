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
