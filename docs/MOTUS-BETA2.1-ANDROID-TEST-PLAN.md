# MOTUS Beta 2.1 · Plan de pruebas en teléfono Android

**Artefacto previsto:** `MOTUS-6.0.0-Beta2.1-Android-APK`.
**Base:** 6.0.0 Beta 1.1, `versionCode=194`. **Candidata:** Beta 2.1, `versionCode=195`.
**Paquete de depuración conservado:** sufijo `.alpha` y firma de pruebas existente.

## Instalación sin pérdida de datos
- [ ] Instalar Beta 2.1 ENCIMA de Beta 1.1, sin desinstalar.
- [ ] Confirmar que perfil, dietas, rutinas personales, historial, temas y permisos permanecen intactos.
- [ ] Comprobar que no se genera una segunda instalación de MOTUS.

## Sesión y temporizador
- [ ] Iniciar entrenamiento y comprobar que se guarda antes de mostrar la sesión.
- [ ] Pausar, continuar, pasar a descanso, retomar y finalizar sin pérdida de segundos.
- [ ] Minimizar, bloquear pantalla y cambiar de aplicación; no debe aparecer ninguna cápsula.
- [ ] Verificar notificación persistente de entrenamiento con tiempo y botón de retorno.
- [ ] Denegar permiso de superposición (ya no solicitado): la sesión debe funcionar normalmente.
- [ ] Denegar permiso de notificaciones: la aplicación debe seguir permitiendo guardar sesiones.
- [ ] Volver desde la notificación, recuperar progreso y comprobar que no se crea otra sesión.

## Consistencia de registros
- [ ] Finalizar un entrenamiento una vez y verificar una sola entrada de historial y estadísticas.
- [ ] Pulsar Finalizar reiteradamente: no duplicar sesiones ni premios.
- [ ] Cerrar o interrumpir la aplicación durante una sesión; restaurar y finalizar.
- [ ] Reintentar finalización tras una falla de escritura simulada, sin perder el checkpoint.
- [ ] No superar accidentalmente los minutos registrados ni contar sesiones canceladas.

## Validación de salida
- [ ] Compilación `:app:assembleDebug` verde.
- [ ] Pruebas manuales sin bloqueos P0.
- [ ] Capturas de la notificación y de la restauración de sesión.
- [ ] APK usable en Android 16, probada en teléfono real.

**Formato de incidencia:** `B21-XX | dispositivo/Android | pasos | esperado | observado | gravedad`.

No marcar Beta 2.1 como completada hasta que todas las pruebas aplicables estén verificadas. No distribuir como versión pública: la firma es exclusivamente de depuración.
