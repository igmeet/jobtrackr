# JobTrackr

A Java Spring Boot REST API for managing job applications. Built step by step as a real-world backend learning project, with layered architecture, JWT authentication, ownership- and role-based authorization, and a two-token session strategy.

**Current status:** Phases P1–P3 (foundation + security) are complete and tested. P4 (core product domain: `JobApplication`) is in progress — design locked, implementation starting.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 (LTS) |
| Framework | Spring Boot 3.5.16 |
| Build | Maven (IntelliJ bundled Maven) |
| Database | MySQL 8 (`jobtrackr`) |
| Persistence | Spring Data JPA / Hibernate |
| Security | Spring Security + jjwt 0.12.7 (HS256) |
| Validation | Bean Validation / custom boundary checks |
| Testing | JUnit 5 + Mockito (planned), manual HTTP tests so far |

---

## What Is Built So Far

**Foundation**
- Layered architecture: `Controller → Service → Repository → MySQL`
- User registration with input validation, duplicate-email defense (service check + DB `UNIQUE`), and BCrypt password hashing
- Central exception handling (`@RestControllerAdvice`) with 9 handlers: 400 / 401 / 403 / 404 / 409 / 500
- Get user by ID, get all users, update profile, change password, delete account
- `LocalDateTime` timestamps mapped to `DATETIME(6)`; entities never exposed directly as responses (DTOs only)

**Security & Identity**
- JWT access token (`sub` = user ID) verified by a `OncePerRequestFilter` that stamps `SecurityContext`; stateless sessions, custom 401 JSON entry point
- **Ownership authorization**: users can only read/modify their own data (403 otherwise)
- **Roles**: `USER` / `ADMIN`, fresh DB check in service; user list is admin-only
- **Two-token lifetime strategy**: short-lived access token (15 min) + long-lived refresh token (7 days, stored in `refresh_tokens`)
- `POST /auth/refresh` issues a new access token without re-login; `POST /auth/logout` deletes the refresh token row (idempotent)

---

## API Endpoints

Base path: `http://localhost:8080/api/v1`

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/status` | Authenticated | Health status (`UP`) |
| POST | `/users` | Public | Register a new user (201) |
| GET | `/users/{id}` | Owner | Get one user profile |
| GET | `/users` | Admin | List all users |
| PUT | `/users/{id}` | Owner | Update name / email |
| PUT | `/users/{id}/password` | Owner | Change password (verifies old password) |
| DELETE | `/users/{id}` | Owner | Delete own account |
| POST | `/auth/login` | Public | Returns `accessToken` + `refreshToken` |
| POST | `/auth/refresh` | Public (refresh token) | Returns a new `accessToken` |
| POST | `/auth/logout` | Public (refresh token) | Revokes the refresh token |

Token-protected routes expect `Authorization: Bearer <accessToken>`. See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for request/response shapes, flows, and the full exception matrix.

---

## Authentication Model (Two Tokens)

```
Login  ──▶ access token (15 min, stateless JWT) + refresh token (7 days, random UUID, DB row)
             │
             ├─ Normal API call ──────────▶ Bearer access token
             ├─ Access expires ───────────▶ POST /auth/refresh {refreshToken} ──▶ new access token
             └─ User logs out ────────────▶ POST /auth/logout {refreshToken} ──▶ row deleted
```

Because the access token is stateless (signature + expiry only, never checked against the DB), it cannot be recalled instantly after logout; it remains valid until its 15-minute expiry. Revoking the refresh token cuts off the ability to mint new access tokens. This is the standard trade-off for stateless JWTs.

---

## Quick Start

1. **Create the database** in MySQL 8:
   ```sql
   CREATE DATABASE jobtrackr;
   ```
2. **Create `src/main/resources/application.properties`** (gitignored — never commit secrets). Use placeholders with your own values:
   ```properties
   spring.application.name=jobtrackr
   spring.datasource.url=jdbc:mysql://localhost:3306/jobtrackr
   spring.datasource.username=root
   spring.datasource.password=${MYSQL_PASSWORD}

   spring.jpa.hibernate.ddl-auto=update
   spring.jpa.show-sql=true
   spring.jpa.properties.hibernate.format_sql=true

   jwt.secret=<at-least-32-byte-secret>
   jwt.expiration=900000
   jwt.refresh-expiration=604800000
   ```
   `jwt.secret` must be at least 32 bytes for HS256. `ddl-auto=update` is for local development only.
3. **Set the `MYSQL_PASSWORD` environment variable** in your IntelliJ run configuration (Modify options → Environment variables), then run `JobtrackrApplication`.
4. Hibernate creates the `users` and `refresh_tokens` tables on startup. The app listens on `http://localhost:8080`.

### Try It

```bash
# Register
curl -X POST http://localhost:8080/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{"name":"Alex","email":"alex@example.com","password":"secret"}'

# Login → copy accessToken and refreshToken from the response
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alex@example.com","password":"secret"}'

# Protected request
curl http://localhost:8080/api/v1/users/1 \
  -H "Authorization: Bearer <accessToken>"

# Refresh and logout
curl -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" -d '{"refreshToken":"<refreshToken>"}'

curl -X POST http://localhost:8080/api/v1/auth/logout \
  -H "Content-Type: application/json" -d '{"refreshToken":"<refreshToken>"}'
```

To try the admin-only list endpoint, promote a user directly in MySQL: `UPDATE users SET role = 'ADMIN' WHERE id = 1;`

---

## Project Structure

```
src/main/java/com/jobtrackr/
├── controller/    UserController, AuthController, HelloController   # HTTP layer
├── service/       UserService, AuthService                          # business rules & decisions
├── repository/    UserRepository, RefreshTokenRepository            # Spring Data JPA
├── entity/        User, RefreshToken                                # JPA entities
├── config/        SecurityConfig, JwtService, JwtAuthenticationFilter, AppConfig
├── dto/           Request & response records (entities never sent to clients)
├── exception/     Custom exceptions + GlobalExceptionHandler
└── JobtrackrApplication.java
docs/              LEARNING-LOG.md · NOTES.md · ARCHITECTURE.md · PLAN.md
```

---

## Documentation

This repo doubles as a learning journal. The `docs/` folder holds the full detail behind every decision:

| Document | What you will find there |
|---|---|
| [docs/LEARNING-LOG.md](docs/LEARNING-LOG.md) | Day-by-day log: features built, concepts learned, mistakes and debugging lessons |
| [docs/NOTES.md](docs/NOTES.md) | Concept reference (HTTP, exceptions, JPA, JWT, security, authorization) + interview one-liners |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Big picture: package structure, request flows, API surface, exception matrix, DB schema |
| [docs/PLAN.md](docs/PLAN.md) | Master plan: phases, full feature checklist, module backlog, daily goals and reviews |

Start with [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the system design, [docs/PLAN.md](docs/PLAN.md) for where the project is heading, and [docs/NOTES.md](docs/NOTES.md) for concept deep dives.

---

## Roadmap

- [x] **P1 — Foundation**: setup, MySQL, layered architecture, validation, exceptions, GETs, timestamps
- [x] **P2 — JWT Authentication**: `JwtService`, login, security filter chain, 401 entry point
- [x] **P3 — Security Hardening**: ownership, roles, account management, refresh token + logout
- [ ] **P4 — Core Domain (in progress — design locked)**: `JobApplication` entity, CRUD with ownership, status state machine, filters
- [ ] **P5 — Quality**: Flyway migrations, pagination, unit + integration tests
- [ ] **P6 — Insights & Polish**: dashboard statistics, API docs, logging review

Full checklist and estimates: [docs/PLAN.md](docs/PLAN.md).

---

## Security Notes & Known Limitations

- Passwords are hashed with BCrypt; `application.properties` (DB credentials + JWT secret) is gitignored, with the DB password supplied via the `MYSQL_PASSWORD` environment variable.
- Login and refresh failures return a uniform message to avoid revealing whether an email or token exists.
- Logout is idempotent: an unknown or already-revoked refresh token still returns `200`, so the endpoint does not leak token validity.
- For job applications (P4), a missing or another user's application both return `404` — guessable sequential IDs must not reveal whether a record exists. Application ownership always comes from the JWT stamp, never from the request body.
- `deleteAccount` does not yet remove the deleted user's `refresh_tokens` rows; the "user exists" check in `/auth/refresh` acts as the safety net. Cleanup is planned.
- Refresh tokens are stored in plain form for learning purposes; a production system should hash them like passwords and rotate them on use.
