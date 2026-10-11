# MOTUS v0.5 · Health Connect + Luz Viva

Aplicación Android en Kotlin y Jetpack Compose. Creada por **Alex Chavarin**, con asistencia de ChatGPT. Proyecto privado de pruebas preparado para GitHub Actions.

## Funcionalidades de esta actualización

- **Inicio editorial**: foto de perfil a pantalla completa, reflejo de luz animado, una tarjeta translúcida con pasos, distancia, objetivo y rutinas completadas. Navegación flotante Inicio / Gym / Evolución / Historial / Ajustes.
- **Datos reales y permisos granulares**: conexión opcional con **Health Connect**, con autorización de lectura de pasos y distancia. Hace agregación desde medianoche a la hora actual, sin mezclar dos fuentes para evitar duplicados. Si hay pasos pero no distancia en Health Connect, se ofrece una **estimación** a partir de los pasos y altura.
- **Alternativa del móvil**: si Health Connect no proporciona datos, MOTUS puede leer el sensor `TYPE_STEP_COUNTER` con permiso `ACTIVITY_RECOGNITION`. El contador comienza con la primera lectura del día mientras la app está observándolo y **no afirma recuperar los pasos de toda la jornada**. La distancia del sensor es siempre una estimación basada en la altura, no GPS.
- **Cuatro temas completos**: Solar y Aurora (superficies claras); Cósmico y Atardecer (superficies oscuras). Cambian fondos, reflejos, paneles, textos, botones, pictogramas y controles. Tema persistente desde la selección junto a la selfie durante onboarding.
- **Fondo con luz viva**: degradados animados con manchas radiales desplazándose en bucle de forma suave; la fotografía en Inicio tiene su propio reflejo animado.
- **Ejercicio minimalista**: sin maniquí en la pantalla activa; temporizador numérico, regla de avance animada, próxima serie/ejercicio, completar serie, saltar ejercicio y módulo de reproducción multimedia. Descansos conservan su esfera líquida.
- **Historial propio**: entrenamientos registrados, tiempo total y última sesión; Evolución se concentra en progreso de meta y galería fotográfica.
- Se conservan Gemini con clave cifrada localmente, reordenamiento de ejercicios, registro local, descansos 1-5 min, tiempo disponible 30-240 min, galería fotográfica y alertas.

## Health Connect: aclaración esencial

Health Connect **no es una cuenta Google Health a la que se ingresa con correo**. Es la plataforma de datos de salud y actividad de Android. Los datos disponibles dependen de los proveedores conectados y los permisos concedidos. Android 14+ puede incluir pasos registrados directamente por el dispositivo en determinadas versiones/SDK Extension; en otros teléfonos puede requerir una app fuente. La falta de datos no se reemplaza por cifras ficticias.

MOTUS pide únicamente `READ_STEPS` y `READ_DISTANCE` para Health Connect, y `ACTIVITY_RECOGNITION` para el sensor. Todos son opcionales. La información se procesa localmente, no se transmite a Gemini ni a un servidor. Fotos y perfil siguen guardados localmente. En Health Connect se pueden revocar los permisos.

Para instalar sobre v0.4: se conservan `applicationId`, archivo de firma de pruebas desde v0.3 y preferencias locales. La instalación sobre el APK firmado con la misma clave debería conservar el perfil y fotos. **No desinstales la versión anterior** si quieres conservar tus datos; si hay conflicto de firma, detente antes de desinstalar.

## Subir MOTUS v0.5 desde GitHub web y Codespaces

Repositorio: `https://github.com/Lexdgmz/MOTUS`

1. Descarga `MOTUS-GitHub-v0.5.zip` y súbelo a la **raíz** del repositorio desde **Code → Add file → Upload files**. Confirma el commit.
2. Abre **Code → Codespaces**, selecciona un Codespace de `main` y abre una terminal.
3. **Primero sincroniza el Codespace**, después extrae la actualización:

```bash
git status
git pull --rebase origin main
unzip -o MOTUS-GitHub-v0.5.zip -d .
rm -f MOTUS-GitHub-v0.5.zip
git add -A
git commit -m "MOTUS v0.5: Health Connect y Luz Viva"
git push origin main
```

Si `git status` muestra cambios locales antes del pull, **no ejecutes `git pull --rebase` todavía**: guarda/commitea tus cambios o pide ayuda para resolverlo. Si aparece `CONFLICT`, **detente** antes de continuar. Nunca uses `git push --force` para resolverlo.

4. Abre **Actions**. Si el workflow termina en verde, descarga `MOTUS-v0.5-debug-APK` desde **Artifacts**. Si falla, comparte la primera línea `e:`/`error:` y contexto del paso «Compilar APK».

### Estado de pruebas

Se verificaron el contenido del ZIP, los XML y el workflow YAML, pero **no se ejecutó una compilación Android completa en este entorno**. Health Connect requiere pruebas de permisos y lectura en un dispositivo Android real. Los datos dependen de sensores, sistema y apps conectadas.

### Publicación

`signing/motus-debug-only.jks` es una clave de **pruebas, compartida** para builds privados; nunca distribuir en Google Play ni publicar un APK de producción firmado con esa clave. Usa una clave privada almacenada fuera del repositorio para releases públicas.
