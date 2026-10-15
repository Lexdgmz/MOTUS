# MOTUS 6.0.0 Beta 1 · Programa de pruebas reales

## Alcance
- Rama: `beta-1.0` (aislada de `alpha-1.0`).
- Android: `6.0.0-beta.1`, `versionCode 193`.
- Wear OS: `6.0.0-beta.1`, `versionCode 120`.
- Compilación: GitHub Actions, `:app:assembleDebug :wear:assembleDebug`.
- Artefactos: `MOTUS-6.0.0-Beta1-Android-APK` y `MOTUS-6.0.0-Beta1-WearOS-APK`.

**Distribución limitada a pruebas:** las APK siguen firmadas con la clave de depuración del repositorio. No son versiones públicas, no se deben subir a tiendas y no deben usarse como base de una firma pública.

**Continuidad de datos:** se conserva `applicationIdSuffix = ".alpha"` y la firma de depuración existente. Instalar sobre Alpha 6.8.5 debería ser una actualización, no una instalación nueva; verificarlo en el teléfono antes de asumir que datos y preferencias se conservan. No desinstalar la Alpha para hacer la prueba.

## Cambio visual del ejercicio
- Se eliminó `navigationBarsPadding()` duplicado: el `Column` principal ya tiene `systemBarsPadding()`.
- Dock flotante único: fotografía capturada por Backdrop, vidrio ahumado de bajo contraste y borde fino. Sin franja rectangular detrás ni refracción superpuesta sobre los botones.
- `Pausar/Continuar` y acción principal permanecen diferenciados.
- Herramientas `Detalles/Saltar`, `Música` y `Eliminar` integradas, con objetivos táctiles de 56 dp.
- Cronómetro, tarjetas, GPS, acciones de sesión y fotografías de 12 deportes sin cambios funcionales.

## Pruebas de bloqueo para Beta 1
Marcar cada prueba como **PASÓ**, **FALLÓ** o **NO PROBADO**, con captura y pasos de reproducción para fallas.

| ID | Escenario | Resultado esperado |
| --- | --- | --- |
| B01 | Instalar APK Android sobre Alpha 6.8.5 | Actualización directa, perfil/rutinas/dietas preservados |
| B02 | Aeróbics, pantalla vertical en Razr 60 Ultra | Sin bloque/corte rectangular ni espacio negro excesivo inferior; vidrio con foto visible |
| B03 | Activar OLED y cambiar entre temas claros y oscuros | Texto y botones legibles; vidrio no se vuelve opaco |
| B04 | Iniciar, pausar y continuar una sesión | Cronómetro persiste, botón cambia de estado, háptica correcta |
| B05 | Finalizar sesión aeróbica y completar serie de gimnasio | Cada acción original conserva su comportamiento |
| B06 | Abrir Detalles, Música, y Eliminar | Controles responden, sin pulsaciones accidentales ni contenido oculto |
| B07 | Saltar ejercicio, descanso y Seguir | No se altera la progresión de bloques ni series |
| B08 | Minimizar app, cambiar de pantalla, apagar pantalla y volver | Sesión se restaura; no se pierde tiempo ni duplican sesiones |
| B09 | Tocar mapa en actividad GPS y alternar permisos | Captura opcional, permisos y mapa sin regresiones |
| B10 | Importar PDF de dieta con 2 opciones por momento, sin conexión | Diez alternativas sin inventar día ni macros, datos editables |
| B11 | Reimportar el mismo PDF, reiniciar app | Sin duplicados; datos guardados |
| B12 | Abrir/cerrar el Razr y usar pantalla externa | Sin cierre inesperado; controles visibles donde se admiten |
| B13 | Instalar y probar app Wear OS | Sin regresión de enlace/lecturas |
| B14 | Denegar permisos opcionales | La app sigue funcionando y explica limitaciones |
| B15 | Entrada y navegación Android atrás / gestos | La sesión no se cancela inesperadamente |

## Criterios de salida de Beta
1. **Build verde** y APK Android publicada en Artifacts.
2. B01-B08 y B10-B11 ejecutadas en dispositivo real sin fallas críticas.
3. Cero fallos que borren datos, cierren la app en un flujo principal o interrumpan el temporizador.
4. El vidrio y los controles son legibles con fotografías claras/oscuras y OLED.
5. Los problemas no bloqueantes se documentan antes de expandir la prueba.

### Registro breve de incidencias
`Bxx | Dispositivo / Android | Pasos | Esperado | Actual | Captura/Video | Severidad P0-P3`

**No se declara Beta estable** hasta concluir esas comprobaciones físicas. El primer APK es candidato de Beta 1 para pruebas, no una certificación de funcionamiento real.
