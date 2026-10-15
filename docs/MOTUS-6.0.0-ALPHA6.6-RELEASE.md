# MOTUS 6.0.0 Alpha 6.6 · Cierre de pendientes

## Activos empaquetados y atribuciones
- `drawable-nodpi/motus_ready_training.webp`: fotografía proporcionada por el usuario, 688 × 1536 px, WebP alta calidad, no la versión 240 × 536.
- `raw/motus_wheel_tick.ogg`: respuesta mecánica suave generada para cada transición de deporte/tiempo, con antirráfagas de 43 ms.
- `raw/motus_ui_confirm.ogg`: audio Mac os breeze aportado por el usuario, se reproduce en los tres botones de avance, cada uno únicamente con un clic real.
- `raw/motus_rest_flamengo.ogg`: audio Flamengo aportado por el usuario, al comenzar y acabar los descansos; notificación de sistema como reserva cuando no está activa la interfaz.
- Sonidos regulados por STREAM_MUSIC y modo silencio, ajustes en Configuración > Sonidos y motivación.

## Descansos
- Empezar descanso: alerta sonora, reloj y mensaje breve de reconocimiento, sin exceso de notificaciones.
- Descansos prolongados: mensaje contextual actualizado en pantalla.
- Fin del descanso: aviso sonoro, reloj en 00:00, estado guardado de espera y botón «Seguir». No avanzar automáticamente.
- Tras salir de la app y volver, el estado de espera sigue existiendo.
- Notificación de finalización indica «Pulsa Seguir» y no ejecuta acciones.
- El usuario puede saltarse descansos antes de que terminen voluntariamente.

## Logros y compartir
- Al completar sesión: comparar los 180 hitos reales antes y después del registro, presentar solo medallas recién conseguidas, sin duplicar premiaciones anteriores.
- Celebración en ventana emergente con insignia, disciplina, requisito cumplido y mensaje positivo.
- Historia exportable 1080 × 1920 PNG con trofeo, motivo, nombre y #MOTUS; guardar con selector del sistema o compartir mediante menú de Android. Nunca se comparte automáticamente ni se incluyen fotos personales sin autorización.
- Uso de FileProvider en caché /achievements; sin exponer archivos internos.

## Temas rediseñados
- Orden y nombres oficiales: Viola (predeterminado), Luigi, Sicily, Ocean Blue, Blush y Sunset.
- Migración de temas legacy: pastel/cosmos => viola, forest => luigi, rose => blush, inferno => sunset.
- Selección modifica paleta real de fondo, brillo, tarjetas, botones y controles ligados a MotusVisual y MotusStyle.
- Modo OLED disponible para cada una.

## Pruebas en Android
1. Nueva instalación abre Viola; actualización de Aurora pastel también cambia a Viola sin borrar datos; elegir los seis temas en Configuración y salir/entrar.
2. Comprueba la fotografía en el Motorola Razr: 688 × 1536 px, buena nitidez, sin bandas pixeladas.
3. Deslizar deporte/tiempo y escuchar clics suaves; los tres botones reproducen Breeze una sola vez.
4. Verificar los sonidos con volumen multimedia 0, modo silencio y Ajustes desactivados.
5. Entrar a rutina, terminar serie, sonido Flamengo, mensaje de descanso; llegar a 00:00 y verificar que no se inicia el siguiente bloque sin «Seguir», incluso al volver desde Inicio.
6. Mantener la app en segundo plano: verificar notificación y sonido de sistema según permisos.
7. Completar entrenamiento que desbloquee una medalla, comprobar popup, crear historia, guardar y compartir.
8. Verificar que los datos previos, Gemini, galería de fotos, salud, GPS y Wear OS funcionan con normalidad.
