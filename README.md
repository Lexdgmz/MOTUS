# MOTUS 6.0.0 Beta 1.1

Aplicación Android + Wear OS para entrenamiento, alimentación, bienestar e inteligencia integrada. Desarrollo activo en `beta-1.0`.

## Compilar en GitHub
- Rama activa: [beta-1.0](https://github.com/Lexdgmz/MOTUS/tree/beta-1.0)
- Pipeline: `.github/workflows/android.yml`
- Ejecutar: Actions → MOTUS 6.0.0 Beta 1.1 → Run workflow (rama `beta-1.0`).
- APK Android: artifact `MOTUS-6.0.0-Beta1.1-Android-APK`.
- APK Wear OS: artifact `MOTUS-6.0.0-Beta1.1-WearOS-APK`.
- El archivo `MOTUS-Fondos-12-Deportes.zip` **es necesario**: GitHub Actions extrae sus fondos WebP antes de compilar.
- Java 17, Gradle 8.13, SDK 36. Las dos aplicaciones comparten certificado de depuración para el enlace Wear.

## Seguridad y datos
Las APK disponibles son versiones privadas de **prueba**, firmadas con `signing/motus-debug-only.jks`. La clave de prueba no sirve para distribución pública. No copiar claves de proveedores de IA al código o GitHub.

Para actualizar sobre Alpha/Beta anteriores, instalar sin desinstalar y comprobar que se conservan datos. Las funciones con IA externas se activan solo por elección y autorización del usuario.

## Archivos conservados
El código Kotlin, los recursos gráficos y multimedia usados por la app, la firma de prueba, el paquete de 12 fotografías, la compilación, `LICENSE`, el documento base de producto y dos planes de pruebas Beta. Se excluyen paquetes ZIP de versiones antiguas, duplicados en la raíz y documentación Alpha histórica.

- [Pruebas Beta 1](docs/MOTUS-6.0.0-BETA1-TEST-PLAN.md)
- [Correcciones Beta 1.1](docs/MOTUS-6.0.0-BETA1.1-ACCESSIBILITY-PERMISSIONS.md)
- [Requisitos de producto](docs/PRD-MOTUS-1.0.md)
- [Backlog y prioridades a partir del 1 de noviembre de 2026](docs/BACKLOG-MOTUS-1.0.md)

**Nota:** borrar archivos de la rama no purga instantáneamente los objetos de Git en commits históricos. Las ejecuciones y artifacts de GitHub Actions se gestionan por separado.
