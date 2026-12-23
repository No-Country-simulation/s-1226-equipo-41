# ADR 003: Arquitectura por features

- **Estado:** Aceptado
- **Fecha:** 2026-12-22

## Contexto

El backend cubre varias áreas con reglas propias (reuniones, sala de espera, participantes, chat, historial, autenticación, tiempo real, integración con LiveKit). Varias personas trabajarán en paralelo y el código tiene que ser fácil de recorrer en una presentación. No hay necesidad real de escalar partes del sistema por separado.

## Decisión

**Monolito modular organizado por features.** Un único deployable de Spring Boot con módulos `meeting`, `lobby`, `participant`, `chat`, `history`, `auth`, `realtime`, `livekit` y `shared`. Cada módulo tiene las capas `api/`, `application/`, `domain/` e `infra/`. Los módulos se comunican por eventos de Spring y LiveKit queda detrás de `MediaServerGateway`.

En el frontend se aplica la misma idea: `core/`, `features/` (`account`, `meetings`, `lobby`, `room`) y `shared/`.

## Alternativas consideradas

- **Arquitectura por capas (`controllers/`, `services/`, `repositories/`):** simple al principio, pero cada feature queda repartida en todo el árbol y los límites entre áreas se borran; todo termina dependiendo de todo.
- **Microservicios:** aíslan despliegues, pero suman red, consistencia distribuida, observabilidad y varios despliegues. Es un costo operativo que no se justifica con este equipo, este plazo y un presupuesto de $0.
- **Vertical slices (una carpeta por caso de uso):** muy buena cohesión por caso de uso, pero con lógica de dominio compartida (las máquinas de estado de reunión y participante) tiende a duplicar código o a crear un núcleo común difuso. Las capas dentro de cada módulo conservan un lugar claro para el dominio.

## Consecuencias

- Cada feature se encuentra en un solo lugar y tiene dueño claro.
- Los eventos de Spring reducen el acoplamiento entre módulos; un módulo podría extraerse como servicio más adelante si hiciera falta.
- Hay que respetar la disciplina de no acceder a `infra/` de otro módulo. Se puede reforzar con tests de arquitectura (por ejemplo ArchUnit o Spring Modulith).
- Los eventos en memoria son síncronos por defecto y no sobreviven a un reinicio; si se necesitara garantía de entrega habría que revisarlo.
