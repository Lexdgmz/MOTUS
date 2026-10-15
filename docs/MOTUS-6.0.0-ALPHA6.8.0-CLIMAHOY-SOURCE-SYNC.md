# MOTUS 6.0.0 Alpha 6.8.0 · Actualización del módulo Clima desde ClimaHoy

## Fuente y ámbito
- **Fuente de verdad:** `Lexdgmz/ClimaHoy`, rama `main`, árbol `ed17f5be7e1272562e90c179bf196d36150bdc8b`, versión 0.3.1 (`app/build.gradle.kts`).
- **Destino actualizado:** `Lexdgmz/MOTUS`, rama `alpha-1.0`.
- NO se modificó la aplicación independiente ClimaHoy ni su repositorio.
- La fuente meteorológica `WeatherRepository.kt` y localizador `LocationSource.kt` ya estaban portados con plena equivalencia textual a `MotusClimaRepository.kt` y `MotusClimaLocation.kt`, por lo que se conservaron intactos.

## Funciones integradas
1. Pantalla visual fiel a ClimaHoy: gradiente blanco-perlado que responde a condiciones y día/noche; ciudad y fecha; temperatura, mínima y máxima; humedad, lluvia y viento; botón de vidrio de Ajustes.
2. Actualización al entrar o al pulsar actualizar, ubicación autorizada, manejo de desconexión, fecha y caché local, unidades °C/°F y km/h/mph persistidas en las mismas claves previas de MOTUS.
3. Alertas preventivas según pronósticos meteorológicos de Open-Meteo: granizo, tormenta eléctrica, lluvia intensa y lluvia acumulada que puede causar anegamientos. Son **pronósticos orientativos, no avisos oficiales**.
4. Interruptor independiente y voluntario de notificaciones preventivas que solicita permiso Android 13+; comprobación periódica con WorkManager cada 30 minutos cuando está activado y hay red.
5. Únicamente con esta opción activada se guarda la última latitud/longitud para consultas periódicas; al desactivar se eliminan las coordenadas y se cancela el trabajo. Nunca se usa GPS en segundo plano.
6. Accesos a fuentes oficiales desde Ajustes: SIAT-CT y ficha de Jalisco Alerta.
7. Navegación integrada de MOTUS con botón Volver y margen de seguridad para el dock; notificaciones preventivas pueden abrir directamente Clima desde la aplicación si ya existe perfil.
8. Sin cambios en Glass Engine, rutinas, fotos, medidas, Wear OS, perfil ni registros.

## Pruebas en Android
- Abrir **Inicio > Clima** y **Entrenar > Clima**; volver a la pantalla desde la que se abrió.
- Ubicación precisa y aproximada, GPS apagado, sin permiso y sin conexión.
- Configurar °C/°F, km/h/mph; cerrar/reabrir módulo y comprobar persistencia.
- Desplegar Ajustes; activar avisos (aceptar/rechazar permiso de notificaciones).
- Confirmar que no se atribuyen falsas alertas oficiales y que enlaces externos se abren con consentimiento.
- Desactivar avisos; comprobar cancelación de trabajo y eliminación de coordenadas almacenadas.
- Reiniciar y comprobar que la pantalla no se corta detrás del dock.
- El clip enviado `3542.mp4` muestra el laboratorio de vidrio, no la pantalla de clima: el diagnóstico del vidrio seguirá siendo una tarea aparte.
