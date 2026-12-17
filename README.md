# ContaAI

Asistente para empresas que responde preguntas sobre sus propios documentos (RAG) e indica en qué
documento y página se basa cada respuesta.

## Cómo funciona

### 1. Cargar documentos

Cada documento se procesa en segundo plano: se extrae su texto, se divide en fragmentos y se generan sus
embeddings con Gemini. Cuando queda en estado **Procesado** ya se puede consultar.

![Listado de documentos con su estado de procesamiento](docs/images/documentos.png)

### 2. Preguntar al asistente

El asistente busca los fragmentos más parecidos a la pregunta, solo entre los documentos de la empresa, y
responde a partir de ellos. Debajo de cada respuesta aparecen las fuentes, con documento y página, y las
conversaciones quedan guardadas en el historial.

![Respuesta del asistente con sus fuentes](docs/images/asistente.png)

### 3. Qué se guarda en la base

Los fragmentos y sus vectores se guardan en `document_chunk`; las preguntas y respuestas, en
`conversation` y `message`, y las fuentes de cada respuesta, en `message_source`.

<img src="docs/images/tablas.png" alt="Tablas de la base de datos" width="216">

## Estructura

- `frontend/` – aplicación frontend (React + Vite + Tailwind, ver [frontend/README.md](frontend/README.md))
- `backend/` – aplicación backend (Spring Boot, ver [backend/README.md](backend/README.md))
- `referencias/` y `specs/` – archivos locales, ignorados por git
- `database/` – datos de PostgreSQL (volumen, se genera automáticamente, ignorada por git)

## Cómo levantar el proyecto

Requisitos: Docker, JDK 17 (con `JAVA_HOME` configurado), Bun y Node.js 22.12 o superior.

Docker levanta solo la base de datos; el backend y el frontend se ejecutan desde la línea de comandos (por ahora no corren en Docker).

1. Crear `.env` en la raíz (`cp .env.template .env`) y completar `DB_USERNAME`, `DB_PASSWORD` y
   `JWT_SECRET` (sin él el backend no arranca; generar con `openssl rand -base64 32`). Para procesar
   documentos y usar el asistente hace falta además `GEMINI_API_KEY`
   ([cómo obtenerla](#cómo-obtener-la-api-key-de-gemini-gratuita); más opciones en
   [backend/README.md](backend/README.md#configuración)).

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
   cp .env.template .env   # completar VITE_APP_NAME y VITE_API_URL
   bun install
   bun run dev
   ```

El frontend queda en `http://localhost:5173`.

5. Primer acceso: entrar con el super-administrador inicial y cambiar su contraseña (ver
   [backend/README.md](backend/README.md#primer-acceso)).

## Cómo obtener la API key de Gemini (gratuita)

El procesamiento de documentos y el asistente usan la misma clave: `GEMINI_API_KEY`.

1. Ingresar a [Google AI Studio – API keys](https://aistudio.google.com/apikey).
2. Iniciar sesión con cualquier cuenta de Google.
3. Hacer clic en **"Create API key"** (se puede crear en un proyecto nuevo o existente).
4. Copiar la clave generada (el nivel gratuito tiene cuota limitada).
5. Pegarla en el `.env` de la raíz y reiniciar el backend:

   ```env
   GEMINI_API_KEY=tu_api_key
   ```

No subir la clave al repositorio (`.env` ya está ignorado por git).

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
