# MOTUS 1.0 Alpha 3 · GPS inicial

## Funciones nuevas
- Caminar, correr y ciclismo: panel GPS con permiso de ubicación precisa solicitado al pulsar **Activar GPS**.
- Distancia recorrida, velocidad comunicada por el GPS, altitud GPS (si existe) y un trazo local del recorrido.
- El recorrido se conserva localmente al cambiar temporalmente de pantalla y continúa cuando se reabre la sesión; **no se capturan nuevos puntos mientras esa pantalla está cerrada**.
- Al finalizar una sesión, el último recorrido y la distancia quedan disponibles en Historial.
- Sin ubicación no se inventan métricas: el temporizador y las rutinas siguen disponibles.
- Las demás modalidades permanecen sin GPS.

## Límites explícitos
- El GPS solo captura mientras la pantalla de sesión está visible y el temporizador está en marcha. Aún NO hay seguimiento con pantalla apagada ni servicio de ubicación en primer plano.
- El trazo de ruta representa posiciones GPS, sin mapa cartográfico, ni instrucciones de navegación.
- El permiso puede denegarse; la app funciona normalmente y no envía coordenadas a Gemini.
- Saltos imprecisos y ubicaciones con precisión horizontal mayor a 35 m son descartados.
- Las métricas registradas dependen del sensor, señal y ajustes del dispositivo.
- Sin Wear OS, sin medición de natación bajo el agua.

## Pruebas a realizar
1. Iniciar Caminar > ver ruta > Activar GPS; probar permiso concedido y denegado.
2. Al aire libre, caminar unos 100-200 metros, contrastar distancia y velocidad.
3. Pausar: no debe registrar puntos. Reanudar y comprobar que continúa.
4. Volver a Inicio y regresar a la sesión: el recorrido previo se conserva, pero no registra mientras la pantalla no estaba abierta.
5. Finalizar y consultar Historial.
6. Comprobar que Gimnasio, Gemini, video de bienvenida, temas y datos anteriores no sufrieron regresiones.

## Siguiente fase
Introducir servicio explícito de ubicación de primer plano con notificación persistente para permitir grabación con la pantalla apagada, mejor validación temporal de saltos GPS, rutas guardadas individualmente y exportación GPX.