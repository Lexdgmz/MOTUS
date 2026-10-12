# MOTUS Alpha 4.4 · Panel adaptable, deportes, clima y música

## Diseño adaptable
- Se usa el **mismo APK de Android** para teléfonos, tabletas y pantallas grandes.
- Menos de 840 dp de ancho: Inicio y Entrenar mantienen el diseño móvil.
- Desde 840 dp: Inicio y Entrenar pasan a una composición horizontal con avatar a la izquierda y panel translúcido a la derecha, inspirada en la referencia aprobada.
- La disposición se calcula con el tamaño disponible de ventana, no con el nombre del dispositivo. La navegación y sesiones mantienen su estado al girar/cambiar ventana.
- Las pantallas restantes se centran y tienen scroll; navegación por mando de Android TV y publicación específica TV quedan por desarrollar. No se promete compatibilidad completa con mandos, pese al diseño horizontal.

## Temas
- «Aurora pastel»: blanco, amarillo suave, azul cielo y rosa claro con textos oscuros.
- «Eclipse»: negro, rojo, naranja y amarillo con textos claros.
- Ambos disponibles en onboarding y Ajustes, compatibles con OLED.

## Deportes nuevos
- Boxeo, senderismo, tenis, golf, aeróbics y baile. También actividad libre ahora dispone de un único segmento.
- En esos modos se muestra **seguimiento libre**, una sesión única con temporizador según los minutos elegidos; no se inventan series, repeticiones ni ejercicios.
- Al seguir una actividad: duración, ritmo cardíaco cuando MOTUS Wear envíe lecturas, calorías orientativas estimadas mediante MET y el peso del perfil. **No son calorías medidas ni datos del reloj.** 
- Senderismo admite el registro de ruta GPS existente, con permiso explícito y servicio visible.
- Los otros deportes no fingen coordenadas, pasos, calorías de sensor ni largos de piscina.
- Iconos: siluetas vectoriales animadas mínimas con movimientos según categoría. Sin recursos remotos ni videos.

## Clima para entrenar
- Desde Entrenar > «Clima y condiciones...» se ofrece consulta **voluntaria**, no rastreo continuo.
- MOTUS solicita permiso de ubicación y envía las coordenadas redondeadas a dos decimales al servicio público Open-Meteo sólo tras tocar «Consultar condiciones».
- Se consulta https://api.open-meteo.com/v1/forecast mediante HTTPS. Se muestran temperatura, sensación, viento, precipitación, probabilidad de lluvia, índice UV y hora de los datos.
- Se produce un índice orientativo del 0 al 100 con penalizaciones para tormentas, lluvia intensa, viento, calor/frío extremo y radiación UV.
- No se almacena ubicación del clima ni se envía a Gemini/Firebase. Sin conexión o sin localización, se mostrará un error claro, **sin valores meteorológicos falsos**.
- No es una alerta meteorológica oficial ni garantía de seguridad. Verificar información local para deportes de montaña, aguas abiertas y tormentas.

## Reproductor musical
- Se retiró el desenfoque de 22 dp y el degradado que tapaban la imagen. La portada se dibuja nítida tal como llega de MediaMetadata, y su legibilidad dependerá de la resolución facilitada por la aplicación de música.
- Etiquetas y controles sobre pequeña tarjeta oscura translucida; tocar el arte intenta abrir la aplicación musical activa.

## Compilación y compatibilidad
- Rama de desarrollo alpha-1.0; se generan APK Android y Wear OS para mantener la distribución habitual.
- Wear OS no cambia el protocolo cardíaco ni el registro de pantalla apagada.
- Firebase / MOTUS Sync se mantiene sin conectarse.
- Alpha 4.4 conserva la identidad de firma debug de la anterior, para actualizar sobre versiones de prueba sin borrar datos.

## Pruebas recomendadas
1. Probar temas Aurora pastel y Eclipse, con OLED activado/desactivado, comprobando legibilidad.
2. Elegir cada deporte nuevo: ver mini atleta moviéndose, seleccionar 30–240 min; el plan debe decir «Seguimiento libre».
3. Iniciar y pausar un seguimiento. Revisar que el cronómetro no se reinicia navegando; comprobar pulso del Galaxy Watch y calorías **estimadas**.
4. En Senderismo, conceder GPS; comprobar distancia y elevación de GPS sin atribuirlas al reloj.
5. En Clima, sin permisos y sin internet: mensajes claros; con permiso/Internet: datos reales y puntuación orientativa.
6. Reproducir música: portada sin blur ni tintes. Tocar portada abre reproductor cuando disponible.
7. Probar Inicio/Entrenar en teléfono vertical, tableta >=840 dp y ventana reducida, sin perder entrenamiento.
8. Verificar que el reloj sigue sincronizando pulso con la pantalla apagada.
