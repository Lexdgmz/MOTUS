# MOTUS | Tu movimiento. Tu ritmo.

Aplicación Android de entrenamiento en Kotlin y Jetpack Compose. **Versión 0.1, prototipo inicial.**

**Creada por Alex Chavarin · Con asistencia de ChatGPT.**

## Lo que funciona ahora

- Pantalla de bienvenida con icono de mancuerna en vidrio esmerilado.
- Registro de avatar, nombre, edad, peso, altura, % de grasa opcional, meta, experiencia, días disponibles y limitaciones.
- Datos del perfil almacenados en el teléfono; no se requiere cuenta.
- Home con tarjeta «¡Estoy en el gym!».
- Selección de sesión de 30 a 90 min.
- Rutina local funcional, aun sin internet, y posibilidad de pedir una nueva a Gemini.
- Pantalla de entrenamiento: ilustración esquemática animada, series, cuenta regresiva, pausar, completar serie.
- Descansos con un gran reloj circular color azul, configurables en Ajustes (30/45/60/90 s).
- Histórico básico de sesiones y minutos, almacenado de forma local.
- Clave personal de Gemini cifrada con Android Keystore (uso de prueba), sin incluirla en el repositorio.
- GitHub Actions: compila el APK al recibir un cambio en `main` o al ejecutar manualmente.

## Próximas versiones

- Controles reales del reproductor multimedia del teléfono (permiso de acceso a notificaciones/sesiones multimedia cuando proceda).
- Catálogo de demostraciones específicas para cada ejercicio (la animación v0.1 es genérica y orientativa).
- Historial detallado de cargas, repeticiones, RPE, calendarios y evolución semanal.
- Revisión de seguridad y programas progresivos por grupo muscular.
- Firma persistente de APK, para actualizar sin reinstalar ni perder datos.
- Integración Gemini apta para distribución mediante Firebase AI Logic + App Check o backend propio.

## Requisitos de compilación

- GitHub Actions (incluido, **sin necesidad de tener Android Studio**).
- Java 17, Gradle 8.13, Android SDK 36; GitHub los instala.
- AGP 8.13.2 + Kotlin 2.2.20 + Compose BOM 2025.09.00.
- Android 8.0 (API 26) o posterior.

## Crear el repositorio y subir la app

1. Abre <https://github.com/new> y crea un repositorio **MOTUS** (privado recomendado). No actives «Add a README», `.gitignore` ni licencia: el ZIP ya incluye archivos propios.
2. Descomprime `MOTUS-GitHub-v0.1.zip` y sube **el contenido** de la carpeta a la raíz del repositorio. Deben verse las rutas `app/`, `.github/workflows/android.yml`, `build.gradle.kts`, etc. No subas el ZIP sin extraer si quieres que GitHub compile.
3. Confirma los archivos en la rama `main`.
4. Abre la pestaña **Actions** y entra en **MOTUS · Compilar APK**. Si GitHub pregunta si habilitar flujos de trabajo, autorízalo.
5. Al terminar en verde, abre la ejecución y baja hasta **Artifacts**. Descarga `MOTUS-v0.1-debug-APK`, descomprime el ZIP del artifact e instala `app-debug.apk` en Android.

### Si estás usando solamente el teléfono

Para trabajar sin computadora, empieza con el repositorio vacío y haz esto:

1. En la página del repositorio, elige **uploading an existing file**, selecciona `MOTUS-GitHub-v0.1.zip` desde la carpeta Descargas y pulsa **Commit changes**. Eso crea la rama `main` con el ZIP.
2. Abre **Code → Codespaces → Create codespace on main** (si tu cuenta tiene acceso).
3. En la terminal del Codespace ejecuta estos comandos para extraer todos los archivos en la raíz y subirlos a GitHub:

```bash
unzip -o MOTUS-GitHub-v0.1.zip
rm MOTUS-GitHub-v0.1.zip
git add .
git commit -m "Inicializar MOTUS v0.1"
git push origin main
```

Si subes el archivo con otro nombre, cambia el nombre en los comandos. En ciertas interfaces móviles, subir carpetas completas desde «Upload files» no funciona; Codespaces permite descomprimir desde la terminal.

## Gemini

1. Genera una clave en <https://aistudio.google.com/api-keys>.
2. En MOTUS abre **Configuración → Gemini AI**.
3. Pega tu clave y pulsa **Guardar clave** (permanece cifrada localmente en el teléfono).
4. Lee y acepta el consentimiento opcional para que se envíen **solo** tus medidas, meta, experiencia y limitaciones.
5. En **¡Estoy en el gym! → Ver mi rutina → Personalizar con Gemini ✦** se solicita una sesión a Gemini Flash.

**Seguridad:** nunca pegues la clave en un issue, captura, commit o GitHub Actions. Un secreto de GitHub que se incorpore al código/BuildConfig también puede extraerse del APK. La modalidad actual es «bring your own key» para uso personal en prototipo. Para distribuir a terceros, crear integración protegida con cuotas, autenticación y límites de costo. Google procesa los datos enviados bajo sus condiciones de uso.

Si no hay clave, internet, cuota o consentimiento, funciona la rutina local. La IA solo selecciona IDs de un catálogo validado; la app limita series, descansos y duración.

## Notas importantes de v0.1

- **APK de depuración.** Los runners de GitHub podrían firmar cada APK con un certificado debug diferente: las siguientes compilaciones podrían requerir desinstalar la anterior, lo cual borra los datos locales. Configuraremos firma estable en una versión posterior antes de confiar datos de larga duración.
- **Sin revisión de ejecución real todavía:** este ZIP está preparado para que GitHub haga la compilación inicial. Si una dependencia o API arroja error en Actions, comparte el registro y lo corregimos.
- El registro de sesiones cuenta entrenamientos terminados, no ejercicios parciales. El tiempo registrado es el tiempo transcurrido, no el seleccionado.
- La foto se copia al almacenamiento interno privado de la app y jamás se manda a Gemini.
- No usar para prescribir ejercicio ante lesiones, embarazo u otras condiciones médicas sin orientación profesional; interrumpe ante dolor o mareos.
- Al no tener cuenta, los datos no se sincronizan y se pierden si desinstalas la app. La copia de seguridad será una función futura.

## Colores

| Rol | Color |
| --- | --- |
| Naranja principal | `#FD9426` |
| Azul descanso | `#5FC9F8` |
| Azul funcional | `#147EFB` |
| Amarillo aviso | `#FECB2E` |
| Rosa final de cuenta | `#FC3158` |
| Verde éxito | `#53D769` |
| Rojo error | `#FC3D39` |
| Gris | `#8E8E93` |

## Estructura

```
.github/workflows/android.yml         Compilación en GitHub
app/build.gradle.kts                 Dependencias y SDK
app/src/main/AndroidManifest.xml    App Android
app/src/main/java/com/alexchavarin/motus/
  MainActivity.kt                    Interfaz y navegación Compose
  MotusData.kt                       Perfil, progreso, rutinas, cifrado
  GeminiService.kt                   Solicitud REST a Gemini
app/src/main/res/drawable-nodpi/     Icono MOTUS
icono-MOTUS.png                      Icono original incluido
```

## Creditos

Diseño y concepto: Alex Chavarin. Desarrollo asistido por ChatGPT. Icono de mancuerna en vidrio esmerilado creado para MOTUS.
