# MOTUS 6.0.0 Alpha 4: Importación multimodal revisable

## Qué se entrega
- En Inicio, las dos tarjetas de la segunda fila son **Mi rutina** (número de rutinas guardadas) y **Mi alimentación** (número de comidas planificadas). Las dos navegan a su biblioteca real. Se retiran los botones inferiores duplicados; continúan los indicadores de pasos y pulso, los accesos de bienestar y los datos reales en historial.
- En "Mis rutinas" y "Mi alimentación" hay botones de **Importar desde PDF o imagen con IA**.
- Selector nativo Android OpenDocument con PDF o imágenes JPG/PNG/WebP/HEIC, límite de 8 MB. HEIC se convierte a JPEG localmente. El documento no se guarda en el almacenamiento de MOTUS.
- En esta alfa la modalidad multimodal funciona con Gemini cuando el usuario lo selecciona, configura su clave BYOK y concede permiso de compartir datos. No hay fallback silencioso a otro proveedor, ni se pretende que la suscripción a ChatGPT proporcione acceso a documentos.
- Se envía el documento solo al pulsar **Analizar con IA** y se produce JSON estructurado; se valida antes de permitir su uso.
- La importación de rutinas separa varios días, respeta nombre/coach/ejercicios/repeticiones, aplica límites de series, tiempos y descansos. Si el documento no indica trabajo/descanso se advierte y se utilizan valores provisionales (45/60 segundos) que el usuario puede editar.
- La importación de dieta separa comidas y días, no crea cantidades de ingredientes ausentes, y las líneas convertidas son compatibles con el generador de lista de compras.
- Las dos importaciones ofrecen una **vista previa editable**, con eliminación de rutinas o comidas incorrectas y edición de campos antes de guardar.
- Guardado local atómico de cada lote importado (máximo 80 rutinas, 200 comidas en la biblioteca total). Los planes anteriores no se sobrescriben.
- Creación de rutinas y alimentación manual y importación .txt continúan funcionando sin internet.
- La nueva lectura PDF/imagen no es un **escáner automático de calorías**: esa función permanece para una fase posterior.

## Pruebas manuales esenciales
1. Inicio: tocar Mi rutina / Mi alimentación y verificar sección correcta; crear manualmente, volver a Inicio y comprobar contador.
2. Archivo PDF con 2 días de pesas: se muestran 2 rutinas distintas, editar un ejercicio y guardar. Lanzar una de ellas y pulsar Aceptar.
3. Captura de una rutina manuscrita con serie ilegible: solo datos verificables, advertencia de tiempos provisionales.
4. PDF dieta semanal: previsualizar por día, ajustar ingrediente, guardar y verificar que Compras refleje cantidades consolidadas.
5. Imagen HEIC y JPG, archivo PDF >8 MB, cancelar selector, desconectar red durante análisis, API 429 y proveedor ChatGPT seleccionado: errores claros sin sobrescribir datos.
6. Motorola Razr 60 Ultra pantalla interna/externa: conservar Workout Cover inmersiva 5.1.15, cápsula, cronómetro y controles.
7. Eliminar un item importado y confirmar que desaparece de almacenamiento local.

## Privacidad y calidad
La interpretación por IA puede equivocarse: el usuario debe revisar documentos del coach/nutriólogo antes de guardarlos. No se carga el perfil de salud al importar. MOTUS no elude las cuotas de las APIs. La compilación en GitHub no equivale a una prueba en el dispositivo.
