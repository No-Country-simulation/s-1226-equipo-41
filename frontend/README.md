# MeetFlow — Frontend

Aplicación Angular 22 (standalone components + Signals) con Tailwind CSS 4.

## Requisitos

- Node.js 24 LTS o 26 (Angular 22 no soporta Node 20).
- pnpm 11 (la versión exacta está en `packageManager` de `package.json`).

## Comandos

| Comando        | Qué hace                                                                                             |
| -------------- | ---------------------------------------------------------------------------------------------------- |
| `pnpm install` | Instala las dependencias.                                                                            |
| `pnpm start`   | Servidor de desarrollo en `http://localhost:4200`.                                                   |
| `pnpm build`   | Build de producción en `dist/`.                                                                      |
| `pnpm test`    | Tests unitarios con Vitest.                                                                          |
| `pnpm lint`    | ESLint: reglas de Angular, orden de imports, límites entre carpetas y Prettier (`lint:fix` corrige). |
| `pnpm format`  | Formatea con Prettier (`format:check` solo valida).                                                  |

## Convenciones

- Versiones exactas en `package.json`: `saveExact` está activo en `pnpm-workspace.yaml`.
- Estructura y nombres: ver [arquitectura](../docs/architecture.md) y la sección Convenciones del [README principal](../README.md).
