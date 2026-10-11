# MOTUS 1.0 · Alpha 1 (rama alpha-1.0)

Este es un **primer paquete instalable de pruebas**, construido sobre MOTUS v0.6.

## Incluye en esta alfa
- Entrada interactiva con gran superficie de vidrio líquido anclada en toda la base. Arrastra **hacia el centro de la pantalla** hasta revelar «¡Vamos!» y suelta para entrar; un gesto corto vuelve con muelle.
- Cuatro temas y sus gradientes animados, perfil, rutina de gimnasio local/Gemini, ejercicio, temporizador, música y progreso heredados de v0.6.
- Persistencia de la sesión y cápsula para retomarla, heredadas de v0.6.
- Workflow limitado a la rama `alpha-1.0`, sin construir en `main`.
- APK instalable **junto** a MOTUS estable: usa identificador de aplicación `com.alexchavarin.motus.alpha`. Por ser otra app, no accede a los datos guardados por MOTUS estable.

## Todavía NO incluye
- Seguimiento multideporte GPS real, app MOTUS Wear, medallas, logo nuevo de M y reproducción del efecto original por shader. Todo ello está en el PRD y requiere implementación, pruebas y permisos independientes.
- No es MOTUS 1.0 definitiva, ni una prueba de integración con Galaxy Watch 5.

## Instalación en GitHub
1. Selecciona la rama `alpha-1.0` en `Lexdgmz/MOTUS`.
2. Sube `MOTUS-1.0-Alpha1-GitHub.zip` al directorio raíz del **branch de pruebas**.
3. En Codespaces abre una terminal con la rama `alpha-1.0`, ejecuta `git status` y comprueba que esté limpio.
4. Ejecuta `git pull --rebase origin alpha-1.0`, luego `unzip -o MOTUS-1.0-Alpha1-GitHub.zip -d .`, `rm MOTUS-1.0-Alpha1-GitHub.zip`.
5. Ejecuta `git add -A && git commit -m "MOTUS Alpha 1" && git push origin alpha-1.0`.
6. Abre Actions, selecciona la ejecución de la rama `alpha-1.0`, descarga el APK de Artifacts después de compilar correctamente.

**Seguridad:** la clave de firma incluida es SOLO de pruebas, nunca la uses en producción. No compartas tu clave de Gemini. El APK se compilará en GitHub; aquí no se dispone de Android SDK para garantizar que el código compila. En caso de fallo, comparte el primer error real de compilación.
