# MOTUS 1.0 Alpha 1.2 · Cambios

- **Pantalla de bienvenida:** se utiliza la imagen gris de relieves proporcionada por el usuario (`welcome_embossed.webp`) sin alterar las demás pantallas.
- **MOTUS oro champagne:** tipografía metálica con brillo especular que se mueve con la posición del gesto y un reflejo lento en reposo.
- **Solo «Bienvenido»** como subtítulo.
- **Burbuja completamente continua:** una membrana que ocupa el ancho inferior; la cresta se eleva localmente mediante una envolvente suave con bordes anclados.
- **Sin picos triangulares ni círculos decorativos:** perfil trazado con spline cúbica y muelles para recuperar la posición.
- **«¡Vamos!» y transición:** arrastrar hasta el centro visual, soltar tras el umbral y abrir Inicio.
- Se mantienen funcionalidad y datos de Alpha 1.1; `versionCode` 102, misma firma y applicationId de la variante Alpha.

## Limitaciones

La refracción y el comportamiento son aproximaciones de renderizado 2D con Jetpack Compose. La compilación completa se comprueba en GitHub Actions, no en este entorno.
