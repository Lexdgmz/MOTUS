# MOTUS 1.0 Alpha 3.3 – Entrenador por voz (local) y camino hacia inicio de sesión

## Entregado
- Nuevo entrenador por voz en español (es-MX / es), con el motor TextToSpeech de Android; sin micrófono ni uso de la API.
- Frases: inicio de sesión; fin de cada serie y descanso; siguiente ejercicio; última serie; finalización del entrenamiento; salto de ejercicio.
- Opciones en Ajustes: activar/desactivar entrenador por voz, escuchar demostración. Se guarda localmente y por defecto está desactivado.
- La voz se mantiene en el nivel principal de MOTUS mientras navegas por pantallas y no reinicia el cronómetro.
- Sin modificación de Health Connect, GPS, wearables, multimedia, planes locales ni datos existentes.
- Sin prometer locuciones cuando Android detenga la app o cuando el motor de voz carezca de voces en español.

## Para eliminar la clave personal de Gemini
Objetivo de la siguiente fase: Google Sign-In + Firebase Authentication + Firebase AI Logic y App Check.

**Pendiente de configuración real por el propietario**:
1. Crear un proyecto Firebase en https://console.firebase.google.com .
2. Registrar la aplicación de prueba Android: package com.alexchavarin.motus.alpha.
3. Añadir huellas SHA-1/SHA-256 de la firma debug actual de MOTUS. Deben obtenerse de la keystore usada por GitHub Actions, no adivinarse.
4. Activar Authentication / Google.
5. Habilitar AI Logic, proveedor Gemini Developer API, App Check (con debug provider para desarrollo). Asegurar un presupuesto o límites de cuota adecuados.
6. Obtener google-services.json del proyecto y proporcionar su contenido (en el repositorio no se incluyen credenciales secretas).
7. Tras verificar el acceso, retirar gradualmente el modo Gemini BYOK de prueba.

IMPORTANTE: Iniciar sesión con Google NO significa usar la cuota de Gemini personal del usuario. La app consume recursos del proyecto Firebase de MOTUS, y su propietario asume cuota/costes según el proveedor.

Para ChatGPT: Sign in with ChatGPT existe para socios seleccionados; el flujo open source admite uso de planes elegibles sin pegar clave, sujeto a requisitos y registro OAuth. NO activar botón que simule autenticación, ni recolectar contraseñas/cookies; comprobar elegibilidad y documentación oficial antes de añadir.

## Pruebas Alpha 3.3
1. Activar Voz en Configuración. Usar Escuchar una demostración; verificar español.
2. Empezar rutina; escuchar primera indicación.
3. Finalizar un bloque y esperar el descanso, terminar descanso; anunciar siguiente ejercicio/serie.
4. Comprobar aviso de última serie.
5. Completar rutina; escuchar confirmación.
6. Apagar Voz; no deben producirse nuevas locuciones.
7. Cambiar tema, OLED y navegar durante la rutina: estado del temporizador igual.
8. Comprobar reproductor de música activo: si el sistema mezcla o atenúa el audio, respetar ajustes Android. 
