# Validación Banana0.86

77 suites host aprobadas (nueva: `Stage93LibrariesCheck`; `Stage88` y `Stage92` actualizadas). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

## Qué se comprobó en la PC

- **Lector de Java (JavaParser 3.28.2).** Un método escrito en varios renglones, con anotación y parámetro `final`, se reconoce con su comentario y su renglón; se distinguen la segunda clase del bloque, los métodos genéricos, abstractos y anidados; métodos sueltos y sentencias sueltas también se leen; un error de sintaxis se informa con su línea; se cuentan lambdas, referencias a métodos y formas nuevas.
- **Java nuevo reescrito.** Un archivo con un `record` (con su validación), un bloque de texto y tres `var` se reescribe, el compilador de Java 8 lo acepta y al ejecutarlo da lo mismo (incluida la excepción de la validación). Un `var` cuyo tipo no está a la vista se deja y se informa.
- **Habilidades.** Un método con lambda y referencias a métodos, firmado en tres renglones y sin sus `import`, se extrae, se le agregan los imports, compila y devuelve 6 para 5. Sin el lector cargado, el mismo ejemplo queda afuera como en0.85 (camino anterior intacto).
- **D8 (R8 4.0.63).** Las clases de ese ejemplo, que el conversor anterior rechaza («necesita desugaring»), salen como un archivo dex versión 038. D8 rechaza con mensaje un archivo que no es Java compilado.
- **Bibliotecas para ejemplos.** La tabla es coherente (ids únicos, dependencias existentes, SHA-256 bien formados); los imports se asignan por el paquete más largo y los parecidos no coinciden; lo que no está en la tabla deja el ejemplo «no ejecutable» con el motivo. Con los archivos publicados presentes: los 12 tienen el SHA-256 de la tabla; un ejemplo con Gson, `Comparator.comparing` y `String::length` compila contra la biblioteca, corre en la JVM y D8 lo convierte junto con Gson en un solo dex de 196 KB; un archivo guardado con contenido distinto al publicado se borra y no se usa.
- Aparte de la suite, D8 convirtió en la PC cada una de las nueve bibliotecas de la lista con sus dependencias: de 179 KB (Commons Codec) a 2,0 MB (Guava), entre 2 y 7 segundos.
- **Raíces de palabras (Snowball).** invierte/invertir, canciones/canción, ordenadas/ordenar, cuenta/contar son la misma palabra; sumar/restar no. «Ordenar» encuentra un método que la página describía con «ordenan».
- **Veredicto temprano.** Un ejemplo mal escrito, uno que usa Gson y uno que usa una biblioteca fuera de la lista reciben cada uno su explicación sin compilar la app.
- **Libros y documentos.** Un EPUB con el índice en otro orden que los archivos, estilos, script y entidades se lee en el orden del índice y limpio; .docx y .odt; un EPUB cifrado se informa como protegido; otro zip no se toma por libro.
- **Escucha.** «Mirá conmigo» ya no escucha y explica por qué; «mirá y escuchá conmigo» sí.
- Los tres archivos empaquetados coinciden con el SHA-256 de su procedencia y contienen classes.dex.

## Resultado negativo

Usar las raíces de palabras en `ReadingKnowledge.words` (toda la biblioteca de lecturas) hizo fallar 10 suites: el índice guardado en disco está hecho con las formas anteriores de las palabras, y las consultas con raíces no lo encuentran. Se revirtió. Hacerlo bien exige reindexar lo guardado y volver a medir el lector; queda anotado en `PROXIMA-ETAPA.md`.

## Lo que no se pudo comprobar

Nada de lo siguiente corre fuera de Android, así que está sin probar: la carga de los tres jar con DexClassLoader; JavaParser sobre ART (necesita Android 7 o posterior); D8 ejecutándose dentro del teléfono (Android 8 o posterior; si falla y el ejemplo no usa bibliotecas, se usa el conversor anterior); la descarga real desde el teléfono; el paso del código por descriptor de archivo al proceso aislado; y que cada biblioteca funcione ahí dentro sin sus archivos de recursos. En la PC el último paso probado es «D8 produjo un dex válido», no «el dex corrió».

Tamaño de la APK: 46,0 MB → 50,3 MB.
