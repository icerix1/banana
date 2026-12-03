# Validación Banana0.81

75 suites host aprobadas (nuevas: `Stage90VideoNotesCheck` y `Stage91CodeEyeCheck`). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

## Subtítulos y páginas de video (`Stage90VideoNotesCheck`)

SRT, WebVTT (con las repeticiones de los subtítulos automáticos), JSON y XML de sitios, y transcripción pegada en dos disposiciones, todos con sus tiempos; texto común y código no se toman por subtítulos. De una página de YouTube armada para la prueba: título con comillas y llaves, canal, duración, 3 capítulos y 2 enlaces; la dirección de subtítulos que la página nombra no se usa; una página que pide iniciar sesión se informa como tal. Una transcripción pegada queda archivada bajo el video recién leído y la biblioteca la devuelve con su minuto. Archivo .srt importado; archivo de texto común guardado como antes; pista `<track>` elegida con español primero.

No probado contra YouTube real: desde el servidor de pruebas YouTube responde «LOGIN_REQUIRED» a cualquier pedido, así que el formato de su página se tomó de lo conocido y puede haber cambiado. Tampoco se probó `PageReader.fetch` contra un archivo de subtítulos real ni contra una página con `<track>`: las funciones que usa sí.

## Ojo 1 y la lectura de código (`Stage91CodeEyeCheck`, `CodeEyeReport`)

Paridad: Java elige el mismo carácter que PyTorch en al menos 63 de 64 celdas de referencia (lo exige la suite).

De punta a punta, capturas sintéticas de un editor (7 fragmentos de Java, temas claros y oscuros, alto de celda de 18 a 60 px, JPEG de calidad 45 a 90 o PNG, con y sin números de línea):

| | Tipografías no vistas (80) | Tipografías vistas (80) |
|---|---|---|
| Grilla encontrada | 80 | 80 |
| Caracteres correctos | 97,1% | 98,1% |
| Líneas sin ningún error | 578 de 917 (63%) | 697 de 891 (78%) |
| Capturas enteras sin error | 12 | 34 |
| Tiempo por captura (JVM de PC) | 0,14 s | 0,14 s |

En las no vistas: 96,2% con Source Code Pro y 98,7% con Ubuntu Mono; 96,1% con JPEG de calidad 45 y 98,1% sin JPEG; sin diferencia apreciable entre tema claro y oscuro ni por tamaño de celda entre 20 y 60 px.

Lo que estas cifras no dicen: las capturas las dibuja el mismo programa que generó los datos de entrenamiento (con otras tipografías y otro texto). No hay cuadros de videos reales, ni Consolas, Menlo o Monaco, ni editores con barras, pestañas, minimapa o varias columnas; una imagen así puede dar una grilla equivocada o texto basura en las zonas que no son código. Con 63% de líneas exactas, un bloque de 10 líneas sale sin errores pocas veces: lo leído es un borrador.

También comprobado: imagen vacía y ruido no se leen como código; el alto de línea no se confunde con su doble; palabras de Java reparadas («publ1c stat1c Str1n8» → «public static String»), nombre dudoso reparado con el mismo nombre leído con certeza en otra línea, lectura segura no tocada, llave sola y variable de bucle; cinco lecturas de un video reducidas a dos pantallas; lo que parece Java queda como ejemplo con su minuto y sus métodos entran a las habilidades.

No probado: `CodeSight.image` y `CodeSight.video` (decodificación de imagen, `MediaMetadataRetriever`, selectores de archivo), que sólo existen en Android; el tiempo de lectura en un teléfono.
