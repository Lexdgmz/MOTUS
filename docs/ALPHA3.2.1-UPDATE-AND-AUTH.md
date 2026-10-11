# MOTUS Alpha 3.2.1 · Avatar OLED y plan de distribución/autenticación

## Entregado
- Se elimina la regla OLED que recortaba la selfie a un 47 % de la altura.
- El avatar ocupa el 100 % de la misma superficie tanto en modo OLED como normal, con la misma escala ContentScale.Crop y alineación.
- Los modos se diferencian únicamente en capas superpuestas, con animación de oscurecimiento de 520 ms al cambiar tema.
- Ajustes indica la versión instalada y permite abrir de forma autenticada en el navegador la página de builds del repositorio privado.
- No se alteran rutas GPS, temporizadores, música, rutina, datos de salud ni el control del tema OLED.

## Actualizaciones: situación actual
- GitHub Actions compila y permite descarga MANUAL de APK; no hay OTA real aún.
- GitHub repo privado: no incluir PAT en APK, ni poner secretos en enlace de descarga.
- La opción recomendada para distribución restringida es Firebase App Distribution: CI publica el APK después de una compilación verificada; probadores autorizados pueden obtener la actualización.
- Las instalaciones requieren consentimiento del usuario. No prometer actualización silenciosa.
- Antes de distribución a usuarios externos se requiere identidad de firma protegida: la keystore debug del repositorio NO debe usarse para producción.

## Autenticación e IA pendientes de habilitación
- Google Sign-In + Firebase Authentication y Firebase AI Logic + App Check: faltan proyecto Firebase, registro del package name de Alpha y configuración nativa. No introducir secretos de backend en git.
- ChatGPT: Sign in with ChatGPT para apps participantes; modalidad de open source con consentimiento separado para uso de plan en inferencia elegible. Requiere confirmar elegibilidad de MOTUS y seguir flujo oficial OAuth PKCE. NO habilitar botón que simule login.
- La app continúa con rutinas locales y BYOK Gemini sin cambios. La autenticación no usa automáticamente la API Gemini.

## Pruebas en teléfono
1. Con selfie configurada, alternar OLED y Solar: comprobar que ni posición ni tamaño cambien.
2. Cambiar OLED con Cósmico / Aurora / Atardecer: asegurar contraste del texto.
3. Confirmar versión 1.0.0-alpha3.2.1 en Ajustes.
4. Pulsar Ver nuevas versiones: debe abrir el navegador con GitHub Actions.
5. Cambiar tema durante entrenamiento y regresar: misma serie y tiempo restante.
