# Validación Banana0.96

88 suites host aprobadas (las 87 de 0.95 más `Stage104ConceptsCheck`, 323.180 comprobaciones, casi todas de integridad de los archivos). APK firmada con el mismo certificado, 48,5 MB. **No se ejecutó en emulador de Android ni en dispositivo.**

## Integridad de los datos

- `lemas.txt`: 136.865 renglones de 6 campos, en el orden que necesita la búsqueda binaria; cada significado nombrado existe.
- `sinsets.txt`: 32.611 renglones; se revisa uno de cada 37: tiene nombre y sus enlaces caen dentro del archivo y no apuntan a sí mismo.

## Preguntas

| pregunta | respuesta |
|---|---|
| ¿una guitarra es un instrumento? | Sí: guitarra → instrumento de cuerda → instrumento (WordNet) |
| ¿es la manzana una fruta? | Sí: manzana → fruta |
| ¿un animal es un perro? | Al revés: «perro» es un tipo de «animal» |
| ¿Un perro es un mamífero? | Sí, por ConceptNet («mamífero» no está como sustantivo en el WordNet en castellano) |
| ¿una guitarra es un animal? | No me consta + lo que sí figura + aviso de que la red no es completa |
| tipos de fruta | manzana, uva, pera, granada, higo… (después aparecen nombres en latín) |
| partes de la mano | palma, nudillos, arteria metacarpiana, vena metacarpiana |
| ¿qué tienen en común una guitarra y un piano? | instrumento de cuerda |
| en qué se parecen el amor y una piedra | No encuentro algo específico en común |
| palabras relacionadas con perro | cachorro, can, chucho, perrera… (ConceptNet) |
| de dónde deriva panadero | pan |

No responde (y deja pasar): «mi hermano es un genio», «¿Juan es un buen tipo?», «el perro es un animal» (sin signo de pregunta), palabras inventadas, «¿qué partes tiene la felicidad?».

## Sin respuesta por falta de datos (probado, queda en null)

«¿una ballena es un pez?», «¿un tomate es una fruta?», «¿en qué se parecen un gato y un tigre?»: tigre, tomate y ballena no tienen significado en el WordNet en castellano usado.

## Lo que no se pudo comprobar

- Memoria y tiempo de carga en un teléfono (4,1 MB + 1,1 MB de texto).
