# Validación Banana0.79

72 suites host aprobadas (nueva: `Stage88LearnAndInventCheck`; `Stage77` y `Stage87` actualizadas). APK firmada con el mismo certificado. Modelos sin cambios. **No se ejecutó en emulador ni en dispositivo.**

`Stage88LearnAndInventCheck`, con una página de prueba que trae una clase con seis métodos, un método suelto con comentario y una clase con lambda:
- La explicación previa de la página queda con cada bloque; se extraen 6 métodos invocables (se descartan `main`, el de lambda y nada más); el método suelto recibe clase propia y conserva su comentario.
- Probados de a uno por paso: 5 corren con las muestras esperadas (`rev`: «hola mundo → odnum aloh»; `sumar`, no estático: «5 ; 5 → 10»; `total(int[])`: «3, 1, 2 → 6»), el que lanza excepción queda «falla» con su mensaje; tope diario respetado.
- «Usá lo que aprendiste para invertir "hola"» encuentra `rev` por la frase de la página (el nombre del método no dice «invertir») y da «aloh»; valores tomados del mensaje para dos enteros, una lista, y texto más carácter; un pedido sin relación no encuentra nada.
- Inventor: «hola mundo → MH; buen día → DB» encuentra más de una cadena de dos pasos y todas se verifican además con un tercer valor; «4, 8, 15 → 1001; 2, 4 → 11» da promedio y binario; «5 → 10; 7 → 14; 21 → 42» no tiene solución con las funciones propias y sí con el método `doble` aprendido; «3 → 110; 5 → 1010; 8 → 10000» combina una pieza aprendida y una propia; ejemplos imposibles se informan como tales.
- La clase `Invencion1` generada se compila aparte con ECJ y da los ejemplos.
- De punta a punta por `MobileCore.run`: inventar y listar habilidades.

Cómo se ejecutó el código aprendido en estas pruebas: con un reemplazo del proceso aislado que compila la misma unidad (`LearnedSkills.unit`) con ECJ y la invoca con el mismo `LearnedCall.invoke`. **No se probaron** `SandboxService` (proceso aislado, carga del dex en memoria, vigía de tiempo), `Sandbox.call` (enlace y verificación de pid/uid) ni `SandboxBuild.dex` (ECJ y dx dentro de Android): no existen fuera de Android. En la JVM de pruebas, pedir usar una habilidad por la app responde que el proceso aislado no está disponible y no ejecuta el código dentro de la app; eso sí está comprobado.

Riesgos conocidos sin medir: tiempo de una búsqueda con piezas aprendidas en el teléfono (cada lote es una llamada entre procesos; en la prueba hubo 180 llamadas para dos búsquedas, con tope de 25 s por búsqueda); memoria del proceso aislado; ejemplos que compilan dentro del proyecto pero no por separado.
