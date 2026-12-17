---
paths:
  - "frontend/src/features/**"
  - "frontend/src/lib/**"
  - "frontend/src/stores/**"
---

# Frontend: datos, formularios y estado

Flujo: componente → hook (TanStack Query) → service (axios) → `/api/v1/...`

## Services (`features/<f>/services/company.service.ts`)
- Usar siempre `http` de `@/lib/http` (baseURL ya incluye `/api/v1`), con rutas relativas como `http.post('/companies', body)`.
- Devuelven `T` tipado (`response.data`: el backend no usa envoltorio). Sin estado ni hooks.
- Los errores llegan como `ProblemDetail` (`application/problem+json`): `{ status, title, detail, code, errors? }`. Se decide por `code`, nunca por el texto.

## Hooks (`features/<f>/hooks/use-companies.ts`)
- `useQuery` / `useMutation` con claves de una fábrica: `companyKeys.all`, `companyKeys.detail(id)`.
- Tras una mutación, `queryClient.invalidateQueries({ queryKey: companyKeys.all })`.
- Los componentes nunca llaman a axios directamente.

## Schemas y tipos
- Zod en `schemas/` es la fuente de verdad del formulario: `type CreateCompanyInput = z.infer<typeof createCompanySchema>`.
- Las validaciones replican las de Jakarta en el backend (mismos límites).
- `types/` contiene los tipos de respuesta del API (espejo de los DTO `*Response`).

## Formularios
React Hook Form + `zodResolver(schema)`. Los errores de campo del backend (`errors` del `ProblemDetail`) se aplican con `setError`.

## Estado
- Datos del servidor: solo en TanStack Query (no se copian a Zustand).
- Zustand (`src/stores/`) solo para estado global de cliente: sesión, tema, UI.
