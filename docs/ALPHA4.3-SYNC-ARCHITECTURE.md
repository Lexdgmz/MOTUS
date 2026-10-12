# MOTUS Sync · Alpha 4.3
## Estado real: arquitectura local, sin nube
MOTUS 4.3 **no sincroniza aún entre dispositivos**. El usuario puede guardar opciones de privacidad en Ajustes → MOTUS Sync. No existe Firebase, inicio de sesión, cuenta Google/ChatGPT, transporte de red, subida de fotos ni envío de lecturas médicas en esta versión.

El proyecto incluye \`MotusSyncContract.kt\` (\`MotusSyncPolicy\`, \`MotusSyncSettings\`, \`MotusSyncDraft\`, \`MotusSyncTransport\`, \`MotusSyncBatch\`, \`MotusSyncRecord\`). Un contrato local separado de la interfaz permite añadir un proveedor autenticado cuando configuremos Firebase, sin cambiar los módulos del reloj o el motor de rutinas.

### Privacidad configurable (consentimiento antes de activar)
| Categoría | Elección inicial | Draft serializado hoy | Transferencia remota 4.3 |
| --- | --- | --- | --- |
| Perfil básico (nombre/nivel/días) | Activada | Sí | No |
| Rutina guardada | Activada | Sí | No |
| Preferencias de interfaz, descanso, deporte y voz | Activada | Sí | No |
| Resumen legado del historial deportivo | Activada | Sí, sólo para compatibilidad | No |
| Medidas corporales, metas y limitaciones | **Desactivada** | Sólo si se marca | No |
| Avatar y galería de progreso | **Desactivada** | No; aún sin adaptador de archivos | No |
| Historial cardíaco del wearable | **Desactivada** | No; aún sin adaptador protegido | No |
| Recorridos GPS precisos | **Desactivada** | No; aún sin adaptador protegido | No |

Los controles sólo **preparan elecciones locales** y no autorizan automáticamente un envío futuro. Cuando integremos el proveedor cloud, habrá un paso nuevo de consentimiento informado para la sincronización real. El usuario podrá revocar ámbitos y borrar datos remotos. No se sincronizará la clave Gemini, credenciales, cookies, capturas de secretos, el estado de un cronómetro activo, archivos privados o configuraciones internas de GPS.

## Estrategia de integración posterior
1. Configurar Firebase Authentication con Google Sign-In para identificar al usuario. No asumir que Google Sign-In concede automáticamente cuota gratuita de Gemini. ChatGPT sería un proveedor adicional únicamente si se habilita oficialmente.
2. Crear \`/users/{uid}/devices/{deviceId}\` y \`/users/{uid}/records/{recordId}\`; aplicar Firebase Security Rules para aislar cada UID, tamaños y categorías autorizadas. Aislar índices/metadatos del contenido sensible.
3. Cifrado en tránsito. Reglas de almacenamiento, verificación App Check y retención corta con políticas transparentes. Nunca guardar secretos en la app o el repositorio.
4. La app trabajará siempre primero en local y mantendrá una cola de operaciones pendiente. La sincronización ocurrirá cuando haya sesión válida, conectividad y la categoría correspondiente habilitada.
5. Eventos de entrenamientos con ID estable \`UUID\` y marcas del servidor para deduplicar; no sumar dos contadores locales. Al migrar sesiones previas a v4.3, conservar su total sin duplicar fechas. Descartar actividades en curso de la sincronización hasta implementar posesión de sesión y retoma entre dispositivos.
6. Conflictos: revisión asignada por servidor para perfil y ajustes, no confiar en la hora de los móviles. Registros de sesión inmutables por identificador, con tombstones de borrado y un plan de recuperación tras desconexión.
7. Cuando la persona desactive una categoría o borre una fotografía, se debe eliminar también en el backend y propagar el borrado a otras sesiones. Retirar consentimiento bloqueará nuevas subidas antes de pedir borrado.
8. Fotos y datos de salud se procesarán por conectores separados, bajo consentimiento granular, con límites de tamaño y cuotas. Ninguna foto corporal ni histórico de pulso se cargará por defecto.
9. Funciones de IA sólo accederán a los campos explícitamente compartidos para esa finalidad mediante **otro consentimiento separado**; sincronizar no equivale a autorizar IA.
10. Configurar Firebase finalmente, por solicitud del usuario. **La instalación y uso actual de MOTUS seguirá sin cuenta y sin internet.**

## Qué probar en Alpha 4.3
- Entrar en Ajustes → MOTUS Sync. Comprobar que perfil/rutinas/preferencias/historial estén marcados y cuatro controles sensibles apagados.
- Activar fotos y después desactivarlas; cerrar la app y abrir de nuevo. La preferencia se recuerda.
- Activar/desactivar otras categorías; la app debe mostrar siempre que no hay conexión de cuenta ni nube.
- Comprobar que ningún botón afirma haber respaldado datos ni permite inicio de sesión ficticio.
- Hacer entrenamiento; revisar que no cambian reloj, historial, Health Connect, GPS ni contador.
- Verificar que cambiar a OLED no afecte los controles.
- En GitHub Actions compilar APK Android y Wear OS. No hay cambios del protocolo del reloj.
