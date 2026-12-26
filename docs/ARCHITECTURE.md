# JobTrackr — Architecture

> Living document — project structure aur request flow samajhne ke liye.
> Update hota rahega jab bhi naya layer/endpoint aaye. (Log/Notes alag hain — ye "big picture" hai.)

**Last updated:** 2026-12-20 (Day 07)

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

**Key dependencies:** Spring Web (REST), Spring Data JPA (Hibernate), **Spring Security (JWT filter chain)**, MySQL Driver, **jjwt 0.12.7 ×3** (api = compile; impl + jackson = runtime).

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
├── controller/     UserController, AuthController, HelloController  → HTTP endpoints
├── service/        UserService, AuthService     → business logic
├── repository/     UserRepository               → DB access (JpaRepository)
├── entity/         User                         → JPA entity ↔ users table
├── config/         AppConfig (BCrypt bean),
│                   SecurityConfig (filter line + route rules),
│                   JwtService (token machine),
│                   JwtAuthenticationFilter (gatekeeper)  → infrastructure
├── dto/            UserRequest, RegisterResponse, UserResponse, ErrorResponse,
│                   StatusResponse, LoginRequest, LoginResponse
├── exception/      ValidationException, DuplicateEmailException, NotFoundException,
│                   GlobalExceptionHandler (7 handlers)
└── JobtrackrApplication.java                    → @SpringBootApplication (entry point)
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

### 🔐 Auth flow — Login (`POST /api/v1/auth/login`)

```
Client ──{email,password}──▶ AuthController.login
                                   │ authService.login(request)
                                   ▼
                            AuthService
                                   │ findByEmail → empty? → 401 "Invalid credentials!"
                                   │ passwordEncoder.matches(raw, hash) → false? → SAME 401
                                   │ dono pass ✓
                                   ▼
                            jwtService.generateToken(userId)  → "eyJ..."
                                   ▼
Client ◀── 200 + {"token":"eyJ..."} ──┘
```

### 🔐 Auth flow — Protected request (e.g. `GET /api/v1/users` with token)

```
Request (Authorization: Bearer eyJ...)
   ▼
Spring Security filter line (order −100)
   │  ... CORS → CSRF → session ...
   ├──▶ JwtAuthenticationFilter (addFilterBefore — STAMP pehle)
   │       header starts with "Bearer "? → substring(7) → parseUserId
   │       ├─ ok   → UsernamePasswordAuthenticationToken(userId,null,[])
   │       │         → SecurityContextHolder.setAuthentication (ThreadLocal box)
   │       └─ throw → catch + log.warn → NO stamp (anonymous)
   │       → filterChain.doFilter (hamesha)
   ▼
AuthorizationFilter — route rules (FIRST match wins):
   POST /users, POST /login → permitAll
   anything else → authenticated?
        ├─ stamp hai ✓ → CONTROLLER → 200 + list
        └─ stamp nahi ✗ → AuthenticationEntryPoint → 401 + {"message":"Unauthorized"}

GET /users/{id} (stamp = 6, URL = 5) — OWNERSHIP (Day 08):
   Controller: @AuthenticationPrincipal = 6 (stamp) + @PathVariable = 5 (URL)
      ▼
   Service: findById(5) → !currentUserId.equals(id) → 6≠5 → true
      ▼
   throw ForbiddenException → handler #8 → 403 + {"message":"Access denied..."}
   (own id → pass → 200; non-self → 403 pehle → existence chhupa, no enumeration)
```

**Layer rule:** filter sirf *stamp / no-stamp* decide karta hai; *status kaunsa* = SecurityConfig + entry point. **Ownership = SERVICE** (controller messenger, repository ko ownership pata hi nahi).

---

## 5. Current API Surface

| # | Method | URL | Success | Errors | Auth |
|---|---|---|---|---|---|
| 1 | GET | `/api/v1/status` | 200 `StatusResponse` | — | protected |
| 2 | POST | `/api/v1/users` | 201 `{"message":"User registered"}` | 400 validation · 409 duplicate | **public** |
| 3 | GET | `/api/v1/users/{id}` | 200 `UserResponse` | 404 not found (own) · **403 not yours** | protected + **ownership** |
| 4 | GET | `/api/v1/users` | 200 `[UserResponse...]` | 401 no/invalid token · **403 not admin** | protected + **ROLE (admin-only, Day 09)** |
| 5 | POST | `/api/v1/auth/login` | 200 `{"token":"eyJ..."}` | 400 missing fields · 401 `Invalid credentials!` | **public** |
| 6 | PUT | `/api/v1/users/{id}` | 200 `UserResponse` (updated) | 400 validation · 403 not yours · 404 · **409 email of another** | protected + ownership |
| 7 | PUT | `/api/v1/users/{id}/password` | 200 `{"message":"Password Changed..."}` | 400 missing fields · 403 not yours / wrong old · 404 | protected + ownership |
| 8 | DELETE | `/api/v1/users/{id}` | 200 `{"message":"User Deleted..."}` | 403 not yours · 404 | protected + ownership |

**Auth:** public = sirf woh jo identity banate hain (register/login). Baaki sab **JWT-protected** — `Authorization: Bearer <token>` header mandatory; missing/tampered/expired → 401. (Login as a public route = chicken-egg fix: token ke liye login chahiye.)
**Ownership (Day 08):** `/users/{id}` pe service check karta hai `!currentUserId.equals(id)` → `ForbiddenException` → **403**. Non-self id → 403 *existence check se pehle* → no enumeration leak.
**Roles (Day 09):** `GET /users` list = **ADMIN-only** — service mein fresh DB check (`"ADMIN".equals(role)`) → non-admin 403 `"Admins only"`. Token mein role kabhi nahi (identity-only rule); demote = turant effective. Purane users role=NULL → USER (least privilege: register defaults `"USER"`).
**Login validation (Day 09):** email/password null-blank → **400** *find/matches se pehle* (boundary rule — client typo pe 500 nahi).

---

## 6. Exception Matrix (GlobalExceptionHandler)

| Exception | Status | Message source |
|---|---|---|
| `ValidationException` | 400 | `ex.getMessage()` |
| `NotFoundException` | 404 | `ex.getMessage()` |
| `NoResourceFoundException` | 404 | `ex.getMessage()` (unknown URL) |
| `DuplicateEmailException` | 409 | `ex.getMessage()` |
| `DataIntegrityViolationException` | 409 | fixed (`"Email already registered!"`) |
| `ResponseStatusException` (login fail) | 401 | `ex.getReason()` (`"Invalid credentials!"`) |
| `ForbiddenException` (**Day 08**) | **403** | `ex.getMessage()` (`"Access denied..."`, `"Admins only"`) |
| `InvalidOldPasswordException` (**Day 09**) | **403** | `ex.getMessage()` (`"Old Password Is Incorrect"`) |
| `Exception` (catch-all) | 500 | fixed (`"Something went wrong"`) + `log.error` server pe |

**Rule:** Service exceptions throw karta hai → advice decide karta hai status. **9 handlers ab.**
**Specificity:** exact type > parent type (isiliye 400/404/409 catch-all ko nahi khate).
**Filter world alag:** JWT filter ki exception advice NAHI pahunchti — filter khud catch karta hai; unauthenticated pe response **entry point** likhta hai (401 + JSON).

---

## 7. Database — `users` table

```sql
CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(255),
  email         VARCHAR(255) UNIQUE,      -- UK constraint (Day 04)
  password_hash VARCHAR(255),             -- BCrypt — kabhi plain nahi
  created_at    DATETIME(6),              -- LocalDateTime (Day 06)
  role          VARCHAR(255)              -- 'ADMIN'/'USER' (Day 09) — purane rows NULL = USER
);
```

- `ddl-auto=update` — **dev only**: naye tables/columns banata hai, **existing column type/constraint alter NAHI karta** → (dev mein drop + recreate). Day 09 mein `role` column isne **khud add kiya** (restart pe) — purane users NULL.
- Timestamps: `LocalDateTime.now()` service mein set hote hain
- Admin seed (abhi manual): `UPDATE users SET role='ADMIN' WHERE id=4;` (baad mein: seed script / first-user-admin)
- Refresh token aane pe: nayi table `refresh_tokens` (module 4)

---

## 8. Build State (kahan khade hain)

```
✅ Done                    🔄 In progress / pending        📌 Roadmap
─────────────              ─────────────────────           ─────────
Status API                 Refresh token / logout          ShopFlow (proj 2)
Register + validation       Flyway migrations               LinkPulse (proj 3)
Exception layer (9)         Pagination (list)
GET by id + 404             Integration tests (MockMvc)
GET list (now admin-only)   Unit tests (MockMvc services)
LocalDateTime + datetime(6)
JWT: JwtService + login
JWT filter + SecurityConfig
401 entry point
Ownership (403)
Account mgmt: update/change-pwd/delete
Roles: column + admin-only list — ALL TESTED
```

**Pending changeset:** Day 09 ke 4 commits (`d292ba7` update, `c20ae33` change-pwd + login fix, `f269932` delete, `dd599f4` roles) code pe push ho chuke — is commit ke saath **docs ×4** ja rahi hain.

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
