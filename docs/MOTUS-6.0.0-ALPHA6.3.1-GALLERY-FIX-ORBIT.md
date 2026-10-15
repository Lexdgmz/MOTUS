# MOTUS 6.0.0 Alpha 6.3.1 · Corrección de importación y órbitas

## Error confirmado
La lectura de dimensiones de BitmapFactory con `inJustDecodeBounds = true` retorna por contrato `null`: no es un error. El importador de Alpha 6.3 trataba ese valor como un fallo de importación; por eso rechazaba fotos válidas.

## Corrección y robustez
- Stream del selector Android copiado una vez a caché privada temporal, para soportar fotografías de proveedores cloud que expongan una sola descarga. Límite de archivo 80 MB.
- Leer ancho y alto de la imagen sin tratar un resultado nulo del decodificador de dimensiones como fallo.
- ImageDecoder Android 9+ con límite de lado 2200 px y manejo de orientación/HEIC. BitmapFactory como fallback; aplicar EXIF al fallback.
- JPEG privado, limpieza de archivos temporales y fallos, registro de error técnico solo en Logcat; mensaje claro de usuario por permiso o lectura.
- Conservar fotografías antiguas, favoritos, fechas, notas, medidas y comparador. Restaurar ruta de cámara tras recreación de Activity.

## Pulido visual
- Pantalla Resultados visibles: cabecera en dos líneas, avatar visible y zona real reservada en layout para el dock flotante.
- Órbita deportiva: 5 elecciones a la vista, espaciado adaptativo por altura, mejor contraste y etiqueta de instrucción en un espacio propio, debajo de la órbita.
- Selector de tiempo: altura dinámica ajustada, cifras no seleccionadas legibles y mejor separación entre etiquetas/valor central.
- La confirmación no se superpone: usa una fila separada fija al final de una columna que reserva espacio para el dock; los controles se desplazan encima.

## Prueba rápida
1. Importar imágenes JPG/PNG/HEIC desde Fotos, Archivos o una app compatible; fecha y medidas editables.
2. Intentar imagen corrupta o proveedor desconectado; debe verse mensaje explicativo y no guardarse archivos parciales.
3. Tomar foto con cámara y comprobar registro (incluido retorno desde cámara).
4. Abrir Entrenar, desplazar órbita varias veces, elegir una disciplina; no debe haber textos cortados ni instrucciones sobre opciones.
5. Cambiar duración por gestos/clics; CTA nunca debe tapar números ni la barra inferior.
6. Volver a Evolución y verificar histórico de fotos; datos previos intactos.
