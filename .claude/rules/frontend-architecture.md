---
paths:
  - "frontend/src/**"
---

# Frontend: arquitectura por features

```
src/
  app/{router,providers,layouts}   arranque, rutas y layouts
  features/<feature>/{components,hooks,services,schemas,types}
  components/{ui,forms,common}     ui = shadcn (no editar a mano salvo estilos)
  hooks/ lib/ services/ stores/ types/ utils/   solo lo compartido
```

Features previstas: `auth`, `users`, `companies`, `dashboard`, `documents`, `chat`.

## Reglas
- El código de una feature vive en su carpeta. Solo se sube a las carpetas globales cuando lo usan 2 o más features.
- Una feature no importa archivos internos de otra; si lo necesita, se mueve a la carpeta global.
- Cada feature expone lo necesario desde `features/<f>/index.ts`; las rutas importan desde ahí.
- Las páginas de una feature van en `features/<f>/components/*Page.tsx`; las rutas se registran en `app/router/`.
- Imports con alias `@/`; sin rutas relativas `../../`.
- Estilos: Tailwind + `cn()` de `@/lib/utils`; componentes visuales de shadcn (`bunx shadcn add <c>`).

## Estado actual
Existen `auth`, `users`, `companies`, `documents`, `chat` y `dashboard` (inicio provisional). El router está en `app/router/`: las páginas lazy en `pages.ts` y los guards por rol en `guards.ts`.

Datos y formularios: `frontend-data.md`.
