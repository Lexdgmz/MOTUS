# MOTUS 1.0 — Product Requirements Document (PRD)

**Estado:** Especificación aprobada para desarrollo; NO certifica implementación.  
**Versión del PRD:** 1.0 · 11 de octubre de 2026  
**Producto:** MOTUS para Android + MOTUS Wear para Wear OS  
**Responsable de producto / crédito:** Creada por Alex Chavarin · con asistencia de ChatGPT  
**Repositorio previsto:** `Lexdgmz/MOTUS` · rama principal `main`  
**Archivo recomendado en repositorio:** `docs/PRD-MOTUS-1.0.md`  
**Idioma inicial:** español (México); formatos y localización preparados para otros idiomas.

> **Alcance de este documento.** Contiene decisiones de producto, criterios de aceptación y arquitectura propuesta. Las funciones mencionadas son *requisitos*; su disponibilidad real deberá verificarse con compilación, pruebas instrumentadas y dispositivos. Las referencias visuales, videos y FF7.mp3 forman parte del material de diseño provisto por el responsable del producto y se deben conservar como referencias internas, sujeto a permisos de uso.

---

## 1. Resumen del producto

MOTUS es una aplicación de bienestar y entrenamiento **multideporte**, con rutinas adaptativas y seguimiento de actividad. Combina interfaz **Liquid Glass** con fondos abstractos animados y temas completos; una interacción de entrada basada en una burbuja de cristal líquido; motor de planificación con Gemini y alternativa local; sesiones reanudables; Health Connect, sensores y GPS; reproductor multimedia; cámara/galería de progreso; medallas sociales; y extensión MOTUS Wear para Samsung Galaxy Watch 5 (Wear OS).

### 1.1 Propuesta de valor

El usuario puede elegir cómo entrenar (gimnasio, ciclismo, correr, caminar, natación o actividad libre), cuánto tiempo tiene, y seguir su sesión sin perderla aunque cambie de pantalla, tema o aplicación. Las mediciones tienen fuente y nivel de confianza identificables; los datos privados permanecen locales salvo autorización expresa.

### 1.2 Objetivos del producto

- O1: Permitir iniciar y completar un entrenamiento multideporte sin depender de Internet.
- O2: Mantener sesiones activas y su progreso durante la navegación y los cambios de configuración.
- O3: Integrar pasos/distancia desde fuentes compatibles, con consentimiento y sin duplicados.
- O4: Crear rutinas personalizadas verificables, con Gemini opcional y alternativa local.
- O5: Brindar un diseño visual muy cuidado, dinámico, accesible y adaptable.
- O6: Ofrecer métricas del Galaxy Watch 5 y capacidad de sincronización mediante MOTUS Wear cuando esa fase esté lista.

### 1.3 No objetivos de la primera versión publicable

- Diagnósticos, prescripciones médicas o garantía de resultados físicos.
- Medición de frecuencia cardíaca por la cámara del móvil.
- Soporte universal de métricas en todos los wearables y plataformas.
- Estimaciones de calorías, distancias o elevación presentadas como mediciones exactas cuando no lo son.
- Integración real con servicios de música que no expongan una sesión multimedia compatible.
- Almacenamiento obligatorio de fotografías en la nube o publicación automática de información.
- Experiencia Android TV totalmente certificada desde el primer lanzamiento (sí se diseñará adaptable a pantallas amplias).

---

## 2. Usuarios y recorridos principales

**U1 · Usuario de gimnasio:** crea perfil, elige gimnasio y duración (30–240 min), revisa y cambia ejercicios, inicia, completa series, recibe descansos, consulta música, minimiza a cápsula, finaliza y comparte.

**U2 · Persona que corre/camina/cicla:** selecciona modalidad, activa ubicación, observa ritmo/velocidad/distancia, registra ruta, pausa/reanuda, consulta estadísticas y desbloquea logros.

**U3 · Nadador con Galaxy Watch 5:** elige natación, longitud de piscina y reloj, registra tiempo y las métricas efectivamente disponibles, sincroniza cuando el reloj reconecta con el móvil.

**U4 · Persona interesada en su progreso:** toma fotos en MOTUS, registra peso/medidas, compara imágenes, ve medallas y decide si comparte una tarjeta.

**Flujo inicial:** Intro interactiva → primera configuración (selfie, identidad visual, datos, objetivo, preferencias) → Inicio → «Listo/Lista/Liste para entrenar» → elegir actividad → duración/opciones → plan previo → sesión → resultado/medallas/compartir.

**Flujo recurrente:** Intro opcional (puede desactivarse) → Inicio; si hay sesión previa activa, ofrecer **Retomar entrenamiento** antes de iniciar otra.

---

## 3. Alcance y prioridad

Convención: **P0** imprescindible para publicar versión 1.0 de Android; **P1** siguiente hito prioritario, incluyendo Wear beta; **P2** expansión posterior. Ninguna historia se considera terminada sin cumplir sus pruebas.

| Área | P0 · Android 1.0 | P1 · Extensión | P2 · Futuro |
|---|---|---|---|
| Interfaz | Liquid Glass, burbuja, 4 temas, responsive, animaciones con accesibilidad | Efectos avanzados con GPU | Refinamiento 3D |
| Entrenamiento | Gym, caminar, correr, ciclismo, libre, planificación natación manual | Natación asistida por Wear y métricas en vivo | Deportes adicionales |
| Persistencia | Guardado/recuperación de sesión, cápsula, cancelar | Recuperación tras apagado con reconciliación | Sincronización multidispositivo |
| Actividad | Health Connect, pasos, distancia; fallback sensor móvil; GPS exterior | Wear OS datos en vivo | Integraciones de fabricante |
| IA | Gemini protegido + catálogo local/fallback | Adaptación avanzada al historial | Planes con entrenador humano |
| Progreso | Medidas, estadísticas, fotos privadas, tarjetas compartibles | Comparador visual avanzado | Backup opcional |
| Medallas | Hitos, sonido autorizado, burbuja, compartir | Retos/series avanzadas | Clasificaciones opt-in |
| Música | Sesión multimedia Android y portada del álbum | Controles desde Wear | Integraciones de proveedores |

---

## 4. Identidad de marca y tokens visuales

### 4.1 Marca

- Nombre visible: **MOTUS**.
- Icono nuevo: **M** única de vidrio cristalino, minimalista, sobre fondo sólido rojo cereza (`#A91335` como propuesta inicial a validar en diseño).
- El logotipo solo se emplea como marca (no como relleno decorativo en la tarjeta central).
- Firma discreta en créditos: **Creada por Alex Chavarin · Con asistencia de ChatGPT**. No usar emblemas que confundan el carácter independiente del producto.

### 4.2 Temas (seleccionados en onboarding y modificables)

| Tema | Fondo superior | Fondo profundo | Acento | Texto dominante | Acabado |
|---|---|---|---|---|---|
| Solar | `#FFF0D8` | `#762C1D` | `#FD9426` | automático claro/oscuro | cálido, claro |
| Cósmico | `#697CFF` | `#040A2B` | `#8E79FF` | blanco | índigo, oscuro |
| Aurora | `#DDFCF3` | `#063A38` | `#27D5B2` | automático claro/oscuro | verde, claro |
| Atardecer | `#F46C8D` | `#320820` | `#FC3158` | blanco | cereza, oscuro |

Los valores son **tokens iniciales**, ajustables por contraste y pruebas reales. **Requisito:** cambiar el tema actualiza fondo, gradientes, reflejos, cristal, texto, iconos, botones, barras, cronómetros, avisos y estados seleccionados. No deben quedar colores naranjas codificados en pantallas de otros temas. La identidad de marca del icono permanece cereza en el lanzador.

### 4.3 Liquid Glass global

- Panel transparente (no blanqueado ni esmerilado opaco): tintado discreto adaptable al fondo; contorno fino luminoso; brillo especular móvil y sombra mínima.
- Prohibido sacrificar legibilidad por transparencia. Aumentar contraste adaptativamente bajo fotografías y fondos intensos con capa **local** tras texto, no con velo sobre toda la tarjeta.
- Bordes responden a desplazamiento, puntero y toque; nunca bloquean interacción.
- Fondo de otras pantallas: grandes formas abstractas, profundidad tonal marcada, luces desplazándose lentamente como rebotes contra una superficie curva; sin avatar como fondo fuera de Inicio y composiciones compartibles.
- Animación de fondo en segundo plano: detener o degradar cuando la app está en background, modo ahorro energético o «Reducir movimiento» activado.
- Implementación sugerida: Compose Canvas + gradientes/shapes animados; shaders AGSL optativos donde sean compatibles con fallback Canvas. Efecto visual consistente antes que complejidad técnica.

### 4.4 Movimiento y accesibilidad

- Botones liquid: compresión elástica moderada al pulsar, regreso con spring, reflejo que sigue la interacción; zona táctil mínima 48 dp.
- Navegación: indicador tipo cápsula que se desplaza y adapta su forma, sin bloquear el foco.
- Si «Reducir movimiento» está activado, usar cambios discretos de opacidad/estado, sin deformación ni grandes desplazamientos.
- Contrast ratio objetivo WCAG AA para texto; dinámicas de color a contrastar en todos los temas. Compatible con fuentes escaladas ≥200 %, TalkBack y navegación por teclado para pantallas grandes.

---

## 5. Requisitos funcionales, con IDs y aceptación

### 5.1 Entrada / intro

**FR-001 · Burbuja de cristal desde el borde inferior (P0).** Una masa de cristal líquido ocupa todo el ancho de la franja inferior; el usuario la arrastra **hacia el centro**. La base se mantiene anclada abajo y la parte superior se estira de manera orgánica.

**Aceptación:** responde continuamente al dedo; revela «¡Vamos!» durante el gesto; si se suelta antes de cruzar aproximadamente el 30–40 % de la altura útil, regresa con rebote; al superar umbral, expande un velo líquido y descubre onboarding (usuario nuevo) o Inicio (existente). Umbral configurable desde diseño, no umbral rígido dependiente de píxeles. Debe existir acción accesible alternativa «Entrar a MOTUS» sin gestos.

**FR-002 · Preferencia de intro (P0).** Puede omitirse mediante ajuste persistente, y una sesión activa puede retomarse sin repetir pasos del onboarding.

### 5.2 Perfil y personalización

**FR-003 · Perfil inicial (P0).** Fotografía con cámara/selector, nombre, edad, estatura, peso, % grasa opcional, objetivo, experiencia, días disponibles, equipo, limitaciones declaradas, deportes habituales, meta numérica cuando corresponda y selección de tema.

**FR-004 · Tratamiento lingüístico (P0).** Preferencia explícita **Listo / Lista / Liste**, sin deducirla de la fotografía ni exigir información sensible de identidad; mostrar «¿Listo/Lista/Liste para entrenar?» según elección. Puede editarse después.

**FR-005 · Privacidad del perfil (P0).** Las fotografías nunca se envían a Gemini ni a Health Connect. Se guardan localmente salvo que el usuario comparta/exporte por decisión propia.

### 5.3 Inicio, navegación y diseño adaptativo

**FR-006 · Home (P0).** Única pantalla que utiliza selfie como fondo hero, recortado sin alterar rostro; superponer panel de vidrio transparente **Resumen general**: pasos, distancia, objetivo, días de entrenamiento y sesiones completas; añadir CTA «Listo/Lista/Liste para entrenar».

**FR-007 · Métricas con origen visible (P0).** Valores procedentes de Health Connect, sensor o GPS mostrarán procedencia y última actualización cuando sea útil. No inventar cifras si falta permiso o datos; mostrar estado vacío y acceso a conexión.

**FR-008 · Barra principal persistente (P0).** Inicio, Entrenar, Evolución, Historial y Configuración. Barra flotante transparente **siempre presente en las vistas principales** y organizada para no tapar contenido; el modo activo tendrá layout de navegación adaptado que no impida manipular el temporizador.

**FR-009 · Adaptive UI (P0).** Soportar compact (ancho <600 dp), medium (600–839 dp), expanded (≥840 dp); ajustar composición, máximo ancho, tipografía y navegación. En grandes usar rail/panel lateral o dos columnas si conviene, sin estirar formularios. Responsive ante plegado, multitarea y rotación. **TV dedicada** requiere fase P2 (DPAD/foco, visualización a distancia, certificación), no basta con ampliación automática.

### 5.4 Multideporte y planificación

**FR-010 · Selección de actividad (P0).** Gimnasio, caminar, correr, ciclismo, natación y entrenamiento libre; iconos, métricas, opciones y restricciones por deporte.

**FR-011 · Tiempo de sesión (P0).** Selector animado con escala refinada e indicador luminoso como video proporcionado: de **30 a 240 minutos**, pasos de **15 minutos**; permite también mostrar unidades legibles en horas/minutos.

**FR-012 · Descansos (P0).** Dos valores independientes, **entre series** y **entre ejercicios**, de **60 a 300 segundos**; cambio en Configuración y en preentrenamiento; el tiempo especial propuesto por rutina debe respetar la preferencia elegida salvo confirmación del usuario.

**FR-013 · Rutina personalizada (P0).** Tomar datos permitidos del perfil, deporte, duración, limitaciones y equipo. Devolver bloques estructurados con orden, duración, series, repeticiones o zona/intensidad, calentamiento y enfriamiento. Validador local comprueba formato, duración total y ejercicios permitidos.

**FR-014 · Cambio de ejercicio (P0).** Antes de iniciar, tocar un ejercicio abre sustitutos del mismo patrón muscular/equipamiento; mantener duración y seguridad razonables; actualizar el plan persistido y recalcular resumen. Permitir volver a la propuesta original.

**FR-015 · Modos deportivos (P0).** Gym: ejercicios/series; correr/caminar: ritmo, tiempo, distancia y ruta opcional; ciclismo: velocidad, distancia, desnivel si existe; natación: tiempo/longitud de piscina/series manuales y posibilidad de datos del reloj (P1); libre: duración y esfuerzo percibido. Siempre mostrar si una métrica no está disponible.

### 5.5 Sesión activa, temporizador y minimización

**FR-016 · Máquina de estados (P0).** Estados mínimos: `PLANNED`, `ACTIVE`, `PAUSED`, `RESTING`, `MINIMIZED`, `COMPLETED`, `CANCELED`; `MINIMIZED` es atributo de presentación que no reinicia el estado deportivo. Cambios de tema, actividad Android y navegación no crean una nueva sesión.

**FR-017 · Persistencia (P0).** Guardar ID único de sesión, deporte, plan inmutable inicial/revisiones, índice de bloque, serie, progreso completado, inicio, estado de pausa, segundos objetivo, anclas de tiempo y cambios de menú. Recuperar después de matar proceso; si el dispositivo reinicia, reconciliar tiempos de forma explícita sin marcar automáticamente ejercicios como completados.

**FR-018 · Timer visual único (P0).** Ejercicio y descanso comparten componente minimalista: tiempo grande, escala/barra animada, título actual, siguiente bloque, pausa y salto. No sustituir por dibujos de maniquíes ni anillo distinto durante descanso.

**FR-019 · Temporización robusta (P0).** Cronómetro con reloj monotónico (`elapsedRealtime`) durante ejecución y persistencia para reinicio de proceso; si aplica GPS/monitoreo continuado, servicio en primer plano con notificación visible y tipos/permisos adecuados. `WorkManager` se reserva para trabajo diferible, NO como contador segundo a segundo.

**FR-020 · Cápsula minimizada (P0).** En esquina superior derecha, área ocupada no superior al **15 % de la pantalla**, no tapar estado del sistema; mostrar ejercicio/estado y tiempo; pulsar para volver, trasfondo transparente, acceso alternativo con TalkBack.

**FR-021 · Eliminar arrastrando (P0).** Arrastrar cápsula hacia el área inferior la activa roja con mensaje «Eliminar entrenamiento»; al soltar sobre área confirma cancelación con diálogo breve o «Deshacer» accesible; no cuenta como entrenamiento completado, se elimina únicamente la **sesión en curso**, nunca el historial de sesiones ya terminadas.

**FR-022 · Avisos de descanso (P0).** Notificación «Descanso terminado · Sigue: …» en segundo plano, sonido/vibración configurables y solicitud del permiso Android cuando aplique. No disparar dos veces tras cambio de pantalla; no reproducir sonido si el usuario lo desactiva o el sistema restringe audio.

**FR-023 · Finalización (P0).** Mostrar duración realmente registrada, actividad, bloques/series realizados, estadísticas disponibles, nuevo ordinal de entrenamiento completo, opción compartir y posibles logros. Actualizar historial una sola vez (idempotente).

### 5.6 Música

**FR-024 · Controles (P0).** Mostrar sesión de audio activa compatible: portada de álbum **completa, sin degradado aplicado a la portada**, título/artista en panel separado, anterior, reproducir/pausar, siguiente y posición si el reproductor la informa.

**FR-025 · Abrir reproductor (P0).** Tocar tarjeta abre la aplicación propietaria de la sesión multimedia cuando existe intento/actividad válida; si no existe, mostrar aviso no invasivo, sin fallar. Pedir consentimiento para acceso a notificaciones cuando sea necesario, nunca contraseñas de servicios de streaming.

### 5.7 Health Connect y sensores

**FR-026 · Health Connect (P0).** Conectar solo con permiso explícito, verificar disponibilidad, leer pasos y distancia agregados y mostrar fuente/fecha. Ampliar con sesiones y HR solo cuando se agreguen superficies que los requieran. Permitir desconectar.

**FR-027 · Sensor local (P0).** Si Health Connect no está disponible o no contiene datos para el periodo, ofrecer sensor de pasos (`TYPE_STEP_COUNTER` cuando exista) con `ACTIVITY_RECOGNITION`. Mantener referencia desde reinicio y no sumar duplicados al cambiar fuente. Si se estima distancia desde pasos y zancada, etiquetar «distancia estimada».

**FR-028 · No doble contabilización (P0).** Estrategia por intervalo y fuente prioritaria. Health Connect agregará registros según su propia resolución de fuentes; MOTUS no sumará nuevamente pasos del sensor a la misma franja temporal. Guardar trazabilidad para depuración.

### 5.8 GPS / deportes exteriores

**FR-029 · Registro GPS (P0).** Pedir ubicación al iniciar actividades exteriores y explicar finalidad. Mostrar tiempo, ruta, distancia por puntos aceptados, velocidad/ritmo filtrados y elevación cuando sea razonablemente confiable. Se permite pausar el registro; almacenamiento local; no subir trayectos sin consentimiento.

**FR-030 · Datos inciertos (P0).** Velocidad/elevación de baja calidad aparecen como «no disponible» o estimadas según fuente. Registrar si se perdió señal y nunca inventar continuidad de ruta.

**FR-031 · Natación (P0 planificación / P1 Wear).** En móvil, duración y series/largos manuales con piscina configurable. En reloj, extraer lo que realmente admita Health Services: HR, largos, brazadas, distancia u otros. Bajo el agua la conexión con el teléfono puede fallar: el reloj registra localmente y sincroniza después, sin datos ficticios en vivo.

### 5.9 Evolución, galería e historial

**FR-032 · Analytics (P0).** «Tu evolución»: resultados visibles + acceso a galería; tarjeta de meta con valor inicial, actual y objetivo, porcentaje únicamente si hay suficientes mediciones válidas. Nada de porcentajes fabricados por IA.

**FR-033 · Cámara/galería privada (P0).** Captura dentro del flujo MOTUS, guardado local en almacenamiento privado, fecha, perspectiva (frontal/lateral/espalda) opcional, vista de antes/después y borrado. No subir ni compartir sin acción deliberada.

**FR-034 · Historial (P0).** Sesiones completadas, tiempo acumulado realmente registrado, última sesión, tipo de deporte, ruta si aplica y cancelaciones separadas de logros.

### 5.10 Medallas, sonido, compartir

**FR-035 · Logros (P0).** Medallas únicas por entrenamientos completos `[1,5,10,20,50,100]`; distancia acumulada verificada `[1,5,10,20,50,100] km`; constancia `[3,7,14,30]` días según días distintos; tiempo acumulado `[30,60,300,600,1500]` minutos. Bloqueadas/desbloqueadas y fecha persistente. Hitos no se cuentan dos veces.

**FR-036 · Secuencia de logro (P0).** Al desbloquear: burbuja de cristal vivo → sonido **FF7.mp3** una sola vez si habilitado → tocar burbuja → expansión/reventón líquido sin flashes agresivos → medalla y acciones Guardar/Compartir. Si hay varios logros, cola secuencial. Alternativa accesible «Ver logro» sin explotar.

**FR-037 · Derechos del audio (P0 bloqueo de publicación).** Verificar licencia del archivo aportado o sustituirlo por audio original/licenciado antes de distribución pública. El usuario podrá silenciar sonidos de logro; respetar modo del dispositivo.

**FR-038 · Tarjeta social (P0).** Generar imagen local 1080×1920 para Story o tamaño equivalente adaptable: avatar seleccionado como fondo, MOTUS arriba, «Completé mi 8.º entrenamiento en MOTUS» con ordinal gramatical correcto, fecha y estadísticas reales; preview y opción de ocultar datos personales antes de compartir por Android Sharesheet. Nunca publica automáticamente.

### 5.11 MOTUS Wear (P1: aplicación complementaria)

**FR-039 · Watch app para Galaxy Watch 5.** Módulo y APK Wear OS independientes, interfaz Compose for Wear OS circular y controles grandes. Inicio/pausa/fin de sesión (según capacidad), pulso real si disponible, tiempo, métricas de deporte compatibles.

**FR-040 · Health Services.** Consultar capacidades reales de `ExerciseClient` por tipo de actividad antes de pedir datos; almacenar mediciones con timestamp, calidad/fuente. No afirmar HR por segundo o conteos de largos garantizados en todos los modelos.

**FR-041 · Sincronización Wear↔móvil.** Wearable Data Layer con mensajes de control y DataItems/Eventos idempotentes para estado y resúmenes; mantener cola local cuando hay desconexión, reconciliar IDs/horas y evitar entrenamiento duplicado. Health Connect se usa para historial sincronizado, **no** como canal principal de métricas en vivo.

---

## 6. Arquitectura técnica propuesta

### 6.1 Stack

- **Android:** Kotlin, Jetpack Compose + Material 3, componentes adaptativos de Compose, Navigation Compose, arquitectura MVVM o unidirectional data flow, coroutines/Flow.
- **DI:** Hilt o manual injection consistente, decidida al consolidar módulos.
- **Persistencia:** Room (perfil/planes/sesiones/series/metas/medallas/fotos/actividad), DataStore (tema, preferencias, reducción de movimiento, privacidad); imágenes en directorio privado y referencias URI/ID en DB.
- **Trabajo en segundo plano:** foreground service para tracking activo que lo justifique; WorkManager solo para sincronización diferida y mantenimiento, no segundos de cuenta regresiva.
- **Sensores y servicios:** Health Connect client, SensorManager + actividad, Fused Location Provider / LocationManager según dependencias, MediaSessionManager, CameraX o contrato cámara + FileProvider, Android Sharesheet.
- **Gemini:** Firebase AI Logic con App Check aplicado o proxy backend propio; repositorio IA desacoplado (`RoutineGenerator`). No incrustar llave secreta en el APK ni en recursos/BuildConfig de producción.
- **Wear (P1):** Compose for Wear OS, Health Services `ExerciseClient`, Wearable Data Layer; app reloj como módulo/artefacto independiente.
- **Motion:** Canvas / `Animatable` / transiciones Compose; shader como mejora progresiva y fallback. Evitar reproducir MP4 como sustituto del componente interactivo.

### 6.2 Repositorio modular sugerido

```text
MOTUS/
├── app/                         # app Android teléfono
├── wear/                        # APK Wear OS (hito P1)
├── core/
│   ├── model/                   # modelos/contratos compartidos
│   ├── database/                # Room y migraciones
│   ├── datastore/               # ajustes
│   ├── designsystem/            # tokens, cristal, temas, liquid motion
│   └── common/                  # utilidades transversales
├── feature/
│   ├── onboarding/
│   ├── home/
│   ├── training/
│   ├── tracking/
│   ├── analytics/
│   ├── achievements/
│   ├── photos/
│   ├── media/
│   └── settings/
├── integrations/
│   ├── healthconnect/
│   ├── gemini/
│   ├── location/
│   └── wearbridge/
├── docs/
│   ├── PRD-MOTUS-1.0.md
│   └── BACKLOG-MOTUS-1.0.md
└── .github/workflows/
    ├── android-ci.yml
    └── release.yml
```

> Esta es una **estructura objetivo**; migrar progresivamente desde el repositorio actual y **no eliminar** indiscriminadamente archivos/firma/datos existentes. No exigir modularización completa como prerrequisito del primer build.

### 6.3 Contratos de dominio (esquema lógico)

```text
UserProfile(id, displayName, ageYears, heightCm, weightKg, bodyFatPct?,
            trainingLevel, limitations?, pronounStyle, avatarLocalUri?, createdAt)
ThemePreference(themeId, reduceMotion, glassIntensity)
FitnessGoal(id, type, startingValue?, currentValue?, targetValue?, unit, createdAt)
ActivityRecord(id, source, type, startAt, endAt, value, unit, quality)
WorkoutPlan(id, userId, sportType, durationTargetSec, source, revision, createdAt)
WorkoutBlock(id, planId, position, exerciseId?, targetSeconds?, reps?, sets?, intensity?)
ActiveWorkout(sessionId, planId, phase, blockIndex, setIndex, startedAt,
              phaseStartedElapsedMs?, phaseRemainingMs?, paused,
              isMinimized, updatedAt, version)
CompletedWorkout(id, sportType, startedAt, finishedAt, activeDurationSec,
                 status, distanceMeters?, completionOrdinal)
TrackPoint(workoutId, timestamp, latitude, longitude, altitude?, accuracyMeters)
ProgressPhoto(id, localUri, capturedAt, pose?, note?)
Achievement(id, category, threshold, unlockedAt?, creditedSourceId?)
MediaNowPlaying(packageName?, title?, artist?, albumArt?, playbackState)
WearTelemetry(sessionId, sampleId, sourceDevice, metric, value, timestamp, quality)
```

**Invariantes:** `sessionId` globalmente único; no recalcular ordinal sobre cancelaciones; no desbloquear dos veces mismo logro; `completionOrdinal` transaccional; fuentes GPS/sensor/HC distinguidas; si una foto se elimina, borrar también su archivo local.

### 6.4 Esquema de respuesta de rutina IA (contrato)

```json
{
  "schema_version": 1,
  "sport": "gym",
  "title": "Tren superior y movilidad",
  "duration_minutes": 60,
  "blocks": [
    {
      "exercise_id": "chest_press_machine",
      "name": "Press de pecho en máquina",
      "sets": 3,
      "repetitions": "8-12",
      "duration_seconds": null,
      "rest_seconds": 90,
      "intensity": "moderate",
      "technique_tip": "Controla el recorrido"
    }
  ]
}
```

Reglas: tipos validados, IDs del catálogo (no ejercicios arbitrarios), respetar duración máxima, incluir pausas/transiciones realistas, detectar riesgos y ofrecer alternativas; si falla AI (`404`, `429`, red, JSON inválido), mostrar error humano + plan local reproducible. La IA sugiere ejercicios, **no** decisiones clínicas.

---

## 7. Privacidad, seguridad y permisos

- Aplicación **local-first**: el perfil, sesiones, rutas y fotos permanecen en el dispositivo por defecto. Exportaciones/comparticiones requieren acción explícita.
- Solicitar permisos **justo cuando se necesita la función**, con explicación clara y camino de rechazo: cámara, ubicación, actividad, notificaciones, Health Connect, acceso multimedia.
- Health Connect: permisos independientes para pasos, distancia, ejercicio, frecuencia cardiaca y rutas según funcionalidad efectiva; no requerir datos médicos ajenos al entrenamiento.
- GPS: no grabar ubicación fuera de sesión consentida; finalizar servicio y notificación al cancelar/completar.
- Datos sensibles: minimizar logs, no registrar fotos/keys/tokens/datos de salud en logs de producción; definir política de retención, borrar/exportar datos y revocar permiso.
- Gemini: **no enviar selfie ni nombre**. Solo datos de entrenamiento necesarios y consentidos. Backend/AI Logic + App Check para producción; límites de uso, errores humanizados y alternativa offline.
- Compartición social: previsualización; nunca incluir GPS exacto, frecuencia cardíaca ni peso si usuario no lo habilita explícitamente.
- Audio FF7.mp3: requerir comprobación de derechos antes de distribuir la aplicación; mantenerlo fuera de builds públicos si no hay licencia.

---

## 8. Requisitos no funcionales

**NFR-001 Robustez:** sin pérdidas de sesión por cambiar tema, navegar, rotar, minimizar o recrear la actividad.  
**NFR-002 Rendimiento:** interfaz 60 fps como objetivo en dispositivo de referencia; reducir cargas gráficas si existe jank; no renderizar shaders pesados mientras la app está oculta.  
**NFR-003 Autonomía:** modo ahorro, sensores por frecuencia apropiada, ubicación solo durante sesión, no acceso constante a GPS por fondos decorativos.  
**NFR-004 Accesibilidad:** TalkBack, contraste, escala de fuente, acciones sin drag, sensibilidad a movimiento, lector claro de HR/ritmo.  
**NFR-005 Privacidad:** origen de métricas, consentimiento revocable y eliminación real de fotos locales.  
**NFR-006 Conectividad:** offline para ejercicios locales e historial; manejo de pérdida GPS, Health Connect y watch.  
**NFR-007 Compatibilidad:** Android móvil desde mínimo SDK elegido tras comprobar librerías (no inventar soporte), foco de pruebas Motorola Razr 60 Ultra y Galaxy Watch 5; tablets/plegables; Wear beta separada.  
**NFR-008 Internacionalización:** español primero, sin textos hardcoded en componentes para soportar más idiomas.  
**NFR-009 Identidad:** la marca se aplica a todas las superficies, salvo excepciones técnicas obligatorias del sistema.  
**NFR-010 Calidad:** ninguna versión marcada «lista» hasta pasar CI, pruebas de sesión y verificación manual de permisos/medios en hardware real.

---

## 9. QA y casos de prueba indispensables

| Caso | Acción | Resultado esperado |
|---|---|---|
| QA-01 | Arrastrar burbuja < umbral | Vuelve abajo; nunca navega |
| QA-02 | Arrastrar > umbral | Muestra «¡Vamos!» y entra una sola vez |
| QA-03 | Activar «Reducir movimiento» | Entrada alternativa accesible; sin destellos |
| QA-04 | Cambiar los 4 temas en todas las pestañas | Todas las superficies y textos cambian; contraste legible |
| QA-05 | Elegir 30, 45, 180, 240 min | Plan válido; duración estimada incluye descansos |
| QA-06 | Descansos 60 y 300 s | Temporizador exacto y estados persistentes |
| QA-07 | Iniciar rutina → Ajustes → tema → volver | Mismo bloque, serie, reloj, estado |
| QA-08 | Minimizar/recuperar rutina | Cápsula arriba derecha <15 % área; sesión intacta |
| QA-09 | Arrastrar cápsula a rojo | Confirmación/Deshacer y cancelación correcta |
| QA-10 | Matar proceso / reabrir | Retoma sin duplicación ni reinicio arbitrario |
| QA-11 | Dejar descanso con pantalla apagada | Aviso al terminar si hay permiso y ejecución permitida |
| QA-12 | Sustituir ejercicio antes de empezar | Plan actualizado, mismo patrón razonable |
| QA-13 | Música con/sin portada | Portada intacta o placeholder; app origen abre si posible |
| QA-14 | Denegar acceso multimedia | Pantalla no falla; instrucciones para habilitar |
| QA-15 | Health Connect sin registros | Valor «sin datos»; nunca 0 falso como si fuera lectura |
| QA-16 | Sensor propio + Health Connect mismo día | Pasos NO duplicados |
| QA-17 | GPS pierde señal / se pausa | Ruta segmentada, métricas degradadas honestamente |
| QA-18 | Natación sin reloj | Registro manual de largos/duración funciona |
| QA-19 | Tomar/borrar foto progreso | Archivo privado y metadatos correctos; borrado completo |
| QA-20 | Finalizar entrenamiento por primera vez | Medalla 1/1, ordinal correcto, sin duplicar sonido |
| QA-21 | Compartir tarjeta | Solo datos elegidos; imagen visible y compartible |
| QA-22 | Fondo animado en pantalla reducida/grande | Sin recorte de controles ni caídas severas de FPS |
| QA-23 | Wear se desconecta/reconecta (P1) | No pierde muestra confirmada; sync sin duplicados |
| QA-24 | Reloj no soporta un dato (P1) | No solicitarlo ni inventarlo; UI explica limitación |
| QA-25 | Volver a instalar/actualizar APK | Datos se mantienen si firma/versión compatibles; backup previo si no |

**Pruebas de diseño**: capturas UI por los cuatro temas y ventanas compacta/mediana/expandida; screenshots automatizados de texto amplio y modo «Reducir movimiento». **Pruebas de salud** con fuentes sintéticas en tests, y consentimiento auténtico en hardware.

---

## 10. GitHub, compilación y publicación

### 10.1 CI en GitHub Actions

En cada PR y push a `main`:

1. Ejecutar `./gradlew --no-daemon :app:lintDebug :app:testDebugUnitTest :app:assembleDebug` (adaptar rutas reales del repo). Java/JDK y Android SDK fijados de forma reproducible.
2. Subir `app-debug.apk` como artifact del workflow.
3. Verificar dependencias, XML, migraciones de DB y tests de lógica (timer, logros, fuentes de pasos, Gemini parser, cambios de tema).
4. En el hito P1, agregar jobs para `:wear:assembleDebug` y tests correspondientes.
5. Para distribuir por tienda, generar AAB firmado mediante workflow de release protegido y secrets del keystore, nunca una clave privada en Git.

### 10.2 Versionado y migraciones

- `versionName` semver (1.0.0, 1.1.0…) y `versionCode` entero incremental.
- Mantener `applicationId` y **firma** compatibles para actualizaciones in-place. Los APK debug firmados de manera diferente pueden requerir desinstalación, lo cual pierde datos locales; advertir claramente.
- Room migraciones explícitas al sumar tablas de sesiones, medallas o fotografía, con pruebas automatizadas sobre DBs de versiones anteriores.
- PRs pequeños y reversibles; etiquetas Git. No forzar `git push --force` para resolver sincronización ordinaria.

### 10.3 Criterio de publicación Android 1.0

No publicar hasta: compilar limpio, aprobar QA-01…QA-22 y QA-25, audit de permisos y datos, verify API Gemini protegido, recurso de audio autorizado, tests de actualización/DB, y batería comprobada en un móvil físico. Wear P1 **no bloquea** la primera versión Android si el producto comunica claramente su estado beta/pendiente.

---

## 11. Plan de entrega / hitos

| Hito | Entregable | Requisitos clave | Gate |
|---|---|---|---|
| M0 · Base | arquitectura y tests de migración, CI estable | NFR-001/010 | APK compilable + datos existentes |
| M1 · Liquid Glass | M de cristal, temas, fondo profundo, intro bubble, navegación | FR-001 a 009 | QA-01…04, 22 |
| M2 · Sesiones | multideporte base, tiempos, sustitución, minimización, persistencia | FR-010…023 | QA-05…12, 25 |
| M3 · Integraciones | Gemini seguro, medios, Health Connect, GPS | FR-024…030 | QA-13…17 |
| M4 · Progreso social | galería, historial, medallas, sonido, compartir | FR-032…038 | QA-19…21 |
| M5 · Android 1.0 | pruebas, accesibilidad, documentación | P0 completo | gate de publicación |
| M6 · MOTUS Wear beta | APK Wear OS, Health Services, Data Layer, natación asistida | FR-031/039…041 | QA-18, 23, 24 |

> Para planificación GitHub Issues, ver `BACKLOG-MOTUS-1.0.md`.

---

## 12. Riesgos y decisiones técnicas aún por validar

- **Animación inicial:** la deformación de vídeo de referencia requiere renderizado personalizado; el objetivo es comportamiento equivalente, no copia exacta de un asset externo. Evaluar API mínima y fallback.
- **Disponibilidad del audio:** la melodía aportada puede tener derechos de autor. Sustituir antes de publicar si no existe licencia.
- **Health Connect:** registros pueden no llegar en tiempo real, dependiendo de apps fuente y sincronización; diferenciar reloj en vivo de actividad importada.
- **Watch 5:** capacidad de largos, brazadas, HR bajo agua y auto-pausa depende del soporte real de Health Services y del sensor; comprobar en dispositivo.
- **GPS/elevación:** altitud de teléfono no garantiza desnivel fiable; filtros y campo «estimado» obligatorios.
- **Fotos compartidas:** cámara y datos de salud son especialmente privados; vista previa y consentimiento por defecto.
- **Gemini:** cuotas/modelos cambian. Evitar dependencia de identificadores obsoletos; tests de conectividad y fallback; nunca incluir key pública en APK.
- **Reloj/telemetría:** conexión inestable, batería y limitaciones bajo agua. Persistir por ambos lados.
- **Compatibilidad TV:** priorizar adaptatividad por tamaño; app TV dedicada con DPAD y manifiesto separado será hito posterior.

---

## 13. Referencias técnicas oficiales (consulta de octubre de 2026)

- Android: clases de tamaño y adaptabilidad: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- Health Connect pasos: https://developer.android.com/health-and-fitness/health-connect/features/steps
- Health Connect entrenamientos y métricas: https://developer.android.com/health-and-fitness/health-connect/experiences/workouts
- Health Connect rutas: https://developer.android.com/health-and-fitness/health-connect/features/exercise-routes
- Wear OS Health Services y capacidades por dispositivo: https://developer.android.com/health-and-fitness/health-services/active-data
- Wearable Data Layer: https://developer.android.com/training/wearables/data/overview
- Firebase AI Logic / App Check: https://firebase.google.com/docs/ai-logic/app-check

---

## 14. Definición de terminado (Definition of Done)

Un cambio de MOTUS está terminado solo si: **(1)** tiene requisito/issue rastreable, **(2)** cumple criterios de aceptación, **(3)** tiene pruebas automáticas pertinentes, **(4)** mantiene compatibilidad de datos/sesiones activas, **(5)** respeta permisos y privacidad, **(6)** funciona en los cuatro temas, **(7)** supera CI de GitHub, **(8)** fue probado en dispositivo real cuando usa sensores/cámara/música y **(9)** documentación y versionado están actualizados.

**Fin del PRD 1.0.**
