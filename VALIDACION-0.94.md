# Validación Banana0.94

85 suites host aprobadas (las 84 de 0.93 más `Stage101AlgebraCheck`, 20.100 comprobaciones, casi todas de números de ida y vuelta). APK firmada con el mismo certificado, 47,1 MB. **No se ejecutó en emulador de Android ni en dispositivo.**

## Álgebra (Rhino 1.7.15 + Algebrite 1.3.1, en la JVM de la PC)

| pedido | resultado |
|---|---|
| derivá x^2*sen(x) | 2*x*sen(x)+x^2*cos(x) |
| derivada segunda de x^4 | 12*x^2 |
| integral de x^2 e^x | 2*exp(x)-2*x*exp(x)+x^2*exp(x) + C |
| integral de 1/x entre 1 y 2 | ln(2) ≈ 0.693147… |
| resolvé x^2 - 5x + 6 = 0 | x = 2, x = 3 |
| 2x + 3 = 7 | x = 2 |
| resolvé a x^2 + b x + c = 0 para x | las dos raíces con letras |
| resolvé x^5 - x - 1 = 0 | 5 valores aproximados (tarda ~8 s: 5 s de intento exacto y después el aproximado) |
| resolvé sen(x) = x/2 | «No pude resolver…» (no es polinómica) |
| factorizá x^4 - 1 | (x-1)*(x+1)*(x^2+1) |
| simplificá (x^2-1)/(x-1) | x+1 |
| expandí (x+1)^3 | x^3+3*x^2+3*x+1 |
| serie de Taylor de sen x | 1/120*x^5-1/6*x^3+x |
| inversa de [[1,2],[3,4]] | [[-2,1],[3/2,-1/2]] |

Tiempos en la PC: carga ≈ 1 s; cada pedido entre 10 ms y 1 s. Una cuenta larga (`factor(2^400+1)` con 0,3 s de límite) se corta y el programa vuelve a abrir. Un texto con comillas o código no llega al programa. Oraciones comunes («resolvé el problema de la basura», «integra el equipo de fútbol», «deriva de la palabra latina») no las toma.

## Números y errores de tipeo

- 19 pares fijos (0, 16, 21, 100, 101, 21001, un millón, mil millones, un billón, −7…) y 20.000 números al azar hasta 10^18 escritos en letras y vueltos a leer sin diferencias.
- «doscientas una» = 201; «mil y pico», «treinta veinte», «dos uno» no son números.
- «cuanot es 12 por 12» → leído como «cuanto es 12 por 12» → 144. «que signifca efímero» → definición. «como se conjuga el vervo correr» → conjugación.
- No se tocan: «quien fue belgrano», «que es un chatgpt», «hola como andas», «capital de uruguai» (queda a más de un error de «uruguayo», y «Uruguay» no está en la lista de ortografía: límite conocido).

## Lo que no se pudo comprobar

- Rhino en Android (ART, `DexClassLoader`, pila de 16 MB del hilo, `ResourceBundle` de mensajes desde el jar).
- Tiempo de carga de Algebrite en un teléfono (686 KB de JavaScript interpretado).
- Memoria al cargar el diccionario para releer mensajes.
