# Validación Banana0.80

73 suites host aprobadas (nueva: `Stage89EverythingCheck`; `Stage75`, `Stage77` y `Stage88` actualizadas). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.**

`Stage89EverythingCheck`:
- Seis formas de pedir «todos los subenlaces posibles» dan 50 niveles y 4000 páginas; el pedido simple da 10 y 500; los números explícitos se respetan; el máximo de páginas no supera la capacidad de la biblioteca.
- Página A (leída primero) con `Saludador`, que usa `Persona`, y una clase independiente: `saludar` queda «no ejecutable» y el detalle nombra `Persona`; el método de la clase independiente corre.
- Llega la página B con `Persona` y `Equipo` (que usa `Saludador`): `companions` devuelve `Persona` para `Saludador`, y `Saludador` más `Persona` para `Equipo`; nada para las clases que no necesitan nada.
- Al sincronizar, `saludar` vuelve a probarse y corre («hola mundo → Hola, hola mundo»); `presentar("Ana")` da «Hola, Ana y bienvenida» con tres clases de dos páginas compiladas juntas.
- Una tercera página redefine `Persona`: se usa la más nueva y nunca dos definiciones a la vez.
- `missing` lee del informe del compilador tipos e imports no resueltos sin repetir; `revive` reactiva sólo el ejemplo cuyo faltante apareció; Swing/AWT se informa aparte.

La compilación de esas pruebas se hace con ECJ en la PC por el mismo reemplazo del proceso aislado que en0.79. `CodeBank.verify` y `CodeBank.use` con compañeras pasan por `JavaProject.compile` y el editor general, que sólo existen en el dispositivo: su lógica de selección está probada, su ejecución no.

No medido: cuánto tarda y cuánta batería consume un recorrido de 4000 páginas en un teléfono; el tamaño de las preferencias con 300 ejemplos (hasta 900 kB).
