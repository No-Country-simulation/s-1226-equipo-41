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
- El token de LiveKit se pide en `POST /api/meetings/{id}/participants/me/media-token` cada vez que hay que conectarse, y dura 5 minutos. LiveKit renueva el de quien ya está en la sala.
- LiveKit avisa en `POST /api/livekit/webhook`. El backend valida la firma y descarta los avisos repetidos o de sesiones reemplazadas.
- El frontend crea la sala con `disconnectOnPageLeave: false`. Con el valor por defecto, `livekit-client` avisa una salida voluntaria al recargar la página y el participante pierde su lugar. El botón de salir llama a `room.disconnect()`.
- El estado de reunión y participante se modela como **máquina de estados** en el dominio (ver [states.md](states.md)).
- El **estado de micrófono, cámara y pantalla compartida** de cada participante lo da `livekit-client` (eventos de pistas silenciadas o publicadas); no pasa por el backend.

### Identidad y acceso

Detalle en [ADR 004](adr/004-authentication.md).

- **Usuarios con cuenta** (anfitriones y participantes que quieran historial): email y contraseña con BCrypt; el backend emite un JWT al iniciar sesión.
- **Invitados:** al pedir ingreso reciben un JWT limitado a esa reunión, con el id de participante como sujeto.
- El claim `scope` del JWT distingue los dos casos: `user` o `guest`. Los endpoints exigen `user` salvo los que se abren a invitados en `SecurityConfig`.
- **Historial:** en `GET /api/meetings/history` cada cuenta ve las reuniones finalizadas que creó o en las que entró a la sala. El detalle (`GET /api/meetings/history/{id}`) lista a quienes entraron y a los rechazados. Para cualquier otra persona, la reunión responde como si no existiera.
- Cada reunión tiene un **código corto** (por ejemplo, `a1b2c3`) que forma el enlace `/m/{código}` y también se puede ingresar a mano.
- La identidad en LiveKit es el id de participante, así una reconexión se reconoce como la misma persona.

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
├─ meeting/         # Reuniones, agenda, código de sala y ciclo de vida
│  ├─ api/
│  ├─ application/
│  ├─ domain/
│  └─ infra/
├─ lobby/           # Solicitudes de ingreso, aprobación y rechazo
├─ participant/     # Participantes, roles y estado de conexión
├─ chat/            # Mensajes de chat
├─ history/         # Historial de reuniones
├─ auth/            # Cuentas, invitados y emisión de JWT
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
│  ├─ account/      # Registro e inicio de sesión
│  ├─ meetings/     # Agenda, crear o programar reunión, unirse con código, historial
│  ├─ lobby/        # Pre-join (cámara y micrófono), sala de espera y solicitudes del anfitrión
│  └─ room/         # Reunión en curso: video, controles, chat, pantalla, reconexión
└─ shared/          # Componentes, pipes y utilidades reutilizables
```

- **Estado de la sala:** un `RoomStore` basado en Signals (sin NgRx) concentra participantes, estado de conexión, chat y pistas de medios.
- **Componentes:** contenedores (inyectan el store y servicios) y presentacionales (solo `input()` / `output()`).
- **Standalone components** en todo el proyecto; sin `NgModule`.

## Diseño de la interfaz

El diseño está en Figma: [MeetFlow — UI](https://www.figma.com/design/WaqOuWiiXK1E6uvhZPqLhk). La página **MeetFlow** tiene las pantallas por flujo (cuenta, inicio, antes de entrar, reunión, reunión finalizada, historial), en escritorio (1440 px) y en celular (390 px). La página **Components** tiene los componentes y las variables.

- **Estilo shadcn:** paleta neutra (zinc), acento azul, radios de 4, 6 y 8 px, controles de 32 px, tipografía Inter e íconos Lucide (`@lucide/angular`).
- **Tokens:** las variables de Figma usan los nombres semánticos de shadcn (`color/background`, `color/foreground`, `color/muted`, `color/border`, `color/primary`, `color/destructive`…), más `room/*` para la sala, que es oscura, y `avatar/*` para los colores de avatar. Se trasladan al tema de Tailwind en `frontend/src/styles.css` con los mismos nombres.
- **Componentes reutilizables:** Button, Icon button, Input field, Badge, Avatar (iniciales sobre un color), Nav item, Sidebar, Agenda item, Control button y Video tile. Cada uno se corresponde con un componente de `shared/` en Angular.
- **Navegación:** barra lateral en escritorio; en celular, barra superior y pestañas abajo.
- **Video:** sin imágenes de cámara de ejemplo. Con la cámara apagada se muestra un círculo de color con las dos iniciales.

## Canales STOMP

Prefijos: `/topic` para difusión a todos los suscriptores de una reunión, `/user/queue` para mensajes dirigidos a un usuario y `/app` para mensajes que el cliente envía al servidor.

| Canal | Dirección | Uso |
|-------|-----------|-----|
| `/topic/meetings/{id}/state` | servidor → clientes | Cambios de estado de la reunión (`WAITING`, `LIVE`, `ENDED`, `CANCELLED`). |
| `/topic/meetings/{id}/participants` | servidor → clientes | Altas, bajas y cambios de estado de conexión de participantes. |
| `/topic/meetings/{id}/chat` | servidor → clientes | Mensajes de chat de la reunión. |
| `/user/queue/lobby` | servidor → participante | Resultado de su solicitud de ingreso (aprobado / rechazado). |
| `/user/queue/host` | servidor → anfitrión | Nuevas solicitudes de ingreso pendientes de aprobar. |
| `/app/meetings/{id}/chat` | cliente → servidor | Envío de un mensaje de chat. |
