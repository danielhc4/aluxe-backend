# Aluxe — Backend

API REST en Spring Boot 4.2 + Java 25 que sirve de backend al frontend de Aluxe.

## Arrancar

```bash
./mvnw spring-boot:run          # perfil dev (H2 en memoria)
```

Si tu Maven/JDK por defecto no es Java 25: `JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./mvnw ...`

| URL | Descripción |
|-----|-------------|
| http://localhost:8080/api/v1/items | CRUD de ejemplo |
| http://localhost:8080/api/swagger-ui.html | Swagger UI (solo dev) |
| http://localhost:8080/api/actuator/health | Health check |
| http://localhost:8080/api/h2-console | Consola H2 (dev, JDBC `jdbc:h2:mem:aluxe`, usuario `sa`) |

## Perfiles

- **dev** (por defecto): H2 en memoria, `ddl-auto=update`, SQL en log.
- **prod**: PostgreSQL, `ddl-auto=validate`, Swagger desactivado.

```bash
docker compose up -d
SPRING_PROFILES_ACTIVE=prod DB_PASSWORD=aluxe ./mvnw spring-boot:run
```

## Variables de entorno

| Variable | Por defecto |
|----------|-------------|
| `SPRING_PROFILES_ACTIVE` | `dev` |
| `SERVER_PORT` | `8080` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:4200,http://localhost:5173` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/aluxe` / `aluxe` / — |

## Estructura

Organizado por funcionalidad: cada módulo (p. ej. `item/`) tiene `controller`, `service`, `repository`, `model` y `dto`.
`config/` contiene CORS, OpenAPI y paginación; `common/exception/` el manejo de errores (respuestas `application/problem+json`).

`item` es un módulo de ejemplo: cópialo como plantilla para tus entidades reales o bórralo.
