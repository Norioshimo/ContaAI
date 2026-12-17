# ContaAI

Estructura:

- `frontend/` – aplicación frontend
- `backend/` – aplicación backend
- `database/` – datos de PostgreSQL (volumen, se genera automáticamente, ignorada por git)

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
