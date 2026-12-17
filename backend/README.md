# ContaAI – Backend

API con Spring Boot 4.2.0, Java 17, Spring Data JPA, Flyway y PostgreSQL con pgvector. Se compila con el Maven Wrapper incluido (no hace falta instalar Maven).

Por ahora el backend **no corre en Docker**: se levanta desde la línea de comandos. Solo la base de datos usa Docker.

## Requisitos

- JDK 17, con `JAVA_HOME` apuntando a él (`java -version` para verificar)
- Docker (para PostgreSQL)
- Internet en la primera ejecución (el wrapper descarga Maven y las dependencias)

## Levantar

1. Base de datos, desde la raíz del proyecto:

   ```bash
   docker compose up -d
   ```

2. Backend, desde `backend/`:

   Windows (PowerShell / CMD):

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   Linux / macOS / Git Bash:

   ```bash
   cd backend
   sh mvnw spring-boot:run
   ```

   Con Maven instalado (cualquier sistema):

   ```bash
   cd backend
   mvn spring-boot:run
   ```

La aplicación queda en `http://localhost:8080`. Para comprobar que está arriba:
`GET http://localhost:8080/actuator/health` (es el único endpoint de Actuator expuesto).

Para detenerla: `Ctrl+C`.

## Primer acceso

La migración `V3__seed_super_admin.sql` crea el super-administrador inicial:

| Campo      | Valor                      |
|------------|----------------------------|
| Email      | `superadmin@contaai.local` |
| Contraseña | `CambiarEsta2026`          |

Esta contraseña es pública (está en este README), así que **hay que cambiarla al instalar**. El
backend lo exige: hasta que se cambie, el access token lleva `pwd: true` y la API responde
`403 PASSWORD_CHANGE_REQUIRED` en todo lo que no sea `me`, `change-password`, `refresh` o `logout`.

```bash
# 1. Login: devuelve el accessToken y deja la cookie refresh_token
curl -i -c cookies.txt -H "Content-Type: application/json" \
  -d '{"email":"superadmin@contaai.local","password":"CambiarEsta2026"}' \
  http://localhost:8080/api/v1/auth/login

# 2. Cambiar la contraseña (mínimo 8 caracteres, con al menos una letra y un número)
curl -i -b cookies.txt -H "Authorization: Bearer <accessToken>" -H "Content-Type: application/json" \
  -d '{"currentPassword":"CambiarEsta2026","newPassword":"<nueva contraseña>"}' \
  http://localhost:8080/api/v1/auth/change-password

# 3. Renovar la sesión: el nuevo accessToken ya no lleva pwd
curl -i -b cookies.txt -c cookies.txt -X POST http://localhost:8080/api/v1/auth/refresh
```

## Configuración

Toda la configuración está en un único `.env` en la **raíz del proyecto**, que usan Docker Compose,
el backend y Maven. Crearlo desde la raíz a partir de la plantilla y completar usuario y contraseña:

```bash
cp .env.template .env
```

Además de usuario y contraseña de la base, hay que completar `JWT_SECRET`.

| Variable      | En la plantilla | Descripción          |
|---------------|-----------------|----------------------|
| `SERVER_PORT` | `8080`          | Puerto del backend   |
| `DB_HOST`     | `localhost`     | Servidor PostgreSQL  |
| `DB_PORT`     | `5432`          | Puerto de PostgreSQL |
| `DB_NAME`     | `contaai`       | Nombre de la base    |
| `DB_USERNAME` | vacío           | Usuario              |
| `DB_PASSWORD` | vacío           | Contraseña           |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Orígenes permitidos por CORS, separados por comas. Sin la variable no se permite ninguno |
| `JWT_SECRET`  | vacío           | Clave HS256 de los JWT, en Base64 y de al menos 32 bytes. **Sin ella el backend no arranca**. Generar con `openssl rand -base64 32` |
| `JWT_ACCESS_TTL` | `PT15M`      | Duración del access token (ISO-8601) |
| `JWT_REFRESH_TTL` | `P7D`       | Duración del refresh token y de su cookie (ISO-8601) |
| `REFRESH_COOKIE_SECURE` | `false` | Marca la cookie `refresh_token` como `Secure`. Poner `true` en producción (HTTPS) |
| `STORAGE_LOCAL_PATH` | `./storage` | Carpeta donde se guardan los documentos cargados, como `{companyId}/{documentId}.{ext}`. Se crea al arrancar si no existe |
| `UPLOAD_MAX_SIZE_MB` | `20` | Tamaño máximo de cada carga, en MB. Si se supera, la API responde 413 `CONTENT_TOO_LARGE` |

- `.env` está ignorado por git. No hay usuario ni contraseña por defecto.
- Formato `CLAVE=valor`, sin comillas.
- PostgreSQL toma usuario, contraseña y base **solo al crear** el volumen `database/`. Si la base ya
  existe, cambiar `.env` no los cambia: hay que cambiarlos también en PostgreSQL (`ALTER USER`).
- Si cambia `SERVER_PORT`, actualizar `VITE_API_URL` en `frontend/.env`.
- `STORAGE_LOCAL_PATH` relativo se resuelve desde la carpeta en la que se lanza el backend: con
  `.\mvnw.cmd spring-boot:run` desde `backend/` queda en `backend/storage`. Al arrancar se registra en
  el log la ruta absoluta (`Documentos guardados en ...`). En producción conviene una ruta absoluta.
  La carpeta `storage/` está ignorada por git.
- `UPLOAD_MAX_SIZE_MB` limita tanto el archivo como la petición completa, que incluye unos bytes de
  cabeceras multipart: un archivo de exactamente ese tamaño se rechaza.

### Procesamiento de documentos y embeddings (Gemini)

Cada documento cargado queda en `PENDING`. Un proceso programado del backend lo toma, extrae su texto
(Tika, sin OCR), lo limpia, lo divide en chunks por párrafos sin cruzar páginas, genera los embeddings con
Gemini (Spring AI) y los guarda en `document_chunk`. El documento termina en `COMPLETED` o, tras agotar
los intentos, en `FAILED` con el motivo en `errorMessage`. Un documento `FAILED` se puede volver a poner
en cola con `POST /api/v1/documents/{id}/reprocess`.

| Variable | En la plantilla | Descripción |
|----------|-----------------|-------------|
| `GEMINI_API_KEY` | vacío | API key de Google AI Studio. Sin ella el backend arranca, pero cada documento termina en `FAILED` ("Falta GEMINI_API_KEY") |
| `GEMINI_EMBEDDING_MODEL` | `gemini-embedding-001` | Modelo de embeddings |
| `EMBEDDING_DIMENSIONS` | `768` | Dimensión de los vectores. Tiene que coincidir con la columna `vector(768)`: cambiarla exige una migración nueva y reprocesar todo |
| `EMBEDDING_BATCH_SIZE` | `50` | Chunks por llamada a Gemini |
| `CHUNK_SIZE_TOKENS` | `800` | Tamaño máximo de un chunk, en tokens (contados con `jtokkit`, `cl100k_base`, como aproximación) |
| `CHUNK_OVERLAP_TOKENS` | `120` | Tokens del final de un chunk que se repiten al comienzo del siguiente de la misma página. Menor que `CHUNK_SIZE_TOKENS` |
| `PROCESSING_POLL_MS` | `5000` | Pausa entre vueltas del proceso, en ms, contada desde que termina la anterior |
| `PROCESSING_MAX_ATTEMPTS` | `3` | Intentos por documento antes de dejarlo en `FAILED` |
| `PROCESSING_STALE_MINUTES` | `15` | Minutos tras los que un documento en `PROCESSING` se da por interrumpido (p. ej. por un reinicio) y cuenta como intento fallido |

- Gemini se reintenta solo ante 429, 5xx y errores de red, con backoff exponencial (2 s, 4 s, 8 s…
  hasta 30 s, 4 reintentos). Otros errores, como una API key inválida, cuentan enseguida como intento
  fallido del documento.
- Los documentos se procesan de a uno. Varias instancias del backend pueden correr a la vez: cada una
  reclama un documento distinto (`FOR UPDATE SKIP LOCKED`).
- Un PDF escaneado (solo imágenes) no tiene texto extraíble y termina en `FAILED`.
- La API key nunca se guarda en `errorMessage` ni se escribe en el log.
- Con una API key en el entorno, `GeminiEmbeddingAdapterTest` incluye una prueba real contra Gemini
  (comprueba que devuelve vectores de 768 posiciones); sin ella se omite.

### Asistente (RAG) y conversaciones

`POST /api/v1/questions` responde una pregunta usando solo los documentos `COMPLETED` de la empresa, con
las fuentes que la respaldan, y no la guarda. `POST /api/v1/conversations/{id}/messages` hace lo mismo
dentro de una conversación y guarda la pregunta y la respuesta. Usa la misma `GEMINI_API_KEY`.

| Variable | En la plantilla | Descripción |
|----------|-----------------|-------------|
| `GEMINI_CHAT_MODEL` | `gemini-3.8-flash` | Modelo de la opción "Avanzado" del chat |
| `GEMINI_CHAT_FAST_MODEL` | `gemini-3.5-flash-lite` | Modelo de la opción "Rápido" |
| `GEMINI_CHAT_DEFAULT` | `FAST` | Opción predeterminada: `FAST` o `ADVANCED` |
| `GEMINI_CHAT_TEMPERATURE` | `0.2` | Temperatura del modelo, entre 0 y 2 |
| `RAG_TOP_K` | `6` | Fragmentos que se recuperan por pregunta |
| `RAG_MIN_SCORE` | `0.55` | Similitud coseno mínima para usar un fragmento |

- Si ningún fragmento alcanza `RAG_MIN_SCORE`, no se llama al modelo: se devuelve una respuesta fija
  con `grounded: false`.
- Si Gemini no está disponible o falta la API key, la API responde 503 y no se guarda nada.
- Para calibrar estos valores, ver [docs/rag/evaluacion.md](../docs/rag/evaluacion.md).

## Esquema de la base (Flyway)

El esquema lo manejan las migraciones de Flyway en `src/main/resources/db/migration/`, que se aplican
solas al arrancar el backend. Flyway registra las aplicadas en la tabla `flyway_schema_history`.
Hibernate está fijo en `ddl-auto=validate`: no crea ni cambia tablas, solo falla al arrancar si las
entidades no coinciden con el esquema.

Para agregar una migración:

1. Crear un archivo `V{n}__{descripcion}.sql` en `src/main/resources/db/migration/`, con `n` el
   siguiente número libre (p. ej. `V2__crear_company.sql`).
2. Escribir el SQL siguiendo las convenciones: tablas y columnas en inglés, `snake_case` y singular;
   claves `uuid DEFAULT gen_random_uuid()`; fechas `timestamptz` con `created_at` y `updated_at`
   `DEFAULT now()`; enumeraciones como `varchar(20)` con `CHECK (... IN (...))`.
3. Arrancar el backend: Flyway la aplica y Hibernate valida las entidades contra el resultado.

**Nunca editar una migración ya aplicada**: Flyway compara su checksum y el backend no arranca. Los
cambios se hacen con una migración nueva.

Si `database/` tiene tablas de antes de Flyway (creadas por Hibernate `update`) y Flyway se niega a
migrar porque el esquema no está vacío, detener PostgreSQL, borrar el contenido de `database/` (son
datos de desarrollo) y volver a levantarlo.

## Errores de la API

Todo error responde `application/problem+json` (`ProblemDetail`, RFC 9457) con una propiedad `code`
estable; en los errores de validación también va `errors` con el mensaje por campo:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "La solicitud tiene campos inválidos.",
  "instance": "/api/v1/companies",
  "code": "VALIDATION_ERROR",
  "errors": { "email": "no debe estar vacío" }
}
```

## Pruebas y empaquetado

En Linux / macOS / Git Bash reemplazar `.\mvnw.cmd` por `sh mvnw`. Las pruebas **necesitan Docker
encendido**: levantan su propio PostgreSQL con pgvector en un contenedor temporal (Testcontainers), así
que no usan ni modifican la base de desarrollo `contaai-postgres`.

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
java -jar target/contaai-0.0.1-SNAPSHOT.jar
```
