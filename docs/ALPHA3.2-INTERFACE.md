# MOTUS Alpha 3.2 · OLED y microinteracciones

- Inicio: se retira el botón redundante “Listo para entrenar” del resumen; Entrenar permanece en la navegación inferior.
- Ajustes: nuevo conmutador persistente «Modo oscuro OLED», independiente de Solar, Cósmico, Aurora y Atardecer. Fondo base negro (#000000), texto marfil y acentos claros con contraste.
- Inicio OLED: retrato tenue solo en la zona superior, con degradación hacia negro sólido; el resto de la pantalla mantiene fondo negro.
- En OLED, los destellos del fondo se reducen, no se eliminan, para conservar la animación de luz sin perder profundidad negra.
- Navegación: cambio animado de fondo, icono y tamaño del elemento activo. Etiquetas ligeramente mayores.
- Transiciones: fundido + desplazamiento vertical corto al entrar/salir de pantallas, sin mover la barra inferior.
- Rebote existente en botones y cápsula de entrenamiento, sin cambios en estados y temporizadores.
- GPS, Health Connect, Gemini, música, biblioteca de ejercicios, datos de progreso y versión main: sin modificaciones.

## Probar
1. Cambiar tema, activar OLED, navegar por Inicio / Entrenar / Historial / Ajustes.
2. Cerrar MOTUS y volver a abrir: el conmutador OLED debe seguir activo.
3. Comprobar texto de botones, encabezados, temporizador, tarjetas y menú inferior.
4. Desactivar OLED y verificar que reaparecen todos los colores originales.
5. Comenzar una rutina, cambiar pestaña y tema con OLED: mismo tiempo y mismo ejercicio.
6. Revisar con brillo bajo y con la fuente del sistema aumentada.
