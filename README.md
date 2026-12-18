# Aluxe — Backend

API REST del gestor de contraseñas Aluxe. Spring Boot 4.2 + Java 25 + PostgreSQL.

El frontend está en `../aluxe-frontend` (Vue).

## Modelo de seguridad: zero-knowledge

El servidor **nunca** recibe la contraseña maestra ni ningún dato en claro de la bóveda.
Toda la criptografía ocurre en el navegador:

```
contraseña maestra ──Argon2id(sal, 64 MiB, 3 it.)──▶ clave maestra
clave maestra ──HKDF "aluxe/v1/auth"──▶ clave de autenticación ──▶ se envía al servidor (guarda su bcrypt)
clave maestra ──HKDF "aluxe/v1/enc"───▶ clave de cifrado (nunca sale del navegador)
clave de cifrado ──AES-256-GCM──▶ cifra la clave de la bóveda (aleatoria, 256 bits)
clave de la bóveda ──AES-256-GCM──▶ cifra cada entrada (nombre, usuario, contraseña, URL, notas)
```

Lo que guarda la base de datos por usuario: email, nombre, bcrypt de la clave de autenticación,
parámetros de Argon2 y sal, y la clave de la bóveda **cifrada**. Por entrada: dueño, fechas y un
blob cifrado `v1.<iv>.<ciphertext>`. Quien obtenga la base de datos (o una copia de seguridad) no
puede leer ninguna contraseña.

**Consecuencia:** si un usuario olvida su contraseña maestra, sus datos son irrecuperables.

**Cambio de contraseña maestra:** el cliente descifra la clave de la bóveda con la contraseña
actual y la vuelve a cifrar con claves derivadas de la nueva (con sal nueva). Las entradas no se
recifran. El servidor comprueba la clave de autenticación actual, guarda la nueva, los parámetros y
la clave de bóveda recifrada, e incrementa `credentials_version`: todos los tokens anteriores (claim
`cv`) se rechazan al instante, así que se cierran las sesiones de otros dispositivos.

Otras medidas:
- Cada usuario solo accede a sus entradas (una entrada ajena responde 404, igual que una inexistente).
- `POST /v1/auth/prelogin` devuelve parámetros falsos pero estables para emails inexistentes, para
  no revelar qué cuentas existen.
- Límite de intentos por IP en prelogin, login y registro (10 cada 5 min por defecto) → 429 + `Retry-After`.
- Tokens JWT de 15 min que el cliente renueva mientras la bóveda está desbloqueada. Cada petición
  comprueba que la cuenta siga activa y que la versión de credenciales del token sea la actual.
- El servidor rechaza datos de la bóveda que no tengan formato cifrado y parámetros de Argon2 débiles.

## Arrancar

```bash
cp .env.example .env            # y rellena DB_PASSWORD
./mvnw spring-boot:run          # perfil dev, PostgreSQL local (base "aluxe")
```

Si tu Maven/JDK por defecto no es Java 25: `JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./mvnw ...`

| URL | Descripción |
|-----|-------------|
| http://localhost:8080/api/swagger-ui.html | Swagger UI (solo dev) |
| http://localhost:8080/api/actuator/health | Health check |

## Docker

`docker-compose.yml` levanta PostgreSQL, el backend y el frontend (nginx), construyendo este último
desde la carpeta hermana `../aluxe-frontend`:

```bash
# En .env: POSTGRES_PASSWORD (openssl rand -hex 24) y JWT_SECRET (openssl rand -base64 48)
docker compose up -d --build     # → http://localhost:8000 (APP_PORT para cambiarlo)
```

- nginx sirve la SPA y reenvía `/api` al backend (mismo origen, sin CORS). Actuator no se expone.
- La base de datos no publica puertos y está en una red interna; los datos persisten en el volumen
  `db-data`. Los contenedores corren sin root, sin capacidades y el backend con sistema de ficheros
  de solo lectura.
- En `prod` el backend toma la IP del cliente de `X-Forwarded-For` (solo desde IPs internas), para que
  el límite de intentos sea por usuario y no por proxy. nginx sustituye esa cabecera, no la añade.
- Para producción, poner delante un proxy con TLS (y HSTS).

## API

| Endpoint | Acceso | Descripción |
|----------|--------|-------------|
| `POST /v1/auth/prelogin` | público | `{email}` → parámetros de Argon2 (`type, iterations, memoryKib, parallelism, salt`) |
| `POST /v1/auth/register` | público | `{email, name, authKey, kdf, protectedVaultKey}` → sesión (201) |
| `POST /v1/auth/login` | público | `{email, authKey}` → `{token, user, protectedVaultKey}` |
| `POST /v1/auth/refresh` | token | Nuevo token |
| `POST /v1/auth/change-password` | token | `{currentAuthKey, newAuthKey, newKdf, newProtectedVaultKey}` → nuevo token; cierra las demás sesiones (403 si la clave actual no es correcta) |
| `GET /v1/auth/me` | token | Datos del usuario |
| `GET /v1/vault/entries` | token | Todas las entradas (cifradas) del usuario |
| `POST /v1/vault/entries` | token | `{data}` (cifrado) → 201 |
| `PUT /v1/vault/entries/{id}` | token | `{data}` |
| `DELETE /v1/vault/entries/{id}` | token | 204 |

Errores en `application/problem+json` (400 con `errors` por campo, 401, 403, 404, 409, 429).

## Base de datos

- Esquema gestionado con **Flyway** (`src/main/resources/db/migration`); Hibernate solo lo valida.
  Para cambiar el esquema, añade una migración nueva `V2__descripcion.sql` (nunca edites una aplicada).
- Perfiles: **dev** (PostgreSQL local, SQL en log, Swagger), **prod** (Swagger desactivado,
  `JWT_SECRET` obligatoria) y **test** (H2 en memoria en modo PostgreSQL, mismas migraciones).

## Variables de entorno

Van en `.env` (ver `.env.example`), que no se sube a git.

| Variable | Por defecto |
|----------|-------------|
| `SPRING_PROFILES_ACTIVE` | `dev` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/aluxe` / `aluxe` / — |
| `JWT_SECRET` | **obligatoria en prod** (≥ 32 bytes, `openssl rand -base64 48`); en dev hay una por defecto |
| `JWT_EXPIRATION` / `JWT_ISSUER` | `15m` / `aluxe` |
| `AUTH_RATE_LIMIT_MAX_ATTEMPTS` / `AUTH_RATE_LIMIT_WINDOW` | `10` / `5m` |
| `VAULT_MAX_ENTRIES` | `5000` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:4200,http://localhost:5173` |
| `SERVER_PORT` | `8080` |

## Antes de producción

- Servir **solo por HTTPS** (la clave de autenticación viaja en el login).
- El limitador de intentos es en memoria: con varias instancias, moverlo a Redis o similar.
  Detrás de un proxy inverso, configurar `server.forward-headers-strategy` para obtener la IP real.
- Cambiar `JWT_SECRET` invalida todas las sesiones y cambia la sal falsa de los emails inexistentes.

## Estructura

```
com.aluxe
├── auth/       prelogin, registro, login, refresh; limitador de intentos
├── vault/      entradas cifradas de la bóveda
├── user/       entidad User
├── security/   Spring Security + JWT
├── config/     CORS, OpenAPI, paginación
└── common/     formato cifrado y manejo de errores
```
