# MOTUS 6.0.0 Beta 1.1 · Contraste, identidad y permisos

## Objetivo
Correcciones solicitadas tras las primeras pruebas de Beta 1: contraste del tema principal, icono de las notificaciones y guía completa de permisos al instalar.

## Paleta aprobada
Tema principal SmartGlass, conservando el ID `smartglass` para no alterar las preferencias existentes:
- Verde profundo: `#013F32` (fondos y superficies)
- Lima eléctrico: `#E7FE25` (acciones y acentos)
- Blanco: `#FDFDFD` (texto/superficies claras)
- Negro carbón: `#161616` (fondo inferior y texto sobre lima)
- Excepción funcional: rojo accesible para acciones destructivas.

Ajustado `onPrimary` en Material3 y el texto por defecto del botón principal para evitar blanco sobre lima. No se cambió la selección de temas alternos ni se alteraron fotografías o el motor SmartGlass.

## Notificaciones
Nuevo vector `ic_motus_notification.xml` con silueta monocromática del corazón. Reemplaza iconos Android genéricos en:
- entrenamiento flotante
- GPS
- avisos preventivos del clima
- avisos y fin del descanso

Android aplica el color del sistema al icono pequeño, por diseño. El launcher normal conserva el corazón a color.

## Configuración inicial
- La pantalla inicial muestra permisos de actividad física, ubicación, notificaciones, Health Connect, controles de música y superposición de la cápsula flotante.
- Incluye solicitudes de permisos básicos y accesos independientes a pantallas especiales del sistema. No intenta concederlos sin consentimiento.
- Los seis estados se actualizan al regresar de ajustes.
- Permisos opcionales no bloquean el uso normal.
- Los usuarios que ya completaron la configuración en Beta 1 podrán revisar la pantalla una vez en Beta 1.1, sin interrumpir una sesión restaurada.
- Después, Ajustes > Revisar permisos sigue disponible.

## Pruebas prioritarias
1. Instalar sobre Beta 1 o Alpha 6.8.5 sin desinstalar; comprobar datos y rutinas.
2. Inicio, navegación, perfil, entrenamiento, nutrición y ajustes: contraste con fondo verde, texto blanco y botones lima con letras oscuras.
3. Notificación de descanso, seguimiento y clima: icono de corazón, sin campanita.
4. Instalación limpia: bienvenida > guía de los seis permisos > perfil/inicio.
5. Actualización existente: pantalla de revisión solo una vez; rechazar permisos no provoca bucle.
6. Alternar Health Connect, acceso a notificaciones de música, GPS, notificaciones y superposición; comprobar estados al volver.
7. Bloquear permisos opcionales y verificar que MOTUS permite continuar.
8. Tablet, Razr pantalla principal y OLED: texto y botones legibles.

**Estado:** compilación GitHub Actions necesaria para verificar artefactos. La experiencia visual debe aprobarse en dispositivos reales antes de considerar Beta estable.
