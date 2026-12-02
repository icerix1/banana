# Validación Banana0.77

70 suites host aprobadas (nueva: `Stage86SmallTalkCheck`). APK firmada con el mismo certificado. Modelos sin cambios respecto de0.75. **No se ejecutó en emulador;** la falla corregida fue informada por el usuario desde un teléfono y la corrección no se volvió a probar ahí.

Falla: `ReadingKnowledge.informative` acepta todo mensaje que empiece con «como», «que», «quien»…, y `KnowledgeNotebook` se consulta antes que la charla, de modo que «¿cómo estás?» se respondía con una oración de la biblioteca.

`Stage86SmallTalkCheck` reproduce el caso con una biblioteca que contiene un documento con las palabras «cómo estás» y fuente de Wikipedia: `MobileCore.run("¿Cómo estás?")` devuelve modo `conversacion` y una de las respuestas escritas, sin fuente. Comprueba además: 13 formas de saludo y de «cómo estás» reconocidas con saludo y relleno alrededor; 7 preguntas reales (entre ellas «¿cómo está compuesta el agua?» y «hola, ¿qué es un volcán?») no tomadas por charla; 40 saludos seguidos sin repetir el anterior y usando las 6 respuestas; pedidos de cuento y preguntas de conocimiento sin tocar; las 60 formas de medición siguen fuera del banco.

Límite: el reconocimiento sin modelo es por coincidencia exacta de forma. Una forma de charla que no esté entre las 300 y empiece con palabra de pregunta depende del lector (10 correctas de 13 mostradas en la medición de0.75); si el lector no la reconoce, puede volver a caer en la biblioteca.
