# MOTUS Alpha 5.1.2 · Inicio Fase B: Suplementos

## Implementado

El icono naranja de los seis accesos rápidos abre un registro de suplementos
en una hoja inferior de la interfaz.

- Añadir suplementos con nombre, dosis o cantidad libre y horario local.
- Se pueden añadir varias tomas por día como horarios independientes.
- Editar horarios, eliminarlos con confirmación, y conservar el historial anterior.
- Marcar cada toma como realizada y deshacerla en el mismo día.
- Indicador circular con número de tomas confirmadas del día.
- Historial real de tomas confirmadas de los siete días anteriores y el actual.
- Persistencia local en SharedPreferences, por fecha local, sin conexión obligatoria.

No inventa registros, no sugiere dosis, no comprueba interacciones,
ni envía alertas o notificaciones automáticas en esta versión.
El horario es meramente informativo. No sustituye consejos médicos.

## Integridad visual y funcional

- No se modifica Inicio Fase A salvo conectar el icono naranja.
- No se modifican Agua, los otros cinco accesos, entrenamiento,
  las 12 imágenes por deporte, GPS, navegación, perfil ni Wear OS.
- El acceso de Ciclo permanece como pendiente de su propia fase.

## Prueba manual

1. Instalar encima de Alpha 5.1.1 conservando los registros de Agua.
2. En Inicio, tocar cápsula naranja y abrir Suplementos.
3. Agregar un suplemento, por ejemplo "Vitamina" / "1 cápsula" / 08:30.
4. Agregar una segunda toma a las 20:30 y comprobar ambos horarios.
5. Marcar uno como tomado; debe mostrar 1/2 con hora real en historial.
6. Cerrar y reabrir: el marcado y los horarios deben mantenerse.
7. Deshacer una toma; se resta del total y del historial.
8. Editar o eliminar un horario; las tomas anteriores permanecen en el historial.
9. Comprobar mañana un nuevo día vacío y el historial previo preservado.
10. Confirmar que no se emiten notificaciones automáticas.
