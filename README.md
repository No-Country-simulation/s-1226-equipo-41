# MeetFlow

Plataforma de videoreuniones en tiempo real con sala de espera controlada por el anfitrión.
Agenda de reuniones, ingreso por enlace o código (con cuenta o como invitado), audio, video, pantalla compartida, chat y reconexión sin perder rol ni contexto, con historial de reuniones.

> **Estado:** 🚧 en construcción

## Estructura del repositorio

Estructura del monorepo.

```
meetflow/
├─ backend/                      # API en Spring Boot: monolito modular por features
│  ├─ .env.example               # Variables de entorno de ejemplo (se copia a .env)
│  └─ src/main/java/com/meetflow/
│     ├─ meeting/                # Ciclo de vida de la reunión (máquina de estados)
│     ├─ lobby/                  # Solicitudes de ingreso y aprobación/rechazo
│     ├─ participant/            # Participantes, roles y estado de conexión
│     ├─ chat/                   # Mensajes de chat de la reunión
│     ├─ history/                # Historial de reuniones finalizadas
│     ├─ auth/                   # Cuentas, invitados, JWT y recuperación de contraseña
│     ├─ realtime/               # WebSocket/STOMP: publicación de eventos a clientes
│     ├─ livekit/                # Integración con LiveKit (tokens y webhooks)
│     └─ shared/                 # Utilidades y tipos transversales
├─ frontend/                     # App Angular (standalone + Signals)
│  └─ src/app/
│     ├─ core/                   # auth, realtime, media, api
│     ├─ features/               # account, meetings, lobby, room
│     └─ shared/                 # Componentes y utilidades reutilizables
├─ infra/                        # Despliegue en la VM
│  ├─ livekit/                   # Configuración de LiveKit Server (SFU + TURN)
│  ├─ caddy/                     # Reverse proxy con HTTPS automático
│  ├─ scripts/                   # Scripts de aprovisionamiento y despliegue
│  └─ docker-compose.prod.yml    # Orquestación de servicios en producción
├─ docs/                         # Contexto, arquitectura, estados y ADRs
│  └─ adr/                       # Registro de decisiones de arquitectura
├─ .github/                      # Plantillas de PR e issues, y CI con GitHub Actions
├─ .editorconfig                 # Estilo de edición común
└─ .gitignore                    # Exclusiones comunes (back y front tendrán las suyas)
```

## Stack

![Java](https://img.shields.io/badge/Java-25%20LTS-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-opcional-DC382D?logo=redis&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-22-DD0031?logo=angular&logoColor=white)
![LiveKit](https://img.shields.io/badge/LiveKit-1.13-1F8CF9)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![Caddy](https://img.shields.io/badge/Caddy-1F88C0?logo=caddy&logoColor=white)
- **Backend:** Java 25 (LTS), Spring Boot 4.1 (Web, WebSocket/STOMP, Security + JWT, Data JPA, Flyway, Validation, Actuator), PostgreSQL 18, Redis (opcional), SDK `io.livekit:livekit-server`.
- **Frontend:** Angular 22 (standalone components + Signals), `livekit-client`, `@stomp/rx-stomp`.
- **Media:** LiveKit Server 1.13 (self-hosted en VM o LiveKit Cloud en plan gratuito).
- **Infra:** Docker en la VM de despliegue, Caddy con HTTPS, frontend en Vercel. Costo objetivo: $0.

## Cómo correrlo

Se completará cuando existan backend y frontend.

## Decisiones de arquitectura

- [ADR 000 — Plantilla](docs/adr/000-template.md)
- [ADR 001 — Estructura del monorepo](docs/adr/001-monorepo-structure.md)
- [ADR 002 — Stack Java + Angular + LiveKit](docs/adr/002-java-angular-livekit-stack.md)
- [ADR 003 — Arquitectura por features](docs/adr/003-feature-based-architecture.md)
- [ADR 004 — Cuentas para anfitriones e ingreso como invitado](docs/adr/004-authentication.md)
- [ADR 005 — Componentes de interfaz propios con Tailwind y Angular CDK](docs/adr/005-ui-components.md)

Más documentación en [docs/](docs/README.md).

## Convenciones

- **Commits:** [Conventional Commits](https://www.conventionalcommits.org/es/) (`feat:`, `fix:`, `docs:`, `chore:`, `refactor:`, `test:`…), en inglés.
- **Ramas:** `feat/*`, `fix/*`, `docs/*`.
- **Pull Requests hacia `main`:** cada cambio se trabaja en su rama y entra por PR. `main` todavía no tiene reglas de protección, así que esto depende del equipo.

### Nombres de archivos y código

Todos los nombres de archivos, carpetas e identificadores van en **inglés**. La documentación se escribe en español, pero sus archivos también se nombran en inglés.

| Ámbito | Convención | Ejemplo |
|--------|------------|---------|
| Java: clases, interfaces, enums, records (archivo = nombre del tipo) | PascalCase | `MeetingService.java`, `MediaServerGateway.java` |
| Java: paquetes | minúsculas, sin guiones | `com.meetflow.meeting.application` |
| Java: métodos y variables | camelCase | `approveRequest()`, `meetingId` |
| Java: constantes | UPPER_SNAKE_CASE | `MAX_PARTICIPANTS` |
| Migraciones Flyway | `V<n>__<snake_case>.sql` | `V1__create_meetings.sql` |
| Tablas y columnas SQL | snake_case | `meeting_participants`, `created_at` |
| Angular: archivos y carpetas | kebab-case | `room-store.ts`, `lobby-page/` |
| TypeScript: clases, interfaces, tipos | PascalCase | `RoomStore`, `LobbyPage` |
| TypeScript: funciones, variables, signals | camelCase | `joinRoom()`, `participants` |
| Selectores de componentes | prefijo + kebab-case | `mf-participant-tile` |
| Documentación, ADRs y carpetas de `infra/` | kebab-case | `architecture.md`, `001-monorepo-structure.md` |

## Equipo

| Nombre | Rol |
|--------|-----|
| Osweld | Frontend |
| Mauricio | Backend |
| Ebert | Fullstack |
