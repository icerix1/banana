# Validación Banana0.83

75 suites host aprobadas (`Stage91CodeEyeCheck` ampliada). APK firmada con el mismo certificado. Modelos sin cambios respecto de0.82. **No se ejecutó en emulador ni en dispositivo.**

## Zona de código

70 cuadros sintéticos con forma de ventana de editor (`model-source/ojo/make_frames.py`; siete tipografías con las que el lector anda bien en capturas simples; 30 con panel lateral, 27 con recuadro de cámara; reducidos a 84% o 75% en la mitad):

| | 0.82 | 0.83 |
|---|---|---|
| Cuadros sin ningún error | 4 | 56 |
| Sin grilla encontrada | 40 | 1 |
| Caracteres correctos | 15,7% | 98,2% |
| Líneas exactas | 78 de 756 | 707 de 756 |

Con panel lateral 23 de 30; sin él 33 de 40; con cámara 23 de 27; sin ella 33 de 43. Los cuadros los dibuja un programa mío: bordes rectos, fondos planos, cámara rectangular. Un video real trae sombras, transparencias, zoom y movimiento que acá no están.

Capturas simples, sin cambio apreciable respecto de0.82: 72/80 (tipografías vistas), 52/80 (no vistas de desarrollo), 58/80 (siete nuevas; era 59 antes de exigir un candidato real a las reglas), 60/60 (Roboto Mono y Cousine).

Tiempo por captura en JVM de PC de 4 núcleos: 0,23–0,27 s (0,61–0,74 en0.82).

## Lo que la suite comprueba de lo nuevo

Direcciones que son archivos de video y las que no; qué se hace con cada pedido («mirá» + archivo → leerlo; «mirá» + YouTube u otra página → mirar la pantalla; «leé» + enlace → sigue siendo leer); explicación completa antes de pedir el permiso (qué ve, el aviso, los 25 minutos, que no descarga) y el enlace recordado para abrirlo; «qué viste» sin nada, con informe y «dejá de mirar» sin estar mirando; archivo de video propio de una página encontrado, y descartados el reproductor incrustado, `blob:` y `http:`; zona de código de una ventana armada a mano (deja afuera panel, barra superior e inferior), cámara tapada sin tocar el texto, captura lisa entera.

## Sin ejecutar

`WatchService` completo (permiso de captura, servicio en primer plano de tipo mediaProjection, `ImageReader`, `VirtualDisplay`, giro, aviso, corte por tiempo, informe), el arranque desde `BananaActivity` y `CodeSight.remote` (`MediaMetadataRetriever` sobre una dirección). No hay forma de correrlos fuera de Android. Riesgos que veo: restricciones de Android 14/15 al arrancar el servicio justo después del permiso; fabricantes que matan servicios en segundo plano; `MediaMetadataRetriever` sin soporte de red para ciertos contenedores; lectura lenta en teléfonos modestos frente al intervalo de 3 s.
