# ContaAI

Monolito modular: backend Spring Boot 4 (Java 17, PostgreSQL) con Clean Architecture por módulo; frontend React 19 + TypeScript + Vite organizado por features.

## Comandos
- Base de datos: `docker compose up -d` (la configuración sale del `.env` de la raíz)
- Backend: `cd backend; .\mvnw.cmd spring-boot:run`. Tests de arquitectura: `.\mvnw.cmd test -Dtest=ArchitectureTest`
- Frontend: `cd frontend; bun run dev`, `bun run build`, `bun run lint`

## Reglas (en `.claude/rules/`, se cargan solas según la carpeta)
- Backend: `backend-architecture`, `backend-domain`, `backend-application`, `backend-infrastructure`, `backend-presentation` y `backend-shared`
- Frontend: `frontend-architecture` y `frontend-data`
- General (se carga al trabajar en `backend/`, `frontend/` o `specs/`): `context-subagents` — delegar en subagentes la exploración, los tests y las lecturas largas para cargar menos contexto; tests y build solo cuando hace falta, en un subagente con Sonnet

## Skills (en `.claude/skills/`)
- `backend-module`: crear un módulo con sus 4 capas
- `backend-use-case`: añadir un caso de uso con su endpoint
- `frontend-feature`: crear una feature
- `fullstack-endpoint`: un endpoint completo, de la API a la UI

## Convenciones
- Código y nombres en inglés; textos de UI, documentación y commits en español.
- Commits sin líneas de atribución (`Co-Authored-By`).
