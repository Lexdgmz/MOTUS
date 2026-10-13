# MOTUS Alpha 5.1.0 · Inicio Fase A

Diseño aprobado para el teléfono con retrato del perfil a todo el ancho,
fundido únicamente en el borde inferior, marca MOTUS en negro mate y
nombre de usuario exclusivamente en el saludo de abajo.

- Superficie blanca de vidrio esmerilado con halos animados verde, amarillo,
  naranja, rojo, morado y azul.
- Cuatro tarjetas de colores sólidos: ritmo cardíaco, pasos,
  entrenamientos completados y calorías estimadas.
- Seis accesos pequeños, al pie de las tarjetas: clima, agua,
  suplementos, ciclo, galería y logros.
- El clima enlaza a la pantalla existente; la galería enlaza a ProgressGallery;
  los logros llevan al perfil. Agua, suplementos y ciclo muestran una explicación
  de que la captura de datos se implementará en Fase B, sin falsas grabaciones.
- Ritmo cardíaco lee MOTUS Wear; pasos leen Health Connect o sensor;
  las sesiones y calorías provienen de las estadísticas reales de MOTUS.
  Ausencia de datos se presenta con un guion, nunca un número inventado.
- La navegación general, pantalla de entrenamiento, GPS, música, y app Wear OS
  se conservan. La versión tablet de Inicio permanece sin rediseñar
  hasta la fase de adaptación.

## Validación
1. Instalar APK sobre 5.0.15 conservando datos.
2. Ver hero completo y degradado únicamente inferior, nombre solo en "Hola".
3. La pantalla admite desplazamiento en Razr; los seis accesos quedan debajo
   de las cuatro tarjetas grandes y encima de la navegación.
4. Medir pulso y pasos y comprobar actualización con datos reales.
5. Abrir clima, galería y perfil desde sus accesos.
6. Los accesos de Fase B NO registran ni fabrican información.
7. Cambiar a Entrenar y comprobar que el contador sigue intacto.
