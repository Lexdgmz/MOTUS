# MOTUS v0.3 · Android · GitHub Actions

Aplicación fitness nativa para Android, desarrollada en Kotlin y Jetpack Compose. **Creada por Alex Chavarin · Con asistencia de ChatGPT**.

## Qué cambia en v0.3

- **Inicio**: imagen grande del usuario en formato editorial (toque sobre ella para editar el perfil); se eliminan las dos tarjetas redundantes «Tu evolución» y «Tu progreso». Queda acceso directo al gimnasio y controles de música.
- **Estadísticas («Tu evolución»)**: anillo de progreso y comparación entre punto inicial, estado actual y meta; sesiones completadas, minutos y fecha de último entrenamiento. El progreso sólo se calcula con medidas efectivamente registradas.
- **Temas**: cambia en Configuración entre **Solar** (naranja/terracota), **Cósmico** (índigo/violeta), **Aurora** (verde/turquesa) y **Atardecer** (borgoña/rosa/coral). Cambian los fondos, botones, acentos, indicadores y otros colores; la selección se guarda en el teléfono.
- **Música**: reproductor integrado en Inicio, Ejercicio y Configuración. Pausa/reproducción, anterior, siguiente, título y artista de la sesión multimedia activa **si la aplicación de música lo permite**. La primera vez abre los ajustes de Android para autorizar «Acceso a notificaciones» para MOTUS, necesario para acceder a las sesiones multimedia de otras apps. No controla Spotify ni YouTube Music si no publican una sesión compatible; MOTUS no instala ni descarga música.
- **Estancia en gimnasio**: selector de **30 a 240 minutos** en saltos de 15 minutos, con accesos directos 30, 60, 90, 120, 180 y 240. Se guarda el último valor seleccionado. No significa que debas entrenar durante las cuatro horas; la intensidad se mantiene conservadora.
- **Descansos**: dos ajustes independientes de **1 a 5 minutos**, uno entre series y otro entre ejercicios. Siguen existiendo temporizador circular y botón de omitir.
- **Avisos de descanso**: ahora se programan con AlarmManager y BroadcastReceiver, soportando hasta cinco minutos sin el límite de tres minutos de un foreground `shortService`. La app mantiene un contador visual preciso mientras está abierta. **Android puede retrasar las notificaciones en segundo plano** si hay restricciones de batería o no permite alarmas exactas; no se promete puntualidad perfecta.
- Se mantienen: Gemini mediante clave introducida en la app y consentimiento, rutina local si la IA falla, imágenes de atletas con textura de cristal y guardado local. Las ilustraciones todavía no son tutoriales anatómicos animados completos.

## Subir a GitHub (repositorio ya existente)

**Repositorio:** `https://github.com/Lexdgmz/MOTUS`.

**Opción recomendada para sustituir todos los archivos sin errores:**

1. Descarga `MOTUS-GitHub-v0.3.zip` y súbelo a tu repositorio con **Code → Add file → Upload files → Commit changes**.
2. Ve a **Code → Codespaces → Create codespace on main**, y abre su terminal (Codespaces puede tener límites de uso según tu plan).
3. Ejecuta:

```bash
unzip -o MOTUS-GitHub-v0.3.zip -d .
rm -f MOTUS-GitHub-v0.3.zip
git add -A
git commit -m "MOTUS v0.3: temas, música y descansos"
git push origin main
```

4. Entra a **Actions**, abre la ejecución más reciente, espera el resultado y descarga `MOTUS-v0.3-debug-APK` desde Artifacts cuando termine en verde.
5. Si falla, envía la primera línea de error real de la compilación, no únicamente el mensaje final de `BUILD FAILED`.

**Alternativa en PC:** descomprime el ZIP y arrastra directamente el contenido de la carpeta (incluyendo `.github` y `signing`) mediante Add file → Upload files. GitHub web puede bloquear las sustituciones; Codespaces suele ser más predecible.

> **Subir el ZIP sin extraerlo NO actualiza la app.** Siempre debe quedar en el repositorio una carpeta `.github/workflows`, una carpeta `app`, el archivo `build.gradle.kts`, etc.

## Actualizar desde v0.2 sin perder datos

El identificador de la app se mantiene como `com.alexchavarin.motus` y se reutilizan preferencias, perfil y foto. Sin embargo, el APK v0.2 de GitHub puede estar firmado con una clave distinta de la v0.3: **Android entonces rechazará instalarlo sobre el anterior**. No desinstales v0.2 si necesitas conservar esos datos: al desinstalar se borrarán. Anota antes las medidas y datos del perfil. Esta versión añade una clave de *debug* fija en `signing/motus-debug-only.jks` que permite mantener la misma firma entre futuras compilaciones de v0.3 y posteriores (si se conserva exactamente ese archivo).

**Importante:** la clave de firma de pruebas forma parte del proyecto. **NO debe utilizarse para una publicación en Google Play, un APK distribuido públicamente ni un lanzamiento de producción.** En producción habrá que usar una clave privada protegida y otro flujo de firma. La firma v0.3 no recupera la firma anterior.

## Gemini y datos personales

La API key personal de Gemini no va en el código ni en el APK. En MOTUS → Configuración, pega tu clave de AI Studio y da consentimiento para enviar las métricas físicas; se almacena cifrada con Android Keystore. Esta es una configuración BYOK pensada para prueba individual, no apropiada para distribución masiva. Para lanzar MOTUS públicamente usa un backend o Firebase AI Logic/App Check, políticas de privacidad y control de costos.

## Archivos principales

- `app/src/main/java/com/alexchavarin/motus/MainActivity.kt`: pantallas, navegación y entrenamiento.
- `MotusThemes.kt`: cuatro temas independientes; se guarda selección.
- `MotusMedia.kt`: control de sesión multimedia activa + acceso de notificaciones.
- `WorkoutRestService.kt`: programación de alarmas de descanso y aviso final, sin servicio foreground.
- `GoalProgressCard.kt`: anillo con los datos reales de meta y peso/% grasa.
- `MotusData.kt`: perfil y preferencias sin romper el almacenamiento de v0.2.
- `.github/workflows/android.yml`: compilación del APK en GitHub.
- `signing/motus-debug-only.jks`: firma **de pruebas** estable para futuras versiones.

## Validación

Se comprobaron los archivos XML, el YAML de GitHub Actions, la estructura del proyecto y el keystore; en este entorno no contamos con SDK Android ni las dependencias Compose para compilar un APK completo. **No está comprobado todavía que compile sin errores en GitHub**. La acción del repositorio es la validación definitiva. Este proyecto no diagnostica enfermedades ni sustituye una evaluación profesional del ejercicio.
