# MOTUS 6.0.0 Alpha 6.1 · Unificación y ClimaHoy

- Las tres pantallas Agua, Suplementos y Mi periodo ahora son destinos completos de navegación Android, como Mi salud y Mis pasos, no hojas flotantes; tienen encabezado, botón Volver, tarjetas claras, métricas e historial.
- Se conservan las claves de almacenamiento locales y la lógica de cada registro ya existente, incluido el historial de 7 días de agua y suplementos.
- El clima reutiliza la app autónoma ClimaHoy (repositorio Lexdgmz/ClimaHoy, main), portada blanca con gradiente sensible a condiciones, ciudad, fecha, temperatura, máximas y mínimas, lluvia, humedad y viento; los ajustes °C/°F y km/h/mph son nativos en MOTUS.
- ClimaHoy se integra copiando y adaptando su repositorio meteorológico y localizador al paquete de MOTUS, sin requerir instalación separada ni cambiar la app ClimaHoy independiente.
- Solo condiciones del día, con ubicación autorizada y redondeada a 2 decimales antes del envío a Open-Meteo (~1 km). Se guarda el estado meteorológico, sin coordenadas. El pronóstico y datos deportivos internos previos permanecen disponibles para otros módulos de MOTUS.
- Se mantienen rutinas, dietas, Gemini, Wear OS, pasos, GPS, perfil y splash Sicily 5 segundos.

## Pruebas
1. Desde Inicio, entrar en Agua, Suplementos, Periodo y Clima; volver por botón y gesto Android.
2. Comprobar cambios de unidades, permiso de ubicación parcial, conexión ausente y caché del día.
3. Revisar la interfaz de clima en pantalla interna y tableta, así como barra inferior.
4. Editar cantidades y metas de agua, marcar suplementos y guardar día del periodo; reiniciar y verificar persistencia.
5. Confirmar compatibilidad con reloj y rutinas en GitHub Actions.
