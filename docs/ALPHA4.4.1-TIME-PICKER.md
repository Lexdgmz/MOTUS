# MOTUS Alpha 4.4.1 · Nuevo selector de tiempo

## Experiencia visual
- **Aurora pastel por defecto** para instalaciones nuevas. Las preferencias ya guardadas en instalaciones anteriores no se modifican.
- Tarjeta de cristal con escala horizontal desplazable: 30-240 minutos en pasos de 15 minutos.
- Los números animan verticalmente al aumentar o disminuir; la escala se desplaza con resorte.
- Botones +/- con rebote y desactivación visual en los límites.
- Accesos rápidos 30, 45, 60, 120 y 240 min. Los tiempos intermedios se eligen arrastrando la escala o con +/-.
- Valores persistidos inmediatamente con el mecanismo ya existente MotusStore.saveGymMinutes, incluso al salir de Entrenar.
- Se utiliza el mismo componente Jetpack Compose en móvil y tableta; en el modo horizontal aparece una versión compacta.
- Las actividades aparecen con icono vectorial *dentro* de píldoras de cristal, con selección integrada y microrebote.
- Los cambios no alteran rutinas, notificaciones, GPS, Health Connect ni MOTUS Wear.

## Limitaciones
- La animación está interpretada en Jetpack Compose (ruler con muelle y transición vertical); no es una reproducción fotograma por fotograma del video de referencia anterior.
- Los iconos de deportes siguen siendo vectores ligeros y minimalistas; aún pueden perfeccionarse por disciplina.
- No se activan nuevos servicios en línea, ni Firebase Sync.

## Pruebas
1. Instalación nueva: comprobar Aurora Pastel por defecto y que Eclipse/OLED siguen disponibles.
2. Entrenar: deslizar la escala a izquierda y derecha, comprobar valores de 30 a 240 de 15 en 15.
3. Botones + y - y accesos rápidos: comprobar rebote y límites sin valores extraños.
4. Seleccionar 75 minutos, ir a Ajustes o Inicio y volver: comprobar que conserva 75.
5. Probar el nuevo diseño en pantalla estrecha y en ventana con ancho >=840 dp.
6. Iniciar entrenamiento tras elegir la duración; se debe usar el tiempo guardado.
7. Reconfirmar pulso del Galaxy Watch 5 con pantalla apagada.
