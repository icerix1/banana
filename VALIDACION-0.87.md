# Validación Banana0.87

77 suites host aprobadas (las mismas de 0.86; `Stage38ModelsCheck` lee ahora su archivo antiguo desde `model-source/legacy-assets`). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

## Tamaño medido

| | 0.86 | 0.87 |
|---|---|---|
| APK | 50,27 MB | 25,66 MB |
| assets sin uso (pixels2, chat32, chat33, fondos y pesos viejos) | 20,9 MB | 0 |
| assets/java-tools | 11,8 MB | 8,07 MB |
| android-api.jar | 4,69 | 2,59 |
| d8.jar | 2,63 | 1,70 |
| app-api.jar | 1,11 | 0,88 |
| boot.jar | 0,94 | 0,51 |

## Qué se comprobó en la PC

- Ningún literal del código alcanza los archivos movidos; las 77 suites pasan sin ellos en assets.
- El compilador dentro de la app (suites de Java en el dispositivo) lee android-api.jar, app-api.jar y boot.jar en su forma nueva.
- El D8 reducido da el mismo dex que el completo para el ejemplo comparado y convierte los doce jars de la lista de Maven (de 3 KB a 2,0 MB de dex).

## Qué no se comprobó

- Nada en Android: carga del d8.jar reducido en ART, extracción de la copia de 13,7 MB de android-api, espacio en teléfonos con poco almacenamiento.
- `Stage31Check`, `Stage32Check` y `Stage35ModelsCheck` son pruebas viejas fuera de la lista de validación; no se usaron como evidencia.

## Qué no se hizo

Sin pérdida de calidad: no se recomprimieron imágenes, no se cuantizaron modelos, no se recortó la API de Android.
