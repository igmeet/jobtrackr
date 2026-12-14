# JobTrackr Learning Log — Day-wise Tracker

> Rule: Topic tabhi ✅ jab main khud explain kar sakun aur independently apply kar sakun. Copy kiya = pending.

---

## Day 01 — Session Setup + Verification

**Date:** 2026-07-26 (session resume)

**Project state verified (read-only):**
- Path: `C:\Users\Asus\Spring-Projects\jobtrackr` (master instructions mein `JobTrackr-v2` likha tha — actual path ye hai)
- Spring Boot 3.5.16, Java 21, Maven — 5 dependencies only (JPA, Validation, Web, MySQL, Test)
- Main class: `DataSourceAutoConfiguration` abhi EXCLUDED hai (MySQL config pending) — temporary
- `HelloController`: GET `/api/v1/hello` ✅, GET `/api/v1/status` (Map-based) ✅
- `com.jobtrackr.dto` package abhi nahi bana — yahi pending task hai
- Progress tracker pehle se nahi tha — ye file wahi hai

**Topics covered so far (with status):**

| # | Topic | Status | Confident? |
|---|---|---|---|
| 1 | Client/server, HTTP methods, status codes | ✅ | Explain kar sakta hoon |
| 2 | IP, port, localhost, JSON | ✅ | Explain kar sakta hoon |
| 3 | Spring Boot startup, embedded Tomcat, main(), SpringApplication.run() | ✅ | Explain kar sakta hoon |
| 4 | @SpringBootApplication, @SpringBootConfiguration, @EnableAutoConfiguration, @ComponentScan | ✅ | Basic — depth baaki |
| 5 | application.properties | ✅ | Basic |
| 6 | @RestController, @GetMapping, controller request mapping | ✅ | Kar sakta hoon |
| 7 | String response, ResponseEntity, status + body | ✅ | Kar sakta hoon |
| 8 | Map/HashMap, put(), Jackson object→JSON | ✅ | Kar sakta hoon |
| 9 | Entity vs DTO (intro only) | ⚠️ | Concept introduce hua, practical nahi |
| 10 | Password hashing vs encryption | ✅ | Concept clear |
| 11 | Layered architecture (intro) | ⚠️ | Intro only |
| 12 | Java records (practical — StatusResponse) | ✅ | Khud banaya aur explain kiya |
| 13 | Map vs fixed response structure (compile-time contract) | ✅ | Explain kar sakta hoon |
| 14 | DTO package placement (why `com.jobtrackr.dto`) | ✅ | Basic clear |
| 15 | Full HTTP request→response dry run (Tomcat→DispatcherServlet→Jackson) | ✅ | Khud trace kiya |

**Session work done:**
- [x] `StatusResponse` record banaya (`com.jobtrackr.dto`) — student ne khud likha
- [x] Controller: Map → record replace kiya, unused imports hataye
- [x] Run + test: `{"status":"UP","application":"JobTrackr"}` exact match
- [x] Response headers check: `Content-Type: application/json`
- [x] Dry run: Q1–Q5 (startup→routing→heap object→Jackson→200+header)

**Implementation (actual code):**
```java
// dto/StatusResponse.java — pehla record DTO
public record StatusResponse(String status, String application) {}

// HelloController — Map ki jagah record (compile-time contract)
@GetMapping("/api/v1/status")
public ResponseEntity<StatusResponse> status() {
    StatusResponse response = new StatusResponse("UP", "JobTrackr");
    return ResponseEntity.status(200).body(response);
}
// Response: {"status":"UP","application":"JobTrackr"} + Content-Type: application/json
```

**Mistakes made & corrected (revision ke liye):**
1. Record ko "prefix before file name" samjha tha → actually keyword hai `class` jaisa; setter nahi bante (immutable)
2. "Compiler Map ke galat key pakad lega" → compiler sirf value type pakadta hai, keys (typo/missing/extra) nahi
3. Unused imports bhool gaye the → dead code, delete kiye
4. Request headers vs response headers mix up → Postman ka upar/neeche wala difference
5. "URL type karte hi port pe register" → actually app start pe Tomcat bind karta hai 8080 pe
6. Object ko endpoint/HTTP method ka idea samjha tha → object sirf data bag hai (separation of concerns)
7. "Tomcat ne JSON parse kiya" → Jackson ka kaam hai, Tomcat sirf delivery

**Pending / Next session objective:**
- [ ] DataSource exclusion hataana — MySQL configuration (next major topic)
- [ ] Pehla real feature: User registration API (requirement → design → student code)
- [ ] Notes mein records/DTO section finalize (abhi pending deep-dive nahi, basic done)

---

## Day 02 — MySQL Configuration

**Date:** 2026-12-07

**Topics learned:**
- [x] Auto-configuration failure mode — bina config ke `Failed to configure a DataSource` exception, app start nahi hoti
- [x] `application.properties` = Spring Boot ki default config location (url/username/password keys)
- [x] Exclusion hataya — DataSourceAutoConfiguration + unused import dono
- [x] HikariCP connection pool — startup pe `HikariPool-1 - Start completed`
- [x] Hibernate ne DB pehchana (`Database version: 8.0.36`), `EntityManagerFactory` initialized
- [x] JPA repository scanning (`Found 0 interfaces` — abhi koi repo nahi)
- [x] DBeaver se database create (`jobtrackr`), connection test
- [x] IntelliJ run config ka JDK mismatch fix (Java 27 → 21)

**Features completed:**
- [x] App ↔ MySQL live connection (proof: Hikari log + DB version 8.0.36)

**Implementation (actual code):**
```properties
# application.properties — MySQL config (file gitignored, Day 03 se)
spring.application.name=jobtrackr
spring.datasource.url=jdbc:mysql://localhost:3306/jobtrackr
spring.datasource.username=root
spring.datasource.password=${MYSQL_PASSWORD}   # env var — IntelliJ run config mein set
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql = true
```
- `DataSourceAutoConfiguration` ka exclusion HATAYA (pehle temporary tha) → auto-config ne Hikari banaya

**Bugs/debugging lessons:**
1. DBeaver "Connection to localhost lost" → MySQL service band thi → services.msc se start
2. IntelliJ run config alag JDK pick kar rahi thi (openjdk-27) → Project Structure + Edit Configurations dono mein 21 set kiya
3. Unused import `DataSourceAutoConfiguration` exclusion ke saath hatana bhool jata hai — hamesha saaf karo

**Warnings noted (abhi ignore, aage padhenge):**
- `spring.jpa.open-in-view` warning — transaction chapter mein

**Pending / Next session objective:**
- [ ] Status endpoint test confirm (agar pending ho)
- [ ] **PEHLA REAL FEATURE: User Registration API** — requirement → questions → design → student code
- [ ] Uske saath: User entity, repository, service layer ki shuruaat

---

## Day 03 — User Registration API + Exception Handling + GitHub

**Date:** 2026-12-09 to 2026-12-13 (multiple sessions)

**Features completed:**
- [x] **User Registration API** — POST /api/v1/full chain: Controller → Service → Repository → MySQL
- [x] Validation (3 fields, null-then-isBlank order, per-field messages)
- [x] Duplicate email prevention (service check; DB UNIQUE constraint still pending)
- [x] BCrypt password hashing (live: `$2a$10$...` in DB)
- [x] Spring Security added → filter chain unlocked (csrf disable + permitAll — temporary)
- [x] `@Configuration` + `@Bean` (BCryptPasswordEncoder bean — first manual bean)
- [x] **Exception layer:** ValidationException (400) + DuplicateEmailException (409) + GlobalExceptionHandler (@RestControllerAdvice) + ErrorResponse DTO
- [x] **GitHub:** git init, .gitignore (application.properties excluded), public repo `igmeet/jobtrackr`, gh CLI + delete_repo scope
- [x] MYSQL_PASSWORD env var (secrets out of git — 12-factor config)

**Implementation (actual code):**
```java
// config/SecurityConfig.java — Spring Security added then unlocked (temporary permitAll)
@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}

// config/AppConfig.java — PEHLA manual @Bean
@Bean
public BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

// entity/User.java (us din ka shape — String createdAt, hardcode date)
@Entity @Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;          // unique constraint Day 04 mein aaya
    private String passwordHash;
    private String createdAt;      // Day 06: LocalDateTime hua
    // no-arg ctor (Hibernate reflection) + full ctor + getters/setters
}

// repository/UserRepository.java — interface, body nahi chahiye
public interface UserRepository extends JpaRepository<User, Long> {
    User findByEmail(String email);   // derived query → SELECT ... WHERE email = ?
}

// service — register (core chain)
public RegisterResponse register(UserRequest request) {
    if (request.getName() == null || request.getName().isBlank())
        throw new ValidationException("Name field is missing");     // email/password same pattern
    User existing = userRepository.findByEmail(request.getEmail());
    if (existing != null)
        throw new DuplicateEmailException("Email already registered");
    String hashedPassword = encoder.encode(request.getPassword()); // BCrypt
    userRepository.save(new User(null, request.getName(), request.getEmail(), hashedPassword, "12/9/2026"));
    return new RegisterResponse("User registered");
}

// exception recipe — 2 classes same shape (unchecked = no throws chain)
public class ValidationException extends RuntimeException {
    public ValidationException(String message) { super(message); }
}

// GlobalExceptionHandler — pehle 2 handlers (@RestControllerAdvice)
@ExceptionHandler(ValidationException.class)      → 400 + ErrorResponse(ex.getMessage())
@ExceptionHandler(DuplicateEmailException.class) → 409 + ErrorResponse(ex.getMessage())
```

**Concepts understood (can explain independently):**
- Layered architecture live: controller = HTTP only, service = business logic, repository = DB
- Constructor injection (why not field injection — testing)
- Derived query (findByEmail → SELECT WHERE email=?)
- @GeneratedValue(IDENTITY) — INSERT mein id nahi jaati
- No-arg constructor (Hibernate reflection se object banata hai)
- Checked vs unchecked exceptions (RuntimeException — no throws chain)
- Type-based exception dispatch > string matching
- Why custom exceptions over generic IllegalArgumentException (generic = bugs hide)
- Exception flow: throw → skip remaining code → advice → 400/409 JSON- Git workflow: commit when feature complete + tested; secrets never in git

**Bugs/debugging lessons:**
1. `BCryptPasswordEncoder` bean not found → @Bean method needed (I wrongly assumed auto-config — error taught the concept)
2. Exceptions → 500 (no handler) → wrong status + hidden message → advice fixed both
3. NPE risk: `.isBlank()` before `== null` check → null check always first
4. `existing.getPasswordHash()` after null-check-guaranteed-null → use hashed variable instead
5. GitHub delete_repo scope missing → gh auth refresh (browser device flow — process must stay alive)

**Pending / Next session objective:**
- [ ] DB constraint: UNIQUE on email (service check + DB layer both — DDL mein abhi nahi)
- [ ] GlobalExceptionHandler: catch-all handler for unexpected exceptions (500 with clean body)
- [ ] GET endpoints (fetch user data)
- [ ] createdAt String → LocalDateTime
- [ ] Then: real Spring Security (JWT auth — replace permitAll)
- [ ] Flyway migrations (replace ddl-auto=update)

---

## Day 04 — DB Constraint (UNIQUE email) + Defensive Handler

**Date:** 2026-12-13

**Features completed:**
- [x] `@Column(unique = true)` on `User.email` — DB-level duplicate defense
- [x] Table drop + recreate (Hibernate nayi table pe constraint ke saath banata hai)
- [x] 3rd handler: `DataIntegrityViolationException` → 409 (race condition safety net)
- [x] Verified DDL: `UNIQUE KEY UK6dotkott... (email)`
- [x] Tests: fresh register → 201, duplicate → 409 — pass
- [x] Commit pushed: `f2fe4e0`

**Implementation (actual code):**
```java
// entity — DB-level defense (service check ke saath 2-layer)
@Column(unique = true)
private String email;

// advice — 3rd handler (race condition ka last line of defense)
@ExceptionHandler(DataIntegrityViolationException.class)
public ResponseEntity<ErrorResponse> handleDuplicateInsert() {
    // ex.getMessage() NAHI — raw message = MySQL internals leak
    return ResponseEntity.status(409).body(new ErrorResponse("Email already registered!"));
}

// DDL proof (SHOW CREATE TABLE users) — update mode ne nayi table pe constraint banaya:
// UNIQUE KEY UK6dotkott2kjsp8vw4d0m25fb7 (email)
```

**Concepts understood:**
- Race condition: do requests ek saath — SELECT dono ko NULL, dono INSERT → service check fails
- Two-layer defense: service check (friendly 409) + DB constraint (last line of defense)
- `ddl-auto=update` LIMITATION: existing table mein naya constraint SKIP (verified live) — nayi table pe banata hai
- Source of truth = code (manual ALTER invisible to other devs) → Flyway motivation clear
- Handler without exception parameter valid (jab message use na ho)
- Internals leak: raw DataIntegrityViolationException message = constraint name + SQL → fixed friendly message
- Defensive code: race condition manually test mushkil → integration tests ka kaam

**Bugs/debugging lessons:**
1. Constraint nahi bana restart ke baad → annotation + compile theek the → Hibernate update mode ki limitation (tool behavior, not code bug) → drop table + recreate se solve

**Pending / Next session objective:**
- [ ] Catch-all handler: unexpected exception → clean 500 JSON
- [ ] GET endpoints (fetch user data)
- [ ] createdAt String → LocalDateTime
- [ ] Then: JWT auth (real Spring Security config)
- [ ] Flyway migrations (replace ddl-auto=update)

---

## Day 05 — Catch-All Handler + GET Endpoint + 404

**Date:** 2026-12-14

**Features completed:**
- [x] Catch-all handler: `Exception.class` → clean 500 JSON + `log.error` (SLF4J) server-side stack trace
- [x] Logger: `org.slf4j.Logger` (NOT java.util.logging — auto-import trap)
- [x] Temporary bug test (`1/0`) → verified 500 client + trace server → bug removed
- [x] **GET /api/v1/users/{id}** — `@PathVariable`, `ResponseEntity<UserResponse>` status 200
- [x] `UserResponse` DTO (id, name, email, createdAt) — **passwordHash never exposed**
- [x] `NotFoundException` → 404 via advice (5th handler)
- [x] Tests: 200 (existing, no passwordHash in JSON) + 404 (missing id) — pass
- [x] Commits pushed: `dffcec7`, `072b503`

**Implementation (actual code):**
```java
// exception/NotFoundException.java — 3rd custom exception (same recipe)
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}

// dto/UserResponse.java — client ko sirf needed fields (createdAt abhi String tha)
public record UserResponse(Long id, String name, String email, String createdAt) {}

// service — getUserById (Optional + throw, null return NAHI)
public UserResponse getUserById(Long id) {
    Optional<User> result = userRepository.findById(id);     // JpaRepository inherited
    if (result.isEmpty()) {
        throw new NotFoundException("User not found");
    }
    User user = result.get();
    return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
}

// controller — pehla GET-by-id
@GetMapping("/api/v1/users/{id}")
public ResponseEntity<UserResponse> getUser(@PathVariable Long id) {
    UserResponse result = userService.getUserById(id);
    return ResponseEntity.status(200).body(result);
}

// advice — 4th + 5th handlers
@ExceptionHandler(Exception.class)           → 500 + fixed msg + log.error("Unexpected error in application", ex)
@ExceptionHandler(NotFoundException.class)   → 404 + ex.getMessage()
```

**Concepts understood:**
- Handler SPECIFICITY: exact type > parent type (ValidationException beats Exception.class; proof: 400 not 500)
- Catch-all purpose: consistent error contract for unexpected bugs
- Balance: fixed message client (security + UX) vs full stack trace server log (debug)
- SLF4J vs java.util.logging (auto-import trap); levels ERROR>WARN>INFO>DEBUG
- `Optional<T>`: isEmpty()/get() — forces null check, prevents NPE (NullPointerException concept)
- `findById` inherited from JpaRepository (returns Optional)
- Pattern vs actual URL: `/users/{id}` (code) vs `/users/3` (request)
- @PathVariable reads URL segment
- Production validation: custom exceptions + @RestControllerAdvice = industry standard (also mentioned RFC 7807 ProblemDetail for later)
- Full exception matrix: 400/404/409×2/500

**Bugs/debugging lessons:**
1. Wrong auto-import: `java.util.logging.Logger` instead of `org.slf4j.Logger` → compile error (incompatible types)
2. Test bug commented out instead of deleted → reviewed, cleaned in next commit
3. `ChangeSetPersister.NotFoundException` auto-imported (Hibernate internal) — classpath has many same-named classes; own class must exist BEFORE import

**Pending / Next session objective:**
- [ ] createdAt String → LocalDateTime (timestamp proper handling)
- [ ] List endpoint (GET all users) + maybe pagination intro
- [ ] JWT auth (real Spring Security — replace permitAll)
- [ ] Flyway migrations (replace ddl-auto=update)
- [ ] Unique email: race condition → integration tests (future testing chapter)

---

## Day 06 — LocalDateTime Migration + List Endpoint

**Date:** 2026-12-15 (session started 12-14 evening)

**Features completed:**
- [x] `createdAt` String → `LocalDateTime`: entity field + constructor + getter/setter, service `LocalDateTime.now()` (hardcode removed), DTO type change
- [x] Table drop + recreate → `created_at datetime(6)` confirmed via `SHOW CREATE TABLE`
- [x] **GET /api/v1/users** (list): `findAll()` + `ArrayList` loop + `List<UserResponse>` conversion in service
- [x] Tests: list → 200 + 3 users (no passwordHash), GET by id → 200 ISO timestamps, `ORDER BY created_at` → correct chronological order
- [x] Commit pushed: `109c9c1` (LocalDateTime + list endpoint, 4 files)

**Implementation (actual code):**
```java
// entity — type migration (constructor + getter/setter bhi change)
private LocalDateTime createdAt;                 // pehle String tha
import java.time.LocalDateTime;

// service — hardcode GAYAB, real clock
User user = new User(null, request.getName(), request.getEmail(), hashedPassword, LocalDateTime.now());

// service — naya method (findAll + loop conversion)
public List<UserResponse> getAllUser() {
    List<User> allUsers = userRepository.findAll();          // ENTITIES aati hain
    List<UserResponse> result = new ArrayList<>();           // DTO list khali
    for (User u : allUsers) {
        result.add(new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getCreatedAt()));
    }
    return result;
}

// controller — same path as POST, method alag (no conflict)
@GetMapping("/api/v1/users")
public ResponseEntity<List<UserResponse>> getAll() {
    List<UserResponse> result = userService.getAllUser();
    return ResponseEntity.status(200).body(result);
}

// dto — type change
public record UserResponse(Long id, String name, String email, LocalDateTime createdAt) {}

// DB proof: SHOW CREATE TABLE users → created_at datetime(6)  (drop + recreate ke baad)
```

**Concepts understood:**
- `LocalDateTime.now()` — real clock, no hardcoded dates
- String (lexicographic) vs datetime (chronological) comparison: `"12/14" < "12/9"` char-wise because `'1' < '9'` — strings don't understand dates
- `ddl-auto=update` does NOT alter existing column types (same limitation as constraints) → drop + recreate in dev
- Jackson serializes `LocalDateTime` as ISO-8601 (`2026-12-14T17:07:25.353674`) by default — zero config
- `findAll()` inherited from JpaRepository → returns `List<User>` (entities, NOT DTOs)
- Entity → DTO conversion in service via for-each loop (entity never leaks)
- Same path + different HTTP methods = NO conflict (Spring dispatches on path + method; REST standard)

**Bugs/debugging lessons:**
1. Wrong URL (`/api/v1/4` — `users` segment missing) → `NoResourceFoundException` → **catch-all converted it to 500** (should be 404 — known flaw, pending fix)
2. **Message forensics:** `"Email already registered!"` (with `!`) = DataIntegrityViolation handler; without `!` = DuplicateEmail handler — exact string identified WHICH handler fired
3. Old rows (`"12/9/2026"`) can't convert to LocalDateTime on read → conversion error translated to `DataIntegrityViolationException` → misleading 409 on GET
4. **Trust evidence, not assumptions:** student's client was innocent — verified independently with plain `curl` (I was wrong, student was right)
5. Dry run corrections: `findAll` returns entities (not UserResponse); for-each runs `size()` times (not `size()-1` — proof: all 3 users appeared in output)
6. Password plaintext wapas aa gaya tha (docs mismatch) → `${MYSQL_PASSWORD}` restored → app crash (placeholder error) → **first saved run config** banaya: Edit Configurations → Modify options → Environment variables → `MYSQL_PASSWORD=igmeet01` (abhi tak "Current File" mode se chalata tha)

**Pending / Next session objective:**
- [x] ~~Commit pending changeset~~ → done: `109c9c1`
- [ ] Catch-all swallows `NoResourceFoundException` → unknown URLs get 500 instead of 404
- [ ] JWT auth (real Spring Security — replace permitAll)
- [ ] Flyway migrations (replace ddl-auto=update)
- [ ] List endpoint pagination (when users grow)

---

## Overall 3-Project Roadmap

- [ ] **Project 1: JobTrackr** ← CURRENT (Foundation → Intermediate → Professional)
- [ ] Project 2: ShopFlow (transactions, ACID, locking, consistency)
- [ ] Project 3: LinkPulse (scale, caching, async, event-driven)

**Parallel tracks:** DSA (30–45 min) · CS Fundamentals / System Design (20–30 min)
