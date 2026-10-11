# MOTUS 1.0 Alpha 2 — alcance real

Rama: alpha-1.0. La rama main no se modifica.

## Disponible para pruebas
- Bienvenida de tarjeta deslizable sobre fondo gris, con título oro champagne.
- Selector de seis actividades: gimnasio, caminar, correr, ciclismo, natación y actividad libre.
- Planes locales por bloques de tiempo para actividades no-gimnasio, reutilizando el temporizador persistente.
- Gimnasio conserva sus rutinas locales y opción Gemini.
- Medallas calculadas desde las sesiones y minutos que ya guarda MOTUS, visibles en Historial.
- Se guarda el tipo de actividad seleccionado localmente.

## Pendiente, no simulado
- Rutas GPS, velocidad, altitud y mapas de ciclismo/correr.
- Conteo de largos de natación y pulso en directo del Galaxy Watch 5.
- App complementaria Wear OS y sincronización por Data Layer.
- Sonido de logros, burbuja de medalla y compartir en redes.
- Distinción de tipos de deporte en el histórico (este prototipo suma sesiones generales).

## Próxima etapa: Wear OS
Crear módulo :wear para reloj, Health Services ExerciseClient en dispositivo compatible, Data Layer para emparejamiento. Solicitar permisos en el momento de usar sensores, comprobar capacidades del reloj y recuperar paquetes cuando el móvil esté desconectado. No registrar métricas inventadas ni requerir GPS bajo el agua.

## Pruebas
1. Elegir cada deporte y comprobar nombres de segmentos y tiempos.
2. Iniciar sesión, cambiar tema, retomar sin perder el ejercicio.
3. Completar una sesión, consultar Historial y ver desbloqueo de medalla.
4. Abrir y arrastrar tarjeta de bienvenida al centro.
5. Verificar Health Connect de v0.6 sin perder permisos ni datos guardados.
