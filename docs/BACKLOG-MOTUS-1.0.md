# Backlog de MOTUS · prioridades desde noviembre de 2026

**Producto:** MOTUS Android + MOTUS Wear  
**Rama de desarrollo:** `beta-1.0`  
**Actualizado:** 19 de octubre de 2026  
**Estado:** planificación de producto, no confirmación de funciones implementadas

Este backlog complementa el [PRD MOTUS 1.0](PRD-MOTUS-1.0.md). La fecha de arranque de un elemento expresa **prioridad de desarrollo**, no fecha prometida de publicación.

## Bloques prioritarios

| Prioridad | Inicio previsto | Bloque | Estado | Seguimiento |
|---|---|---|---|---|
| P0 · Continuidad | Antes y durante noviembre | Evitar pérdida/duplicación de sesiones, robustecer temporizadores y recuperar datos; tests y seguridad | Pendiente de validación y correcciones | PRD FR-017/019/023, NFR-001/010 |
| **P1 · Integraciones** | **1 de noviembre de 2026** | **Wger → Open Food Facts → USDA FoodData Central** | **Planificado, sin implementación** | [Issue #1](https://github.com/Lexdgmz/MOTUS/issues/1) |
| P2 · Opcionales | Fecha sin definir | Rutas deportivas, clima/aire y terceros como Strava, conforme a permisos y cuotas | No programado | Evaluar después de P1 |

**Decisión:** a partir del **01/11/2026**, el bloque P1 de las tres APIs es la **primera prioridad de nuevas funcionalidades**. Los problemas P0 que puedan causar pérdida de sesiones o datos, fallos de seguridad o regresiones críticas siguen teniendo precedencia.

## P1.1 · Wger: catálogo de ejercicios

- Catálogo de ejercicios con músculos, equipo y variantes cuando la fuente lo permita.
- Conectar selección/sustitución de ejercicios con el dominio de rutinas ya existente.
- Preferir nombres en español si la fuente los ofrece; presentar un texto de respaldo si faltan traducciones.
- Descargar o almacenar una selección local para uso sin conexión; revisar licencias de imágenes y contenido.
- No sustituir silenciosamente rutinas guardadas por actualizaciones del catálogo.

**Aceptación:** buscar y escoger ejercicios desde MOTUS, reutilizarlos en entrenamientos y operar con un catálogo local cuando no haya conexión.

**Documentación:** https://wger.de/en/software/api

## P1.2 · Open Food Facts: productos y códigos de barras

- Añadir consulta por código de barras desde Alimentación; integrar lector compatible con Android.
- Mostrar descripción, marcas y valores nutricionales por 100 g/100 ml, e interpretar porciones solo cuando estén definidas.
- Marcar los valores ausentes como «sin datos», no como cero.
- Guardar datos consultados en caché local, explicar atribución y revisar términos vigentes.
- Evitar mandar el perfil o historial alimenticio del usuario a la API.

**Aceptación:** escanear/buscar producto, ajustar una porción y decidir si guardarlo en el registro nutricional, sin requerir conexión para consultar entradas ya guardadas.

**Documentación:** https://world.openfoodfacts.org/data

## P1.3 · USDA FoodData Central: ingredientes y macronutrientes

- Consultar ingredientes/composición y calcular macros (proteínas, grasas, carbohidratos) y energía cuando existan datos suficientes.
- Normalizar gramos, mililitros, unidades y tamaño de porción, con reglas explícitas.
- Diferenciar datos USDA de productos de Open Food Facts; evitar crear entradas duplicadas.
- Gestionar cuotas, caché y fallos de conexión; proteger credenciales de servicios que las exijan.
- Avisar al usuario cuando la información de alimentos no represente exactamente marcas o preparaciones mexicanas.

**Aceptación:** crear o editar una comida y visualizar macros calculados con fuente y unidad verificables.

**Documentación:** https://fdc.nal.usda.gov/

## Reglas para las tres integraciones

1. **Local-first:** sesiones y registros personales permanecen en el dispositivo y las solicitudes externas minimizan datos transmitidos.
2. **Resiliencia:** no bloquear entrenamiento ni alimentación por un servicio externo fuera de línea.
3. **Licencias y seguridad:** revisar términos, atribución, cuotas, consentimiento y credenciales antes de integrar.
4. **Calidad:** unit tests para parseo, normalización de porciones, caché y fallos; GitHub Actions; pruebas reales en Android.
5. **Compatibilidad:** no perder entrenamientos, rutinas, dietas ni historial al instalar una nueva beta.
6. **Trazabilidad:** cerrar la tarea solo tras completar la lista de aceptación del [Issue #1](https://github.com/Lexdgmz/MOTUS/issues/1).

**Pendiente:** decidir versión objetivo y calendario de entrega al empezar el trabajo el 1 de noviembre; no se fija aún una fecha de publicación.
