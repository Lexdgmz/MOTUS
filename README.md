# MOTUS 1.0 · Alpha 1.1 — Liquid Entrance Fix

Actualización puntual sobre Alpha 1, diseñada para probar una entrada más orgánica. **No es la versión completa MOTUS 1.0**.

## Qué cambió

- La masa de cristal sigue anclada a todo el borde inferior y ahora sigue horizontalmente la posición del dedo.
- La membrana se estira con cintura flexible y curvas de tensión; los laterales mantienen su anclaje.
- Al soltarla antes del umbral, vuelve mediante un muelle con rebote.
- Brillos y ondulaciones suaves se mueven sobre la superficie; la forma ya no es un lomo simétrico rígido.
- Al completar el gesto aparece **«¡Vamos!»** y un florecimiento líquido cubre la pantalla antes de abrir la interfaz.
- Conserva el resto de características ya presentes en Alpha 1; identificador Android independiente `com.alexchavarin.motus.alpha` y firma de pruebas previa.
- El workflow de GitHub Actions construye solo en la rama `alpha-1.0` y genera `MOTUS-1.0-Alpha1.1-APK`.

**Nota visual:** La física es una aproximación animada con curvas Bézier y resortes de Compose, no una simulación de fluidos 3D ni refracción real por shader.

## Actualizar la rama alpha-1.0

1. Descarga `MOTUS-1.0-Alpha1.1-GitHub.zip` y súbelo a la **raíz** de la rama `alpha-1.0` mediante GitHub → Add file → Upload files.
2. Abre Codespaces en el repositorio y comprueba que `git status` no muestre cambios locales pendientes.
3. En la terminal:

```bash
git fetch origin
git switch alpha-1.0
git pull --rebase origin alpha-1.0
unzip -o MOTUS-1.0-Alpha1.1-GitHub.zip -d .
rm MOTUS-1.0-Alpha1.1-GitHub.zip
git add -A
git commit -m "MOTUS Alpha 1.1: burbuja elastica"
git push origin alpha-1.0
```

4. En **Actions**, selecciona la ejecución de la rama `alpha-1.0`. Si la compilación termina correctamente, descarga el APK de `Artifacts` e instálalo sobre la Alpha 1 existente.

## Qué probar

1. Arrastrar desde el extremo izquierdo, centro y extremo derecho de la burbuja. La cresta debe seguir el dedo y los lados deben deformarse.
2. Arrastrar un poco y soltar: la burbuja regresa rebotando sin entrar.
3. Arrastrar hasta el centro y soltar: aparece «¡Vamos!», la superficie se expande y entra a Inicio.
4. Tras la actualización, el perfil y las rutinas Alpha 1 anteriores deben conservarse, siempre que Android confirme una actualización con el mismo identificador y firma.
5. Probar en vertical y con otro tema; vigilar saltos, parpadeos y consumo excesivo de batería.

## Verificación

Se verificaron la estructura del ZIP, manifest, Gradle XML y YAML; **no hay compilación completa de Android en este entorno**. Los tests de compilación/ejecución reales corresponden a GitHub Actions y al teléfono.

## Seguridad

La clave en `signing/` es exclusivamente de depuración. No debe utilizarse para publicar MOTUS. No subas claves de Gemini ni contraseñas personales.
