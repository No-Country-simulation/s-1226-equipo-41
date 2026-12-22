# Máquinas de estado

El dominio modela la reunión y el participante como máquinas de estado. Toda transición que no aparece aquí se rechaza en el dominio.

## Reunión

```mermaid
stateDiagram-v2
    [*] --> SCHEDULED
    SCHEDULED --> WAITING: el anfitrión abre la sala
    WAITING --> LIVE: el anfitrión se conecta a la sala de medios
    LIVE --> ENDED: el anfitrión finaliza o la sala queda vacía
    ENDED --> [*]
```

| Transición | Evento | Origen |
|------------|--------|--------|
| `SCHEDULED → WAITING` | El anfitrión abre la sala; se habilita la sala de espera. | Host |
| `WAITING → LIVE` | `participant_joined` del anfitrión en la sala de LiveKit. | Webhook de LiveKit |
| `LIVE → ENDED` | El anfitrión finaliza la reunión. | Host |
| `LIVE → ENDED` | `room_finished`: la sala quedó vacía y venció el tiempo de espera de LiveKit. | Webhook de LiveKit / timeout |

Al pasar a `ENDED` la reunión queda registrada en el historial.

## Participante

```mermaid
stateDiagram-v2
    [*] --> REQUESTED
    REQUESTED --> APPROVED: el anfitrión aprueba
    REQUESTED --> REJECTED: el anfitrión rechaza
    APPROVED --> CONNECTED: se une a la sala de medios
    CONNECTED --> RECONNECTING: pierde la conexión
    RECONNECTING --> CONNECTED: vuelve a unirse
    CONNECTED --> LEFT: sale
    RECONNECTING --> LEFT: vence el período de gracia
    REJECTED --> [*]
    LEFT --> [*]
```

| Transición | Evento | Origen |
|------------|--------|--------|
| `REQUESTED → APPROVED` | El anfitrión aprueba la solicitud; el participante recibe su token de LiveKit por `/user/queue/lobby`. | Host |
| `REQUESTED → REJECTED` | El anfitrión rechaza la solicitud. | Host |
| `APPROVED → CONNECTED` | `participant_joined` con la identidad del participante. | Webhook de LiveKit |
| `CONNECTED → RECONNECTING` | `participant_left` con un motivo de desconexión no voluntario (caída de red). | Webhook de LiveKit |
| `RECONNECTING → CONNECTED` | `participant_joined` con la misma identidad dentro del período de gracia. Conserva rol y contexto. | Webhook de LiveKit |
| `CONNECTED → LEFT` | El participante sale de la reunión (`participant_left` con motivo voluntario). | Participante |
| `CONNECTED → LEFT` | La reunión pasa a `ENDED`. | Host |
| `RECONNECTING → LEFT` | Vence el período de gracia sin que el participante vuelva. | Timeout |

Notas:

- Los cortes breves los resuelve `livekit-client` por su cuenta sin que LiveKit emita `participant_left`; en ese caso el participante sigue en `CONNECTED`.
- La duración del período de gracia y el mapeo exacto de motivos de desconexión de LiveKit se definirán al implementar el módulo `participant`.
