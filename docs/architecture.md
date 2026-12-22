# Arquitectura

## Vista general

MeetFlow tiene tres piezas:

- **Frontend (Angular):** interfaz del anfitrión y los participantes. Habla con el backend por REST y STOMP, y con LiveKit por WebRTC.
- **Backend (Spring Boot):** dueño de las reglas de negocio: reuniones, sala de espera, permisos, chat e historial. Emite los tokens de acceso a LiveKit y publica eventos en tiempo real por STOMP.
- **LiveKit Server (SFU):** transporta audio, video y pantalla compartida. Avisa al backend por webhooks qué pasa con las conexiones.

```mermaid
flowchart LR
    subgraph Cliente
        FE[Angular<br/>livekit-client + rx-stomp]
    end

    subgraph Servidor
        BE[Spring Boot<br/>monolito modular]
        DB[(PostgreSQL)]
    end

    LK[LiveKit Server<br/>SFU + TURN]

    FE -- "REST (HTTPS)" --> BE
    FE <-- "STOMP sobre WebSocket" --> BE
    FE <-- "WebRTC (audio, video, pantalla)" --> LK
    BE -- "API de servidor (crear sala, tokens, expulsar)" --> LK
    LK -- "Webhooks (participant_joined, participant_left, room_finished…)" --> BE
    BE --> DB
```

### Principios

- El backend decide **quién** puede entrar; LiveKit solo transporta medios. Un participante recibe su token de LiveKit únicamente después de ser aprobado.
- Los **webhooks de LiveKit son la fuente de verdad** del estado de conexión (conectado, reconectando, salió). El frontend no informa su propio estado de conexión al backend.
- El estado de reunión y participante se modela como **máquina de estados** en el dominio (ver [states.md](states.md)).

## Backend

Monolito modular organizado por features (package by feature). Cada módulo tiene las mismas cuatro capas:

| Capa | Responsabilidad |
|------|-----------------|
| `api/` | Controladores REST, endpoints STOMP, DTOs de entrada/salida. |
| `application/` | Casos de uso; orquesta dominio e infraestructura. |
| `domain/` | Entidades, máquinas de estado, eventos de dominio, puertos (interfaces). |
| `infra/` | Implementaciones de puertos: repositorios JPA, clientes externos. |

```
backend/src/main/java/com/meetflow/
├─ meeting/         # Reuniones y su ciclo de vida
│  ├─ api/
│  ├─ application/
│  ├─ domain/
│  └─ infra/
├─ lobby/           # Solicitudes de ingreso, aprobación y rechazo
├─ participant/     # Participantes, roles y estado de conexión
├─ chat/            # Mensajes de chat
├─ history/         # Historial de reuniones
├─ auth/            # Autenticación y emisión de JWT
├─ realtime/        # Configuración STOMP y publicación de eventos a clientes
├─ livekit/         # Implementación de MediaServerGateway y recepción de webhooks
└─ shared/          # Tipos y utilidades transversales
```

Reglas entre módulos:

- Los módulos se comunican mediante **eventos de Spring** (`ApplicationEventPublisher` / `@EventListener`), no llamando a la capa `infra/` de otro módulo.
- LiveKit queda aislado detrás de la interfaz **`MediaServerGateway`**. Ningún módulo fuera de `livekit/` depende del SDK `io.livekit:livekit-server`.
- `realtime/` escucha eventos de dominio y los publica en los canales STOMP; los demás módulos no conocen STOMP.
- Migraciones de base de datos con Flyway.

## Frontend

Arquitectura por features con rutas lazy y guards.

```
frontend/src/app/
├─ core/
│  ├─ auth/         # Sesión, interceptor JWT, guards
│  ├─ realtime/     # Cliente STOMP (@stomp/rx-stomp)
│  ├─ media/        # Envoltura de livekit-client
│  └─ api/          # Clientes HTTP del backend
├─ features/
│  ├─ meetings/     # Crear reunión, compartir enlace, historial
│  ├─ lobby/        # Sala de espera (participante) y solicitudes (anfitrión)
│  └─ room/         # Reunión en curso: video, controles, chat, pantalla
└─ shared/          # Componentes, pipes y utilidades reutilizables
```

- **Estado de la sala:** un `RoomStore` basado en Signals (sin NgRx) concentra participantes, estado de conexión, chat y pistas de medios.
- **Componentes:** contenedores (inyectan el store y servicios) y presentacionales (solo `input()` / `output()`).
- **Standalone components** en todo el proyecto; sin `NgModule`.

## Canales STOMP

Prefijos: `/topic` para difusión a todos los suscriptores de una reunión, `/user/queue` para mensajes dirigidos a un usuario y `/app` para mensajes que el cliente envía al servidor.

| Canal | Dirección | Uso |
|-------|-----------|-----|
| `/topic/meetings/{id}/state` | servidor → clientes | Cambios de estado de la reunión (`WAITING`, `LIVE`, `ENDED`). |
| `/topic/meetings/{id}/participants` | servidor → clientes | Altas, bajas y cambios de estado de conexión de participantes. |
| `/topic/meetings/{id}/chat` | servidor → clientes | Mensajes de chat de la reunión. |
| `/user/queue/lobby` | servidor → participante | Resultado de su solicitud de ingreso (aprobado / rechazado). |
| `/user/queue/host` | servidor → anfitrión | Nuevas solicitudes de ingreso pendientes de aprobar. |
| `/app/meetings/{id}/chat` | cliente → servidor | Envío de un mensaje de chat. |
