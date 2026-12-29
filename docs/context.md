# Contexto del reto

## Problema de negocio

Una organización necesita una plataforma propia para reuniones de video, sesiones internas y encuentros con clientes, en la que el anfitrión controle quién entra. Las herramientas genéricas muchas veces no dan ese control o pierden el contexto del participante (rol, estado) cuando la red falla. MeetFlow resuelve ese caso: salas creadas por un anfitrión, ingreso con aprobación, una sesión que soporta caídas de red sin romper la reunión y un historial de lo que pasó.

## Usuarios

- **Anfitrión:** tiene cuenta (email y contraseña). Es el único que puede crear y programar reuniones. Si olvida la contraseña, la recupera con un enlace que recibe por email.
- **Participante con cuenta:** entra con su sesión iniciada; la reunión queda en su historial.
- **Invitado:** entra sin cuenta, solo con su nombre (por ejemplo, un cliente externo). No tiene historial propio, pero queda registrado como participante de la reunión.

Decisión y alternativas en [ADR 004](adr/004-authentication.md).

## Flujo esperado

1. **Agenda:** el anfitrión crea una reunión para empezar ahora o la programa con fecha y hora. Ve sus próximas reuniones y puede editar su título, fecha y hora mientras no empezaron.
2. **Enlace:** el sistema genera un enlace y un código cortos para compartir.
3. **Antes de entrar:** quien abre el enlace o ingresa el código revisa su cámara y micrófono, y elige qué dispositivos usar.
4. **Solicitud:** el participante pide ingresar y queda en la sala de espera. Si la reunión todavía no empezó, se le avisa y no puede pedir ingreso.
5. **Aprobación:** el anfitrión aprueba o rechaza la solicitud desde el panel de participantes de la sala.
6. **Reunión:** el participante aprobado entra a la sesión de audio y video.
7. **Comunicación:** audio, video, compartir pantalla y chat, con el estado de micrófono, cámara y conexión de cada uno visible para todos. Una lista de participantes muestra quién está, su rol y si tiene el micrófono o la cámara apagados.
8. **Reconexión:** ante una caída de red, el participante vuelve sin perder rol ni contexto.
9. **Finalización:** el anfitrión termina la reunión.
10. **Historial:** la reunión queda registrada con fecha, horario, duración, sala, participantes (rol, ingreso, salida) y solicitudes rechazadas.

## Alcance de la interfaz

- **Web responsive**, sin app nativa: se usa desde el navegador en computadora y en celular ("desde distintos dispositivos").
- Los navegadores de celular no permiten compartir pantalla. En móvil ese control no aparece, pero sí se ve la pantalla que comparte otro participante.
- El diseño está en Figma; ver [Diseño de la interfaz](architecture.md#diseño-de-la-interfaz).

## Criterio de éxito

Crear reunión → compartir enlace → aprobar ingreso → sesión de audio/video en tiempo real con:

- permisos (anfitrión vs. participante),
- estados de conexión visibles,
- chat,
- pantalla compartida,
- continuidad ante interrupciones.
