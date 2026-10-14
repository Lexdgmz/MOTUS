# MOTUS 6.0.0 Alpha 4.1 · Recuperación de Gemini HTTP 503

- Corrige el fallo observado en importación de una fotografía de dieta: Gemini devuelve HTTP 503 por sobrecarga. No es un error de lectura del archivo.
- Se reintenta una vez el primer modelo tras 1,6 s; si sigue fallando por HTTP 408/500/502/503/504, se prueban hasta dos modelos alternativos de Gemini, sin cambiar de proveedor ni cuenta.
- Máximo cuatro solicitudes de análisis por pulsación. HTTP 429 de cuota no se reintenta; HTTP 400/401/403/413 sigue devolviendo el error original sin reenvíos adicionales.
- El botón muestra los estados de reintento y permite **Reintentar análisis** manualmente tras un fallo. El archivo sigue seleccionado.
- No se guarda ninguna rutina o comida por error. La revisión y confirmación de la vista previa siguen siendo obligatorias.
- Se mantienen rutinas importadas previamente, datos locales, cronómetros, pantallas de entrenamiento y Wear OS.

## Comprobación
1. Volver a importar la misma dieta JPG. Simular HTTP 503 en el primer modelo, confirmar intento de recuperación sin seleccionar otra vez el archivo.
2. Simular varios 503, confirmar fin con aviso en español y botón de reintento sin pérdida de datos.
3. Simular HTTP 429, confirmar ausencia de reenvíos.
4. Importar rutina y verificar que continúa interpretándose correctamente.
5. Compilar ambas APK en Actions y comprobar instalación de actualización sobre la Alpha4 (versionCode 166).
