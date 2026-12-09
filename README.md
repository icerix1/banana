# Banana

App Android (`com.bananalab.lite`) en Java puro: chat con Transformer propio, creación de escenas animadas, biblioteca de conocimiento y entrenamiento en el dispositivo. Versión de estas fuentes: **0.97** (ortografía completa con Hunspell y lector de código Python/JavaScript/C con Tree-sitter, en nativo; 0.96: relaciones entre palabras con el WordNet en castellano y ConceptNet; 0.95: estadística con Hipparchus, grafos con JGraphT, reglas lógicas con tuProlog, problemas con condiciones con Choco Solver; 0.94: álgebra simbólica con Rhino y Algebrite, números en letras, relectura de mensajes con errores de tipeo; 0.93: mejor elección de oraciones guardadas, .xlsx/.pptx/.ods/.odp, fechas en palabras, sumas nativas con Eigen; 0.92: preguntas pendientes buscadas en segundo plano y «novedades»; 0.91: busca en internet antes de responder con una oración sólo parecida de lo guardado; 0.90: misma app que 0.89 con el instalador comprimido de 60,9 a 46,5 MB; 0.89: datos sin conexión de Wikipedia y Wikidata, sinónimos, conjugador, Readability4J, compilador de Java 16; 0.88: herramientas locales exactas, diccionario y ortografía, jsoup y el modelo propio Lengua 1; 0.87: APK de 25,7 MB en vez de 50,3: los archivos de versiones viejas que la app ya no abría están en `model-source/legacy-assets/`; 0.86 suma tres bibliotecas publicadas que no son modelos —JavaParser, Snowball y D8— y una lista fija de bibliotecas de Maven Central para ejecutar ejemplos; lee EPUB, .docx y .odt; la escucha queda apagada salvo pedido; ver `LEEME.txt`. Incluye la advertencia de 0.73 sobre instalar encima de una 0.72).

- `LEEME.txt`: guía de uso. `ARQUITECTURA.md`: mapa técnico. `VALIDACION-*.md`: pruebas por versión.
- `src/`: código Java. `assets/`: modelos y recursos. `model-source/`: scripts y registros de entrenamiento (`model-source/lector/` para el lector, `model-source/narrador/` para el narrador, `model-source/lengua/` para Lengua 1 y las listas de palabras, `model-source/saber/` para los datos sin conexión, `model-source/ojo/` para el lector de código en imágenes).
- `dist/Banana-0.97-Android.apk`: APK de esta versión. `dist/Banana-0.66-Android.apk`: APK original 0.66.

## Compilar

Requiere Android Build Tools 35.0.0, `android.jar` de API 35, Eclipse ECJ 3.38.0, Java y Python 3:

```sh
ANDROID_TOOLS=/ruta/build-tools ANDROID_JAR=/ruta/android.jar ECJ_JAR=/ruta/ecj-3.38.0.jar sh build.sh
```

Los tres archivos de bibliotecas de `assets/java-tools` (`javaparser.jar`, `words.jar`, `d8.jar`) ya vienen armados. Para rehacerlos: `LIBS_DIR=/carpeta/con/los/tres/jar/publicados LIBS_JVM_OUT=/ruta/sdk/libs python3 tools/libs_dex.py` (verifica el SHA-256 de cada uno; las direcciones están en el script). Las pruebas host necesitan esas copias para la JVM en `sdk/libs/`; con los archivos de `ExampleLibs` en `sdk/mvn/`, `Stage93LibrariesCheck` prueba además la cadena con una biblioteca real.

La carpeta `keys/` (clave de firma `release.p12` y su contraseña) **no está en el repositorio** a propósito. Hay que copiarla localmente antes de compilar para que la APK conserve la firma original.


## Modelo externo (rama de desarrollo)

En **Proyecto → Opciones → Modelo externo**, activá el servicio y escribí la URL HTTPS completa del endpoint compatible con Chat Completions (por ejemplo, `https://api.openai.com/v1/chat/completions`), el identificador exacto del modelo ofrecido por tu proveedor y, si corresponde, una clave API. No se incluye ninguna clave ni cuenta. Se admite un servidor propio compatible por HTTPS, sin redirecciones. Las APIs que sólo exponen otros formatos no son compatibles directamente.

El modelo remoto se usa para conversación general después de las funciones locales específicas. Si falla, Banana recurre a su ruta habitual. Las órdenes de proyecto, las herramientas exactas, el cuaderno y la búsqueda explícita conservan su tratamiento local existente. Para probar el modelo sin esa selección, escribí `modelo externo: explicame qué es la gravedad`. Esta orden informa los fallos sin sustituir la respuesta por una local.

La configuración está desactivada inicialmente. La clave se guarda cifrada mediante Android Keystore; al cambiar la URL, una clave anterior no se reutiliza salvo que se vuelva a introducir. Sólo se envía el texto de la consulta y, si se autoriza, hasta seis pares de mensajes anteriores; no se adjuntan archivos ni se permite al modelo ejecutar código o acciones en el teléfono. El proveedor puede cobrar por uso y conservar el contenido. No se instala ni entrena el modelo remoto.

### Verificación pendiente en Android

- Compilar con los requisitos del proyecto y una clave de firma válida.
- Confirmar que con el modo desactivado el chat y los comandos locales funcionan como antes.
- Configurar un endpoint real y comprobar la orden `modelo externo: hola`.
- Probar historial activado/desactivado, clave errónea, pérdida de conexión, cambio de servidor, borrado de la clave y fallback.
- Confirmar que las órdenes de creación, cálculos exactos y búsquedas explícitas siguen funcionando.
