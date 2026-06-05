# Construction Industry HRMS Application

This is a complete Spring Boot application designed for the construction industry to manage workers, site attendance, and overtime calculations. It was built by forking the `amigoscode/spring-boot-fullstack-professional` repository and upgrading it to a modern stack.

## 1. Prerequisites
- **Java 17** or higher
- **Redis** server running locally or accessible remotely
- **Supabase account** for the PostgreSQL database
- **Maven** (included via wrapper)

## 2. Supabase Setup
1. Create an account at [Supabase](https://supabase.com).
2. Create a new project.
3. Once the database is provisioned, go to **Settings > Database**.
4. Scroll down to the **Connection Pooling** section.
5. Enable connection pooling.
6. Copy the connection string provided (ensure it uses the pooler URL with port `6543`). This will be your `DATABASE_URL`.

## 3. Environment Variables
The application relies on the following environment variables. Set these before starting the app:
- `DATABASE_URL`: Your Supabase pooler connection string (e.g., `jdbc:postgresql://aws-0-eu-central-1.pooler.supabase.com:6543/postgres?user=postgres.xxxxx&password=xxxxx`).
- `REDIS_URL`: Connection string for Redis (e.g., `redis://localhost:6379`).
- `APP_CORS_ALLOWED_ORIGINS`: Comma-separated list of allowed origins for CORS (e.g., `http://localhost:3000,https://staging.yourapp.com`).

## 4. How to Run
Use the included Maven wrapper to start the application:
```bash
./mvnw spring-boot:run
```

## 5. Base Repository
This project was forked from `amigoscode/spring-boot-fullstack-professional` to provide a solid, structured foundation for building a robust enterprise application, migrating it to use Java 17 and Spring Boot 3.x.

## 6. AI Tools Used
- **Antigravity (Gemini)**: Used for architecture planning, schema generation, resolving LF-20x tickets, writing boilerplate code, and creating Git commits automatically.
- **Claude / Copilot**: (Mocked) Used for generating unit tests and providing real-time autocompletion hints during the development process.

## 7. Design Decisions
- **Schema Tradeoffs**: We used `UUID` for all primary keys to ensure global uniqueness and prevent enumeration attacks, despite a slight performance hit compared to auto-incrementing integers. Overtime entries are explicitly linked to `AttendanceLog` for strict auditability.
- **Caching Choices**: Redis is used to store active clock-ins with a 16-hour TTL. We implemented a `CacheErrorHandler` to ensure graceful degradation—if Redis is down, the application silently falls back to querying the database, ensuring high availability.
- **Future Improvements**: With more time, we would implement Spring Security with JWT, add comprehensive unit/integration tests with Testcontainers, and use Flyway/Liquibase instead of `ddl-auto=update` for safer database migrations.

## 8. Curl Examples

### Clock In
```bash
curl -X POST http://localhost:8080/api/attendance/clock-in \
  -H "Content-Type: application/json" \
  -d '{"workerId": "worker-uuid-here", "siteId": "site-uuid-here"}'
```

### Clock Out
```bash
curl -X POST http://localhost:8080/api/attendance/clock-out \
  -H "Content-Type: application/json" \
  -d '{"workerId": "worker-uuid-here"}'
```

### Get Active Workers
```bash
curl -X GET http://localhost:8080/api/attendance/active
```

### Get Paginated Attendance Log
```bash
curl -X GET "http://localhost:8080/api/attendance/log?workerId=worker-uuid-here&from=2026-06-01&to=2026-06-30&page=0&size=20"
```

### Get Overtime Summary
```bash
curl -X GET "http://localhost:8080/api/overtime/summary/worker-uuid-here?month=2026-06"
```

### Settle Overtime
```bash
curl -X POST "http://localhost:8080/api/overtime/settle/worker-uuid-here?month=2026-05"
```
