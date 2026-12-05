# Validación Banana0.92

82 suites host (las mismas de 0.91; `Stage98SearchFirstCheck` pasa de 9 a 22 comprobaciones). APK firmada con el mismo certificado. **No se ejecutó en emulador ni en dispositivo.** La tarea de fondo se probó llamando a `ResearchConversation.updateOne` con un transporte simulado; no se probó que Android la despierte.

## Qué se comprobó

- Una búsqueda fallida anota la pregunta; un fallo en segundo plano la conserva (un intento más); cuando hay conexión la encuentra, guarda las fuentes y la saca de la lista; tres fallos la descartan; en pausa no se anota nada.
- El aviso sale una sola vez después de la respuesta siguiente; «¿Qué buscaste sola?» lista la fuente encontrada.
- Las preguntas seguidas automáticamente rotan; los temas pedidos no se sacan.
- Un tema seguido que trae una URL no vista genera una novedad; la misma URL otra vez, no.
- `Stage39ResearchCheck` (pausa sin tráfico, borrado durante una actualización, límites) sigue pasando.
