# Validación Banana0.90

81 suites host aprobadas (las 80 de 0.89 más `Stage97PackedCheck`, 4.903 comprobaciones). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

## Medido en la PC

| | 0.89 | 0.90 |
|---|---|---|
| APK | 60,89 MB | 46,54 MB (−14,35 MB, −23,6 %) |
| Entradas del instalador | 4.650 | 134 |
| Wikipedia (`assets/saber`) | 26,07 MB | 20,05 MB |
| Bibliotecas (`assets/java-tools` y sus dos paquetes) | 10,08 MB | 6,61 MB |
| Modelos propios (`*.bin`) | 13,92 MB | 12,18 MB (0,58 MB eran `training/pixel-bank-base.bin`, copia exacta de `pixel-v2/character21.bin`) |
| Palabras | 4,34 MB | 3,09 MB |
| Dibujos, fuentes, tablas chicas y firma | 5,86 MB | 3,99 MB |
| `classes.dex` | 0,60 MB | 0,63 MB (suma XZ for Java) |
| Copia de Wikipedia en el almacenamiento del teléfono | 26 MB | 0 |
| Herramientas extraídas en el teléfono (todas) | 24,8 MB | 34,5 MB |
| Primera búsqueda en Wikipedia (JVM de escritorio) | 39–63 ms | ≈150 ms (descomprime un trozo de 4 MiB) |

## Qué se comprobó

- **Sin pérdida, archivo por archivo**: `Stage97PackedCheck` lee los 4.663 archivos de `assets/` a través de `Packed` desde la carpeta empaquetada y compara cada uno byte por byte con el del repositorio.
- **Wikipedia, línea por línea** (corrida aparte contra el texto de 0.89, que no está en el repositorio): los 199.839 artículos devuelven exactamente la misma línea; de los «otros nombres» se comprobó uno de cada 150 (2.865), todos iguales. 234 nombres que no llevaban a ningún artículo incluido ya no están.
- Un archivo suelto puesto por una reconstrucción gana sobre el empaquetado; un archivo que no existe sigue dando «no encontrado»; `xz.jar` nunca se empaqueta; la suma de cada herramienta coincide con su registro.
- La APK: lleva la lista, no lleva `saber.xz`, lo que ya es XZ no se comprime de nuevo, `classes.dex` contiene `org.tukaani.xz.XZInputStream`, y ningún fuente de la app nombra a XZ más que por reflexión.
- La reconstrucción total dentro del teléfono (`Stage57FullBuildCheck`) y las 79 suites anteriores siguen pasando sin cambios en lo que comprueban, salvo `Stage96` que ahora abre Wikipedia por el camino nuevo.

## Probado y descartado

| idea | ahorro medido | por qué no |
|---|---|---|
| Trozos de Wikipedia de 8 MiB | 0,65 MB | doble de memoria y de espera por búsqueda |
| Wikipedia en un solo flujo XZ | 2,4 MB | habría que descomprimir 75 MB para cada búsqueda |
| Marcar el título repetido al comienzo del texto | ≈0,12 MB | complica el formato |
| Claves de «otros nombres» con prefijo compartido | ≈0,07 MB | ídem |
| Juntar D8 + JavaParser + lector de páginas | 0,01 MB | nada |
| Filtro delta en los modelos | peor que sin filtro | — |

## Riesgos que quedan sin medir

- Tiempo de arranque y de primera respuesta en un teléfono real (hay más descompresión XZ que antes).
- Memoria en teléfonos de poca RAM: un paquete de dibujos se carga entero (hasta ≈3 MB) y cada trozo de Wikipedia son 4 MiB más el diccionario del descompresor. Los errores de memoria en Saber están atrapados (la pregunta sigue hacia la búsqueda en línea).
- En una APK reconstruida en el teléfono XZ no está en el dex y se carga desde `xz.jar` con `DexClassLoader`, el mismo mecanismo que usa la propia reconstrucción.
