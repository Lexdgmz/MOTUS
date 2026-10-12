# MOTUS Alpha 4.2 · Sincronización y pantalla apagada

## Problema diagnosticado
El manifiesto de Android declaraba BIND_LISTENER, filtro heredado, en lugar de recibir com.google.android.gms.wearable.MESSAGE_RECEIVED. Esto impide al listener de mensajes recibir pulsaciones aunque el sensor del reloj esté funcionando.
El manifiesto ahora usa MESSAGE_RECEIVED y wear://*/motus/v1/*; el teléfono confirma con /motus/v1/ack una lectura procesada.

## Cambios
- **Móvil**: filtro WearableListenerService corregido para mensajes del reloj; respuesta ACK solo si el timestamp leído coincide con lo almacenado; Ajustes muestra la última señal recibida. No se emite un pulso falso cuando el reloj no está transmitiendo.
- **Reloj**: el sensor utiliza ExerciseClient con servicio foreground de tipo health. El botón Medir pulso inicia desde primer plano el seguimiento; al bloquear pantalla continúa si Android/Health Services mantiene el servicio. Notificación persistente con acción Detener.
- **Reloj**: pantalla OLED ahora indica estado, pulso fresco y confirmación recibida desde MOTUS en el teléfono. Una conexión Wear OS activa no garantiza entrega: por eso se incluye ACK.
- **Entrenamientos**: se agrega «Eliminar entrenamiento», con diálogo de confirmación. Se puede también mantener presionada la cápsula flotante, arrastrarla hacia la zona roja inferior y soltar. El borrado detiene avisos de descanso y GPS, elimina la sesión activa sin registrarla como completada.
- **Sin Firebase**: comunicación directa Data Layer entre dos apps de prueba con igual firma e identificador. El usuario conserva sus datos anteriores y no necesita introducir APIs.
- **Métricas**: solo frecuencia cardíaca y tiempo de medición. Historial de Alpha 4.1 sigue guardado localmente.

## Pasos para prueba real en Galaxy Watch 5
1. Instalar **AMBOS APK** de Alpha 4.2. La corrección del listener es del teléfono y el seguimiento de pantalla apagada es del reloj. En este caso no sirve actualizar uno solo.
2. Verificar conexión normal del reloj con Galaxy Wearable y Bluetooth/Wi-Fi.
3. Abrir MOTUS Wear en el reloj, otorgar permisos, pulsar Medir pulso. Debe aparecer una notificación permanente MOTUS Wear.
4. Tras medir, el reloj debe mostrar «✓ Sincronizado con teléfono». Si aparece «Teléfono no detectado» o «Enviado · esperando confirmación» revisar enlace y permisos.
5. Abrir MOTUS en el teléfono > Ajustes > MOTUS Wear. Debe aparecer el mismo pulso real y Evolución debe sumar muestras.
6. Apagar la pantalla del reloj durante 1-2 min. Regresar al móvil y comprobar si las lecturas continuaron. La entrega puede ser por lotes dependiendo del firmware y las restricciones de batería.
7. Desde la sesión del teléfono, pulsar Eliminar entrenamiento, cancelar en el diálogo, confirmar después: el entrenamiento NO debe sumar estadísticas al descartarlo.
8. Probar arrastre de cápsula hacia abajo (mantener presionada antes). Comprobar confirmación antes de descartar.

## Límites
- Google Health Services solo permite un entrenamiento activo por reloj. Si otra app está registrando otro entrenamiento, MOTUS no lo sustituye intencionalmente.
- El seguimiento se inicia manualmente en la app del reloj. No se garantiza recuperación si Android cierra el proceso o si Health Services interrumpe la medición.
- Datos fisiológicos informativos, no médicos.
