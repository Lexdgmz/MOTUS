# MOTUS Alpha 4.4.5 · Rediseño integral

## Objetivo
Reorganización visual profesional inspirada en la estructura y la claridad de Apple Salud, manteniendo la marca, recursos e interacciones de MOTUS.

## Cambios implementados
- Una sola barra lateral persistente en tablet en todas las pantallas principales y derivadas. Barra inferior exclusiva de teléfono.
- Migración visual una sola vez a **Aurora Pastel**, sin borrar otros temas ni impedir cambiarlos.
- Fondo marfil y blanco con reflejos Aurora muy sutiles, tarjetas blancas consistentes de 24dp, titulares de mayor peso.
- Resumen conserva actividad real, distancia, sesiones, rutas y reproductor multimedia, usando tarjetas uniformes. Tarjeta cardíaca muestra datos reales cuando existen y mensaje útil si todavía no hay lecturas.
- Entrenar abandona la fotografía gigante: encabezado, actividad seleccionada, catálogo deportivo con iconos redondeados, temporizador animado, acceso al clima, botón de acción y reproductor.
- Iconos deportivos transformados en una familia vectorial redondeada; símbolo real MOTUS en navegación tablet.
- Historial y Evolución reorganizados en resúmenes, metas y módulos reales sin métricas inventadas.
- Configuración tiene jerarquía más clara y agrupa la sincronización experimental y Gemini en un apartado desplegable, conservando funcionalidad.
- Mapas OpenStreetMap con límite de zoom y recálculo moderado para evitar mosaicos vacíos por acercamientos extremos; las coordenadas siguen locales.
- Reproductor de música nativo preservado, mejora del contraste del botón central.
- La presentación y distribución de MOTUS Wear, GPS, permisos, notificaciones y ejercicios permanece funcionalmente intacta.

## Pruebas
1. Actualizar en el Motorola y en la tablet sin borrar datos: misma firma de prueba.
2. Comprobar fondo Aurora claro después de la primera apertura de 4.4.5; cambiar de tema manualmente y confirmar persistencia.
3. Tablet: Resumen -> Entrenar -> Evolución -> Historial -> Ajustes, sidebar siempre visible en orientación horizontal y vertical si la anchura es >=840dp.
4. Teléfono: barra inferior legible y contenido desplazable sin cortar acciones.
5. Seleccionar deportes y modificar tiempos, iniciar/pausar/reanudar entrenamiento y volver a Resumen sin pérdida de estado.
6. Abrir reproductor autorizado, comprobar portada y símbolos de reproducción.
7. Medir pulso en MOTUS Wear; comprobar datos reales en tarjeta de Corazón.
8. Completar caminata GPS, revisar mapa en curso e historial, comprobar que no hay zoom extremo.
9. Ajustes: permisos, temas, OLED, descansos, voz, notificaciones, música y opciones avanzadas.
10. Comprobar que el perfil de usuario y sincronización local permanecen intactos.

## Límites
- La compilación automatizada valida Kotlin y recursos, no equivale a una prueba de interacción en ambos dispositivos.
- Vista GPS requiere conexión a Internet para descargar mosaicos; el registro de ruta no requiere red.
- No se añadieron funciones de sueño, medicamentos ni métricas médicas ficticias.
