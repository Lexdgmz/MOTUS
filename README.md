# MOTUS v0.2 · Android · GitHub Actions

**Creada por Alex Chavarin · Con asistencia de ChatGPT.**

Proyecto Android en Kotlin + Jetpack Compose, listo para *intentar compilar* en GitHub Actions. El código se ha revisado estáticamente; el APK debe verificarse en tu cuenta GitHub, ya que este entorno no tiene el SDK Android/Gradle para compilarlo.

## Cambios frente a v0.1

- Bienvenida editorial de pantalla completa. Usa la foto del usuario cuando ya se registró y una ilustración de cristal predeterminada antes de tenerla; ahora se muestra al abrir MOTUS y lleva a Home si existe un perfil.
- Vista grande de la fotografía elegida en Perfil (además del avatar redondo).
- Se eliminó el icono decorativo de la tarjeta central; ahora hay una gráfica real de **valor inicial / valor actual / meta**. Edita el perfil y añade **peso objetivo** o **porcentaje objetivo de grasa**. Para resistencia, cuenta sesiones registradas en la semana actual.
- Seis ilustraciones originales de atletas con aspecto de cristal: caminadora, sentadilla, jalón, press, bicicleta y curl. Tienen microanimación de desplazamiento suave, **todavía NO son animaciones anatómicas de cada repetición**. No deben tomarse como instrucciones de técnica.
- Gemini: consulta `/v1beta/models` con la clave de usuario, verifica `supportedGenerationMethods`, elige modelos compatibles y prueba otro si el anterior devuelve 404. Conserva detalles de error más claros y la rutina local como alternativa. Google puede seguir dando 404 incluso para modelos publicados, o agotar cuotas.
- Si la clave y el consentimiento están configurados, se consulta Gemini **automáticamente** al seleccionar el tiempo en «¡Estoy en el gym!»; puede volver a intentarse manualmente.
- Descanso: permiso de notificación Android 13+, notificación persistente durante el descanso y aviso de «Descanso terminado» con nombre del siguiente ejercicio o serie. Implementación con foreground service `shortService` para descansos de 30–90 s. Los sistemas con ahorro agresivo de batería pueden retrasar avisos.
- Preferencias de avisos y vibración en Configuración; para vibración del canal ya creado, Android puede requerir cambiarla también en Ajustes del sistema.
- Cuenta regresiva calculada con reloj monotónico, evitando desajustes por recomposiciones mientras el proceso sigue vivo.
- Conserva el mismo `applicationId` y preferencias locales de v0.1, siempre que Android permita actualizar sin desinstalar.

## Subirlo a tu repositorio EXISTENTE

Repositorio: `https://github.com/Lexdgmz/MOTUS` (privado).

**Camino A: desde computadora, sin terminal**
1. Descarga `MOTUS-GitHub-v0.2.zip` y descomprímelo en tu computadora.
2. Dentro de la carpeta descomprimida, **selecciona su contenido** (archivos y carpetas, incluida `.github`; NO selecciones solo la carpeta padre).
3. En GitHub: `MOTUS → Code → Add file → Upload files` y arrastra todos los archivos y carpetas al área de subida, sustituyendo los anteriores.
4. Si la interfaz web impide sobrescribir algún archivo, usa el camino B.
5. Confirma con `Commit changes` en `main`. Después abre `Actions` y la nueva ejecución.

**Camino B: fiable con GitHub Codespaces**
1. En `MOTUS → Code → Add file → Upload files`, sube **solo** `MOTUS-GitHub-v0.2.zip` y confirma el commit.
2. Abre `Code → Codespaces → Create codespace on main` (puede tener límites/costos según cuenta).
3. Abre la terminal del Codespace y pega:

```bash
unzip -o MOTUS-GitHub-v0.2.zip -d .
rm -f MOTUS-GitHub-v0.2.zip
git add -A
git commit -m "Actualizar MOTUS a v0.2"
git push origin main
```

4. Ve a **Actions → MOTUS - Compilar APK**. Si termina en verde, abre la ejecución y descarga `MOTUS-v0.2-debug-APK` en Artifacts. Descomprime el artifact para obtener `app-debug.apk`.

**Nota:** subir solo el ZIP sin descomprimirlo NO actualiza el código que compila GitHub. Si GitHub ejecuta un workflow al subir inicialmente el ZIP, ignora esa ejecución; la nueva versión se compilará cuando esté extraído y confirmado el proyecto.

## Gemini y privacidad

- **No subas tu clave** de AI Studio a GitHub, ni como texto en un archivo ni en `BuildConfig`. La introduces dentro de MOTUS en Configuración, con un consentimiento específico para compartir las métricas físicas con Gemini.
- Se guarda cifrada localmente con Android Keystore para uso individual de pruebas. Las llamadas salen directamente del teléfono usando tu clave. **No es un método adecuado para publicar una app multiusuario.** Para publicar, integrar Firebase AI Logic + App Check o un backend autenticado con límites de gasto.
- No se envía el nombre ni la fotografía a Gemini. Datos enviados: edad, medidas, objetivo, experiencia, días y limitaciones.
- Si la API está inaccesible, la sesión local sigue disponible sin Internet.
- La disponibilidad y facturación de modelos dependen de Google AI Studio y de tu proyecto. Este proyecto **no asegura** que un 404 externo pueda resolverse si el proveedor falla.

## Instalar sin perder los datos

El APK debug de GitHub puede estar firmado con una clave distinta en cada runner. Si Android indica «la app no se instaló» por un conflicto de firma, **no desinstales inmediatamente si te importan tus datos**: la desinstalación elimina el perfil, el historial y la clave local. Antes de usar actualizaciones habituales hace falta firma persistente y respaldo/exportación de datos.

## Archivos principales

- `.github/workflows/android.yml`: compila debug con Java 17, Gradle 8.13 y SDK 36.
- `app/src/main/java/com/alexchavarin/motus/MainActivity.kt`: pantallas, temporizadores y navegación.
- `.../MotusData.kt`: perfil y datos persistidos.
- `.../GoalProgressCard.kt`: comparación cuantitativa de meta y estado actual.
- `.../GeminiService.kt`: consulta dinámica de modelos + respuesta de rutina segura del catálogo.
- `.../GlassExerciseVisual.kt`: assets de cristal y efecto suave de movimiento.
- `.../WorkoutRestService.kt`: notificaciones de descanso con servicio de corta duración.
- `app/src/main/res/drawable-nodpi/glass_*.webp`: seis ilustraciones de cristal.

## Notas de seguridad

Es una herramienta de actividad física general. Las recomendaciones de IA no están validadas individualmente por un profesional. No utilizar ante lesiones o situaciones de riesgo sin consultar a un profesional; detenerse ante dolor o mareo. Las figuras visuales son decorativas e ilustrativas.
