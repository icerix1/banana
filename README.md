# Banana

App Android (`com.bananalab.lite`) en Java puro: chat con Transformer propio, creación de escenas animadas, biblioteca de conocimiento y entrenamiento en el dispositivo. Versión de estas fuentes: **0.83** («mirá conmigo»: lee el código de un video mirando la pantalla mientras se reproduce; lee videos de enlaces directos; encuentra la zona de código dentro de una ventana de editor; lectura 3 veces más rápida; ver `LEEME.txt`. Incluye la advertencia de 0.73 sobre instalar encima de una 0.72).

- `LEEME.txt`: guía de uso. `ARQUITECTURA.md`: mapa técnico. `VALIDACION-*.md`: pruebas por versión.
- `src/`: código Java. `assets/`: modelos y recursos. `model-source/`: scripts y registros de entrenamiento (`model-source/lector/` para el lector, `model-source/narrador/` para el narrador, `model-source/ojo/` para el lector de código en imágenes).
- `dist/Banana-0.83-Android.apk`: APK de esta versión. `dist/Banana-0.66-Android.apk`: APK original 0.66.

## Compilar

Requiere Android Build Tools 35.0.0, `android.jar` de API 35, Eclipse ECJ 3.38.0, Java y Python 3:

```sh
ANDROID_TOOLS=/ruta/build-tools ANDROID_JAR=/ruta/android.jar ECJ_JAR=/ruta/ecj-3.38.0.jar sh build.sh
```

La carpeta `keys/` (clave de firma `release.p12` y su contraseña) **no está en el repositorio** a propósito. Hay que copiarla localmente antes de compilar para que la APK conserve la firma original.
