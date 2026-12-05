# Validación Banana0.91

82 suites host aprobadas (las 81 de 0.90 más `Stage98SearchFirstCheck`, 9 comprobaciones). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo**, y la búsqueda se probó con un buscador simulado, no contra DuckDuckGo real.

## Qué se comprobó

- Con un texto guardado y la pregunta «¿Qué estudió Rivel?» (el lector elige una oración, sin coincidencia exacta): con conexión simulada sale primero la respuesta de internet con su fuente y debajo la oración guardada; sin conexión sale la oración guardada con el aviso de que se buscó.
- Una respuesta exacta de lo guardado («¿Cuánto mide el puente?») no hace ningún pedido a internet.
- Pedir lo guardado («según lo que guardaste») no se desvía.
- Una pregunta con datos personales no se envía al buscador.
- Una herramienta exacta («¿Cuántos días faltan para navidad?») responde sin internet.

## Sin comprobar

- El mensaje que mostró el caso llegó cortado: no se conoce la pregunta ni la oración originales.
- Cuánto tarda en un teléfono: ahora, en ese caso, hay una búsqueda (hasta unos 20 s de tope) antes de responder.
