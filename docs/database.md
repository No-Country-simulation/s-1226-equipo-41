# Base de datos

Modelo de datos en PostgreSQL 18, derivado de las pantallas de Figma y de las [máquinas de estado](states.md). Las tablas se crean con migraciones de Flyway.

## Diagrama

```mermaid
erDiagram
    users ||--o{ meetings : "crea como anfitrión"
    users ||--o{ participants : "participa como"
    users ||--o{ password_reset_tokens : "pide"
    meetings ||--o{ participants : "tiene"
    meetings ||--o{ chat_messages : "tiene"
    participants ||--o{ chat_messages : "envía"

    users {
        uuid id PK
        varchar name "nombre visible"
        varchar email UK "único sin distinguir mayúsculas"
        varchar password_hash "BCrypt"
        timestamptz created_at
        timestamptz updated_at
    }

    password_reset_tokens {
        uuid id PK
        uuid user_id FK
        char token_hash UK "SHA-256 del token del enlace"
        timestamptz expires_at "creación + 30 min"
        timestamptz used_at "null mientras no se usa"
        timestamptz created_at
    }

    meetings {
        uuid id PK
        varchar code UK "código corto, ej. a1b2c3"
        varchar title
        uuid host_id FK "users.id"
        varchar status "SCHEDULED, WAITING, LIVE, ENDED"
        timestamptz scheduled_at "null si es empezar ahora"
        timestamptz started_at "pasa a LIVE"
        timestamptz ended_at "pasa a ENDED"
        varchar end_reason "HOST_ENDED, ROOM_EMPTY"
        bigint version "bloqueo optimista"
        timestamptz created_at
        timestamptz updated_at
    }

    participants {
        uuid id PK "identidad en LiveKit y sujeto del JWT de invitado"
        uuid meeting_id FK
        uuid user_id FK "null si es invitado"
        varchar display_name "nombre al momento de entrar"
        varchar role "HOST, PARTICIPANT"
        varchar status "REQUESTED, APPROVED, REJECTED, CONNECTED, RECONNECTING, LEFT"
        timestamptz requested_at
        timestamptz decided_at "aprobación o rechazo"
        timestamptz joined_at "primera conexión"
        timestamptz disconnected_at "inicio del período de gracia"
        timestamptz left_at
        bigint version "bloqueo optimista"
    }

    chat_messages {
        uuid id PK
        uuid meeting_id FK
        uuid participant_id FK
        varchar content "hasta 2000 caracteres"
        timestamptz sent_at
    }

    livekit_webhook_events {
        varchar id PK "id del evento que envía LiveKit"
        varchar event "participant_joined, room_finished…"
        timestamptz received_at
    }
```

## Tablas

### `users`

Cuentas con email y contraseña ([ADR 004](adr/004-authentication.md)). Los invitados no tienen fila acá.

- El email se guarda en minúsculas y tiene un índice único sobre `lower(email)`.
- El color del avatar no se guarda: se calcula a partir del id, así es siempre el mismo.

### `password_reset_tokens`

Enlaces para recuperar la contraseña.

- Se guarda solo el hash del token: si alguien lee la base, no puede usar los enlaces.
- Un token sirve si `used_at` es null y `expires_at` no pasó. Al usarlo se completa `used_at`.
- Al pedir un enlace nuevo, los anteriores del mismo usuario se marcan como usados.

### `meetings`

Reuniones programadas o en curso, y el historial.

- `status` sigue la máquina de estados de la reunión. Solo se editan `title` y `scheduled_at` en `SCHEDULED`.
- La duración del historial es `ended_at - started_at`; no se guarda.
- El nombre de la sala en LiveKit es el `id` de la reunión, así no hace falta otra columna.
- `version` evita que dos transiciones simultáneas se pisen, por ejemplo un webhook y la acción del anfitrión al mismo tiempo.

### `participants`

Cada solicitud de ingreso es una fila, también la del anfitrión.

- El `id` es la identidad en LiveKit y el sujeto del JWT del invitado. Por eso una reconexión con el mismo token se reconoce como la misma persona.
- `user_id` null significa invitado. `display_name` guarda el nombre que se vio en la reunión, aunque después el usuario lo cambie.
- El anfitrión entra con `role = HOST` y `status = APPROVED`, sin pasar por la sala de espera.
- Las filas en `REJECTED` se conservan: el detalle del historial muestra quién fue rechazado.
- Si alguien sale (`LEFT`) y vuelve a pedir ingreso, se crea otra fila. El historial puede mostrar a la misma persona dos veces, con cada ingreso y salida.
- El estado de micrófono y cámara no se guarda: lo da `livekit-client` en tiempo real.

### `chat_messages`

Mensajes del chat de la reunión. El remitente es el participante, así el nombre que se muestra es el `display_name` de ese momento, sea usuario o invitado.

### `livekit_webhook_events`

Tabla técnica para no procesar dos veces el mismo webhook: LiveKit reintenta si el backend no responde a tiempo. Antes de aplicar un evento, se inserta su id; si ya existía, se ignora. Las filas de más de 7 días se pueden borrar.

## Restricciones e índices

| Tabla | Restricción o índice | Para qué |
|-------|----------------------|----------|
| `users` | único sobre `lower(email)` | Un email, una cuenta. |
| `password_reset_tokens` | único sobre `token_hash` | Buscar el token del enlace. |
| `meetings` | único sobre `code` | El enlace `/m/{código}`. |
| `meetings` | índice sobre `(host_id, status, scheduled_at)` | Agenda: próximas reuniones del anfitrión. |
| `participants` | único parcial sobre `meeting_id` donde `role = 'HOST'` | Un solo anfitrión por reunión. |
| `participants` | único parcial sobre `(meeting_id, user_id)` donde `status` está en `REQUESTED`, `APPROVED`, `CONNECTED` o `RECONNECTING` | Un usuario no puede tener dos solicitudes activas en la misma reunión. |
| `participants` | índice sobre `(meeting_id, status)` | Panel de participantes y solicitudes pendientes. |
| `participants` | índice sobre `user_id` | Historial: reuniones en las que participó el usuario. |
| `chat_messages` | índice sobre `(meeting_id, sent_at)` | Cargar el chat en orden. |

Los estados y roles se guardan como `varchar` con un `CHECK` de los valores permitidos, en lugar de tipos `enum` de PostgreSQL: agregar un valor nuevo es una migración simple y JPA los mapea con `@Enumerated(EnumType.STRING)` sin configuración extra.

Los ids son `uuid` generados con `uuidv7()` (PostgreSQL 18): son ordenables por fecha de creación, lo que mantiene compactos los índices, y no revelan cuántas filas hay como un número correlativo.

Todas las fechas son `timestamptz` y se guardan en UTC; el frontend las muestra en la zona horaria del navegador.

## De las pantallas a los datos

| Pantalla | Qué consulta |
|----------|--------------|
| Inicio · agenda | `meetings` del anfitrión en `SCHEDULED`, ordenadas por `scheduled_at`. |
| Editar reunión | Actualiza `title` y `scheduled_at` si la reunión sigue en `SCHEDULED`. |
| Pre-join | `meetings` por `code`, para saber si ya empezó, todavía no empezó o finalizó. |
| Sala de espera | La fila propia en `participants`, en `REQUESTED`. |
| Reunión · participantes | `participants` de la reunión en `REQUESTED` (solo el anfitrión), `CONNECTED` y `RECONNECTING`. |
| Reunión · chat | `chat_messages` de la reunión, con el `display_name` del participante. |
| Historial · lista | `meetings` en `ENDED` donde el usuario es anfitrión o tiene una fila en `participants`, con su `role`. |
| Historial · detalle | La reunión y todas sus filas de `participants`: rol, ingreso, salida y rechazados. |
| Recuperar contraseña | Crea una fila en `password_reset_tokens`; el enlace la busca por `token_hash`. |
