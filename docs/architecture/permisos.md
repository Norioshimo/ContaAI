# Matriz de permisos

Roles de ContaAI y qué puede hacer cada uno. Se definió en SPEC 03 y aplica a todas las specs siguientes.

| Rol | Empresa | Para qué existe |
| --- | --- | --- |
| `SUPER_ADMIN` | Ninguna | Administra la plataforma: crea empresas y sus ADMIN, y las suspende. No ve datos de negocio. |
| `ADMIN` | Una | Administra su empresa y sus usuarios. |
| `MANAGER` | Una | Gestiona los documentos de su empresa. |
| `USER` | Una | Consulta documentos y usa el asistente. |

## Matriz

| Acción | SUPER_ADMIN | ADMIN | MANAGER | USER |
| --- | :-: | :-: | :-: | :-: |
| Gestionar empresas (`/api/v1/admin/**`) | ✔ | ✘ | ✘ | ✘ |
| Ver los datos de su empresa | ✘ | ✔ | ✔ | ✔ |
| Editar los datos de su empresa | ✘ | ✔ | ✘ | ✘ |
| Gestionar usuarios de su empresa | ✘ | ✔ | ✘ | ✘ |
| Ver y descargar documentos (SPEC 04) | ✘ | ✔ | ✔ | ✔ |
| Cargar, eliminar y reprocesar documentos (SPEC 04/05) | ✘ | ✔ | ✔ | ✘ |
| Usar el asistente y sus conversaciones (SPEC 06/07) | ✘ | ✔ | ✔ | ✔ |
| Ver el dashboard de la empresa (SPEC 11) | ✘ | ✔ | ✔ | ✔ |

## Endpoints

| Método y ruta | Roles permitidos |
| --- | --- |
| `GET /api/v1/admin/companies` | SUPER_ADMIN |
| `POST /api/v1/admin/companies` | SUPER_ADMIN |
| `GET /api/v1/admin/companies/{id}` | SUPER_ADMIN |
| `PATCH /api/v1/admin/companies/{id}` | SUPER_ADMIN |
| `POST /api/v1/admin/companies/{id}/suspend` | SUPER_ADMIN |
| `POST /api/v1/admin/companies/{id}/activate` | SUPER_ADMIN |
| `GET /api/v1/admin/companies/{id}/users` | SUPER_ADMIN |
| `POST /api/v1/admin/companies/{id}/admins` | SUPER_ADMIN |
| `GET /api/v1/companies/me` | ADMIN, MANAGER, USER |
| `PATCH /api/v1/companies/me` | ADMIN |
| `GET /api/v1/users` | ADMIN |
| `POST /api/v1/users` | ADMIN |
| `GET /api/v1/users/{id}` | ADMIN |
| `PATCH /api/v1/users/{id}` | ADMIN |
| `POST /api/v1/users/{id}/disable` | ADMIN |
| `POST /api/v1/users/{id}/enable` | ADMIN |
| `POST /api/v1/users/{id}/reset-password` | ADMIN |
| `POST /api/v1/documents` | ADMIN, MANAGER |
| `GET /api/v1/documents` | ADMIN, MANAGER, USER |
| `GET /api/v1/documents/{id}` | ADMIN, MANAGER, USER |
| `GET /api/v1/documents/{id}/download` | ADMIN, MANAGER, USER |
| `DELETE /api/v1/documents/{id}` | ADMIN, MANAGER |
| `POST /api/v1/conversations` | ADMIN, MANAGER, USER |
| `GET /api/v1/conversations` | ADMIN, MANAGER, USER |
| `GET /api/v1/conversations/{id}` | ADMIN, MANAGER, USER |
| `PATCH /api/v1/conversations/{id}` | ADMIN, MANAGER, USER |
| `DELETE /api/v1/conversations/{id}` | ADMIN, MANAGER, USER |
| `POST /api/v1/conversations/{id}/messages` | ADMIN, MANAGER, USER |

## Respuestas ante un acceso no permitido

| Caso | Status | `code` |
| --- | --- | --- |
| Sin access token, o con uno inválido o vencido | 401 | `UNAUTHORIZED` |
| Rol de empresa sin permiso para la acción | 403 | `FORBIDDEN` |
| SUPER_ADMIN en un endpoint de empresa | 403 | `TENANT_REQUIRED` |
| Recurso de otra empresa | 404 | `<RECURSO>_NOT_FOUND` |

Un recurso de otra empresa responde 404 y no 403, para no revelar que existe.

Las conversaciones son además privadas de cada usuario: otro usuario de la misma empresa, incluido el ADMIN,
recibe 404 `CONVERSATION_NOT_FOUND`.

## Cómo se aplica

- **Rol:** el JWT lleva el claim `role`, que Spring Security convierte en la autoridad `ROLE_<rol>`. Cada controller declara `@PreAuthorize` con las expresiones de `shared/security/RoleExpressions`:
  - `SUPER_ADMIN`: `/api/v1/admin/**`.
  - `COMPANY_MEMBER`: cualquier miembro de la empresa.
  - `COMPANY_ADMIN`: solo el ADMIN.
- **Empresa:** el `companyId` sale siempre del JWT (claim `cid`) mediante `TenantContext.requireCompanyId()`. Ningún request tiene un campo `companyId` y, si el cliente lo envía, se ignora.
  - Los controllers pasan el `companyId` en el `Command`/`Query` y los puertos de los repositorios lo exigen como parámetro.
  - Los casos de uso nunca leen el contexto de seguridad.
- **SUPER_ADMIN en endpoints de empresa:** `COMPANY_MEMBER` y `COMPANY_ADMIN` lo dejan pasar a propósito, y `TenantContext` lo rechaza con `TENANT_REQUIRED`. Así el cliente distingue «este endpoint es de empresa» de «tu rol no alcanza».
- **Reglas de negocio:**
  - Un ADMIN no puede cambiar su propio rol ni deshabilitarse (409 `USER_SELF_MODIFICATION`). Así una empresa no se queda sin ADMIN por error.
  - Si el único ADMIN pierde el acceso, el SUPER_ADMIN crea otro con `POST /api/v1/admin/companies/{id}/admins`.

## Pruebas

- **`RolePermissionMatrixTest`:** recorre cada endpoint con cada rol y comprueba 2xx o 403 con el `code` esperado.
- **`MultiTenancyIsolationTest`:** comprueba que el ADMIN de una empresa no lee ni modifica datos de otra.

Cada endpoint nuevo se agrega a la matriz del test y a esta página. Cada módulo nuevo con datos de empresa agrega sus casos a `MultiTenancyIsolationTest`.
