# MOTUS Wear · Alpha 4

## Entrega inicial sin Firebase
- Aplicación complementaria en \`:wear\` con \`minSdk=30\`, interfaz OLED para pantallas circulares y botón **Medir pulso**.
- Lee el sensor **real** de frecuencia cardíaca por Android Health Services \`MeasureClient\` 1.1.0, previa autorización del usuario.
- MOTUS Wear transmite latidos por minuto (LPM) y hora de medida mediante \`Wearable MessageClient\` 20.0.1 al teléfono vinculado.
- En el móvil, \`WearableListenerService\` acepta y valida las lecturas de pulso. Solo aparecen si se recibieron en los últimos 35 segundos: no se muestran valores simulados ni históricos.
- La tarjeta está disponible siempre en Ajustes. En Inicio y Sesión solo aparece cuando existe una lectura reciente.
- Ambas aplicaciones se compilan con **el mismo packageId debug** (\`com.alexchavarin.motus.alpha\`) y certificado de desarrollo común. Es necesario para Wear OS Data Layer.
- El cambio es local entre teléfono y reloj. Ningún dato cardíaco se envía a Gemini, Firebase o servidores propios.

## Instalación
1. En GitHub Actions, descargar **MOTUS-1.0-Alpha4-Android-APK** e instalarlo en el teléfono, sustituyendo la alfa anterior.
2. Descargar **MOTUS-1.0-Alpha4-WearOS-APK** e instalarlo en el Galaxy Watch 5 emparejado. El reloj requiere su propia instalación: instalar solamente el APK del móvil NO instala la app del reloj.
3. El reloj requiere depuración inalámbrica o ADB para instalar el APK de pruebas. No se distribuye automáticamente a través de Galaxy Wearable; Firebase lo configuraremos después.
4. Abrir MOTUS Wear, conceder permiso de pulso, pulsar **Medir pulso**, verificar lectura LPM.
5. Abrir MOTUS en el teléfono > Ajustes > MOTUS Wear y revisar conexión y lectura recibida. Esperar unos segundos para que llegue la primera medida.

## Límites de Alpha 4
- La medición es **en primer plano** mientras la app esté abierta en el reloj. Cerrar la app, bloquear la pantalla o cambiar a otra app puede detener la captura; no se promete monitoreo de entrenamiento en segundo plano.
- Para monitorizar una actividad con la pantalla apagada, en la siguiente fase se usará \`ExerciseClient\` y un servicio apropiado con notificación/consentimiento.
- El emparejamiento debe existir previamente a través de Samsung Galaxy Wearable.
- No hay sincronización de pulso con Firebase o Health Connect y no se mantienen historiales cardíacos.
- La disponibilidad y frecuencia de actualizaciones del sensor dependen del firmware del Galaxy Watch y de Health Services.
- MOTUS no sustituye un dispositivo médico.

## Pruebas
1. Solicitar permisos correctos en Wear OS 5.1 o menos (\`BODY_SENSORS\`) y Wear OS 6 o superior (\`READ_HEART_RATE\`).
2. Lectura real y comunicación con app del teléfono, ambos dispositivos conectados.
3. Apagar el reloj o cerrar la app: después de ~35 segundos el teléfono debe mostrar "sin lectura reciente" y desaparecer la mini tarjeta de Inicio.
4. Denegar el permiso: no medir ni enviar pulsaciones inventadas.
5. Entrar y salir de ajustes, activar OLED, iniciar gimnasio/correr con GPS; nada debe reiniciar el entrenamiento.
6. Comprobar que el APK del reloj y del teléfono tengan el mismo certificado debug para el Data Layer.

## Después
- Alpha 4.1: registrar sesiones reales de ejercicio con Health Services ExerciseClient, sincronizar entrenamiento con la pantalla del reloj apagada, añadir distancia y métricas compatibles para ciclismo/correr/natación.
- Firebase y autenticación Google/ChatGPT se dejan para una etapa posterior por decisión del usuario.
