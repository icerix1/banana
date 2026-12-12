# Validación Banana 0.98 — modelos abiertos en el teléfono

Fecha: 12/12/2026. **Nada de esto se ejecutó en un teléfono ni en un emulador de Android**: en la máquina donde se hizo el cambio no había ninguno. Lo que sigue dice qué se probó de verdad y qué no.

## Probado (computadora Linux x86_64, JVM)

- `sh build.sh` completo: compila las fuentes con ECJ, empaqueta y firma. Instalador resultante: 52,7 MB (51,0 MB en 0.97), con `libbananallm.so` para arm64-v8a y x86_64 y `libbananallm82.so` para arm64-v8a; ya no trae `chat34`, `lector3`, `narrador2`, `lengua1` ni `mobilecore1`. Ese instalador se firmó con una clave de prueba local, no con la del proyecto: no se publica en `dist/`.
- Batería host (`test-tools/validate.py`, 73 suites): **71 aprobadas, 2 fallidas**. Las dos fallidas (`Stage57FullBuildCheck`, `Stage89EverythingCheck`) fallan igual con las fuentes 0.97 en esta máquina, por el entorno: a la primera le falta la clase auxiliar `com.bananalab.tools.SourceLowerer` y a la segunda se le mezcla en la salida del compilador un aviso `JAVA_TOOL_OPTIONS` propio de este entorno. No se corrigieron ni se saltearon.
- `Stage106ModelsCheck` (nueva, 86 comprobaciones con un modelo simulado): catálogo (direcciones, huellas, tamaños, nombres como los escribe la gente), elección según la memoria del teléfono, descarga cortada dos veces que continúa desde el byte alcanzado, servidor que ignora el rango, archivo que no coincide con la huella (se rechaza y se borra), archivo más largo que el publicado, instalado/elegido/borrado, limpieza de `<think>`, elección de pasajes, citas, y el orden de respuesta: herramienta exacta sin modelo → modelo sobre lo guardado con citas → `NO_ESTA` nunca se muestra → conversación libre con reglas, fecha e historial.
- La misma suite con un modelo real (`-Dbanana.llm`, `-Dbanana.model`, `-Dbanana.eye`; Qwen 3.5 0.8B Q4_0 y su proyector de visión, bajados de Hugging Face con las huellas del catálogo): 91 comprobaciones. Java → JNI → llama.cpp abre el modelo, responde «La capital de Francia es París.» pedazo por pedazo, cuenta tokens, y ante una imagen generada con un círculo rojo responde «rojo».
- Los tamaños y SHA-256 de los siete modelos del catálogo se leyeron de la API de Hugging Face el 12/12/2026. Sólo el 0.8B y su proyector se descargaron enteros y se verificaron.

## Suites que cambiaron

- Quitadas con el código que probaban: Stage61, 72, 74, 76, 78, 82, 83, 84, 85, 86, 95, `TransformerCheck`, `T3HeldoutCheck`, `CapabilityCheck`, `NarradorSamples`, los `Lector*Report`, `Stage32Check`, `Stage33/35/37ModelsCheck` y ocho instrumentaciones de `test-android/` que usaban las clases retiradas.
- Adaptadas: Stage35 (sin filtro de texto del Transformer), Stage40 y Stage94 (sin lecciones del núcleo móvil ni entrenamiento del Transformer), Stage56 (sólo pixel), Stage73 y Stage79 (sin entrenamiento ni exámenes del lector), Stage97 (tope del instalador 58 MB), Stage98 (ya no existe la «respuesta débil» del lector: lo que lo guardado no responde se busca; sin conexión lo dice), Stage99 (sumas nativas sin el modelo).

## NO probado

- La app en Android: carga de `libbananallm.so`/`libbananallm82.so` (compiladas con el NDK r27c para Android 9+, sin ejecutar), elección de variante por `/proc/cpuinfo`, memoria y velocidad reales de cada modelo, comportamiento con poca memoria.
- La pantalla nueva (Menú → Modelos de lenguaje, Opciones, tocar el estado para detener): compila, no se vio funcionando.
- `ModelService` (descarga en primer plano, aviso, pausa, espera de Wi-Fi) y la descarga real de los modelos grandes.
- «Mirá esta imagen» desde el selector de Android (la parte nativa de visión sí, ver arriba).
- Calidad de las respuestas con pasajes guardados o con resultados web usando un modelo real: sólo se probó el recorrido con el modelo simulado.
- La actualización desde 0.97 sobre una instalación con datos y pesos de chat ajustados (esos pesos quedan sin uso).
