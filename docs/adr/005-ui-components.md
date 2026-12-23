# ADR 005: Componentes de interfaz propios con Tailwind y Angular CDK

- **Estado:** Aceptado
- **Fecha:** 2026-12-23

## Contexto

El diseño en Figma ya define el sistema visual: tokens con los nombres semánticos de shadcn, radios, tipografía y un conjunto chico de componentes (Button, Icon button, Input field, Badge, Avatar, Nav item, Sidebar, Agenda item, Control button, Video tile). Ver [Diseño de la interfaz](../architecture.md#diseño-de-la-interfaz).

Hay que decidir cómo construir esos componentes en Angular 22. Algunos son solo estilo (botones, badges, avatares). Otros necesitan comportamiento accesible que cuesta hacer bien a mano: diálogos con foco atrapado y cierre con Escape, menús desplegables y selects de dispositivos. El equipo es chico, el plazo es corto y el frontend ya usa Tailwind 4.

## Decisión

- Los componentes visuales se escriben **a mano en `shared/`**, con Tailwind y el selector con prefijo `mf-` (por ejemplo `mf-button`, `mf-avatar`). Siguen el Figma componente por componente.
- Los **tokens de Figma** pasan al tema de Tailwind en `frontend/src/styles.css`, con los mismos nombres (`background`, `foreground`, `muted`, `border`, `primary`, `destructive`…, más `room-*` y `avatar-*`). Las clases quedan como en shadcn (`bg-primary`, `text-muted-foreground`, `border-border`).
- El **comportamiento accesible** se toma de **Angular CDK**: `@angular/cdk/dialog` para "Nueva reunión" y "Reunión creada", `@angular/cdk/overlay` para menús y desplegables, y `@angular/cdk/a11y` para el foco.
- Los **íconos** son Lucide (los mismos del Figma), con el paquete `@lucide/angular`. El paquete anterior, `lucide-angular`, quedó deprecado con Lucide 1.0.
- **spartan/ui y shadcn/ui sirven de referencia**, sin instalarlos: se pueden copiar o adaptar sus clases de Tailwind, variantes y estructura de componentes. Los dos tienen licencia MIT, así que el código copiado se puede usar siempre que el archivo conserve un comentario con el enlace al original y la mención de la licencia.

## Alternativas consideradas

- **Instalar spartan/ui (port de shadcn para Angular):** trae los componentes con la misma estética y comportamiento resuelto. Pero suma una dependencia y una CLI que el equipo tiene que aprender. Además, la compatibilidad con Angular 22 hay que confirmarla en cada actualización ([política de versiones](https://spartan.ng/documentation/version-support)). Para diez componentes simples, la ganancia no compensa.
- **Angular Material:** componentes completos y estables, pero con estética Material Design; adaptarlo al estilo shadcn del Figma lleva más trabajo que escribir los componentes.
- **Angular Aria (`@angular/aria`):** primitivas headless oficiales (listbox, menu, tabs, combobox). Encaja con la idea, pero no tiene un diálogo propio y su madurez es reciente. Se puede usar más adelante para algún control puntual sin cambiar esta decisión.
- **Todo a mano, sin CDK:** menos dependencias, pero diálogos y menús accesibles hechos a mano suelen quedar con errores de foco y teclado.

## Consecuencias

- Los componentes de `shared/` quedan iguales al Figma y no dependen de librerías de terceros para el estilo.
- Cambiar un color o un radio se hace en un solo lugar (el tema de `styles.css`), igual que en las variables de Figma.
- Hay que instalar `@angular/cdk` (versión 22, alineada con Angular) y `@lucide/angular`.
- Cada componente nuevo necesita su versión accesible (roles, `aria-*`, foco visible); el CDK cubre los casos difíciles, pero el resto es responsabilidad de quien lo escribe.
