# Validación Banana 0.97

89 suites host aprobadas (las 88 de 0.96 más `Stage105NativeCheck`, 144 comprobaciones). APK firmada con el mismo certificado, 51,0 MB. **No se ejecutó en emulador de Android ni en dispositivo.**

## Qué se probó y cómo

| qué | cómo | resultado |
|---|---|---|
| Hunspell en esta máquina (x86-64) | `Stage105NativeCheck` compila `native/spell.cpp` + Hunspell 1.7.2 con g++ y lo carga por JNI | carga, pasa su caso conocido; 11 formas válidas, 9 inválidas, 8 correcciones esperadas entre las propuestas |
| Hunspell en ARM64 y ARM32 | ejecutable estático del NDK (`native/spell_test.cpp`) con `qemu-aarch64` y `qemu-arm` y el diccionario es_AR | `ok` en los dos |
| Tree-sitter en esta máquina | ídem con gcc y `native/syntax.c` | Python, JavaScript y C: definiciones, líneas, parámetros, imports, errores |
| Tree-sitter en ARM64 y ARM32 | `native/syntax_test.c` con qemu | `ok` en los dos |
| Las seis `.so` de Android (arm64-v8a, armeabi-v7a, x86_64; no se arman para x86 de 32 bits) | cabecera ELF (clase y máquina) de cada una; dependencias: sólo `libc`, `libm`, `libdl` | correctas; **no se cargaron en Android** |
| Entradas hostiles | palabra de 300 letras, manejador nulo, lenguaje inexistente, texto vacío, 400.001 bytes, 20.000 paréntesis abiertos, 5.000 bytes al azar, 4 hilos a la vez | rechaza o responde sin romperse |
| Archivo largo | 6.000 renglones de Python (3.000 funciones) | leído; la lista de definiciones se corta en 400 |

## Qué agrega Hunspell sobre la lista de 118 mil formas

De 10 formas verbales raras pero válidas (condujiste, anduvieron, cupiéramos, satisficieron, yuxtapusieron, …) Hunspell acepta las 10; la cantidad que la lista no conocía la imprime la suite al final («rare valid forms the list lacks»).

| pregunta | 0.96 | 0.97 |
|---|---|---|
| ¿Está bien escrito yuxtapusieron? | no la conoce | «está bien escrito… forma válida según el diccionario ortográfico» |
| ¿Cómo se escribe satisfacieron? | «satisfaceros» | «satisficieron» |
| ¿Cómo se escribe conduciste? | «conducirte» | «conducirte. También podría ser condujiste o conducente» |
| Corregí: «…yuxtapucieron… satisfacieron… Deshilachavamos xqztwk» | — | yuxtapusieron, satisficieron; «Deshilachavamos (¿deshilachamos?), xqztwk» sin tocar |

## Resultados negativos y límites

- El orden de las propuestas de Hunspell no sirve para elegir sola: para «conduciste» pone primero «conducirte». Sólo se aplica sin preguntar la única propuesta a una letra de distancia.
- Hunspell no tiene frecuencia de uso: «kasa» → «jasa, lasa, kas, asa» antes que «casa». Por eso la lista de más usadas sigue decidiendo cuando tiene respuesta a una letra.
- Correcciones malas heredadas que esto no arregla: «andaron» → «mandaron», «cabieron» → «salieron» (la lista propone una palabra común cercana; Hunspell no ofrece «anduvieron» ni «cupieron»).
- Tree-sitter acepta `for i in range(3):` seguido de un renglón sin sangría; se agregó un control propio para ese caso, pero otros errores que Python rechaza y la gramática tolera pueden pasar.
- El lugar del error es donde el lector se perdió: en «print(suma(1, 2)» sin cerrar, marca la línea correcta pero la columna del paréntesis que abre.
- Con un solo renglón de código no responde (para no confundir texto común con código).
- Costo en esta máquina: abrir los dos diccionarios, unos 0,4 s la primera vez; cada sugerencia, entre 1 y 90 ms. En un teléfono será más; no está medido.
- Peso: Hunspell ocupa 0,8–1,0 MB y Tree-sitter 1,6 MB por procesador (×3) antes de comprimir. El instalador supera el tope de 50 MB que controlaba `Stage97PackedCheck`; el tope se subió a 52 MB (decisión, no logro). Con las cuatro arquitecturas y sin `-Oz -flto` daba 52,4 MB.
