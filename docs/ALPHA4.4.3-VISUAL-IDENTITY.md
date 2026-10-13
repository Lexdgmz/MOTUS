# MOTUS Alpha 4.4.3 · Identidad 1.0 y bienvenida automática

## Aprobado
- Inspiración general: paneles de salud claros y limpios, sin copiar pantallas de Apple Salud.
- Tema **Aurora pastel** sigue siendo el predeterminado; blanco como base, acento naranja MOTUS.
- Tipografía de interfaz: sans serif del sistema; **Manrope** es el objetivo visual, no se entrega como fuente embebida en esta versión.
- Tarjetas claras con radio 24dp, sombra mínima y borde sutil. Liquid Glass reservado a barras, controles y overlays.
- Símbolo nuevo original MOTUS: una M orgánica naranja con punto, como recurso vectorial adaptable a tamaños Android.
- Icono de launcher: símbolo MOTUS con fondo blanco cálido.
- Splash en teléfono y tablet: **fondo blanco puro**, marca centrada, “MOTUS” y “Bienvenido”, tres puntos naranjas discretos.
- Splash dura **3000 ms** desde su composición. Transición a Inicio o configuración de perfil sin interacción.
- Nunca solicita ubicación, clima, música, red o permisos durante el splash.
- Cuando existe una sesión activa restaurable, se omite el splash tal y como sucedía antes, para no entorpecer el entrenamiento.

## No cambia todavía
- Diseño detallado de Inicio/Resumen, estadísticas, tablet completa y tarjetas de logro.
- Mapa de GPS en vivo, sistema de sensores, sincronización Wear OS, proveedor del clima o Gemini.
- Temas alternos, opciones OLED y preferencias persistentes del usuario.
- Recursos de video de bienvenida anteriores permanecen en el árbol para posibles usos futuros, pero ya no se reproducen al iniciar.

## Comprobar en APK
1. Instalación de actualización encima de Alpha 4.4.2: mantiene firma debug y datos de prueba.
2. En teléfono: pantalla realmente blanca, símbolo y textos centrados, sin botón; Inicio aparece automáticamente pasados 3 segundos.
3. En tablet horizontal: mismo splash, proporcionado y sin recortes, también pasa a Inicio a los 3 segundos.
4. Al abrir sin perfil configurado, tras 3 segundos aparece el asistente de perfil.
5. Verificar icono nuevo en launcher y status/navigation bars claros durante bienvenida.
6. Entrar y salir de pestañas con Aurora Pastel, probar temas oscuros y OLED, sin pérdida de legibilidad.
7. Entrenar y minimizar la app: GPS/pulso/sesión no se reinician; reloj sigue enlazando.
8. GitHub Actions genera ambos APK, Android y Wear OS.
