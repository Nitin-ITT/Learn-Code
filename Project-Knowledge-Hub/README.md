# Project Knowledge Hub

A centralized, multi-project onboarding and knowledge catalog built with **Java 17**, **Spring Boot 3 REST API**, **JWT Security**, **Flyway**, **MySQL 8**, and an interactive **Console Client** that communicates with the REST API over HTTP/JSON.

## Architecture

```text
Console Client (HttpClient + JWT) ──▶ Spring Boot 3 REST API (/api/v1) ──▶ Services ──▶ JDBC Repositories ──▶ MySQL 8
```

## Quick Start

### 1. Start MySQL 8
```powershell
cd Project-Knowledge-Hub
docker compose up -d
```

### 2. Build the Runnable JAR
```powershell
.\mvnw.cmd clean package checkstyle:check
```

### 3. Start the REST API Server (Terminal 1)
```powershell
java -jar target\project-knowledge-hub-1.0.0-SNAPSHOT.jar
```
- REST API: `http://localhost:8080/api/v1`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Initial Admin: `admin@knowledgehub.local` / `Admin@1234` (must change password on first login)

### 4. Start the Console Client (Terminal 2)
```powershell
java -jar target\project-knowledge-hub-1.0.0-SNAPSHOT.jar --console
```

## Environment Variables
- `DB_URL`, `DB_USER`, `DB_PASSWORD` — MySQL connection settings
- `JWT_SECRET`, `JWT_EXPIRATION_MINUTES` — JWT signing secret and token lifetime
- `ADMIN_NAME`, `ADMIN_EMAIL`, `ADMIN_INITIAL_PASSWORD` — Initial Administrator bootstrap
- `API_BASE_URL` — Base URL used by the console client (default `http://localhost:8080/api/v1`)
