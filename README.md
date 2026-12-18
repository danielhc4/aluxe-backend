# Aluxe — Backend

API REST en Spring Boot 4.2 + Java 25 que sirve de backend al frontend de Aluxe.

## Arrancar

```bash
cp .env.example .env            # y pon tu contraseña de PostgreSQL en DB_PASSWORD
./mvnw spring-boot:run          # perfil dev (PostgreSQL local, base de datos "aluxe")
```

Si tu Maven/JDK por defecto no es Java 25: `JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./mvnw ...`

| URL | Descripción |
|-----|-------------|
| http://localhost:8080/api/v1/auth/* | Registro, login y usuario actual |
| http://localhost:8080/api/v1/items | CRUD de ejemplo (requiere token) |
| http://localhost:8080/api/swagger-ui.html | Swagger UI (solo dev) |
| http://localhost:8080/api/actuator/health | Health check |

## Autenticación (JWT)

API sin estado: el frontend hace login, guarda el `accessToken` y lo envía en cada petición como
`Authorization: Bearer <token>`.

| Endpoint | Acceso | Descripción |
|----------|--------|-------------|
| `POST /v1/auth/register` | público | `{email, password, name}` → crea un usuario `USER` y devuelve un token (201) |
| `POST /v1/auth/login` | público | `{email, password}` → `{accessToken, tokenType, expiresIn, user}` |
| `GET /v1/auth/me` | autenticado | Datos del usuario del token |
| `DELETE /v1/items/{id}` | rol `ADMIN` | Ejemplo de restricción por rol |

- El token (HS256) lleva `sub` = id del usuario, `email` y `roles`; caduca según `JWT_EXPIRATION` (1 h por defecto).
- Errores: 401 si falta el token, no es válido o ha caducado; 403 si falta el rol. Ambos en `application/problem+json`.
- Roles en código: `hasRole("ADMIN")` en `SecurityConfig` o `@PreAuthorize("hasRole('ADMIN')")` en un método.
- En **dev** se crea al arrancar el usuario `admin@aluxe.local` / `admin1234` (rol `ADMIN`).
  En **prod** solo se crea si defines `ADMIN_EMAIL` y `ADMIN_PASSWORD`.

```bash
curl -X POST localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
     -d '{"email":"admin@aluxe.local","password":"admin1234"}'
```

En Swagger UI, pulsa **Authorize** y pega el token.

## Perfiles

- **dev** (por defecto): PostgreSQL local (`localhost:5432/aluxe`), `ddl-auto=update` (Hibernate crea y
  actualiza las tablas), SQL en log, Swagger activo.
- **prod**: PostgreSQL, `ddl-auto=validate` (las tablas deben existir), Swagger desactivado.
- **test**: lo usan los tests automáticamente; H2 en memoria, para no tocar la base de datos de desarrollo.

Las variables locales (contraseñas, secretos) van en `.env` (ver `.env.example`), que no se sube a git.

```bash
SPRING_PROFILES_ACTIVE=prod JWT_SECRET="$(openssl rand -base64 48)" ./mvnw spring-boot:run
```

## Variables de entorno

| Variable | Por defecto |
|----------|-------------|
| `SPRING_PROFILES_ACTIVE` | `dev` |
| `SERVER_PORT` | `8080` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:4200,http://localhost:5173` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/aluxe` / `aluxe` / — |
| `JWT_SECRET` | **obligatoria en prod** (≥ 32 bytes); en dev hay una por defecto |
| `JWT_EXPIRATION` / `JWT_ISSUER` | `1h` / `aluxe` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | dev: `admin@aluxe.local` / `admin1234`; prod: — |

## Estructura

Organizado por funcionalidad: cada módulo (p. ej. `item/`) tiene `controller`, `service`, `repository`, `model` y `dto`.
`config/` contiene CORS, OpenAPI y paginación; `security/` la configuración de Spring Security y JWT;
`auth/` el registro/login; `user/` la entidad de usuario; `common/exception/` el manejo de errores
(respuestas `application/problem+json`).

`item` es un módulo de ejemplo: cópialo como plantilla para tus entidades reales o bórralo.
