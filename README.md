# ContaAI

Estructura:

- `frontend/` – aplicación frontend (React + Vite + Tailwind, ver [frontend/README.md](frontend/README.md))
- `backend/` – aplicación backend (Spring Boot, ver [backend/README.md](backend/README.md))
- `database/` – datos de PostgreSQL (volumen, se genera automáticamente, ignorada por git)

## Cómo levantar el proyecto

Requisitos: Docker, JDK 17 (con `JAVA_HOME` configurado), Bun y Node.js 22.12 o superior.

Docker levanta solo la base de datos; el backend y el frontend se ejecutan desde la línea de comandos (por ahora no corren en Docker).

1. Base de datos, desde la raíz:

   ```bash
   docker compose up -d
   ```

2. Backend:

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   En Linux / macOS / Git Bash: `sh mvnw spring-boot:run`. Con Maven instalado: `mvn spring-boot:run`.

El backend queda en `http://localhost:8080`.

3. Frontend, en otra terminal y desde la raíz:

   ```bash
   cd frontend
   bun install
   bun run dev
   ```

El frontend queda en `http://localhost:5173`.

## Base de datos (PostgreSQL 18)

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

Credenciales por defecto: usuario `contaai`, contraseña `contaai`, base `contaai`, puerto `5432`.

> Nota: PostgreSQL 18 usa `/var/lib/postgresql` como punto de montaje (los datos quedan en `database/18/docker`).
