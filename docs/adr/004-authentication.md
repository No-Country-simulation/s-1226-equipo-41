# ADR 004: Cuentas para anfitriones e ingreso como invitado

- **Estado:** Aceptado
- **Fecha:** 2026-12-23

## Contexto

El reto pide que el anfitrión controle quién entra y que exista un historial de reuniones con sus participantes. Para eso cada persona necesita una identidad estable: un nombre escrito en un formulario no alcanza, porque dos personas pueden usar el mismo y nadie puede reclamar después "sus" reuniones. Al mismo tiempo, las reuniones incluyen encuentros con clientes, y obligar a una persona externa a registrarse para entrar a una llamada genera fricción.

La reconexión también depende de la identidad: al volver después de una caída, el participante tiene que ser reconocido como la misma persona para conservar su rol (ver [states.md](../states.md)).

## Decisión

- **Crear y programar reuniones requiere cuenta** (email y contraseña). Las contraseñas se guardan con BCrypt (Spring Security).
- **Unirse se puede con cuenta o como invitado.** El invitado solo ingresa su nombre.
- El backend emite **JWT HS256** en ambos casos:
  - para usuarios con cuenta, al iniciar sesión;
  - para invitados, al pedir ingreso: un token limitado a esa reunión, con el id de participante como sujeto.
- La **identidad en LiveKit es el id de participante**, no el nombre. Así una reconexión con el mismo token se reconoce como la misma persona.
- **Historial:** un usuario con cuenta ve las reuniones que creó y aquellas en las que participó, con su rol. Los invitados no tienen historial propio, pero quedan registrados en el detalle de cada reunión.
- **Recuperar contraseña por email:** el usuario pide un enlace con su email y el backend le envía un enlace para crear una contraseña nueva.
  - El enlace sirve una sola vez y vence a los 30 minutos. En la base solo se guarda el hash del token.
  - La respuesta es la misma exista o no la cuenta, para no revelar qué emails están registrados.

## Alternativas consideradas

- **Solo invitados, sin cuentas:** lo más rápido de construir, pero el historial no tiene dueño y el anfitrión no puede recuperar el control de su reunión desde otro dispositivo.
- **Cuenta obligatoria para todos:** identidad fuerte para cada participante, pero un cliente externo tendría que registrarse antes de su primera reunión.
- **Login social (Google, GitHub) u OAuth externo:** evita gestionar contraseñas, pero agrega un proveedor externo, configuración de credenciales y dependencia de su disponibilidad. Se puede sumar más adelante sin cambiar el modelo.

## Consecuencias

- El backend maneja dos tipos de identidad (usuario e invitado) y los permisos dependen del rol en cada reunión, no del tipo de cuenta.
- El token del invitado tiene que sobrevivir a una recarga de la página durante la reunión (por ejemplo, en `sessionStorage`) para que la reconexión funcione.
- Hacen falta pantallas de registro, inicio de sesión y recuperación de contraseña, una tabla de usuarios y otra de tokens de recuperación.
- El backend necesita un servicio de envío de correo (SMTP) para el enlace de recuperación.
- Quedan fuera por ahora: verificar el email y el login social.
