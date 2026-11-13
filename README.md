# MOTUS 6.0.0 Beta 2.1 · Android

Aplicación para entrenamientos, nutrición, bienestar y seguimiento deportivo. La rama activa de desarrollo es **`beta-2.1`**, basada en `beta-1.0` (Beta 1.1).

> **Importante:** Beta 2.1 es una versión de pruebas en desarrollo. Solo se publicará una APK Android para teléfonos. Las variantes Wear OS y optimizaciones exclusivas de tabletas quedan fuera del plan; su código histórico no se elimina de manera destructiva.

## Compilar Android desde GitHub

1. Abre **Actions → MOTUS 6.0.0 Beta 2.1 - Android Estabilidad**.
2. Selecciona **Run workflow**, en la rama `beta-2.1`.
3. Cuando la compilación sea satisfactoria, descarga **MOTUS-6.0.0-Beta2.1-Android-APK** desde Artifacts.

La compilación usa Java 17, Gradle 8.13, SDK 36, y los doce fondos WebP reales de `MOTUS-Fondos-12-Deportes.zip`. No eliminar el ZIP: es un insumo necesario de la APK.

## Continuidad de datos

El paquete de prueba conserva `applicationIdSuffix = ".alpha"` y la identidad de firma de depuración de Beta 1.1. Beta 2.1 emplea `versionCode = 195` y `versionName = "6.0.0-beta.2.1"`.

**Instala una versión nueva encima de la anterior, nunca desinstales para actualizar sin respaldo.** Los cambios deben probarse en un teléfono real antes de certificar que se conservaron todos los perfiles, rutinas, dietas e historial.

La primera fase Beta 2.1 incorpora:
- Registro idempotente de sesiones y estadísticas, con clave por inicio de entrenamiento.
- Guardado duradero al comenzar y finalizar para evitar sesiones duplicadas.
- Retiro de la cápsula flotante y del permiso «Mostrar sobre otras apps».
- Notificación persistente del entrenamiento con acción para regresar a la sesión.
- CI limitado a `:app:assembleDebug`.

## Seguimiento del proyecto

- [Roadmap Beta 2.1 → Beta 4.2 → RC1](docs/ROADMAP-MOTUS-6.0.0-RC.md)
- [Plan de pruebas Beta 2.1 Android](docs/MOTUS-BETA2.1-ANDROID-TEST-PLAN.md)
- [PR de desarrollo Beta 2.1](../../pull/2)
- [Requisitos funcionales originales](docs/PRD-MOTUS-1.0.md)
- [Integraciones nutricionales prioritarias](docs/BACKLOG-MOTUS-1.0.md)

## Licencia y seguridad

MOTUS contiene código original bajo licencia MIT. Las bibliotecas y recursos de terceros mantienen sus condiciones propias.

Las APKs de esta rama se firman con `signing/motus-debug-only.jks`, únicamente para pruebas. Esta clave no sirve para distribuir una versión pública. Nunca introducir secretos de proveedores en el código fuente.
