# Validación Banana0.78

71 suites host aprobadas (nueva: `Stage87SelfCoderCheck`). APK firmada con el mismo certificado. Modelos sin cambios. **No se ejecutó en emulador ni en dispositivo.**

`Stage87SelfCoderCheck` comprueba:
- Las 33 funciones de `FunctionLibrary` pasan sus 90 casos.
- La clase que Banana agregaría por cada función (generada desde el texto de `FunctionLibrary.java`) se compila aparte con ECJ, las 33 juntas y sin el resto de la app, y pasa los mismos 90 casos por reflexión. Es decir, el texto generado es Java válido y hace lo mismo que la función incorporada.
- Pedidos: 5 formas de «creá una función…», 7 usos directos con números y 2 con texto; 10 mensajes que no deben tomarse por cuentas (entre ellos «¿cuál es el promedio de lluvias en 2020?» y «qué es un número primo») quedan sin tocar.
- Pedidos anotados sin duplicados y con tope; un ejemplo sin compilar nunca se propone; uno compilado que comparte palabras con un pedido se propone citando el pedido y avisando que se eligió por palabras; sentencias sueltas no se proponen; nada se propone dos veces; una propuesta descartada no vuelve; el aviso se da una sola vez.
- De punta a punta: `MobileCore.run("¿Cuánto es el promedio de 4, 8 y 15?")` responde 9 sin pasar por la biblioteca.

No comprobado: `stage()`, `approve()` y `CodeBank.use()` terminan en `JavaProject.compile`, que necesita el compilador y el android.jar empaquetados en el dispositivo; en la JVM de pruebas esa llamada falla y la suite sólo verifica que, al fallar, la propuesta queda pendiente y el error se informa. Tampoco se comprobó el paso de segundo plano dentro de `LearningLoop` en Android.
