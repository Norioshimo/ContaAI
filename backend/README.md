# ContaAI – Backend

API con Spring Boot 4.2.0, Java 17, Spring Data JPA y PostgreSQL. Se compila con el Maven Wrapper incluido (no hace falta instalar Maven).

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

La aplicación queda en `http://localhost:8080`. Todavía no hay endpoints, así que responde `404`.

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
| `DB_DDL_AUTO` | `update`        | Sincronización (ver abajo) |

- `.env` está ignorado por git. No hay usuario ni contraseña por defecto.
- Formato `CLAVE=valor`, sin comillas.
- PostgreSQL toma usuario, contraseña y base **solo al crear** el volumen `database/`. Si la base ya
  existe, cambiar `.env` no los cambia: hay que cambiarlos también en PostgreSQL (`ALTER USER`).
- Si cambia `SERVER_PORT`, actualizar `VITE_API_URL` en `frontend/.env`.

## Sincronización de la base (Hibernate)

Hibernate ajusta las tablas a las entidades al arrancar la aplicación, según `DB_DDL_AUTO` en `.env`:

| Valor      | Qué hace al arrancar                                           |
|------------|----------------------------------------------------------------|
| `update`   | Crea las tablas y columnas que faltan                          |
| `validate` | No modifica nada; falla si las tablas no coinciden             |
| `none`     | No sincroniza ni comprueba (valor si la variable no está)      |

`update` **no** borra ni renombra tablas o columnas, ni cambia el tipo de las existentes. Al renombrar
un campo se crea una columna nueva vacía y la anterior queda con sus datos. Esos cambios se hacen a
mano en PostgreSQL. No usar `update` en producción.

## Pruebas y empaquetado

En Linux / macOS / Git Bash reemplazar `.\mvnw.cmd` por `sh mvnw`. Las pruebas necesitan la base de datos levantada.

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
java -jar target/contaai-0.0.1-SNAPSHOT.jar
```
