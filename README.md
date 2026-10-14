# MOTUS 1.0 · Alpha 1.2

**Actualización puntual de la bienvenida** sobre Alpha 1.1. La aplicación continúa siendo una versión experimental, no MOTUS 1.0 completo.

## Cambios principales

- Imagen original del usuario como fondo de bienvenida, con anillos en relieve gris.
- Título MOTUS en oro champagne, con destello que reacciona al arrastre.
- Subtítulo **«Bienvenido»**, sin repetir el nombre de MOTUS.
- Burbuja de cristal transparente ocupando el borde inferior completo, ahora con una curva continua sin picos rígidos.
- Superficie que se estira hacia la posición horizontal del dedo y vuelve con un rebote elástico al soltar antes del umbral.
- Texto **«¡Vamos!»** durante el gesto y revelación de Inicio al completar el arrastre.
- El resto de MOTUS no cambia. Perfil, datos y rutinas existentes en la Alpha se mantienen si Android instala la actualización sobre la misma firma.

## Subir a GitHub (solo la rama alpha-1.0)

1. Sube el archivo `MOTUS-1.0-Alpha1.2-GitHub.zip` a la raíz de la rama `alpha-1.0` mediante GitHub → Add file → Upload files.
2. Abre Codespaces, comprueba que `git status` no tenga cambios pendientes, y ejecuta:

```bash
git fetch origin
git switch alpha-1.0
git pull --rebase origin alpha-1.0
unzip -o MOTUS-1.0-Alpha1.2-GitHub.zip -d .
rm MOTUS-1.0-Alpha1.2-GitHub.zip
git add -A
git commit -m "MOTUS Alpha 1.2: bienvenida oro y cristal liquido"
git push origin alpha-1.0
```

3. Abre GitHub Actions, selecciona la ejecución de la rama `alpha-1.0` y descarga el artifact `MOTUS-1.0-Alpha1.2-APK` cuando compile correctamente.

## Pruebas en el teléfono

- Arrastra la burbuja desde la izquierda, el centro y la derecha: la cresta debe seguir el dedo sin picos agudos.
- Suelta a poca altura: debe retroceder con un muelle sin entrar.
- Llega aproximadamente al centro y suelta: debe aparecer «¡Vamos!» y abrir Inicio.
- Comprueba el oro metálico en reposo y moviendo el dedo: el brillo debe cambiar.
- Cambia de tema y revisa las demás pantallas: sus fondos anteriores no deben cambiar.
- Confirma que el APK se instala sobre Alpha 1.1 sin eliminar el perfil (misma firma de debug de pruebas).

## Notas técnicas

- Firma incluida en `signing/` **solo para pruebas**, no para producción.
- No publiques claves personales de Gemini en el repositorio.
- La física y los reflejos son 2D; no se pretende refracción física exacta.
- El proyecto debe compilarse con Android SDK/Gradle en GitHub Actions: aquí se hicieron verificaciones estáticas, no compilación de APK.


## MOTUS 1.0 Alpha 2

Añade selección de seis deportes y medallas locales. El alcance y limitaciones están en [docs/ALPHA2-STATUS.md](docs/ALPHA2-STATUS.md). La integración Wear OS sigue en desarrollo.


## MOTUS 6.0.0 Alpha 1 · Intelligence

The first 6.0.0 alpha introduces a user-controlled AI provider selector
(Local / Gemini / ChatGPT), plus OpenAI's documented open-source OAuth
flow with optional ChatGPT-plan usage. **No AI call happens automatically.**

See [the 6.0.0 Alpha 1 notes](docs/ALPHA6.0.0-AI-PROVIDERS.md) for privacy,
limits, installation tests, and the planned routines/nutrition features.
The repository is still private while third-party assets and licensing are reviewed.
