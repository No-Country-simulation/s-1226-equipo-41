# Máquinas de estado

El dominio modela la reunión y el participante como máquinas de estado. Toda transición que no aparece aquí se rechaza en el dominio.

## Reunión

```mermaid
stateDiagram-v2
    [*] --> SCHEDULED
    SCHEDULED --> WAITING: el anfitrión abre la sala
    WAITING --> LIVE: el anfitrión se conecta a la sala de medios
    LIVE --> ENDED: el anfitrión finaliza o la sala queda vacía
    SCHEDULED --> CANCELLED: el anfitrión cancela
    WAITING --> CANCELLED: el anfitrión cancela
    ENDED --> [*]
    CANCELLED --> [*]
```

| Transición | Evento | Origen |
|------------|--------|--------|
| `SCHEDULED → WAITING` | El anfitrión abre la sala; se habilita la sala de espera. | Host |
| `WAITING → LIVE` | `participant_joined` del anfitrión en la sala de LiveKit. | Webhook de LiveKit |
| `LIVE → ENDED` | El anfitrión finaliza la reunión. | Host |
| `LIVE → ENDED` | `room_finished`: la sala quedó vacía y venció el tiempo de espera de LiveKit. | Webhook de LiveKit / timeout |
| `SCHEDULED → CANCELLED` | El anfitrión cancela la reunión. | Host |
| `WAITING → CANCELLED` | El anfitrión cancela con la sala abierta, antes de que la reunión esté en curso. | Host |

Al pasar a `ENDED` la reunión queda registrada en el historial.

Notas:

- Toda reunión nace en `SCHEDULED`, con o sin fecha programada. "Empezar ahora" solo significa que el anfitrión la abre enseguida; "Programar" la deja en la agenda hasta que el anfitrión la inicia.
- Solo se aceptan solicitudes de ingreso en `WAITING` y `LIVE`. Si alguien abre el enlace en `SCHEDULED`, ve que la reunión todavía no empezó; en `ENDED`, que ya finalizó; en `CANCELLED`, que se canceló.
- El título y la fecha solo se editan en `SCHEDULED`.
- Una reunión en `LIVE` no se cancela: se finaliza.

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
| `REQUESTED → APPROVED` | El anfitrión aprueba la solicitud; desde ese momento el participante puede pedir su token de LiveKit. | Host |
| `REQUESTED → REJECTED` | El anfitrión rechaza la solicitud. | Host |
| `APPROVED → CONNECTED` | `participant_joined` con la identidad del participante. | Webhook de LiveKit |
| `CONNECTED → RECONNECTING` | `participant_left` con un motivo de desconexión no voluntario (caída de red). | Webhook de LiveKit |
| `RECONNECTING → CONNECTED` | `participant_joined` con la misma identidad dentro del período de gracia. Conserva rol y contexto. | Webhook de LiveKit |
| `CONNECTED → LEFT` | El participante sale de la reunión (`participant_left` con motivo voluntario). | Participante |
| `CONNECTED → LEFT` | La reunión pasa a `ENDED`. | Host |
| `RECONNECTING → LEFT` | Vence el período de gracia sin que el participante vuelva, o termina la reunión. | Timeout / Host |

Notas:

- El anfitrión no pasa por la sala de espera: entra con rol `HOST` directamente en `APPROVED`.
- Pedir ingreso otra vez con un lugar activo (cualquier estado menos `REJECTED` y `LEFT`) devuelve el mismo participante: recargar la página no duplica la solicitud.
- Después de `REJECTED` o `LEFT` se puede volver a pedir ingreso. Es un participante nuevo, así el historial conserva cada intento.
- Las solicitudes se aprueban o rechazan solo con la sala abierta (`WAITING` o `LIVE`).
- Un participante puede tener cuenta o ser invitado (ver [ADR 004](adr/004-authentication.md)); las transiciones son las mismas. Su identidad es el id de participante, no el nombre.
- Para el historial se guardan la hora de ingreso y de salida de cada participante. Las solicitudes en `REJECTED` también se conservan: el detalle de la reunión muestra quién fue rechazado.
- Los cortes breves los resuelve `livekit-client` por su cuenta sin que LiveKit emita `participant_left`; en ese caso el participante sigue en `CONNECTED`.
- El período de gracia es de 2 minutos (`meetflow.reconnect-grace`). LiveKit espera lo mismo antes de cerrar una sala vacía, así que un anfitrión que se cae estando solo no pierde la reunión.
- Motivos de `participant_left`: `CLIENT_INITIATED` y `PARTICIPANT_REMOVED` son una salida, igual que el cierre de la sala (`ROOM_DELETED`, `ROOM_CLOSED`). Cualquier otro cuenta como caída de red.
- Quien vence el período de gracia queda con la hora de salida del momento en que perdió la conexión.
- Cancelar la reunión con la sala abierta también saca a quienes ya estaban conectados.
- Un token de LiveKit puede seguir vigente después de salir. Si alguien sin permiso entra a la sala con él, el backend lo expulsa.
