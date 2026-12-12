# Banana

App Android (`com.bananalab.lite`) en Java, sin Gradle: conversa, lee lo guardado y mira imágenes con **modelos de lenguaje abiertos que corren en el teléfono** (Qwen 3.5, Gemma 4, Qwen 2.5 Coder, vía llama.cpp; se descargan una vez desde la app), crea escenas animadas en pixel art con modelos propios y tiene biblioteca de conocimiento y herramientas exactas. Versión de estas fuentes: **0.98** (modelos abiertos en el teléfono en lugar de los modelos propios de conversación y lectura; 0.97: ortografía completa con Hunspell y lector de código Python/JavaScript/C con Tree-sitter, en nativo; 0.96: relaciones entre palabras con el WordNet en castellano y ConceptNet; 0.95: estadística con Hipparchus, grafos con JGraphT, reglas lógicas con tuProlog, problemas con condiciones con Choco Solver; 0.94: álgebra simbólica con Rhino y Algebrite, números en letras, relectura de mensajes con errores de tipeo; 0.93: mejor elección de oraciones guardadas, .xlsx/.pptx/.ods/.odp, fechas en palabras, sumas nativas con Eigen; 0.92: preguntas pendientes buscadas en segundo plano y «novedades»; 0.91: busca en internet antes de responder con una oración sólo parecida de lo guardado; 0.90: misma app que 0.89 con el instalador comprimido de 60,9 a 46,5 MB; 0.89: datos sin conexión de Wikipedia y Wikidata, sinónimos, conjugador, Readability4J, compilador de Java 16; 0.88: herramientas locales exactas, diccionario y ortografía, jsoup y el modelo propio Lengua 1; 0.87: APK de 25,7 MB en vez de 50,3: los archivos de versiones viejas que la app ya no abría están en `model-source/legacy-assets/`; 0.86 suma tres bibliotecas publicadas que no son modelos —JavaParser, Snowball y D8— y una lista fija de bibliotecas de Maven Central para ejecutar ejemplos; lee EPUB, .docx y .odt; la escucha queda apagada salvo pedido; ver `LEEME.txt`. Incluye la advertencia de 0.73 sobre instalar encima de una 0.72).

- `LEEME.txt`: guía de uso. `ARQUITECTURA.md`: mapa técnico. `VALIDACION-*.md`: pruebas por versión.
- `src/`: código Java. `assets/`: modelos y recursos. `native/`: código nativo (`llm.cpp` es el puente con llama.cpp). `model-source/`: scripts y registros de entrenamiento de los modelos propios, incluidos los que ya no se usan (`model-source/lector/` para el lector, `model-source/narrador/` para el narrador, `model-source/lengua/` para Lengua 1 y las listas de palabras, `model-source/saber/` para los datos sin conexión, `model-source/ojo/` para el lector de código en imágenes).
- `dist/Banana-0.97-Android.apk`: última APK firmada por el proyecto. La 0.98 todavía no tiene APK en `dist/`: hay que compilarla con la clave propia (ver abajo). `dist/Banana-0.66-Android.apk`: APK original 0.66.

## Compilar

Requiere Android Build Tools 35.0.0, `android.jar` de API 35, Eclipse ECJ 3.38.0, Java y Python 3:

```sh
ANDROID_TOOLS=/ruta/build-tools ANDROID_JAR=/ruta/android.jar ECJ_JAR=/ruta/ecj-3.38.0.jar sh build.sh
```

Los tres archivos de bibliotecas de `assets/java-tools` (`javaparser.jar`, `words.jar`, `d8.jar`) ya vienen armados. Para rehacerlos: `LIBS_DIR=/carpeta/con/los/tres/jar/publicados LIBS_JVM_OUT=/ruta/sdk/libs python3 tools/libs_dex.py` (verifica el SHA-256 de cada uno; las direcciones están en el script). Las pruebas host necesitan esas copias para la JVM en `sdk/libs/`; con los archivos de `ExampleLibs` en `sdk/mvn/`, `Stage93LibrariesCheck` prueba además la cadena con una biblioteca real.

La carpeta `keys/` (clave de firma `release.p12` y su contraseña) **no está en el repositorio** a propósito. Hay que copiarla localmente antes de compilar para que la APK conserve la firma original.

## Modelos de lenguaje y biblioteca nativa

Los modelos no están en el repositorio ni en la APK: la app los descarga de Hugging Face y verifica su SHA-256 (lista en `src/com/bananalab/lite/Modelos.java`). `native/lib/*/libbananallm*.so` ya vienen compiladas; para rehacerlas hace falta el NDK r27c, cmake, ninja y llama.cpp en el commit `5b65817405ba90eb27bc3cea37b6ac96aa0f84a1`:

```sh
NDK_DIR=/ruta/android-ndk-r27c LLAMA_DIR=/ruta/llama.cpp sh tools/native_build.sh
```
