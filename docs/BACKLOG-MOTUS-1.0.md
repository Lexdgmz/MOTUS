# MOTUS 1.0 — Backlog de GitHub Issues

**Uso:** crear un issue por fila, agregar `area:*`, `priority:*`, `milestone:*` y asociar PR/QA. Los títulos están listos para copiar en GitHub Issues. **Ningún issue se considera implementado por figurar aquí.**

| ID | Milestone | Prioridad | Título para GitHub Issue | Aceptación / PRD |
|---|---|---|---|---|
| GH-001 | M0 | P0 | Consolidar build Android CI y firma compatible | CI, migraciones y QA-25 |
| GH-002 | M0 | P0 | Implementar base Room y migraciones para sesiones/logros | FR-017, 035 |
| GH-003 | M1 | P0 | Crear icono MOTUS con M de vidrio y fondo cereza | §4.1 |
| GH-004 | M1 | P0 | Aplicar tokens globales de los cuatro temas | §4.2, QA-04 |
| GH-005 | M1 | P0 | Crear fondo profundo animado y fallback Reduce Motion | §4.3, QA-03, 22 |
| GH-006 | M1 | P0 | Intro liquid bubble de ancho completo con gesto al centro | FR-001, QA-01, 02 |
| GH-007 | M1 | P0 | Onboarding con selfie, pronombre lingüístico y tema | FR-003, 004 |
| GH-008 | M1 | P0 | Home con selfie hero y resumen de actividad | FR-006, 007 |
| GH-009 | M1 | P0 | Navegación transparente fija y responsive | FR-008, 009 |
| GH-010 | M2 | P0 | Selector multideporte y tiempo de 30 a 240 min | FR-010, 011 |
| GH-011 | M2 | P0 | Ajustes independientes de descanso de 1 a 5 min | FR-012 |
| GH-012 | M2 | P0 | Catálogo validado y sustitución de ejercicios | FR-013, 014 |
| GH-013 | M2 | P0 | Temporizador unificado minimalista ejercicio/descanso | FR-018, 019 |
| GH-014 | M2 | P0 | Persistencia real y recuperación de entrenamiento | FR-016, 017; QA-07,10 |
| GH-015 | M2 | P0 | Cápsula de sesión superior derecha y gesto cancelar | FR-020, 021 |
| GH-016 | M2 | P0 | Notificaciones correctas al terminar descanso | FR-022 |
| GH-017 | M2 | P0 | Pantalla de sesión terminada e historial idempotente | FR-023, 034 |
| GH-018 | M3 | P0 | Integración Gemini segura con fallback local | FR-013, §6.4, §7 |
| GH-019 | M3 | P0 | Reproductor MediaSession con portada y abrir app origen | FR-024, 025 |
| GH-020 | M3 | P0 | Health Connect pasos/distancia y estado de permisos | FR-026 |
| GH-021 | M3 | P0 | Sensor de pasos y resolución de duplicados | FR-027, 028 |
| GH-022 | M3 | P0 | Tracking GPS exterior y calidad de velocidad/elevación | FR-029, 030 |
| GH-023 | M3 | P0 | Natación en móvil: series y largo piscina manuales | FR-031 |
| GH-024 | M4 | P0 | Evolución y metas con mediciones verificadas | FR-032 |
| GH-025 | M4 | P0 | Cámara y galería privada de fotos de progreso | FR-033 |
| GH-026 | M4 | P0 | Motor de logros idempotente: distancia, tiempo, rachas | FR-035 |
| GH-027 | M4 | P0 | Burbuja para revelar medallas + sonido licenciado | FR-036, 037 |
| GH-028 | M4 | P0 | Tarjetas social share con preview y privacidad | FR-038 |
| GH-029 | M5 | P0 | QA de compatibilidad y accesibilidad en cuatro temas | QA-01…22, 25 |
| GH-030 | M5 | P0 | Revisión permisos, privacidad, fallback y distribución | §7, §10 |
| GH-031 | M6 | P1 | Crear módulo Wear OS para Galaxy Watch 5 | FR-039 |
| GH-032 | M6 | P1 | Health Services ExerciseClient y capabilities guard | FR-040 |
| GH-033 | M6 | P1 | Sincronización Wearable Data Layer resistente a cortes | FR-041 |
| GH-034 | M6 | P1 | Natación con sensores soportados y sync diferido | FR-031, QA-18,23,24 |
| GH-035 | Futuro | P2 | Comparador avanzado de fotos y backups opt-in | §3 |
| GH-036 | Futuro | P2 | Diseño y navegación específicos para Android TV | FR-009 |

## Orden de implementación recomendado

`GH-001 → GH-002 → GH-004 → GH-014 → GH-013 → GH-015` asegura una base estable antes de pulir motion y contenido visual. Las integraciones deben poder deshabilitarse mediante flags hasta pasar pruebas reales. Mantener `main` siempre compilable.

## Plantilla mínima de cada issue

```md
## Objetivo

## PRD relacionado
- FR-XXX / QA-XX

## Comportamiento esperado

## Casos extremos

## Privacidad / permisos

## Pruebas / Definition of Done
- [ ] Tests automatizados pertinentes
- [ ] Cuatro temas y Reduced Motion cuando aplica
- [ ] GitHub Actions verde
- [ ] Sin pérdida de datos previos
```
