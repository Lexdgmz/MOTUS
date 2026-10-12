# MOTUS Alpha 4.4.2 · Tablet sin recortes

## Cambios
- Quita el límite global de 1100 dp de `MotusBackdrop` en pantallas de 840 dp o más. La interfaz realmente llena el viewport disponible: tabletas y ventanas horizontal/redimensionable.
- La barra inferior de navegación se mantiene centrada y visible, con ancho controlado de 1050 dp como máximo, sin ocupar de extremo a extremo una TV.
- En Inicio, la fotografía conserva su proporción visual. La leyenda inferior sube para no quedar debajo de la barra. La columna de estadísticas se aprovecha con un reproductor musical nativo.
- La bienvenida para tabletas se divide en dos paneles: el video sin recorte y la marca dorada a la izquierda; clima y reproductor musical a la derecha. Botón «Estoy listo para comenzar» con ondas de agua.
- El video usa el **factor más pequeño** (equivalente FIT_CENTER) al aplicar Matrix en TextureView, por lo que muestra el fotograma completo sin zoom. En el espacio restante pueden quedar pequeñas franjas del color de fondo.
- En teléfonos se conserva el video y botón originales, con el mismo ajuste FIT_CENTER para prevenir cortes.
- Se mantiene la autorización para sesiones multimedia: MOTUS sólo usa las sesiones que el usuario permita en Android.
- El clima en bienvenida se consulta únicamente al pulsar su botón y conceder ubicación. Datos reales de Open-Meteo con temperatura, sensación, viento y una recomendación orientativa. Sin consulta implícita ni ubicación persistida.
- No se introducen claves, cuentas, nuevas pantallas del reloj, ni cambios en la sincronización cardíaca y Firebase sigue pendiente.

## Validación
1. Instalar el APK Android Alpha 4.4.2 en tableta, girar a horizontal; comprobar que no hay margen negro artificial de 1100 dp.
2. Entrar a la bienvenida, comprobar figura/maniquí completo sin cortes; verificar que el botón funciona y mantiene transición.
3. Sin dar permisos, clima debe mostrar «Consultar condiciones» y no debe iniciar geolocalización automáticamente.
4. Con permiso e internet, consultar clima: temperatura/hora real y origen de datos.
5. Autorizar acceso de notificaciones para música, abrir el reproductor en el dispositivo, validar portada y controles.
6. Entrar al panel Inicio: foto izquierda, resumen y música a la derecha, barra inferior sin cubrir la leyenda.
7. Girar o redimensionar; abrir y recuperar el entrenamiento vigente sin perder tiempo ni progreso.
8. Verificar teléfono pequeño y Galaxy Watch 5 sin cambios en la conexión Wear OS.
9. Nota: Android TV requiere navegación por mando y manifiesto/launcher específicos en una iteración futura.
