# Banana

## Banana Full Experimental con 12 IA para Android ARM64

El perfil predeterminado de **Banana Full Experimental** incluye los ocho modelos de chat de la tabla de abajo y cuatro especialistas. El límite de esta edición es de 5,5 GB. El instalador y todos los modelos vienen en la misma descarga.

1. Descargá el artefacto **Banana-Full-Experimental-12-modelos-ARM64** de GitHub Actions. Recomendamos unos 26 GB libres al empezar si conservás el ZIP durante la instalación.
2. Extraé el ZIP una sola vez. Dejá unos 15 GB libres en el almacenamiento interno para la instalación y sus archivos temporales. Instalá y abrí **Instalar-Banana.apk** en el teléfono.
3. Tocá **Elegir paquete e instalar**. Si Android lo pide, habilitá **Permitir desde esta fuente** para el asistente y volvé atrás. Seleccioná **Banana-Full-12.apks** entero. Mantené el asistente abierto y confirmá la instalación de Banana Full en Android.
4. Abrí **Banana Full**. Podés quitar el asistente, revocar su permiso de instalación y borrar los archivos descargados cuando hayas comprobado la instalación.

El asistente acepta únicamente las partes de su compilación y comprueba sus SHA-256 antes de confirmar la sesión de Android. Esta edición de prueba tiene su propio identificador, `com.bananalab.full12`. La edición previa y sus conversaciones quedan separadas. El archivo `LEEME.txt` también explica cómo instalar por USB.

Abrí **IA local** en el chat para usar las funciones nuevas.

- **Whisper Base Q5** transcribe el micrófono o un archivo de audio de hasta dos minutos. Podés editar el texto antes de enviarlo.
- **SmolVLM 256M** responde preguntas sobre una foto tomada con la cámara o elegida de la galería. Incluye su proyector visual.
- **Multilingual E5 Small INT8** busca notas por significado. El guardado automático es opcional y empieza apagado. Podés borrar la memoria local.
- **FunctionGemma 270M** selecciona una de tres herramientas locales para calcular, buscar recuerdos o listar las IA. No ejecuta órdenes arbitrarias.

Los especialistas funcionan sin descargar pesos al abrir la app. La búsqueda web y los servicios externos opcionales conservan sus requisitos de conexión. Los modelos Gemma están sujetos a las condiciones de Gemma y a las restricciones de uso de su sección 3.2, incluidas en la carpeta de licencias del paquete.

## Banana original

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


## Consejo de cinco IA (modo multimodelo)

En **Proyecto → Opciones → Modelo externo → Consejo de IA** se pueden activar GPT, DeepSeek, Mistral, Llama y Qwen de forma independiente. Cada uno necesita un endpoint HTTPS compatible con Chat Completions, el ID exacto del modelo disponible y, cuando el servidor lo exija, su propia clave API. GPT, DeepSeek y Mistral tienen una URL inicial editable; Llama y Qwen pueden conectarse a servidores compatibles propios o de terceros. No se descargan pesos ni se incluyen cuentas o claves.

- Las consultas generales llegan en paralelo a los proveedores activados. El modo consejo tiene prioridad sobre el modo externo individual cuando ambos están habilitados.
- Un modelo sintetizador configurable recibe la pregunta y las respuestas candidatas, compara sus aportes y redacta la respuesta final. Si el sintetizador elegido no respondió en la primera fase, se usa otro disponible.
- Si sólo responde un proveedor, se muestra su respuesta con una indicación de que no hubo síntesis; si la síntesis falla se conservan las alternativas individuales; si ninguno responde, se activa la ruta habitual de Banana. El comando explícito `modelo externo: …` permite probar el consejo sin ese último respaldo.
- El consejo hace hasta seis llamadas por consulta (cinco candidatas y una síntesis), con plazos de 55 segundos por fase. No hay garantía de que el consenso sea correcto ni de que las respuestas sean más rápidas. Se conservan el procesamiento local y los comandos específicos de Banana.
- La activación requiere al menos dos proveedores configurados. El mensaje se comparte con todos los activos y las respuestas candidatas con el sintetizador; el historial se comparte sólo si se activa esa opción. Claves cifradas con Android Keystore y no reutilizadas automáticamente al cambiar de servidor. No enviar información sensible a proveedores no confiables.
- Para desactivar por completo las consultas externas, desactivá tanto el consejo como el modelo individual.

Pruebas de orquestación con transporte simulado: `tests/ModelCouncilCheck.java` (requiere un classpath de Android y una implementación funcional de org.json para ejecutar en host). Comprueba cinco consultas y una síntesis, selección del sintetizador, historial opcional, fallos parciales, caída de síntesis y ausencia total de respuestas. Todavía no se ejecutaron estas pruebas ni se compiló o firmó una APK nueva.


## Perfiles anteriores de Banana Full para Android ARM64

El perfil ampliado incorpora ocho modelos en un paquete `.apks` de hasta 5 GB. El perfil compacto conserva los cuatro primeros y su tope de 2,5 GB. Los dos mantienen la selección manual y la ejecución de un modelo por vez. Hybrid conserva su catálogo Q4 independiente.

| Modelo | Cuantización | Uso sugerido |
| --- | --- | --- |
| DeepSeek R1 Distill 1.5B | IQ1_S | Razonamiento |
| Ministral 3 3B | IQ1_S | Redacción general |
| Llama 3.2 1B | IQ2_XXS | Conversación |
| Qwen3 1.7B | IQ1_S | Preguntas generales y síntesis |
| Qwen2.5 Coder 0.5B | Q4_K_M | Código |
| Gemma 3 270M IT | Q4_K_M | Clasificación y etiquetas |
| Qwen2.5 Math 1.5B | Q4_K_M | Problemas de matemática |
| SmolLM2 360M Instruct | Q4_K_M | Reescritura breve en inglés |

### Instalación

1. Descargá el artefacto de **Banana Full Experimental** y extraé el ZIP. Incluye el paquete, su SHA-256 y la lista de modelos con sus hashes.
2. Abrí `Banana-Full-Experimental.apks` como archivo ZIP64 y extraé su contenido en una carpeta vacía. Conservá `licenses/`, incluido el aviso y los términos de Gemma para la edición ampliada. La sección 3.2 y la política de usos prohibidos de Gemma rigen el uso y la redistribución de ese modelo.
3. Con Android Platform Tools y el teléfono autorizado por USB, ejecutá en esa carpeta `adb install-multiple base.apk config.banana_*.apk` en Bash. En PowerShell, usá `$partes = (Get-ChildItem config.banana_*.apk).FullName` y luego `adb install-multiple base.apk @partes`. Instalá todas las partes juntas. La firma de prueba se genera por compilación. Si ya tenés Banana con otra firma, guardá tus datos antes de considerar una desinstalación.
4. En **Proyecto → Opciones → Motores IA → Modelos offline** comprobá que estén todos incluidos. Dejá unos 1,3 GB libres después de instalar para reconstruir el modelo activo. Los pesos incluidos no requieren descargas posteriores. Para comprobar el funcionamiento, activá el modo avión, elegí cada modelo y probá `modelo offline: hola`. El encabezado informa qué modelo respondió si hubo que recurrir a otro.

### Conversación

El modo automático usa palabras clave para elegir una especialidad y recurre a los modelos disponibles si falla. Las herramientas de cálculo exacto conservan prioridad en el chat normal. Los modelos reciben hasta los últimos dos intercambios recortados de la conversación. **Contrastar** reúne dos borradores y prefiere otro modelo generalista para revisarlos. **Consejo** consulta a todos los disponibles, secuencialmente, y resume fragmentos de las respuestas. Ambos modos pueden tardar y equivocarse. La revisión es una segunda opinión local.

### Compilar y comprobar

La automatización `.github/workflows/banana-full-experimental.yml` usa `complete` por defecto. La opción `extended` conserva solo el chat con ocho modelos. La opción `compact` usa los cuatro originales y compresión XZ. En una copia limpia, ejecutá `python3 tools/full_experimental.py enable --extended` (omití `--extended` para la compacta) antes de compilar. Esta selección modifica únicamente el catálogo de esa copia. Usá la misma copia para `fetch`, `notices`, `build.sh` y `package_embedded_models.py --experimental`. Los modelos se verifican por SHA-256 antes de empaquetarlos. El perfil ampliado guarda las partes sin XZ para evitar esa descompresión en cada consulta. Los límites se aplican al archivo final, no al espacio de instalación.

La comprobación nativa genera texto en Linux con cada GGUF y el mismo puente JNI. No mide calidad, rendimiento ni compatibilidad en un teléfono real.

## Banana Hybrid: cuatro modelos GGUF offline (experimental)

Paquetes Q4_K_M de bartowski, con SHA-256 fijado en `OfflineModels.java`. No se distribuyen los pesos dentro de la APK ni se cobran por la descarga; cada modelo tiene su licencia propia, que debe consultarse antes de descargar o redistribuir. Tamaños publicados aproximados:

| Paquete | GB | Fuente |
| --- | ---: | --- |
| DeepSeek R1 Distill Qwen 1.5B | 1.12 | https://huggingface.co/bartowski/DeepSeek-R1-Distill-Qwen-1.5B-GGUF |
| Ministral 3 3B Instruct 2512 | 2.15 | https://huggingface.co/bartowski/mistralai_Ministral-3-3B-Instruct-2512-GGUF |
| Llama 3.2 1B Instruct | 0.808 | https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF |
| Qwen3 1.7B | 1.28 | https://huggingface.co/bartowski/Qwen_Qwen3-1.7B-GGUF |
| Total aproximado | 5.36 | |

En **Proyecto → Opciones → Motores IA → Modelos offline**, abrí el enlace de descarga/licencia de cada paquete. Descargá la variante Q4_K_M exacta indicada, seleccioná el archivo GGUF descargado mediante el selector de documentos y esperá a que se verifique. El importador comprueba cabecera GGUF, SHA-256, límite de tamaño y espacio libre; guarda los pesos en archivos privados de Banana. Podés eliminar la copia de Descargas después de importar. La importación duplica temporalmente el almacenamiento; reservá espacio adicional, aproximadamente 8 GB si se descarga e importa uno por vez.

El modo automático elige un modelo según reglas simples de texto y disponibilidad; se puede seleccionar un modelo específico o un consejo local que consulta secuencialmente a todos los instalados y sintetiza con Qwen u otro que haya respondido. Cada consulta libera modelo y contexto antes de cargar otro. Contexto 2048 tokens, CPU ARM64, hasta cuatro hilos, carga mmap, comprobación conservadora de RAM y límite nativo de tres minutos por inferencia. El consejo puede ser mucho más lento que el modo automático. El chequeo de RAM no garantiza que Android no termine el proceso.

Para probar sin activar el modo predeterminado: `modelo offline: hola`. Si activás la prioridad offline, los cálculos/herramientas exactas locales siguen teniendo prioridad; el chat usa GGUF y, si falla, intenta el Transformer original sin recurrir a APIs remotas. La ruta original (memoria, aprendizaje, escenas, etc.) se conserva y se abre mediante `herramientas banana: ...`; esa ruta y las tareas web preexistentes pueden usar internet. El chat GGUF usa un historial breve local, no reentrena estos pesos ni sustituye el sistema de aprendizaje previo. Para impedir cualquier tráfico de la app, desactivá también la investigación de fondo o usá modo avión. GPT-OSS 20B queda fuera de los cuatro paquetes móviles; requerirá otro perfil de memoria y plantilla de chat (referencia: https://huggingface.co/openai/gpt-oss-20b).

### Compilar el motor nativo

La referencia inicial fijada es llama.cpp **b7229** (commit 682e665...), también usada para la cuantización de Ministral del catálogo. La compilación requiere Linux/WSL con Android NDK r27c o compatible, CMake, y los requisitos existentes de `build.sh`.

```sh
git clone --depth 1 --branch b7229 https://github.com/ggml-org/llama.cpp.git
export LLAMA_CPP_DIR="$PWD/llama.cpp"
export NDK_DIR=/ruta/android-ndk-r27c
BUILD_OFFLINE_LLM=1 sh build.sh
```

Alternativamente, `sh tools/build_offline_llm.sh` genera `native/lib/arm64-v8a/libbananallm.so`; el empaquetado normal incluye las bibliotecas de esa carpeta. Sin ella el gestor indica que no hay motor nativo. La firma original sigue requiriendo `keys/`, que no se incluye en GitHub.

### Pendiente de validación

No se descargaron los GB de pesos en este entorno, no se compiló ni ejecutó la biblioteca JNI ni se generó APK. Es necesario comprobar que las cuatro plantillas de chat funcionan en b7229 y ajustar el formato de prompt/razonamiento si corresponde. Pruebas de dispositivo: instalar cada paquete, verificar una consulta por modelo en modo avión, probar el consejo de cuatro, medir memoria/temperatura/latencia, probar hash incorrecto, falta de espacio, cancelación y regresión del chat original. No publicar como versión estable hasta completar esas pruebas.


## Compresión sin pérdida de la APK

`BANANA_MAX_COMPRESSION=1` prueba varias configuraciones XZ para los paquetes sólidos ya existentes y conserva la menor; además exige Zopfli y compara su Deflate con zlib, conservando el resultado menor. `tools/verify_packed_assets.py` verifica SHA-256 de cada recurso recuperado mediante el formato de Packed.java; el recomprimidor verifica que todas las entradas del APK sean idénticas antes y después. No se cuantizan nuevamente ni se quitan los modelos, datos, código o herramientas.

`BANANA_TARGET_ABI=arm64-v8a` genera un instalador específico para Android ARM64, evitando las copias de bibliotecas de otras arquitecturas. El valor predeterminado `universal` conserva todas las ABI anteriores. GitHub Actions usa ARM64, Zopfli y compresión máxima para la APK de prueba. La compatibilidad con otras arquitecturas requiere la APK universal. Los cuatro GGUF descargables no se modifican y ocupan alrededor de 5,36 GB aparte. No se ha medido aún el tamaño final ni probado esta compilación en Android.


## Banana Neural Compression (BNC1) — laboratorio experimental

`tools/bnc.py` crea un archivo indexado reversible con bloques de 1 MiB y deduplicación SHA-256 entre todos los archivos del banco. Por bloque elige el menor entre datos crudos, zlib y XZ; `--experimental` añade XOR diferencial entre bytes adyacentes, separación de 16 carriles de bytes, transposición de matrices de 8×8 bits y codificación entrópica rANS de orden cero. No es un algoritmo consciente de los tensores GGUF ni una fusión de modelos; no presupone que los modelos compartan pesos. Cada bloque y archivo completo se verifica antes de publicar el archivo. No se sobrescriben los originales. El modo experimental es lento; un archivo BNC puede no ser menor que un GGUF ya cuantizado.

Preparar en PC Linux/WSL, con Python 3.9+ y suficiente espacio de trabajo:

```sh
python3 tools/bnc.py pack modelos.bnc modelo1.gguf modelo2.gguf modelo3.gguf modelo4.gguf --experimental
python3 tools/bnc.py verify modelos.bnc
mkdir recuperados
python3 tools/bnc.py unpack modelos.bnc recuperados
python3 -m unittest discover -s tests -p test_bnc.py -v
```

Usar los archivos exactos Q4_K_M del catálogo. En Android: Proyecto → Opciones → Motores IA → Modelos offline → Importar banco BNC verificado. El gestor comprueba los hashes conocidos de los modelos y todos sus bloques; rechaza modelos no catalogados, bancos sin ahorro y reemplazos que perderían modelos archivados. La importación requiere espacio para copiar el banco. Si se confirma el reemplazo, borra las copias GGUF coincidentes sólo después de verificar y registrar el banco; conservar los originales fuera de la app hasta validar el funcionamiento. Cada inferencia reconstruye un único GGUF temporal y verifica su SHA-256; lo elimina al terminar. Se requiere espacio temporal para el modelo activo (hasta unos 2,15 GB adicionales) y tiempo de descompresión. Los bloques compartidos permanecen hasta eliminar el banco completo; no hay mmap de datos comprimidos ni descompresión directa dentro del kernel. El motor no necesita cambios en la arquitectura del modelo.

El modo de atención Q8 opcional utiliza `type_k/type_v=GGML_TYPE_Q8_0` y Flash Attention de llama.cpp b7229; se intenta la configuración estándar si falla la creación del contexto. Está desactivado por defecto, no cambia los pesos y puede modificar las respuestas. No es TurboQuant y no se ha medido el ahorro en Android.

`tools/neural_quant_lab.py` permite ensayar cuantización adaptativa sobre originales F16/BF16/F32, con matriz de importancia, tipos de tensor configurables, comparación de tamaño, SHA-256 y logs de perplexity sobre un corpus de evaluación independiente. Requiere los binarios llama-quantize y llama-perplexity, pesos originales y datos locales. No instala candidatos ni acepta automáticamente pérdidas de calidad. Consultar `--help`. BitNet, destilación, pruning, factorización, ZipNN/DFloat11 y TurboQuant no están implementados; requieren investigación, datos o entrenamiento adicionales. Tampoco se ha integrado PAQ/CMIX.

Se comprobó localmente la lógica de transformaciones zlib/XZ con 96 round trips sintéticos y el algoritmo rANS en seis muestras sintéticas. Se agregaron pruebas completas de formato, corrupción y deduplicación a GitHub Actions; aún no se confirma su ejecución allí. Falta comprobar el lector Java, compilar JNI/APK y medir compresión y latencia con los cuatro pesos reales.


## Instalación automática de los modelos y distribución offline completa

El botón **Instalar todas las IA desde Banana** descarga únicamente los modelos que faltan, de las URLs del catálogo, usando HTTPS y el importador que comprueba GGUF y SHA-256. No requiere navegador, selector de archivos ni claves. Los datos se escriben directamente al directorio privado de la app. Requiere conexión inicial y espacio libre (5,36 GB de pesos más margen para la instalación completa). Se mantiene la pantalla encendida mientras trabaja; si se cancela o falla, se conservan los modelos completos ya verificados, pero el modelo parcial debe descargarse de nuevo. Mantener la pantalla abierta. Al finalizar se activa el modo offline.

Una APK ZIP32 convencional no puede contener los 5,36 GB completos de GGUF. Para una instalación sin ninguna descarga posterior, `tools/package_embedded_models.py` prepara opcionalmente un conjunto .apks con los cuatro modelos como splits de assets de 512 MiB, todos firmados con el mismo certificado que la APK base. Se ejecuta localmente con las cuatro descargas exactas y los requisitos de firma; no publica pesos en GitHub ni modifica sus licencias. Ejemplo (tras compilar una APK base con esta versión):

```sh
python3 tools/package_embedded_models.py --base out/BananaLab-Lite.apk --models /ruta/gguf --out Banana-Hybrid-full.apks --keystore /ruta/firma.p12 --alias ALIAS
```

Configurar `BANANA_SPLIT_KEYPASS`, `ANDROID_TOOLS` y `ANDROID_JAR` en el entorno; no subir las claves. Extraer el .apks en una carpeta vacía e instalar todos los APK juntos con `adb install-multiple base.apk config.banana_*.apk`. No es un APK único instalable con un toque mediante el instalador estándar. El lector reconoce los assets de modelos incorporados y verifica el SHA-256 al reconstruir temporalmente el modelo activo; necesita espacio adicional para ese GGUF y no crea una copia permanente. La distribución completa con splits y la descarga real en Android aún requieren validación. El build automático habitual sigue generando una APK pequeña con el instalador interno, no los GB de pesos. Revisar licencias antes de distribuir una versión con pesos.
