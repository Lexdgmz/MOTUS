# MOTUS Alpha 5.1.4 · Organic Wellbeing Heroes

## Assets suministrados por el usuario
Los tres fondos orgánicos originales están incorporados como imágenes WebP:
- Agua: motus_wellness_water.webp, ondas verdes y turquesas
- Suplementos: motus_wellness_supplements.webp, ondas amarillas, naranjas y rojas
- Ciclo menstrual futuro: motus_wellness_cycle.webp, ondas moradas

Se integran en la familia visual MotusWellnessHero mediante una máscara
luminancia-a-transparencia para evitar bordes cuadrados visibles.
El arte del ciclo queda integrado pero el registro menstrual todavía NO está
implementado, y no debe anunciarse como funcional.

## Ajustes visuales
- Arco de progreso más compacto, evitando superposiciones con títulos o unidades.
- Métrica hero equilibrada, etiqueta superior y pie anclado.
- Tarjeta de meta diaria y control «Cambiar» de Agua rediseñados.
- «Deshacer» se muestra como una píldora compacta sin texto roto.
- Suplementos conserva sus datos y usa el fondo orgánico cálido.

## Integridad y pruebas
- Persistencia previa intacta (motus_water_v1, motus_supplements_v1).
- Resto de MOTUS, deportes, fotografías, rutinas y Wear OS sin cambios.
- Instalar APK sobre Alpha 5.1.3 SIN desinstalar.
- Confirmar que las tres imágenes empaquetadas son recursos WebP válidos.
- Abrir Agua y Suplementos, validar que los datos siguen presentes.
- Verificar buena legibilidad del indicador y de acciones en el Razr 60 Ultra.
