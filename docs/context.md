# Contexto del reto

## Problema de negocio

Los equipos necesitan reuniones en tiempo real donde el anfitrión controle quién entra. Las herramientas genéricas muchas veces no dan ese control o pierden el contexto del participante (rol, estado) cuando la red falla. MeetFlow resuelve ese caso: salas creadas por un anfitrión, ingreso con aprobación y una sesión que soporta caídas de red sin romper la reunión.

## Flujo esperado

1. **Creación de sala:** el anfitrión crea una reunión.
2. **Enlace:** el sistema genera un enlace para compartir.
3. **Solicitud:** el participante abre el enlace y solicita ingresar; queda en la sala de espera.
4. **Aprobación:** el anfitrión aprueba o rechaza la solicitud.
5. **Reunión:** el participante aprobado entra a la sesión de audio y video.
6. **Comunicación:** audio, video, compartir pantalla y chat.
7. **Reconexión:** ante una caída de red, el participante vuelve sin perder rol ni contexto.
8. **Finalización:** el anfitrión termina la reunión.
9. **Historial:** la reunión queda registrada y se puede consultar.

## Criterio de éxito

Crear reunión → compartir enlace → aprobar ingreso → sesión de audio/video en tiempo real con:

- permisos (anfitrión vs. participante),
- estados de conexión visibles,
- chat,
- pantalla compartida,
- continuidad ante interrupciones.
