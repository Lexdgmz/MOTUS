# MOTUS Alpha 6.8.5: dieta desde PDF/foto sin dependencia de Gemini

## Causa reproducible
El importador anterior exigía un día Lunes-Domingo en TODOS los objetos de comidas y descartaba cualquier respuesta con día ausente. Un plan flexible con dos columnas de OPCIÓN 1 / OPCIÓN 2 puede convertirse en cero alimentos importables aunque el servicio de IA haya leído correctamente el archivo. Adicionalmente, los errores HTTP 503 de Gemini dejaban la importación sin alternativa local.

## Tratamiento
1. PDFs con texto seleccionable: PDFBox-Android, por coordenadas de glifos y columnas. No se envía el PDF a ningún servidor.
2. Fotos y PDFs escaneados: ML Kit OCR latino, modelo integrado en la APK, sin conexión. El parser exige suficiente estructura para evitar aceptar una lectura parcial o errónea.
3. Si no puede reconocer una tabla estructurada: Gemini sigue siendo opción, únicamente con clave propia habilitada y el consentimiento informado de la pantalla. Conserva la gestión previa de 503/429.
4. Reconoce DESAYUNO, COLACIÓN 1, COMIDA, COLACIÓN 2 y CENA separadamente, y las dos opciones de cada uno. Las unidades se conservan, sin inventar macros, días o cantidades.
5. Nuevos registros con día = -1 indican "Sin día fijo". Se muestran como alternativas desde cualquier día hasta programarlos, sin multiplicarse por 7.
6. El usuario revisa y puede editar o eliminar antes del guardado; reimportar el mismo archivo actualiza las opciones mediante claves deterministas, sin duplicaciones.
7. La lista de compras omite las alternativas sin programar. Para contar una opción, editarla y elegir un día. Nunca sumar automáticamente Opción 1 + Opción 2.
8. Las rutinas importadas siguen por el flujo Gemini anterior, sin degradar su parser.
9. Sin cambios en Glass Engine, Health Connect, ejercicio ni datos previos.

## Validación del documento de referencia
Documento de prueba del usuario: 1 página, cinco momentos, dos columnas, diez alternativas. Su texto posicionado se examinó localmente con extracción por coordenadas; el parser equivalente halló 49 filas de ingredientes y preservó cantidades como 200 - 250 g, 3 rebanadas y 1 pza mediana. El documento no indica días.

## Pruebas de dispositivo
- PDF con texto, aún sin red: mostrar 10 alternativas, 49 ingredientes, sin día asignado.
- Fotografía del mismo plan: aceptar cuando OCR reconoce suficiente texto; no guardar ninguna lectura parcial.
- Plan escaneado: PdfRenderer + ML Kit y confirmación antes de guardar.
- PDF/imágenes arbitrarias: si no son compatibles, error claro y sin inventar alimentos; Gemini opcional si lo configuraron.
- Mostrar Colación 1 separada de Colación 2, editar opciones, asignarlas a un día, comprobar lista de compras.
- Reimportar exactamente el mismo PDF y comprobar que no se creen copias.
- Conservar rutinas, archivos de progreso, SmartGlass y resto de datos.
