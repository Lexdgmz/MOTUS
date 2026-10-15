# MOTUS 6.0.0 Alpha 6.3 · Resultados visibles

## Nueva galería fotográfica nativa
- Pantalla completa con el estilo Mi salud/Mis pasos: encabezado editorial con avatar circular difuminado, última foto destacada y accesos grandes.
- Cámara con FileProvider existente y selector nativo de fotos de Android (PickVisualMedia). No se solicitan permisos amplios para acceder a todas las fotos.
- Importación normaliza imágenes de la galería a JPEG privado con muestreo eficiente, orientación EXIF y sin cargar fotos completas innecesariamente.
- Biblioteca cronológica por fecha elegida, miniaturas optimizadas, categorías Frente/Perfil/Espalda/Piernas/Torso/Otras, visor ampliado, favorita, edición y borrado confirmado.
- Comparación automática primera vs última; también permite seleccionar dos imágenes cualquiera en la cuadrícula.
- Metadatos opcionales por fotografía: fecha, categoría, nota, peso, cintura, cadera, pecho, brazo, muslo, pantorrilla y porcentaje graso. No se extraen inferencias biométricas de la imagen.
- Indicador de cambios en peso y cintura cuando ambas fotos incluyen las medidas.
- Evolución ahora presenta mini comparativa de primera/última fotografía y cambios registrados, con enlace a galería.

## Compatibilidad y privacidad
- Se conserva la carpeta `filesDir/progress` para encontrar fotos antiguas JPG sin modificación.
- Fechas antiguas se basan en la fecha de archivo cuando todavía no existen metadatos.
- Metadatos guardados en SharedPreferences privado, asociado al nombre del archivo. Borrar foto borra también su entrada.
- Ninguna foto es subida a Gemini ni a servidores de MOTUS; las imágenes privadas se borran al desinstalar.

## Verificación en equipo real
1. Abrir Resultados visibles con fotografías preexistentes y verificar visibilidad.
2. Tomar foto, revisar fecha, notas, zona y medidas; guardar y volver a abrir.
3. Importar foto de galería/Google Photos y verificar rotación, recorte y privacidad.
4. Abrir imagen, favorita, editar metadatos, comparar dos fotos, cancelar selección, eliminar con confirmación.
5. Abrir Evolución con dos fotos: comprobar vista antes/después y cambio real de peso/cintura.
6. Probar Razr en pantalla principal y tableta, scroll con barra flotante, accesibilidad y modo horizontal.
