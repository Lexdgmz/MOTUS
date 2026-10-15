# MOTUS 6.8.1 · Vidrio coloreado y fluidez

Se conserva la estética Viola/OLED aprobada y la navegación existente.

## Integración
- Nuevo material reutilizable de vidrio teñido: brillo direccional, transparencia controlada, borde reflectante y microanimación de presión.
- La captura de fondo ya existente se comparte mediante un CompositionLocal: no se crea otra captura global.
- Los tres botones protagonistas de entrenamiento (confirmar duración, continuar a preparación, estoy listo) añaden una capa de desenfoque real de 4dp y color azul; se conserva su sonido y comportamiento.
- Otros controles (selección orbital de deporte, rueda de duración, +/- minutos, botones de bienestar, tarjetas de inicio, controles de sesión y botones comunes) utilizan el mismo acabado coloreado con degradados de bajo coste, sin disparar un shader independiente por cada elemento.
- El dock mantiene su refracción real principal. En producción se elimina una segunda pasada de GPU en la selección móvil, reemplazándola por una lente teñida ligera. Dentro del laboratorio se preserva el diagnóstico óptico completo.
- El filtro de desenfoque de pantalla completa solo se activa cuando existe una transición visual no nula.
- Los temas, OLED, logros, medios, rutinas, avisos, datos personales y ClimaHoy permanecen sin cambios funcionales.

## Validación
1. Inicio: desplazamiento rápido por tarjetas y vidrio coloreado, con Viola y OLED.
2. Entrenar: desplazamiento de órbita y rueda; clics mecánicos, háptica, selección y respuesta inmediata.
3. Los tres pasos de avance mantienen el sonido Breeze y un color azul con reflejo y transparencia.
4. En la sesión activa revisar pausa, descanso y Seguir; nunca avanzar automáticamente tras el descanso.
5. Abrir Laboratorio de vidrio para confirmar que las opciones de captura siguen operativas.
6. Alternar varios temas y comprobar legibilidad, GPS, Health Connect, modo plegable y tablet.
7. Inspeccionar FPS / jank en dispositivo con Perfetto. El éxito de Gradle no mide la fluidez.
