# URL Shortener Service

High-throughput URL mapping and analytics service — Spring Boot 3.x, MySQL 8, Redis.

## Run

```bash
docker run -d -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=urlshortener mysql:8
docker run -d -p 6379:6379 redis:7
./mvnw spring-boot:run
```

## API

```bash
# Create
curl -X POST http://localhost:8080/api/urls \
  -H 'Content-Type: application/json' \
  -d '{"longUrl":"https://example.com/very/long/path","expiresAt":null}'

# Redirect
curl -i http://localhost:8080/{shortCode}
```

See [`ARCHITECTURE_DEFENSE.md`](./ARCHITECTURE_DEFENSE.md) for the full
system-design walkthrough and interview Q&A.
