# MOTUS 6.0.0 · Roadmap Android (Beta 2 → RC1)

**Alcance único:** aplicación MOTUS para teléfonos Android.
**Rama protegida como punto de partida:** `beta-1.0` (6.0.0 Beta 1.1).
**Rama de trabajo actual:** `beta-2.1`.
**Estado:** desarrollo; no certificar una fase sin compilación, pruebas y validación en teléfono.
**Exclusiones:** no se desarrollarán ni publicarán APK Wear OS, interfaces específicas para tableta ni un puente PearMusic. El código histórico no se eliminará destructivamente durante la estabilización.

## Beta 2 · Estabilidad y organización

### Beta 2.1: integridad de los datos y continuidad
- [x] Empezar desde una rama aislada de `beta-1.0`.
- [x] Separar la compilación Android de la APK Wear OS en GitHub Actions.
- [x] Sustituir la cápsula del entrenamiento por una notificación persistente que abra la sesión.
- [x] Eliminar solicitud de permiso para superposición y controles de cápsula.
- [x] Registrar un identificador estable de finalización y evitar duplicados en resumen y estadísticas.
- [x] Hacer duradero el guardado al iniciar y eliminar una sesión.
- [ ] Compilación Android sin errores, pruebas de regresión y actualización directa sobre Beta 1.1.
- [ ] Comprobar en teléfono real: segundo plano, pantalla bloqueada, cambio de aplicación, reinicio y permisos denegados.
- [ ] Confirmar que no se pierden perfil, rutinas, dietas, historial ni permisos.

### Beta 2.2: gestión de rutinas y diseño
- [ ] Reordenar ejercicios y rutinas arrastrando, con persistencia local.
- [ ] Duplicar rutinas y copiar/eliminar desde la presentación.
- [ ] Añadir opción Deshacer para eliminaciones reversibles.
- [ ] Revisar los detalles SmartGlass y evaluar GlassyUI sin dependencia obligatoria.
- [ ] Probar controles táctiles, accesibilidad y temas.

## Beta 3 · Ejercicios y nutrición

### Beta 3.1: catálogo de ejercicios
- [ ] Integrar Wger (músculos, equipo, variantes y traducciones), con caché local.
- [ ] Búsqueda, favoritos y sustitución voluntaria en rutinas.
- [ ] Evaluar OpenGym; no reemplazar ejercicios existentes sin consentimiento.

### Beta 3.2: registro nutricional
- [ ] Open Food Facts: escaneo de barras, porciones y composición.
- [ ] USDA FoodData Central: ingredientes, macros y unidades.
- [ ] Combinar fuentes sin duplicar entradas ni enviar datos personales innecesarios.
- [ ] Probar consultas sin conexión usando datos previamente descargados y cumplimiento de términos.

## Beta 4 · Deportes y hábitos

### Beta 4.1: GPS y seguimiento deportivo
- [ ] Pausa automática para ciclismo, caminata y carrera; ajuste manual disponible.
- [ ] Aumentar el historial local de rutas sin limitarlo a las últimas 20.
- [ ] Filtros por fecha, deporte y distancia; récords y gráficas comparativas.
- [ ] Evaluar calidad del aire, mejoras de clima y Strava opcional.

### Beta 4.2: hábitos, progreso y cierre funcional
- [ ] Calendario de entrenamientos, objetivos semanales, rachas y recordatorios opt-in.
- [ ] Afinar métricas, logros, experiencia móvil y accesibilidad.
- [ ] Copia/restauración local verificable y sin fugas de datos.
- [ ] Revisar licencias: GoCycling MIT y Habo GPL-3.0; Habo solo inspiración, código nativo propio.
- [ ] Auditoría final y pruebas físicas en teléfonos Android.

## Criterios para MOTUS 6.0.0 RC1

Pasar de Beta 4.2 a **RC1** únicamente cuando las seis subfases estén aprobadas, GitHub Actions esté en verde, los datos sobrevivan a actualizaciones, no existan fallos críticos de sesiones, privacidad o temporizador, y las pruebas offline y físicas estén completadas.

La RC es fase de correcciones, no de nuevas funcionalidades. No mover `main` ni fusionar automáticamente sin revisar la candidata.
