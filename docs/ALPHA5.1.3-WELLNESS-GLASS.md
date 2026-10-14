# MOTUS Alpha 5.1.3 — Wellness Glass

## Cambios
Nuevo sistema de diseño reutilizable MotusWellnessVisuals.kt.

- Fondo blanco esmerilado con halos cromáticos animados basados en la paleta MOTUS.
- Encabezado común y panel alto con cierre explícito.
- Hero oscura con indicadores de progreso de estilo contador MOTUS: arcos curvos, iluminación radial sin recursos cuadrados, número protagonista.
- Acciones sólidas, superficies de cristal y visualización histórica con un diseño común.
- **Agua bebida 2.0** migra al nuevo sistema. Sigue utilizando motus_water_v1 sin migraciones destructivas.
- **Suplementos 2.0** migra al nuevo sistema. Sigue utilizando motus_supplements_v1 sin migraciones destructivas.
- Confirmación háptica en registros. El selector de actividad, temporizador, las 12 fotos y la navegación permanecen intactos.

## Verificación manual
1. Instalar directamente sobre Alpha 5.1.2, sin desinstalar la aplicación.
2. Abrir Agua: debe mostrarse un gran hero azul nocturno, 750 ml y los registros existentes si fueron guardados hoy.
3. Sumar, deshacer y modificar la meta: todos los datos deben persistir.
4. Abrir Suplementos: deben conservarse los horarios y tomas existentes.
5. Marcar/deshacer una toma; verificar historial por fecha.
6. Comprobar legibilidad en el Razr 60 Ultra y que las secciones sean desplazables con el teclado abierto.
7. Confirmar que el inicio y la pantalla de entrenamiento no se han rediseñado.

No se han añadido notificaciones, recomendaciones de dosis ni sincronización de estos módulos.
