# ContaAI

Estructura:

- `frontend/` – aplicación frontend (React + Vite + Tailwind, ver [frontend/README.md](frontend/README.md))
- `backend/` – aplicación backend (Spring Boot, ver [backend/README.md](backend/README.md))
- `referencias/` y `specs/` – archivos locales, ignorados por git
- `database/` – datos de PostgreSQL (volumen, se genera automáticamente, ignorada por git)

## Cómo levantar el proyecto

Requisitos: Docker, JDK 17 (con `JAVA_HOME` configurado), Bun y Node.js 22.12 o superior.

Docker levanta solo la base de datos; el backend y el frontend se ejecutan desde la línea de comandos (por ahora no corren en Docker).

1. Crear `.env` en la raíz (`cp .env.template .env`) y completar usuario y contraseña
   (ver [backend/README.md](backend/README.md#configuración)).

2. Base de datos, desde la raíz:

   ```bash
   docker compose up -d
   ```

3. Backend:

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   En Linux / macOS / Git Bash: `sh mvnw spring-boot:run`. Con Maven instalado: `mvn spring-boot:run`.

El backend queda en `http://localhost:8080`.

4. Frontend, en otra terminal y desde la raíz:

   ```bash
   cd frontend
   bun install
   bun run dev
   ```

El frontend queda en `http://localhost:5173`.

## Base de datos (PostgreSQL 18 + pgvector)

Usa la imagen `pgvector/pgvector:pg18`: PostgreSQL 18 con la extensión `vector` disponible.

Levantar:

```bash
docker compose up -d
```

Detener:

```bash
docker compose down
```

Ver logs:

```bash
docker compose logs -f postgres
```

Usuario, contraseña, base y puerto se toman del `.env` de la raíz.

El esquema lo crean las migraciones de Flyway al arrancar el backend (la primera crea la extensión
`vector`). Hibernate solo valida que las entidades coincidan con las tablas. Cómo agregar una
migración en [backend/README.md](backend/README.md#esquema-de-la-base-flyway).

> Nota: PostgreSQL 18 usa `/var/lib/postgresql` como punto de montaje (los datos quedan en `database/18/docker`).
