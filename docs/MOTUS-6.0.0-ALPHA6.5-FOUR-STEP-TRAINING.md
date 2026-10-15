# MOTUS 6.0.0 Alpha 6.5 · Recorrido de entrenamiento de cuatro pasos

## Recorrido oficial
1. **01 / 04 Elegir actividad:** órbita original de MOTUS. Preserva gestos y vibración.
2. **02 / 04 Elegir duración:** carrusel de minutos y confirmación. El botón genera la rutina real según la modalidad y tiempo seleccionados, pero no inicia la sesión.
3. **03 / 04 Presentación de rutina:** pantalla existente de bloques sólidos, series expandibles, instrucciones y alternativas de gimnasio. Las rutinas propias de usuario siguen disponibles y no se reemplazan al entrar en esta pantalla. El botón conduce a preparación.
4. **04 / 04 Prepárate:** fotografía aprobada de entrenamiento en estudio blanco (recurso WebP empaquetado, no remoto), tarjeta de deporte, minutos y primer bloque, botón azul «Estoy listo». La fotografía compartida está optimizada a 240 x 536 para incluirla en la APK.

## Invariantes
- El cronómetro y los servicios de entrenamiento empiezan **solo** al tocar «Estoy listo» en el paso 4.
- «Volver» desde preparación regresa a la rutina sin perder sus modificaciones.
- «Volver» desde presentación regresa a duración con deporte y minutos conservados.
- «Volver» desde duración regresa a la órbita de deportes.
- «Mi propia rutina» y los bloques generados mediante IA conservan su contenido hasta empezar.
- Aplicado a las rutas principales de teléfono y a la variante de cubierta cuando se accede mediante su botón de inicio.
- No hay solicitudes de permisos ni GPS iniciados automáticamente en los pasos de preparación.
- Se mantienen Health Connect, evolución, galería, logros y datos existentes.

## Pruebas
1. Teléfono: elegir correr, 60 min, comprobar rutina real, volver y cambiar minutos, avanzar y esperar sin iniciar el reloj.
2. Gimnasio: expandir series y cambiar un ejercicio, pasar a preparación, volver y comprobar que el cambio se conserva.
3. Rutina personalizada importada: usar rutina desde Biblioteca, pasar por preparación sin regenerarla, iniciar solo al confirmar.
4. Pulsar repetidas veces «Estoy listo» y verificar una sola sesión.
5. Ir y volver con gestos de Android y con botón dentro de cada etapa.
6. Revisar adaptación del fondo en Razr abierto/cerrado y tableta.
7. Verificar dos APK en GitHub Actions.
