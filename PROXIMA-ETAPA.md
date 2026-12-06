# Mejoras propuestas después de0.69

Estado tras 0.97: Hunspell 1.7.2 (es_AR + es_ES) y Tree-sitter 0.24.7 (Python, JavaScript, C) en nativo; con esto queda hecha toda la lista de bibliotecas pedida salvo QuickJS (reserva, sólo si Rhino resulta lento en un teléfono). Pendiente real: probar en un Android (carga de las .so, tiempo de abrir los dos diccionarios, memoria). Ideas sin hacer: sumar gramáticas (Java, HTML, Bash) a ~0,4 MB cada una; usar el árbol de Tree-sitter para explicar qué hace cada función; ordenar las propuestas de Hunspell con la frecuencia de la lista. Estado tras 0.96: WordNet en castellano (OMW 1.4 / MCR 3.0, 32.611 significados) y ConceptNet 5.7 es (casi sólo RelatedTo). Cobertura floja en palabras comunes; mejoraría con el MCR completo (adimen.si.ehu.es no respondió) o con las alineaciones de Wikcionario de OMW (wn-wikt, no accesible). Idea sin hacer: usar los enlaces para que el lector de textos entienda que «perro» responde a una pregunta sobre «animal». Faltan de la lista: Hunspell y Tree-sitter. Estado tras0.95: estadística (Hipparchus), grafos (JGraphT), reglas (tuProlog) y restricciones (Choco) con puentes propios. Sin probar en Android (las cuatro piden API 24). Faltan de la lista del dueño: datos de ConceptNet y WordNet en castellano, Hunspell, Tree-sitter; QuickJS sólo si Rhino resulta lento. Mejoras posibles: reglas en castellano corriente para tuProlog, guardar una base de reglas entre mensajes, grafos con nombres con espacios, más distribuciones (t, chi cuadrado). Estado tras0.94: álgebra con Rhino + Algebrite (reemplaza a Symja), números en letras y relectura con errores de tipeo. Sin probar en Android: carga de Rhino con DexClassLoader, tiempo de la primera cuenta, memoria. Siguen de la lista pedida por el dueño: datos de ConceptNet y WordNet en castellano, tuProlog, Hipparchus, JGraphT, Choco Solver, Hunspell, Tree-sitter; QuickJS sólo si Rhino resulta lento en el teléfono. Faltan en álgebra: límites, sistemas de ecuaciones, pasos intermedios. Estado tras0.93: sumas nativas (Eigen) con respaldo en Java, sin medir en teléfono; falta pasar a nativo la atención (productos punto por posición) si la medición real lo justifica. Pendientes que esperan decisión: Symja (GPL-3, >10 MB), Tree-sitter (para qué), búsqueda por significado (experimento con vectores del lector). Descartado por el dueño (5/12/2026): entrenar un modelo propio más grande en la PC; no retomarlo salvo que lo pida. Estado tras0.92: la tarea de fondo busca las preguntas que quedaron sin responder y avisa («novedades»). Sin probar en Android real (JobScheduler, Doze, ahorro de batería de cada marca). Estado tras0.91: la oración elegida sólo por el lector ya no tapa a las herramientas ni a la búsqueda en internet. Pendiente parecido: la respuesta por coincidencia de palabras (`ReadingKnowledge.answer`) también elige a veces una oración que no contesta («¿Dónde murió Tomás Rivel?» → «fue un ingeniero…»). Estado tras0.90: misma app que 0.89 con el instalador en 46,5 MB (Packed + Saber en trozos; ver ARQUITECTURA). Para bajar más sin sacar nada haría falta un compresor de texto más fuerte que XZ (PPMd no tiene versión Java lista) o trozos de Wikipedia más grandes (−0,65 MB a 8 MiB, doble de memoria). Estado tras0.89: Saber (200.000 comienzos de Wikipedia + tablas de Wikidata, sin conexión), sinónimos/antónimos/inglés, conjugador por reglas, Readability4J, ECJ 3.26 para Java 16 y XZ. APK de 60,9 MB. Pendiente: probar en Android (carga de xz.jar, page.jar con Kotlin, compiler16.jar; copia de 26 MB a filesDir; tiempo de búsqueda); artículos enteros o más artículos; datos de personas en tabla; antónimos de otra fuente; que el Lector elija la oración que responde dentro del comienzo de Wikipedia; ortografía por contexto; «sealed» y Java 17+ (pide un ECJ que ya no corre como Java 8).
Estado tras0.88: calculadora de expresiones, fechas, unidades, diccionario (Wikcionario) y ortografía (LibreOffice) locales; jsoup para páginas; Lengua 1 (modelo propio con texto humano, 150 min de CPU) para frases de ejemplo; entrenamiento y borradores en varios núcleos. Pendiente: probar en Android (carga de page.jar, memoria del diccionario, hilos); Lengua 1 escribe con forma correcta pero poco sentido: más horas de entrenamiento o más texto conversacional humano antes de darle más tareas; ortografía por contexto (haber/a ver) no existe; la tarea «definir» del modelo no se usa.
Estado tras0.87: APK de 25,7 MB (assets sin uso movidos a model-source/legacy-assets, jars de herramientas sin compresión interna, D8 reducido con R8). Lo que queda grande: java-tools 8,1 MB, pixel-v2 3,5, lector3 3,4, chat34 3,1. Posibles pasos siguientes, no hechos: recortar android-api a los paquetes más usados, guardar pesos en 16 bits donde no se entrena, bajar D8 a pedido en vez de llevarlo. Pendiente: probar en Android.

Estado tras0.86: JavaParser, Snowball y D8 integrados por reflexión con respaldo al camino anterior; lista fija de bibliotecas de Maven Central para ejemplos; EPUB/.docx/.odt; escucha apagada salvo pedido. Pendiente: ejecutar en Android la carga de los tres jars (DexClassLoader), D8 dentro de ART y el paso del dex por descriptor al proceso aislado; reindexar la biblioteca de lecturas con raíces de palabras (hoy rompe 10 suites porque el índice en disco usa las formas anteriores); un compilador de Java más nuevo que ECJ 4.6.1 para switch con flechas e instanceof con patrón; recursos internos de las bibliotecas en el proceso aislado.

Estado tras0.85: código y habla de un video unidos por tiempo. Sigue pendiente, antes que nada, una prueba real de «mirá conmigo» (0.83–0.85 no se ejecutaron en Android).

Estado tras0.84: escucha por micrófono con el reconocedor del sistema dentro de «mirá conmigo», sin ejecutar en Android. Pendiente: prueba real; audio interno (AudioPlaybackCapture + EXTRA_AUDIO_SOURCE, Android 13+) si la app de video lo permite.

Estado tras0.83: zona de código en ventanas de editor (4 → 56 de 70 cuadros sintéticos), «mirá conmigo» por captura de pantalla y video por dirección, sin ejecutar en Android. Lo primero que hace falta es el resultado de una prueba real de WatchService; después, cuadros de videos reales para medir.

Estado tras0.82: capturas enteras sin error 72/80 (tipografías vistas), 52/80 (no vistas de desarrollo), 59/80 (siete nuevas), 60/60 (Roboto Mono y Cousine). Falta lo mismo que en0.81: cuadros de videos reales, editores con barras y paneles, ligaduras, y usar el compilador para elegir entre candidatos.

Estado tras0.81: videos por subtítulos/transcripción, página de YouTube y lectura de código en imágenes (97% de caracteres en capturas sintéticas con tipografías no vistas; 63% de líneas exactas). Falta: medir con cuadros de videos reales, más tipografías (Consolas, Menlo, Monaco no son libres), votar entre cuadros de un mismo video, corregir con el compilador, y recibir imágenes compartidas desde otras apps.

Estado tras0.80: recorrido máximo y clases compañeras entre ejemplos. Pendiente si se quiere: bibliotecas de terceros (descargar jar, verificar, convertir a dex y usarlas sólo en el proceso aislado), y guardar la cola de recorridos muy grandes fuera de las preferencias.

Estado tras0.79: habilidades aprendidas de páginas ejecutadas en proceso aislado e invención por búsqueda de cadenas. Sin probar en Android: SandboxService, SandboxBuild y el corte por tiempo. Posibles pasos: piezas de dos entradas, escribir como clase las invenciones con piezas aprendidas, comprobar habilidades contra los ejemplos de uso que traiga la propia página.

Estado tras0.78: autoprogramación acotada (biblioteca de funciones, pedidos anotados, propuestas con aprobación). Falta: que una clase aprobada pueda usarse desde el chat, correr los casos de prueba en el dispositivo, más ajustes de interfaz por palabras, y comprobar en un teléfono el compilado y la aprobación.

Estado tras0.77: primer informe de uso real («¿cómo estás?» respondido desde la biblioteca; saludos repetidos), corregido. Es probable que haya más mensajes de charla mal enrutados que sólo aparecerán con uso.

Estado tras0.76: más datos humanos, preguntas sin respuesta, dato con «ninguno», charla con subtítulos y más formas de charla fija no mejoraron (ver VALIDACION-0.76.md); sólo se subió el nivel de seguridad de fábrica a 0,8. El lector de 4,3 M de parámetros parece en su techo (56–58% en preguntas humanas). Siguiente paso útil: modelo más grande con GPU, o datos de uso real en un dispositivo.

Estado tras0.75: el lector aprendió con preguntas humanas (39% → 56% en preguntas apartadas); el dato exacto quedó flojo (18%) y sólo se muestra cuando está seguro; juicio en paralelo, pesos compactos, borradores y adaptadores hechos; la charla libre funciona a medias. Lo que más falta: más preguntas humanas o un modelo más grande (pide GPU), y probar en un dispositivo real.

Estado tras0.74: probados tres métodos de la literatura. Estudiar antes de responder y la memoria de vecinos no cambiaron ninguna respuesta en 40 preguntas difíciles; quedaron como comando a pedido y como memoria de calificaciones. El narrador escribe cuentos simples con texto de entrenamiento generado por otra IA. Lo que sigue sin hacerse es lo de siempre: GPU y probar en un dispositivo real.

Estado tras0.71.3: la app usa las calificaciones del usuario para ajustar su umbral, estudiar y aprender formas de hablar. Todo depende ahora de datos de uso real, que no existen: ninguna versión corrió en un dispositivo.

Estado tras0.71.2: hechos seguimiento de la conversación, respuesta corta, pregunta ante dos respuestas, charla por selección (cobertura baja ante formas nuevas), examen con preguntas del usuario, búsqueda de ejemplos, motivos del compilador y autoprueba previa a instalar. La búsqueda por significado barata no ayudó. Pendiente: GPU, y sobre todo probar en el dispositivo.

Estado tras0.71.1: hechas las preguntas de dos pasos (forma fija), la detección de contradicciones entre definiciones y la biblioteca de 4096 documentos con limpieza a pedido. Se probó un modelo de 8 capas y no mejoró. Con este cómputo, el próximo salto de comprensión no saldrá de entrenar más acá sino de medir y corregir con uso real en la tablet.

Estado tras0.71: el lector cambió a un selector de oraciones que acierta mucho más (ver VALIDACION-0.71.md), con lo que los puntos 1, 2 y 4 quedan atendidos por otro camino; hechos además exploración de internet por tema, autoestudio y preguntas escritas por el modelo (punto 15, en versión simple). Siguen pendientes los puntos 3, 5, 6, 9, 12, 14, 16 a 22.

Estado tras0.70: hechos el 7 y el 8 (recorrido en segundo plano y reanudable), el 10 sólo para PDF por enlace, y la tendencia del examen para el 13. Los puntos 1, 2, 4 y 5 se intentaron con un Lector 2 que no resultó mejor y no se adoptó (ver VALIDACION-0.70.md). El resto sigue pendiente.

Lista de trabajo pendiente, ordenada por cuánto aportaría. Nada de esto está hecho. Los números de partida salen de VALIDACION-0.69.md.

## Primero: comprobar0.69 en la tablet
El entrenamiento del lector, el examen propio, el crecimiento, el banco de ejemplos y la autoprueba sólo se probaron en el equipo de desarrollo. Antes de sumar más conviene instalar la APK y mirar «hacé una autoprueba», «estado del lector» y «tomate un examen». Lo que falle ahí se corrige antes que cualquier mejora.

## Comprensión
1. **Entrenar más la base del lector.** Hoy acierta la oración exacta en 137 de 350 preguntas apartadas. Tuvo 100 minutos de CPU y 43 millones de tokens; seguía mejorando al cortar. Varias horas más, con más artículos, es la mejora más barata.
2. **Corregir su preferencia por la primera oración.** En fragmentos cortos elige casi siempre la primera. Hay que mezclar el orden de las oraciones al generar ejemplos y agregar más casos donde la respuesta está al medio o al final.
3. **Responder con la parte justa, no con la oración entera.** Entrenar un segundo formato donde la respuesta es el tramo que contesta («en 1802», «al sur de la provincia»), siempre literal.
4. **Que sepa decir que no.** La negativa («no encontré ese dato») acierta poco; subir su proporción en el entrenamiento para que calle en vez de elegir mal.
5. **Usar el título y la fuente como parte del fragmento**, para que «cuándo nació» encuentre al sujeto aunque la oración diga «nació en…».
6. **Preguntas encadenadas.** Pasarle la pregunta anterior para resolver «¿y dónde murió?».

## Leer más y mejor
7. **Recorrido en segundo plano.** Hoy un recorrido de subenlaces bloquea el chat hasta una hora. Moverlo al servicio de aprendizaje, con notificación, pausa y botón de cancelar.
8. **Reanudar recorridos.** Guardar la cola de enlaces pendientes para seguir otro día en vez de empezar de nuevo.
9. **Biblioteca más grande.** El tope de 1024 documentos y 512 MiB limita los recorridos; subirlo exige revisar índice, respaldos y APK reconstruida.
10. **Leer PDF y páginas con JavaScript simple.** Hoy sólo HTML y texto.
11. **Elegir qué subenlaces valen la pena**: priorizar por parecido con lo que preguntás seguido y saltear páginas casi repetidas.
12. **Búsqueda por significado.** Guardar un vector por bloque, calculado con el propio lector, para encontrar fragmentos que no comparten ninguna palabra con la pregunta. Hoy sin palabra en común no hay respuesta.

## Aprender en el dispositivo
13. **Medir si el examen propio sube con los días.** Es el dato que falta para saber si entrenar en la tablet sirve. Si no sube, hay que cambiar el ritmo de aprendizaje antes de agregar nada.
14. **Entrenamiento más eficiente.** El entrenador actual recorre los pesos con bucles simples; usar varios núcleos y un optimizador con memoria (Adam) puede multiplicar lo aprendido por hora.
15. **Preguntas hechas por el modelo.** El examen usa dos plantillas fijas. Entrenar al lector para generar la pregunta a partir de una oración daría exámenes y repasos más variados.
16. **Vocabulario que crece.** Agregar piezas nuevas para términos frecuentes de tus lecturas, con comprobación antes y después.
17. **Respaldo del progreso.** Exámenes, cursores y banco de ejemplos no viajan en respaldos ni en la APK reconstruida.

## Conversación
18. **Un solo modelo para conversar y leer.** Chat 3.4 quedó chico (783.518 parámetros, 542 piezas). Entrenar el lector también con el corpus de diálogo propio y pasarle la conversación reciente permitiría retirar Chat 3.4.
19. **Respuestas armadas con varias oraciones** de fragmentos distintos, cada una con su fuente.

## Autoprogramación
20. **Completar métodos con prueba.** Entrenar al lector con los ejemplos de Java que compilaron y pedirle que complete el cuerpo de un método; aceptar sólo lo que compile y pase las 64 pruebas generadas que ya existen para listas y texto.
21. **Aprender de los errores del compilador.** Guardar cada intento fallido con su mensaje como ejemplo de qué no hacer.
22. **Más comprobaciones en la autoprueba** y ejecutarla sobre la APK reconstruida antes de ofrecer instalarla, no después.

## Límite que no cambia
Con un modelo de pocos millones de parámetros entrenado en una tablet, el resultado alcanzable es un asistente que encuentra y cita bien lo que leyó y completa funciones pequeñas. Razonar en general o programar libremente requiere entrenar en una computadora durante mucho más tiempo, o un modelo externo, que el proyecto evita.

--- Etapas anteriores ---

# Camino hacia cambios completos de la app

Banana 0.43 entrega módulos Java preparados para interfaz, animación y contexto, compilación conjunta, pruebas de contrato, vista previa, historial, recuperación e índice del código instalado. Mantiene el modelo propio. Esto no completa la meta de programación general.

| Parte propuesta | Estado en 0.43 | Trabajo pendiente |
| --- | --- | --- |
| Mapa del código | Índice real con rutas, hashes y referencias entre archivos; lectura desde el chat | Navegación semántica, búsqueda por símbolo y cálculo fiable de impactos |
| Programador propio | Planificador local de ajustes concretos y generador de Java acotado | Modelo propio de edición de código, corpus autorizado, entrenamiento, evaluación de cambios fuera del repertorio |
| Varios archivos | Compilación conjunta de cuatro archivos preparados y activación conjunta de interfaz, animación y contexto | Cambios arbitrarios de firmas, imports y dependencias |
| Prueba separada | Directorio de compilación separado y módulos sin activar, pruebas reflectivas y límites estructurales | Proceso de prueba aislado, pruebas de UI generadas y vigilancia de fallos posteriores |
| Vista previa | Fuente y plan persistentes, probar y después aplicar/descartar | Comparación visual interactiva de pantallas y ejecución temporal de proyectos complejos |
| Recuperación | Once versiones previas, retorno por número y deshacer | Recuperación por fecha natural, protección ante arranque fallido y limpieza de caché compilada |
| Diagnóstico web | Búsqueda explícita del error mediante las fuentes existentes | Reparaciones justificadas y verificadas para problemas fuera del vocabulario preparado |
| APK completo | build.sh conserva la reconstrucción externa de las fuentes y firma existente | Toolchain Android completa que funcione en dispositivo, recursos/manifest, entrega firmada e instalación mediante Android |

## Criterios para habilitar edición Java más general

1. Entrenar y evaluar un editor propio con tareas Java nuevas, no sólo reconocer frases de un catálogo.
2. Probar cambios de varios archivos con renombres, dependencias, entradas desconocidas y proyectos preservados.
3. Ejecutar código candidato en un proceso separado con límites de tiempo y recursos; la validación acotada actual no es un sandbox para Java arbitrario.
4. Añadir pruebas de interfaz, persistencia, exportación y recuperación frente a fallos de arranque.
5. Incluir un proceso de construcción de APK reproducible y gestión de firma adecuada al canal de distribución. Respetar la instalación mediada por Android.

No eliminar las restricciones actuales para aparentar una capacidad de programación que el modelo todavía no tiene.

Documentación técnica de Android consultada para el diseño:
- https://developer.android.com/about/versions/14/behavior-changes-14 — código dinámico en archivos de sólo lectura.
- https://developer.android.com/reference/android/content/pm/PackageInstaller — instalación y estados que pueden requerir acción del usuario.


## Avance entregado en0.44

Se definió y compiló una función nueva fuera del catálogo de constantes: curva completa de salto con expresiones matemáticas y tramos. Hay pruebas en un proceso privado separado (no sandbox), evaluación de contrato, activación, persistencia y recuperación. No equivale a edición libre de Java ni a entrenamiento del programador general; esas metas de la tabla siguen pendientes.


## Avance entregado en0.45

Se editó una copia del método real ChatLanguage.socialReply, se conservó el archivo restante y se incorporaron comparación antes/después, compilación, pruebas de respuestas en proceso separado, activación por puente y recuperación de versiones. Admite modificaciones puntuales y reemplazo del cuerpo dentro de un subconjunto de condiciones de texto. No es un editor general de todos los métodos ni un modelo programador; esas capacidades continúan pendientes.


## Avance0.46

Paquetes atómicos de datos para interfaz, respuestas, secuencias y paneles; aprendizaje local de un recuperador a partir de correcciones, pesos persistidos, evaluación de variantes y recuperación. No se entrenó el generador general ni se habilitó Java arbitrario. Pendientes: evaluación semántica más amplia, editor de pantallas más flexible, expansión de datos y un programador propio con pruebas independientes.


## Avance0.47

Se incorporaron diagnóstico real ECJ, compilación/prueba/reintento en Android, detección por pruebas de un error que compila, staging seguro, memoria de casos aplicados, búsqueda de evidencia en las fuentes y regresión local. El repertorio de reparación es explícito y acotado: no constituye entrenamiento de un programador general ni habilita cambios entre clases arbitrarias.


## Avance0.48

Copia de todos los Java, modificaciones entre archivos y clases nuevas, compilación completa de Java en Android, versionado, corpus original separado y MLP propia para seleccionar operaciones en ediciones de un método fuera del chat. El modelo sólo aprende seis operaciones y no constituye un programador general. Pendientes: representación de tipos/contexto, generación de tokens/AST más amplia, corpus y tareas nuevas con licencias compatibles, pruebas generales en aislamiento adecuado, recursos Android y construcción/activación completa.
