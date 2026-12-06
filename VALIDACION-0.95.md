# Validación Banana0.95

87 suites host aprobadas (las 85 de 0.94 más `Stage102NumbersCheck`, 71 comprobaciones, y `Stage103LogicCheck`, 101). APK firmada con el mismo certificado, 47,4 MB. **No se ejecutó en emulador de Android ni en dispositivo.**

## Estadística (valores contrastados a mano o con valores conocidos)

| pedido | resultado |
|---|---|
| promedio de 3, 5, 8, 10 | media 6,5; desvío de muestra 3,10913 (= √(29/3)); de población 2,69258 |
| regresión lineal de x: 1 2 3 4 y: 3 5 7 9 | y = 2 · x + 1, r = 1 |
| prueba t entre 5..9 y 1..5 | t = 4, p = 0,00394977 |
| normal(0,1) entre −1,96 y 1,96 | 95,0004 % |
| normal(0,1) entre −1 y 1 | 68,2689 % |
| exactamente 3 caras en 10 tiradas | 11,7188 % (= 120/1024) |
| al menos 2 seis en 5 dados | 19,6245 % |
| Poisson de media 3, exactamente 5 | 10,0819 % |

## Grafos

Camino más corto (A → B → C → D, total 7; Rosario → Córdoba → Tucumán → Salta, 1250), punto inexistente, red partida, sentido único, distancia negativa rechazada, árbol de expansión mínima (costo 7), partes separadas, orden de tareas (se comprueba que respeta cada condición), ciclo detectado, colores (3 para un triángulo con cola, 2 para una fila), flujo máximo 15.

## Reglas

Abuelo (dos respuestas), mortal(socrates) sí, mortal(platon) no, etiquetas «Hechos / Reglas / Pregunta», aritmética (`X is 2+3*4` → 14), listas (`member`), error de sintaxis con número de renglón, regla sin fin cortada a los 8 s. `java_object`, `text_from_file`, `consult` y `load_library` de las bibliotecas quitadas no funcionan, y esas clases no están en el archivo.

## Condiciones

x + y = 10 con x · y = 21 (dos combinaciones), sistema con una sola solución (13 y 8), máximo de 3x + 2y (26), mínimo de x + y con x · y = 36 (12), ternas pitagóricas, rango por defecto avisado, sin solución, cadena 0 < x < 3, SEND + MORE = MONEY (9567 + 1085 = 10652, única), sudoku resuelto y sudoku contradictorio, 8 reinas (se comprueba que no se atacan), 3 reinas imposible.

## No toman lo que no les corresponde

«el promedio de edad en Argentina», «tengo 3 perros y 5 gatos», «lavate las manos antes de comer», «el camino de Santiago es largo», «encontrá la salida del laberinto», «decime si 2 + 2 = 4», «el sudoku es un juego japonés?», «me gustan las reinas del ajedrez»: ninguna de las cuatro responde.

## Lo que no se pudo comprobar

- Carga de las cuatro bibliotecas en Android (ART, API 24+), en especial los métodos por defecto de interfaces de Choco y la reflexión de tuProlog.
- Tiempos y memoria en un teléfono.
