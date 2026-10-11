# MOTUS v0.6 — Sesiones persistentes + cápsula de cristal

Proyecto Android Kotlin + Jetpack Compose listo para subir a GitHub.

## Cambios
- El entrenamiento no termina al cambiar de tema o de pestaña: el estado activo se guarda localmente.
- Cápsula de cristal sobre la navegación para recuperar una sesión minimizada.
- Se conserva el contador al navegar y se restaura después de reiniciar la aplicación (salvo cambio manual del reloj del sistema).
- Barra inferior global en Inicio, Gym, Evolución, Historial, Ajustes, sesión y otras vistas. No se duplica; en edición de perfil permanece visible si ya existe perfil.
- Mismo temporizador minimalista para ejercicio y descanso.
- Vidrio transparente con borde fino.
- Bienvenida simplificada a «Bienvenido».
- Reproductor con portada de álbum difuminada como fondo si la sesión multimedia proporciona la imagen; sin portada se usa el panel del tema.
- Conserva cuatro temas, cámara local, Health Connect, Gemini y datos guardados de v0.5.

## Instalación / compilación
1. Sube este ZIP a la raíz de `Lexdgmz/MOTUS` como archivo temporal.
2. Abre un Codespace y ejecuta `git pull --rebase origin main` si no hay cambios locales sin guardar.
3. Ejecuta `unzip -o MOTUS-GitHub-v0.6.zip -d .` y `rm MOTUS-GitHub-v0.6.zip`.
4. Ejecuta `git add -A && git commit -m "MOTUS v0.6" && git push origin main`.
5. Revisa Actions > Artifacts y descarga el APK si el build finaliza correctamente.

**Seguridad:** La clave incluida en `signing/` es únicamente de pruebas, no apta para distribuir una versión pública. Evita desinstalar MOTUS antes de revisar que tus datos estén respaldados. **Estado:** comprobación textual, XML y YAML realizada; compilación Android no ejecutada en este entorno.
