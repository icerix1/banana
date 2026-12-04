# Validación Banana0.89

80 suites host aprobadas (las 79 de 0.88 más `Stage96KnowledgeCheck`, 95 comprobaciones). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

## Medido en la PC

| | resultado |
|---|---|
| APK | 60,89 MB (0.88: 31,52) |
| `assets/saber/saber.xz` | 26,0 MB; 87 MB de texto, 629.642 líneas (200.000 artículos + 429.803 otros nombres, 339.253 de ellos redirecciones de Wikipedia) |
| Búsqueda de un artículo en disco | 39–63 ms la primera, con el archivo recién abierto |
| Conjugador contra todas las formas que genera LibreOffice (es_AR + es_ES) | 105.849 formas de 1.857 verbos: 99,91 % válidas; 94 formas de 16 verbos no (argüir, prever, pudrir, bendecir, sonreír/freír/engreír en algunas personas, oler en subjuntivo) |
| Página de prueba sin `<main>` (30 enlaces de menú, 8 párrafos, 12 comentarios) | Readability4J deja los 8 párrafos y saca menú y comentarios |
| Ejemplo con `switch` de flechas, `record`, `instanceof` con nombre, `var`, lambda | ECJ 4.6.1 no lo compila; ECJ 3.26 sí, D8 lo convierte, y las clases dan el resultado esperado en la JVM |
| Diccionario + ortografía con XZ | 2,09 MB contra 2,87 MB con la compresión del instalador: 0,8 MB de ahorro. No se adoptó (ver abajo) |

## Qué se comprobó

- Artículos por título, por otro nombre (perro → Canis familiaris, EEUU, ONU), nombres con varios sentidos (Mercurio), lo que no está devuelve nada; la línea encontrada es siempre la pedida (claves al principio, al final y con ñ).
- Hechos de Wikidata: capital (una y varias), país de una capital, habitantes de país y de ciudades homónimas, moneda, idioma, continente, símbolo y número atómico; un país inventado no se contesta.
- No se toman «qué es esto», «quién es banana», «dónde está mi escena».
- Sinónimos, antónimos, inglés en los dos sentidos, forma flexionada → su palabra base; pedidos que no lo son.
- Veinte verbos con su «yo», «él» del pretérito, gerundio y participio; cambios ortográficos; respuestas por tiempo; palabra que no es verbo; verbo desconocido avisado.
- Por el motor completo (con los datos cargados): las preguntas de datos responden como herramienta local; «quién sos» y las lecciones propias («qué es la fotosíntesis» ya la respondía el conocimiento local) no cambian.
- La reconstrucción total de la app dentro del teléfono (`Stage57FullBuildCheck`) sigue pasando: XZ se carga como biblioteca aparte y no entra en el código que la app recompila.

## Decisiones que se apartan de lo pedido

- **XZ para diccionario y ortografía: no.** El ahorro medido fue 0,8 MB y hacía depender esas dos funciones de que cargue una biblioteca en el teléfono, cosa que no se pudo probar. XZ se usa donde rinde: la base de Wikipedia.
- **Conjugador: reglas propias, no tablas del Wikcionario.** El Wikcionario genera sus tablas con plantillas; el volcado no las trae como datos.
- **Antónimos: sólo Wikcionario** (3.425 palabras). El tesauro de LibreOffice no trae antónimos.
- **Readability4J trae la biblioteca de Kotlin** (1,4 MB) porque está escrita en ese lenguaje.

## Qué no se comprobó

- Nada en Android: carga de `xz.jar`, de `page.jar` (ahora con Kotlin) y de `compiler16.jar` con DexClassLoader; ECJ 3.26 corriendo sobre ART; copia de 26 MB a `filesDir`; tiempo y memoria de la búsqueda; memoria con diccionario + relaciones + ortografía cargados (unos 12 MB de texto).
- Calidad de Readability4J en páginas reales (sólo la página de prueba).
- Frescura: Wikipedia es de noviembre de 2023; la app lo dice en cada respuesta.
- Límites conocidos: «qué es un gato» no llega al artículo del animal (en Wikipedia se llama «Felis catus» y «Gato» es una página de varios sentidos): responde el diccionario.
