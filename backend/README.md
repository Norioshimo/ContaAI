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

## Configuración

Toda la configuración está en un único `.env` en la **raíz del proyecto**, que usan Docker Compose,
el backend y Maven. Crearlo desde la raíz a partir de la plantilla y completar usuario y contraseña:

```bash
cp .env.template .env
```

| Variable      | En la plantilla | Descripción          |
|---------------|-----------------|----------------------|
| `SERVER_PORT` | `8080`          | Puerto del backend   |
| `DB_HOST`     | `localhost`     | Servidor PostgreSQL  |
| `DB_PORT`     | `5432`          | Puerto de PostgreSQL |
| `DB_NAME`     | `contaai`       | Nombre de la base    |
| `DB_USERNAME` | vacío           | Usuario              |
| `DB_PASSWORD` | vacío           | Contraseña           |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Orígenes permitidos por CORS, separados por comas. Sin la variable no se permite ninguno |

- `.env` está ignorado por git. No hay usuario ni contraseña por defecto.
- Formato `CLAVE=valor`, sin comillas.
- PostgreSQL toma usuario, contraseña y base **solo al crear** el volumen `database/`. Si la base ya
  existe, cambiar `.env` no los cambia: hay que cambiarlos también en PostgreSQL (`ALTER USER`).
- Si cambia `SERVER_PORT`, actualizar `VITE_API_URL` en `frontend/.env`.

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
