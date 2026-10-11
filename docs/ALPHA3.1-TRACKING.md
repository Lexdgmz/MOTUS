# MOTUS Alpha 3.1 · Seguimiento GPS con pantalla bloqueada

## Qué se incorpora
- Servicio de ubicación foreground con notificación persistente mientras el usuario haya activado el seguimiento en Caminar, Correr o Ciclismo.
- Permiso de ubicación precisa solicitado al usuario al tocar Activar GPS o Iniciar seguimiento GPS. No se solicita ACCESS_BACKGROUND_LOCATION.
- El servicio puede seguir tomando puntos GPS si cierras la pantalla de sesión o bloqueas el móvil, siempre que Android conserve el servicio y los permisos.
- Pausar y Continuar la rutina pausan y reanudan la captura GPS.
- Botón de detener GPS dentro de la sesión y acción Detener GPS en la notificación.
- Distancia, velocidad, altitud y recorrido orientativo, guardados exclusivamente en el almacenamiento privado del teléfono; sin envío a Gemini.
- Si se rechaza el permiso, se apaga el GPS o falla el servicio, el temporizador sigue siendo funcional. No se inventan distancias.

## Privacidad y límites
- El usuario debe iniciar el GPS desde una pantalla visible. Android no permite iniciar arbitrariamente un servicio de ubicación desde segundo plano, salvo excepciones específicas.
- La notificación de MOTUS indica cuándo está activo el seguimiento. Desaparece cuando se finaliza el entrenamiento o se detiene el GPS.
- Las rutas no se suben a ningún servidor. Las coordenadas se almacenan localmente en SharedPreferences.
- El servicio no reinicia automáticamente después de un reinicio del dispositivo, cierre forzado o algunas restricciones agresivas de batería.
- Todavía se conserva solo la última ruta completa; exportación GPX e historial de múltiples rutas están pendientes.
- Las rutas GPS y la altitud son aproximadas. No usar como herramienta de seguridad ni navegación.
- El reloj Galaxy Watch 5 todavía no transmite datos.

## Pruebas propuestas
1. Caminar > Iniciar entrenamiento > Activar GPS > permitir ubicación precisa.
2. Bloquear pantalla, caminar varios minutos, desbloquear y verificar aumento de distancia.
3. Cambiar a Historial y volver a la sesión: GPS debe seguir mientras la notificación esté activa.
4. Pausar sesión y comprobar que no se incremente la distancia.
5. Reanudar sesión y volver a comprobar.
6. Detener GPS desde la notificación y revisar que se detenga la captura.
7. Finalizar la sesión: la notificación desaparece y el resultado aparece en Historial.
8. Repetir con permiso denegado y con ubicación del teléfono apagada.
9. Verificar el temporizador minimizado y que el resto de MOTUS no cambie.

## En una siguiente versión
- Mapas, rutas múltiples, GPX, avisos de señal y registro por deporte.
- Wear OS + Health Services para el Galaxy Watch 5.
