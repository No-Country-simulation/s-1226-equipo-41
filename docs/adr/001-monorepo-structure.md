# ADR 001: Estructura del monorepo

- **Estado:** Aceptado
- **Fecha:** 2026-12-22

## Contexto

MeetFlow tiene backend, frontend, infraestructura de despliegue y documentación. El equipo es chico, el plazo es el de una hackatón y los cambios suelen tocar backend y frontend a la vez (por ejemplo, un nuevo evento STOMP).

## Decisión

Un solo repositorio con cuatro carpetas de primer nivel:

- `backend/`: Spring Boot.
- `frontend/`: Angular.
- `infra/`: LiveKit, Caddy, scripts y `docker-compose.prod.yml`.
- `docs/`: contexto, arquitectura, estados y ADRs.

Cada carpeta tiene su propia herramienta de build (Maven/Gradle y npm). No se usa un orquestador de monorepo (Nx, Turborepo).

## Alternativas consideradas

- **Repositorios separados (back, front, infra):** obliga a coordinar versiones y PRs entre repos para cada cambio de contrato; demasiado costo para un equipo chico.
- **Carpeta `apps/` (`apps/backend`, `apps/web`):** es la convención de Nx/Turborepo, pensada para muchos proyectos JavaScript que comparten librerías. Aquí hay un solo backend Java y un solo frontend; el nivel extra no aporta y los nombres directos son más claros para quien llega al repo.
## Consecuencias

- Un PR puede cambiar contrato, backend y frontend juntos, y se revisa en un solo lugar.
- Cada parte mantiene su propio `.gitignore` y tooling; la raíz solo tiene lo común.
- Si en el futuro se agregan más aplicaciones, habrá que reevaluar la estructura o adoptar un orquestador.
- El CI tendrá que filtrar por rutas para no construir todo en cada cambio.
