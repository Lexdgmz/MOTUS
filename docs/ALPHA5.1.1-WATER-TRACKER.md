# MOTUS 1.0.0-alpha5.1.1 · Inicio Fase B, primera entrega

## Registro de agua funcional

El acceso amarillo **Agua bebida**, situado debajo de las cuatro tarjetas
de Inicio, abre un panel inferior de registro de hidratación.

- Añadir 150, 250, 500 ml o una cantidad personalizada (50–2,000 ml).
- Modificar la meta individual (500–7,000 ml; valor inicial editable de 2,000 ml).
- Ver volumen consumido, porcentaje y cantidad que falta para la meta.
- Deshacer la última anotación del día.
- Consultar registros del día con hora y evolución durante los últimos 7 días.
- Guardar los datos en SharedPreferences por fecha local. Cambiar de día no
  elimina los registros anteriores.
- Mantener la fila original de seis iconos sin títulos añadidos, y las cuatro
  tarjetas principales sólidas aprobadas.
- Las opciones de suplementos y ciclo siguen en espera de su lógica específica.

## Privacidad y calidad

- No se inventan datos de agua, se parte de 0 ml hasta que el usuario registre.
- No se deduce una meta personalizada por características corporales; el
  valor inicial es una configuración editable, no una recomendación médica.
- El almacenamiento es local dentro de la app. La nueva pantalla no envía
  los registros a servidores, Health Connect ni Wear OS.
- Confirmar que el resumen de entrenamiento, fotografías deportivas y
  módulos existentes siguen funcionando.

## Prueba manual

1. Tocar icono amarillo en Inicio y comprobar que se abre el panel Agua bebida.
2. Registrar 250 ml y 500 ml; comprobar total de 750 ml.
3. Cerrar y volver a abrir el panel; total y lista deben persistir.
4. Cambiar la meta a 2,500 ml y comprobar el nuevo porcentaje.
5. Registrar 150 ml y deshacer; el total debe volver a 750 ml.
6. Agregar una cantidad personalizada válida y rechazar cantidades fuera
   de 50–2,000 ml.
7. Cambiar de día en el teléfono y comprobar reinicio del total del nuevo
   día y conservación del historial anterior.
8. Verificar que nunca se muestran valores ilustrativos de la maqueta como
   lecturas de hidratación.
