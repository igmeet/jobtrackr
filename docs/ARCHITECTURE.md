# JobTrackr — Architecture

> Living document — project structure aur request flow samajhne ke liye.
> Update hota rahega jab bhi naya layer/endpoint aaye. (Log/Notes alag hain — ye "big picture" hai.)

**Last updated:** 2026-12-15 (Day 06)

---

## 1. Tech Stack

| Layer | Tech | Version |
|---|---|---|
| Language | Java | 21 (LTS) |
| Framework | Spring Boot | 3.5.16 |
| Build tool | Maven | (Spring Initializr default) |
| Database | MySQL | local (`jobtrackr` DB) |
| DB client | DBeaver | — |
| IDE | IntelliJ IDEA | — |
| VCS | Git + GitHub | `igmeet/jobtrackr` (public) |

**Key dependencies:** Spring Web (REST), Spring Data JPA (Hibernate), Spring Security (sirf BCrypt abhi), MySQL Driver.

**Config:** `application.properties` **gitignored** — password `${MYSQL_PASSWORD}` env var se (IntelliJ run config).

---

## 2. Architecture Style

**Monolithic + Layered (3-layer)** — ek app, teen layers, har layer ka apna kaam:

```
Client
  │  HTTP (JSON)
  ▼
┌─────────────────────────────────────────────────────────┐
│  CONTROLLER  (UserController)                          │
│  • URL match karta hai  • @PathVariable read            │
│  • status decide (200/201)  • DTO return                │
│  • Business logic NAHI — sirf "post office"             │
├─────────────────────────────────────────────────────────┤
│  SERVICE  (UserService)                                │
│  • Business rules: validation, duplicate check          │
│  • Entity ↔ DTO conversion                              │
│  • Problems pe EXCEPTION throw (status decide nahi)     │
├─────────────────────────────────────────────────────────┤
│  REPOSITORY  (UserRepository extends JpaRepository)    │
│  • SQL/Hibernate ka kaam — hum sirf methods call karte  │
│  • findById / findAll / save / findByEmail              │
├─────────────────────────────────────────────────────────┤
│  DATABASE  (MySQL: users table)                        │
└─────────────────────────────────────────────────────────┘
```

**Rule of thumb:**
- Controller = post office (bhejna-dena)
- Service = dimag (decisions, errors)
- Repository = librarian (DB se data)

---

## 3. Package Structure

```
com.jobtrackr
├── controller/     UserController        → HTTP endpoints
├── service/        UserService           → business logic
├── repository/     UserRepository        → DB access (JpaRepository)
├── entity/         User                  → JPA entity ↔ users table
├── dto/            UserRequest, RegisterResponse, UserResponse, ErrorResponse, StatusResponse
├── exception/      ValidationException, DuplicateEmailException,
│                   NotFoundException, GlobalExceptionHandler
└── JobtrackrApplication.java             → @SpringBootApplication (entry point)
```

**DTO rule:** entity (passwordHash ke saath) **kabhi** client tak nahi jaati — hamesha DTO.

---

## 4. Request Flow

### ✅ Happy path (e.g. `GET /api/v1/users/1`)

```
Client ──GET /api/v1/users/1──▶ DispatcherServlet
                                   │ path match: @GetMapping("/api/v1/users/{id}")
                                   ▼
                              UserController.getUser(id=1)
                                   │ userService.getUserById(1)
                                   ▼
                              UserService
                                   │ userRepository.findById(1)
                                   ▼
                              UserRepository ──SQL──▶ MySQL users
                                   │
                                   │ User entity → (DTO conversion) → UserResponse
                                   ▼
                              ResponseEntity.status(200).body(dto)
                                   ▼
Client ◀── 200 + JSON ──────────────┘
```

### ❌ Error path (e.g. `GET /api/v1/users/999`)

```
Service throws NotFoundException("User not found")
        │  (baaki code skip — throw = turant exit)
        ▼
GlobalExceptionHandler (@RestControllerAdvice)
        │  @ExceptionHandler(NotFoundException.class)
        │  → most-specific match (catch-all se pehle)
        ▼
Client ◀── 404 + {"message": "User not found"}
```

---

## 5. Current API Surface

| # | Method | URL | Success | Errors |
|---|---|---|---|---|
| 1 | GET | `/api/v1/status` | 200 `StatusResponse` | — |
| 2 | POST | `/api/v1/users` | 201 `{"message":"User registered"}` | 400 validation · 409 duplicate |
| 3 | GET | `/api/v1/users/{id}` | 200 `UserResponse` | 404 not found |
| 4 | GET | `/api/v1/users` | 200 `[UserResponse...]` | — |

**Auth:** sabhi endpoints **permitAll** (JWT abhi nahi — pending).

---

## 6. Exception Matrix (GlobalExceptionHandler)

| Exception | Status | Message source |
|---|---|---|
| `ValidationException` | 400 | `ex.getMessage()` |
| `NotFoundException` | 404 | `ex.getMessage()` |
| `DuplicateEmailException` | 409 | `ex.getMessage()` |
| `DataIntegrityViolationException` | 409 | fixed (`"Email already registered!"`) |
| `Exception` (catch-all) | 500 | fixed (`"Something went wrong"`) + `log.error` server pe |

**Rule:** Service exceptions throw karta hai → advice decide karta hai status.
**Specificity:** exact type > parent type (isiliye 400/404/409 catch-all ko nahi khate).

---

## 7. Database — `users` table

```sql
CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(255),
  email         VARCHAR(255) UNIQUE,      -- UK constraint (Day 04)
  password_hash VARCHAR(255),             -- BCrypt — kabhi plain nahi
  created_at    DATETIME(6)               -- LocalDateTime (Day 06)
);
```

- `ddl-auto=update` — **dev only**: naye tables/columns banata hai, **existing column type/constraint alter NAHI karta** → (dev mein drop + recreate)
- Timestamps: `LocalDateTime.now()` service mein set hote hain

---

## 8. Build State (kahan khade hain)

```
✅ Done                    🔄 In progress / pending        📌 Roadmap
─────────────              ─────────────────────           ─────────
Status API                 JWT auth (real Security)        ShopFlow (proj 2)
Register + validation      Flyway migrations               LinkPulse (proj 3)
Exception layer (5)        Catch-all → 404 fix
GET by id + 404            Pagination (list)
GET list (findAll)
LocalDateTime + datetime(6)
```

**Pending changeset:** sab commit hai (`109c9c1`) — working tree clean.

---

## 9. Recipe: Naya Feature kaise add hota hai

```
1. Entity     → table ka naya column/feature (ya nayi entity)
2. Repository → jarurat pade to naya method (ya inherited suffice)
3. DTO        → client ko kya dikhana hai (request + response dono)
4. Service    → business logic + exception throw
5. Controller → URL + method + status
6. Exception  → naya problem type? → advice mein handler
7. Test       → success + error dono cases (Postman/curl)
8. Dry run    → small input se trace
```
