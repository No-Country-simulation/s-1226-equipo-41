# ADR 002: Stack Java + Angular + LiveKit

- **Estado:** Aceptado
- **Fecha:** 2026-12-22

## Contexto

El producto necesita audio, video y pantalla compartida en tiempo real para varios participantes, con reconexión ante caídas de red. También necesita reglas de negocio claras (sala de espera, permisos, historial). El costo objetivo es $0 y el plazo es corto. Implementar bien el transporte de medios (WebRTC, NAT traversal, control de congestión, simulcast) es un proyecto en sí mismo.

## Decisión

- **Backend:** Java 25 (LTS) + Spring Boot 4.1, con PostgreSQL 18. Ecosistema maduro para seguridad (JWT), WebSocket/STOMP, persistencia y migraciones.
- **Frontend:** Angular 22 con standalone components y Signals; estructura opinada que ordena el trabajo en equipo.
- **Media:** LiveKit Server 1.13 como SFU, self-hosted en una VM o LiveKit Cloud en plan gratuito. Incluye TURN, SDK de servidor para Java y cliente para el navegador.

**Criterio de versiones:** la versión estable con soporte vigente, no la última publicada. Se evita una versión con pocas semanas en el mercado y también una que esté por perder soporte durante el proyecto:

| Componente | Versión | Motivo |
|------------|---------|--------|
| Java | 25 (LTS) | LTS vigente desde septiembre de 2025. Las actualizaciones gratuitas de Oracle para Java 21 terminaron en septiembre de 2026. |
| Spring Boot | 4.1 | Soporte open source hasta julio de 2027. La 3.5 ya no tiene soporte, la 4.0 lo pierde el 31/12/2026 y la 4.2 es muy reciente. |
| Angular | 22 | Única versión en soporte activo. La 21 solo recibe parches de seguridad (LTS). |
| PostgreSQL | 18 | Rama madura (18.7). La 19 salió en noviembre de 2026. |
| LiveKit Server | 1.13 | Rama estable actual. |

Se delega el transporte de medios a LiveKit. El backend se concentra en el dominio: quién entra, con qué rol y qué pasó en la reunión.

## Alternativas consideradas

- **Mesh P2P (WebRTC directo entre navegadores):** cada participante envía su video a todos los demás; el ancho de banda y la CPU crecen con N² y se vuelve inusable con más de 4 o 5 personas. Además habría que construir la señalización, el TURN y la reconexión.
- **mediasoup:** SFU potente pero de bajo nivel; es una librería de Node.js, no un servidor listo. Habría que escribir la señalización, la gestión de salas y la reconexión, y sumar un servicio Node a un backend Java.
- **Servicios pagos (Twilio, Agora, Daily):** resuelven el problema, pero no cumplen el objetivo de costo $0 y generan dependencia del proveedor.

## Consecuencias

- Audio, video, pantalla compartida, simulcast y reconexión de medios vienen resueltos por LiveKit.
- Se agrega un servicio más a operar (LiveKit en la VM), con puertos UDP abiertos para WebRTC.
- El estado de conexión depende de los webhooks de LiveKit, que el backend debe validar y procesar de forma idempotente.
- La interfaz `MediaServerGateway` limita el acoplamiento: cambiar de proveedor afecta solo al módulo `livekit/`.
