# MOTUS Alpha 4.1 · Pulso durante el ejercicio y evolución cardíaca

## Cambios visibles
- Durante una rutina, las lecturas del Galaxy Watch aparecen **dentro de la tarjeta del temporizador**, con un pequeño latido animado.
- Si no llegan nuevas lecturas durante 35 segundos, se muestra **sin lectura reciente**. Nunca se conserva una cifra como si fuera actual.
- Evolución incluye una nueva sección «Datos de MOTUS Wear», con media, mínimo, máximo, muestras de las últimas 24 horas, fecha de la última medición y gráfica temporal.
- Tras finalizar una sesión, se guarda la asociación de las mediciones recibidas durante esa rutina para mostrar estadísticas del último entrenamiento con pulso.
- Nuevo botón «Eliminar historial cardíaco» con confirmación. No afecta datos de Samsung Health ni de Health Connect.
- El historial comienza desde que se instala esta versión. Alpha 4 solo guardaba la última lectura, así que no existe historial previo que se pueda recuperar.

## Datos realmente proporcionados por el reloj
En esta versión MOTUS Wear transmite **únicamente frecuencia cardíaca en latidos por minuto y marca temporal**. Los valores min/med/max y las curvas se calculan a partir de mediciones reales guardadas en el teléfono. No se atribuyen al reloj calorías, sueño, oxígeno, elevación u otros campos que todavía no envía.

## Seguridad y almacenamiento
- Pulsaciones guardadas en SQLite dentro del almacenamiento privado de MOTUS en el teléfono.
- Conservación automática de hasta 30 días o 25 000 lecturas (según lo que ocurra primero).
- Validación de rango (35 a 230 lpm), frescura del mensaje, ausencia de duplicados exactos.
- La app no sube las lecturas a Firebase, Gemini ni a un servicio remoto. No requiere credenciales nuevas.
- Datos orientativos de actividad física, no diagnóstico ni medición médica.
- Los resúmenes solo se calculan cuando hay muestras reales, sin valores inventados.

## Cómo verificar
1. Instalar Alpha 4.1 en teléfono, abrir MOTUS Wear en el Galaxy Watch 5, otorgar permiso y pulsar Medir pulso.
2. Iniciar una sesión en MOTUS y comprobar que las pulsaciones aparezcan en la tarjeta del cronómetro y cambien con nuevas lecturas.
3. Abrir Evolución: observar estadísticas y trayectoria de las lecturas.
4. Terminar sesión y regresar a Evolución: revisar el apartado «Último entrenamiento con pulso».
5. Detener la lectura en el reloj: tras aproximadamente 35 segundos el contador en vivo debe mostrar un guion, conservando el historial en Evolución.
6. Probar «Eliminar historial cardíaco» y confirmar que los registros desaparezcan.
7. Comprobar que GPS, Health Connect, música, entrenador por voz y modo OLED siguen funcionando.

## Limitación conocida
Alpha 4.1 aún utiliza Health Services MeasureClient en primer plano en el reloj. Cuando la app del reloj sale de primer plano o la pantalla se apaga, es posible que deje de medir. Para registrar pulso durante entrenamientos con la pantalla apagada, MOTUS Wear deberá migrar a Health Services ExerciseClient en Alpha 4.2.
