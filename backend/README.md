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

Los valores por defecto coinciden con `docker-compose.yml`. Se pueden cambiar con variables de entorno:

| Variable      | Por defecto                                |
|---------------|--------------------------------------------|
| `DB_URL`      | `jdbc:postgresql://localhost:5432/contaai` |
| `DB_USERNAME` | `contaai`                                  |
| `DB_PASSWORD` | `contaai`                                  |
| `SERVER_PORT` | `8080`                                     |

## Pruebas y empaquetado

En Linux / macOS / Git Bash reemplazar `.\mvnw.cmd` por `sh mvnw`. Las pruebas necesitan la base de datos levantada.

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
java -jar target/contaai-0.0.1-SNAPSHOT.jar
```
