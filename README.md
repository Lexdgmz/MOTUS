# MOTUS v0.4 · Actualización para GitHub Actions

App de entrenamiento Android en Kotlin y Jetpack Compose. Creada por **Alex Chavarin**, con asistencia de ChatGPT.

## Cambios implementados

- **Bienvenida centrada**: «Bienvenido a MOTUS», «¿Estás listo?», «Hoy es un buen día para entrenar.»; botón Comenzar y transición de pantalla a una capa desenfocada que revela la siguiente pantalla.
- **Pantalla de perfil**: fotografía de avatar y elección entre los cuatro temas (Solar, Cósmico, Aurora, Atardecer) en el mismo flujo inicial. El usuario puede cambiar el tema después en Configuración.
- **Inicio**: retrato grande con integración de transparencia y degradado, botón «¡Estoy en el gym!» y controles de música que ya existían en v0.3. El avance y la comparación de objetivos permanecen en Estadísticas.
- **Liquid press**: compresión y rebote elástico de botones principales y superficies seleccionables. Es una aproximación nativa optimizada inspirada en la referencia, no una copia pixel por pixel ni un shader de refracción física.
- **Lista del entrenamiento**: botón con flechas en cada ejercicio que permite sustituirlo por otro de una categoría compatible **antes de iniciar la sesión**. El cambio se guarda localmente.
- **Ejercicio activo**: maniquí minimalista de cristal formado por segmentos articulados que se animan en bucle; proporciona orientación visual, **no** una demostración biomecánica validada de técnica.
- **Descanso**: esfera de cristal líquido con luz, ondas de energía y transparencia/tono que disminuye al terminar el tiempo, vinculada al contador real. Mantiene notificaciones de descanso y control de música.
- **Resultados visibles**: nueva galería privada en Estadísticas. Permite abrir la cámara del teléfono y guardar fotos de resolución original en archivos locales privados, verlas y eliminarlas. **No sincroniza ni transmite fotografías**.
- **Pantallas adaptativas**: contenido centrado con ancho máximo en superficies muy amplias y galería con más columnas en tablets. Permite cambiar el tamaño/orientación y conservar la experiencia en pantallas compactas. **No incluye aún interfaz de navegación con control remoto exclusiva para Android TV**.
- Se conservan Gemini BYOK con clave cifrada localmente, temas, preferencias, registros de sesiones, tiempos 30–240 minutos y descansos de 1–5 minutos.

## Funciones aplazadas

- **Health Connect**: se integrará en otra versión con selección granular y aprobación de permisos de salud; **no está implementado en v0.4**.
- La animación de maniquí es una representación simplificada en Compose, no movimiento 3D con articulaciones médicamente precisas.
- Los botones tienen elasticidad y capas de vidrio, no refracción física avanzada con RuntimeShader.

## Actualización desde el repositorio ya creado

Repositorio: `https://github.com/Lexdgmz/MOTUS`

1. Descarga `MOTUS-GitHub-v0.4.zip`.
2. Sube el archivo ZIP al **directorio raíz** de tu repositorio GitHub en **Code → Add file → Upload files → Commit changes**.
3. Abre **Code → Codespaces**, inicia un Codespace desde la rama `main` y abre Terminal.
4. Ejecuta:

```bash
unzip -o MOTUS-GitHub-v0.4.zip -d .
rm -f MOTUS-GitHub-v0.4.zip
git add -A
git commit -m "MOTUS v0.4: glass motion y galería"
git push origin main
```

5. Entra en **Actions**. Si finaliza correctamente, abre la ejecución y descarga **MOTUS-v0.4-debug-APK** en Artifacts.
6. Si falla, abre la sección «Compilar APK» y comparte la primera línea `e: ...` o `error: ...` y varias líneas anteriores.

> **No basta con subir el ZIP.** GitHub Actions usa la carpeta `app/` y `.github/workflows/android.yml` descomprimidas. Los comandos anteriores reemplazan los archivos y guardan todos los cambios.

## Instalación y datos

Se mantiene `applicationId = com.alexchavarin.motus` y la firma de **pruebas** incluida desde v0.3. Si la app instalada fue firmada con el mismo keystore, puedes actualizar conservando perfil e historial. Si Android señala conflicto de firma, **no desinstales** sin respaldar o apuntar tus datos, ya que la desinstalación borra los archivos privados de perfil y fotografías.

Esta clave de firma de pruebas está incluida en el proyecto y **no debe utilizarse para distribuir la aplicación en producción**. Para publicar necesitarás gestionar una clave privada fuera del repositorio.

Los datos y fotografías se guardan en el almacenamiento privado local. No se requiere permiso de cámara para abrir la aplicación de cámara externa mediante el contrato Android `TakePicture`; Android concede acceso temporal al URI del archivo. El repositorio no contiene datos personales ni la API key de Gemini.

## Archivos nuevos/actualizados

- `MainActivity.kt`: transiciones, onboarding, interfaz y cambio de ejercicios.
- `MotionGlass.kt`: esfera de descanso y el rebote líquido.
- `GlassExerciseVisual.kt`: maniquí articulado nativo.
- `ExerciseAlternatives.kt`: sustituciones por grupos compatibles.
- `ProgressGallery.kt`: cámara y galería privada.
- `res/xml/file_paths.xml`: acceso a archivos mediante FileProvider.
- `AndroidManifest.xml`: proveedor para fotografía.
- `.github/workflows/android.yml`: compilación GitHub Actions de v0.4.

## Verificación realizada

Revisado: estructura del proyecto, versiones, rutas, sintaxis de XML, sintaxis de GitHub Actions y contenido de ZIP. La inspección Kotlin local no es una compilación Android debido a la ausencia del SDK y bibliotecas Android/Compose en este entorno. **La compilación real debe verificarse en GitHub Actions antes de confirmar que el APK funciona.**
