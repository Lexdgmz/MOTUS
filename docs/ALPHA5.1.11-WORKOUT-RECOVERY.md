# MOTUS Alpha 5.1.11 — Recuperación de entrenamiento

## Incidente
El vídeo 2966.mp4 muestra que MOTUS 5.1.10 se cierra después de tocar
“Confirmar tiempo y continuar”, antes de que aparezca la rutina.
La compilación de CI no detectó el fallo en ejecución. Aún no hay stack trace
(logcat), por lo tanto **no se atribuye el cierre a una causa no confirmada**.

## Acción correctiva
Restauramos seis componentes al estado funcional 5.1.9:
- MotusTrainingDashboard y MotusOrbitDurationPicker (selección de deporte/tiempo)
- MotusActiveWorkoutScreen (sesión, sin el mapa expandido por defecto)
- MotusRouteMap y MotusGpsService (sin inicialización del mapa vacío / GPS automático)
- MotusLiquidNavigation (barra previa)

Se mantienen sin cambios las fotos deportivas, registros de usuario,
hidratación, suplementos, inicio, contador animado y cápsula magnética global
que funcionaron en 5.1.9. No borrar datos al actualizar.

## Perfil de hardware objetivo
Motorola OLED de alta resolución; Snapdragon Elite, 12 GB RAM física
+ 12 GB virtual, 1 TB de almacenamiento. Priorizar calidad de imagen,
precisión óptica, animación y háptica. Sin límites artificiales por recursos,
pero sin sacrificar estabilidad ni usar GPU/CPU de manera descontrolada.

## Prueba manual prioritaria
1. Abrir Entrenar; elegir Caminar, Ciclismo, Gimnasio y Natación.
2. Seleccionar diferentes duraciones; pulsar confirmar tiempo y continuar.
3. Confirmar que aparece “Tu rutina”; comenzar el entrenamiento.
4. Pausar, continuar, completar serie y regresar a Inicio.
5. Verificar datos locales y cápsula magnética, sin solicitar GPS prematuramente.
6. Si el fallo persiste, capturar logcat con Android Studio/adb o informe de error
   del sistema. No presentar hipótesis como causas verificadas.
