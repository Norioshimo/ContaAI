---
name: frontend-feature
description: Crea o amplía una feature del frontend React (features/<f>) con service axios, hooks de TanStack Query, schema Zod, types, componentes y su ruta. Usar al pedir una pantalla, un formulario o una feature nueva en el frontend.
argument-hint: <feature> [descripción de la pantalla]
---

# Crear o ampliar una feature del frontend

Argumentos: $ARGUMENTS. Aplican las reglas `frontend-architecture.md` y `frontend-data.md`.

Antes de escribir, busca el controller o los DTO del backend (`modules/<feature>/presentation/`) y copia de ahí las rutas, los campos y las validaciones. Si no existen, pregunta el contrato o propón uno.

## Archivos (`frontend/src/features/<feature>/`)
1. `types/<entidad>.types.ts`: tipos de respuesta (espejo de `*Response`).
2. `schemas/<entidad>.schema.ts`: schemas Zod de los formularios y tipos `z.infer`.
3. `services/<entidad>.service.ts`: funciones con `http` de `@/lib/http`.
4. `hooks/use-<entidad>.ts`: `<entidad>Keys`, `useXxx` (query) y `useCreateXxx` (mutation con invalidación).
5. `components/`: `<Entidad>Form.tsx` (RHF + zodResolver + componentes shadcn), `<Entidad>List.tsx` y `<Entidad>Page.tsx`.
6. `index.ts`: exporta solo las páginas y los hooks que se usan fuera.

## Ruta
Regístrala en `src/app/router/` con lazy import de la página. Si el router sigue en `src/router.tsx`, muévelo primero a `src/app/router/index.tsx` y actualiza `main.tsx`.

## Componentes visuales
Si falta un componente de shadcn, ejecuta `cd frontend; bunx shadcn@latest add <componente>`. Para el diseño visual puedes apoyarte en las skills de diseño disponibles.

## Verificar
Al terminar la feature, `cd frontend; bun run build; bun run lint`: no debe haber errores nuevos. Correrlo en un subagente `general-purpose` con `model: "sonnet"`, como indica la regla `context-subagents`.
