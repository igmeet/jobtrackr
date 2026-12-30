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

## Day 07 — JWT Authentication (Login + Filter + Security Chain)

**Date:** 2026-12-17 to 2026-12-20 (multiple sessions)

**Features completed:**
- [x] jjwt 0.12.7 added — 3 artifacts (api = compile, impl + jackson = runtime); pom student ne khud edit kiya
- [x] **`JwtService`** (`@Component`, config package): `generateToken` / `parseUserId` / `getKey` — secret + expiry `@Value` se (properties gitignored)
- [x] **POST /api/v1/auth/login**: `LoginRequest`/`LoginResponse` DTOs → `AuthService.login()` → `AuthController`
- [x] Handler #7: `ResponseStatusException` → **401** (catch-all 500 ko rokne ke liye — specificity rule)
- [x] **`JwtAuthenticationFilter`**: Bearer header → `substring(7)` → `parseUserId` → stamp → `chain.doFilter` (hamesha); bad token → catch + `log.warn` + anonymous
- [x] **`SecurityConfig` update**: `addFilterBefore(UsernamePasswordAuthenticationFilter)` + `STATELESS` + route rules (POST register/login = permitAll, baaki = authenticated) + csrf disable
- [x] **`AuthenticationEntryPoint`**: default 403+empty ki jagah **401 + JSON body**
- [x] **Tests ALL PASS**: no token → 401+JSON · tampered → 401 + console `log.warn` ("JWT signature does not match") · valid token → 200+list · register → 201 · login → 200
- [x] Token dry run: header `{"alg":"HS256"}` · payload `{"sub":"5","iat":...,"exp":...}` · `exp − iat = 86400 = 24h` (= `jwt.expiration`) · tamper attempt live signature mismatch
- [x] Commits pushed: `db0b5cd` (login endpoint), `cc98cc6` (filter)

**Implementation (actual code):**
```java
// JwtService — token machine
public String generateToken(Long userId) {
    return Jwts.builder().subject(String.valueOf(userId)).issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + expiration))
            .signWith(getKey(), Jwts.SIG.HS256).compact();
}
public Long parseUserId(String token) {
    Claims claims = Jwts.parser().verifyWith(getKey()).build()
            .parseSignedClaims(token).getPayload();     // signature + expiry dono check, galat pe THROW
    return Long.parseLong(claims.getSubject());
}
private SecretKey getKey() {                            // SecretKey (java.security.Key NAHI)
    return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
}

// AuthService.login — ORDER rule: find → password check → THEN mint
if (optional.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials!");
User user = optional.get();
if (!passwordEncoder.matches(request.password(), user.getPasswordHash()))
    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials!");  // SAME msg — no enumeration
String token = jwtService.generateToken(user.getId());
return new LoginResponse(token);

// JwtAuthenticationFilter.doFilterInternal
String header = request.getHeader("Authorization");
if (header != null && header.startsWith("Bearer ")) {
    String token = header.substring(7);
    try {
        Long userId = jwtService.parseUserId(token);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userId, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);      // the STAMP
    } catch (Exception e) {
        log.warn("Invalid JWT rejected: {}", e.getMessage());            // filter khud catch karta hai
    }
}
filterChain.doFilter(request, response);                    // ALWAYS continue — warna request marr jayegi

// SecurityConfig — 4 pieces
http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
    .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
    .authorizeHttpRequests(auth -> auth
        .requestMatchers(HttpMethod.POST, "/api/v1/users").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
        .anyRequest().authenticated())                     // LAST — warna baaki rules dead code
    .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {
        res.setStatus(401);
        res.setContentType("application/json");
        res.getWriter().write("{\"message\":\"Unauthorized\"}");
    }))
    .csrf(csrf -> csrf.disable());                         // stateless + header token = CSRF ka koi target nahi
```

**Concepts understood (can explain independently):**
- Stateless auth: server kuch yaad nahi rakhta — token hi memory hai (session vs JWT)
- JWT anatomy: `header.payload.signature`, claims (`sub`/`iat`/`exp`), `exp − iat` = configured expiry
- Signature = HMAC(header.payload, secret) → ek char badlo → mismatch → throw (tamper proof, "mohar")
- **Filter world vs MVC world:** filter ke exceptions kabhi `@RestControllerAdvice` nahi pahunchte → filter khud catch kare; status ka decision layer alag (filter = stamp/no-stamp, SecurityConfig = 401)
- SecurityContext = ThreadLocal box → filter aur controller **same thread** → stamp neeche tak dikhta hai
- **First-match-wins** route rules: `anyRequest()` = switch ka `default` → hamesha LAST
- permitAll = woh jo identity *banate* hain (register/login) — chicken-egg fix
- 401 (identity nahi) vs 403 (identity hai, permission nahi); default entry point 403 deta hai → custom entry point se 401+JSON
- `STATELESS` + csrf off ka pairing (cookie na = CSRF target na)
- `@Value` config injection · `@Component` = IoC registration slip · `@Bean` method param injection
- Lambda = `(params) -> body` (method declaration nahi) — functional interface (1 method) pe direct

**Bugs/debugging lessons:**
1. **`signWith(Key, MacAlgorithm)` / `verifyWith(Key)` cannot resolve** → root cause: `getKey()` ka return type `java.security.Key` tha, jabki `hmacShaKeyFor` `SecretKey` return karta hai → hover-fixes (cast, single-arg) band-aid the → **root fix: return type `SecretKey`** (proof: `javap` se asli jar ka API nikala — guess nahi)
2. Wrong auto-import TRAP again ×2: `javax.naming.AuthenticationException` (JNDI — security se zero relation) + (pehle) `java.util.logging.Logger` → classpath mein bahut same-name classes hain; package check karo
3. `anyRequest().authenticated()` beech mein daala → first-match-wins → login ki permitAll rule DEAD → login pe 401 (silent runtime bug — compile + start dono theek)
4. `"api/v1/auth/login"` mein leading `/` bhula → pattern match hi nahi → login protected (chicken-egg wapas)
5. Rewrite ke beech `return http.build()` aur `.csrf(disable)` gayab → compile error / POSTs pe 403
6. Lambda mein `void commence(...) -> {}` likha (interface ka method HEADER dobara) → syntax error
7. `log.warn(...)` (void) ko `write()` ka argument banaya → compile error — do alag audiences: body = client ke liye, log = developer ke liye
8. Token ka sirf signature part paste kiya → "opaque random string" laga → pura token + decode se clear: valid JWT tha (`sub=5`)

**Pending / Next session objective:**
- [x] ~~Catch-all swallows NoResourceFoundException~~ → done (6th handler → 404; login commit mein sweep hua)
- [ ] **Authorization (ownership):** abhi KOI bhi logged-in user SAARI users list dekh sakta hai → "user apna hi data dekhe" rules (authentication vs authorization — next big concept)
- [ ] Flyway migrations (replace ddl-auto=update)
- [ ] List endpoint pagination
- [ ] Integration tests (MockMvc) — race condition + security paths

---

## Day 08 — Authorization (Ownership) + Master PLAN

**Date:** 2026-12-20 to 2026-12-21

**Features completed:**
- [x] **PLAN.md** (4th doc) — master plan: 7-phase timeline (Dec 07 → ~Jan 24 2027), full functionality checklist A→F (~35 items), module backlog (12 modules), daily timeline template + EOD review
- [x] **Authorization (ownership)** — module 1 of P3:
  - `@AuthenticationPrincipal Long currentUserId` in controller (stamp read)
  - Service ownership rule: `if (!currentUserId.equals(id)) throw ForbiddenException`
  - **`ForbiddenException`** (exception class) + **handler #8** → 403 + JSON
  - Message: `"Access denied -> You only can access your data"`
- [x] Tests ALL PASS: own data (`/users/6` as robin) → **200** · other's (`/users/5`) → **403** · no token → **401** (regression)
- [x] Design decision: **B1** — list endpoint stays authenticated; list-restriction comes with **roles (admin)** in P3 module 3
- [x] Design decision: check order kept = `findById` → ownership → `isEmpty` (security ✅ no enumeration leak — non-self always 403; cost = 1 minor extra query on deny, acceptable)
- [x] Flow check (§12): student explained → 4-blank exercise exposed 2 gaps → corrected

**Implementation (actual code):**
```java
// controller — read the stamp (Spring injects principal from SecurityContext)
@GetMapping("/api/v1/users/{id}")
public ResponseEntity<UserResponse> getUser(@PathVariable Long id,
                                            @AuthenticationPrincipal Long currentUserId) {
    return ResponseEntity.status(200).body(userService.getUserById(id, currentUserId));
}

// service — ownership rule (ORDER: findById → ownership → isEmpty)
if (!currentUserId.equals(id)) {
    throw new ForbiddenException("Access denied -> You only can access your data");
}

// exception — recipe same as NotFoundException
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}

// advice — handler #8 (specificity: ForbiddenException beats catch-all, else 500)
@ExceptionHandler(ForbiddenException.class) → 403 + ErrorResponse(ex.getMessage())
```

**Concepts understood:**
- **Authentication vs Authorization:** authn = WHO are you (filter + token — done Day 07) · authz = WHAT may you do (missing → Day 08 added)
- **Two kinds of authorization:** route-level (`permitAll` vs `authenticated` — SecurityConfig) vs **ownership** (business rule — SERVICE, decision layer)
- Layer roles: controller = **messenger** (reads stamp, passes id) · service = **decision maker** · repository = ownership ka idea hi nahi (sirf SQL) · filter = stamp maker, judge NAHI (filter kabhi 200/401/403 deta nahi)
- **Two sources of the compared values:** `id` = client-controlled URL ("kya chahiye") vs `currentUserId` = signature-protected stamp ("kaun ho") — ownership = inka compare
- Token carries **identity only** (`sub`+times), **never permissions** → permission hamara code deta hai (service rules + roles)
- `@AuthenticationPrincipal` = `@PathVariable` jaisa but SecurityContext se — works kyunki filter ne `UsernamePasswordAuthenticationToken(userId, ...)` mein principal = userId rakha tha
- 401 (identity nahi) vs 403 (identity hai, permission nahi) — LIVE dono use ho gaye

**Bugs/debugging lessons:**
1. **Condition ULTA likha** (`if(currentUserId.equals(id)) throw`) → apna data 403, doosron ka 200 — *authorization inverted, sabse classic authz bug* → fix: `!` — **rule: condition padho "throw TAB hona chahiye jab resource tumhara NAHI ho"**
2. **REPEAT: `Long != Long` reference comparison** (pehle bhi warn tha) — fix `.equals()` — ids >127 pe chup-chaap bug (user apne hi profile pe 403 khata)
3. Message `"Unauthorized Credentials"` — 401-language on a 403 + irrelevant "credentials" → `"Access denied..."` (status aur message ek hi story sunao)
4. Flow-check gaps: (a) "filter allows with 200" → filter sirf stamp/skip + continue deta hai; (b) "no token → 403" → 401 hai; (c) values ke source ulte samjhe the (URL vs stamp)
5. Compile error chain: service 2-arg call + 1-arg signature = "cannot be applied to given types" — signature change = caller + callee DONO

**Pending / Next session objective:**
- [ ] **P3 module 2: Account management** — update profile, change password (old password verify!), delete own account
- [ ] P3 module 3: Roles (admin vs user) → list endpoint admin-only (B1 decision trigger)
- [ ] P3 module 4: refresh token / logout
- [ ] Phir P4: JobApplication (the actual product)

---

## Day 09 — Account Management + Roles (P3 Modules 2 & 3)

**Date:** 2026-12-25 → 2026-12-26

**Features completed:**
- [x] **Update Profile** — `PUT /api/v1/users/{id}` (`d292ba7`):
  - `UserUpdateRequest` record (name + email — **password kabhi nahi**)
  - Service 5 checks: validation (400) → ownership (403) → exists (404) → email owned by OTHER (409) → apply + save + return
  - Email self-exclusion rule: `existing != null && !existing.getId().equals(currentUserId)` — apna email same = OK, doosron ka = 409
  - Design: URL = `/users/{id}` (Option A — ownership pattern reuse) NOT `/me`
  - Tests: 200 update (DB row proof meetk2) · 403 other's id · 409 other's email · 400 blank · 401 no token
- [x] **Change Password** — `PUT /api/v1/users/{id}/password` (`c20ae33`):
  - `ChangePasswordRequest(oldPassword, newPassword)` + `ChangePasswordResponse` records
  - **New API: `BCryptPasswordEncoder.matches(raw, hash)`** — verify (salt hash ke andar); raw ko hash se kabhi string-compare nahi
  - Wrong old password → **403** (locked: identity hai, proof nahi — 401 = identity hi nahi)
  - `InvalidOldPasswordException` + **handler #9** → 403
  - Tests: 200 change · 403 wrong old · 400 blanks (alag messages) · 403 other's id · 401 no token · **login new → 200, old → 401**
- [x] **Login validation fix** (500 → 400): stack trace root cause = `"paswrod"` typo → `password=null` → BCrypt `IllegalArgumentException: rawPassword cannot be null` → catch-all 500. Fix: email/password null-blank checks **find/matches se PEHLE** (boundary rule)
- [x] **Delete Account** — `DELETE /api/v1/users/{id}` (`f269932`):
  - `@DeleteMapping` (4th REST verb), no body, `DeleteUserResponse`
  - Service: ownership (403) → exists (404) → `userRepository.delete(user)` (inherited) → 200
  - Check-question proof: **delete ke baad purana token → filter PASS (DB-blind, signature valid) → service → 404** (not 401!)
  - Tests: 200 · 403 · 401 · 404 double-delete · 404 old-token GET · 401 login (user gayab)
- [x] **Roles (ADMIN vs USER)** — P3 Module 3 (`dd599f4`):
  - Authorization ka **teesra dimension**: login check (401) / ownership (403) / **role (403)**
  - `role` column (ddl-auto=update ne khud add ki) · purane users NULL · register defaults **`"USER"`** (least privilege)
  - Admin banaya **manual SQL** se: `UPDATE users SET role='ADMIN' WHERE id=4` (MySQL CLI sikha — full-path exe, `USE`, `;`, invisible password)
  - **Design locked: Option A (fresh DB check in service)** vs Option B (token claim) — Day 08 rule *"token = identity only"* + demote = turant effective; 1 extra query acceptable
  - `getAllUser(currentUserId)`: caller load → `"ADMIN".equals(role)` (literal-first, NULL-safe) → findAll
  - Tests: 403 robin (USER) · 200 meet (ADMIN) + list · 401 · 200 own-profile regression → **B1 decision LIVE**

**Concepts understood:**
- **Record accessors:** `request.name()` — NOT `getName()` (records mein get-prefix nahi) — wapas class likhne ki zaroorat nahi thi
- **`matches(raw, hash)`** = BCrypt verify; `encode` = one-way banata
- **Stateless token = password change/delete se NAHI marta** (24h tak valid) — asli revocation = module 4 (refresh/logout)
- **Stack trace reading:** top 3 lines = exception class + message + hamari frame; symptom (500) vs root cause (null password)
- **Boundary rule:** garbage input ko processing se PEHLE roko — `matches()` null na dekhe
- **3rd authz dimension (role)** = "tum kaunsi category ke ho" — ownership se alag ("ye cheez tumhari")
- **Option A vs B trade-off:** fresh DB (accurate, extra query) vs token claim (zero query, stale 24h) — Day 08 ka rule decide karta hai
- **Literal-first equals:** `"ADMIN".equals(role)` — NULL role pe false, NPE nahi (wahi null-first family: `null || isBlank`)
- **MySQL CLI basics:** `mysql -u root -p` (full path), `USE db;`, `SELECT/UPDATE`, `;` mandatory, password invisible while typing

**Bugs/debugging lessons:**
1. **Copy-paste bug:** controller mein `getUserById` reh gaya update ke jagah → 200 but **silently wrong** (update dead) — fix: service call ka naam check
2. **Record→class detour:** `getName()` record pe compile-error → class bana diya → wapas record + `name()` (concept tha missing, solution galat tha)
3. **Role check gayab** Optional-fix karte waqt (block delete) → feature dead — IDE "unused variable" = signal
4. **Meri galti (mentor):** student ke sahi code ko galat "placement mistake" bola — student ne catch kiya → **dhyaan se padhna** (feedback: detail mein, plain English, medium length)
5. Wrong URL → entry point 401 (route rules) ≠ code bug; 500 stack trace = asli code issue

**Student feedback (style):** explanations detail mein + plain English + **medium length** (na code-words, na bahut bada)

**Pending / Next session objective:**
- [ ] **P3 Module 4: Refresh token + logout** — story suni (2-token strategy, refresh table, logout = refresh delete); ab code
- [ ] Phir P4: JobApplication (the actual product — biggest gap)
- [ ] Backlog: Flyway · pagination · unit/integration tests

---

## Day 10 — Refresh Token + Logout (P3 Module 4, P3 COMPLETE)

**Date:** 2026-12-27 → 2026-12-29

**Features completed:**
- [x] **Config:** access TTL `24h → 15 min` (`jwt.expiration=900000`), refresh TTL `7 din` (`jwt.refresh-expiration=604800000`) — gitignored properties
- [x] **`RefreshToken` entity + `RefreshTokenRepository`** (`8a51087`): `refresh_tokens` table (`token` unique, `userId`, `expiresAt`) + `findByToken`
- [x] **Login returns BOTH tokens** (`LoginResponse(accessToken, refreshToken)`): JWT access + random `UUID.randomUUID()` refresh, DB row save with `expiresAt = now + Duration.ofMillis(refreshExpiration)` (after password check)
- [x] **`POST /api/v1/auth/refresh`** (`RefreshRequest`/`RefreshResponse`): 5 steps — blank → 400 · row missing → 401 · `isBefore(now)` expired → 401 · `userRepository.findById(...).isEmpty()` ghost user → 401 · else `generateToken(getUserId())` → 200 new access. All 401s **same message** `"Invalid Refresh Token!"` (anti-enumeration). Route `permitAll`.
- [x] **`POST /api/v1/auth/logout`**: reuse `RefreshRequest` + `LogoutResponse(String message)` · blank → 400 · `findByToken` → `refreshTokenRepository.delete(row)` if present · missing row → **no action, still 200** (**Option B locked: idempotent logout**). Route `permitAll`.
- [x] **Tests ALL PASS:** login dono keys + DB row (+7 din exact) · refresh no-header → 200 · new access → `GET /users/4` = meet (`sub=4`) · blank → 400 · fake → 401 · deleted-user → 401 · 10-sec expiry trick → 401 (config reverted) · logout → 200 → same refresh `/refresh` → 401 (chain broken) · fake/double logout → 200 · blank → 400 · DB row gone · login/refresh regression
- [x] Flow check (§12): student explained logout → `/refresh` 401 + old access 15-min survival correctly (one wording precision: validation checks *presence*, not *correctness*)
- [x] Commit pushed: `8a51087` (refresh part 1, 9 files); logout + docs in final P3 commit

**Concepts understood:**
- **2-token strategy:** access = chhota (15 min, stateless, har request) · refresh = bada (7 din, DB copy, sirf naya access banane ke liye)
- **Refresh = random UUID, JWT nahi** — validity DB batati hai (row + `expiresAt`), signature ki zaroorat nahi
- **Stateless access vs revocable refresh (OTP analogy):** access = bhej diya toh wapas nahi bulaya ja sakta → isliye chhota; refresh = server ke control mein → logout pe delete. **Logout = instant kill nahi, max 15-min leak** (industry trade-off)
- **Chicken-egg route rule:** `/auth/refresh` + `/auth/logout` **permitAll** — access expire ho chuka ho tabhi ye chahiye; refresh token khud credential hai
- **Logout idempotency (A vs B):** B locked → desired end state ("token dead") already true → 200; 401 ka matlab "proof chahiye tha", par logout ko proof chahiye hi nahi. **Refresh = produce karna (fail → 401) · Logout = ensure karna (already ensured → 200)**. Bonus: A = validity oracle for attacker
- **Malformed vs invalid:** blank body → 400 (malformed) · well-formed unknown/dead token → 200 (logout) ya 401 (refresh)
- **`LocalDateTime.plus()` immutable** — naya object return karta hai, assign na karo toh line no-op
- **`isBefore()`** datetime compare ke liye (objects pe `<` nahi)
- **Role of `userRepository` in logout: zero** — token khud credential hai, usi row ko marte hain

**Bugs/debugging lessons:**
1. **Expiry line no-op:** `LocalDateTime.now().plus(...)` bina assign → `expiresAt` calculate hi nahi hua → `LocalDateTime expiresAt = ...` se fix
2. **UUID password verify se pehle** ban raha tha → credentials tab banao jab auth pass ho
3. **`@Value` do jagah** (field + constructor param) → sirf constructor param rakho (final field + field injection risky)
4. **CRITICAL identity bug:** `generateToken(refreshToken.getId())` = **refresh ROW ka PK** → `sub=1` = sanji ban jayega! Fix: `getUserId()`. Proof test: new access se `GET /users/4` = meet
5. **Meaningless check:** `!refreshToken.getId().equals(refreshToken.getUserId())` (row PK vs user id) → hamesha 401; sahi check = `userRepository.findById(getUserId()).isEmpty()`
6. **Anti-enumeration message mismatch:** `"Invalid Refresh Token!"` vs `"Invalid Refresh Token & User not exist!"` → teeno 401 same message (student ne khud fix kiya)
7. **Logout ne USER delete karne ki koshish ki:** `userRepository.delete(true)` + `UserRepository` mein `void delete(Boolean userRowExist)` custom method → (a) logout ka target **refresh token row** hai, user account nahi; (b) `JpaRepository` se `delete(entity)`/`deleteById(Long)` pehle se milte hain — derived-query method name `delete(Boolean)` valid nahi (startup crash risk); (c) `Boolean userRowExist = findById(...).isEmpty()` = **ulta matlab** (`isEmpty()` true = row NAHI mili), isliye normal logout pe block chalta hi nahi → refresh zinda rehta. Fix: sirf `refreshTokenRepository.delete(refreshToken)` when row != null, koi `userRepository` call nahi
8. **Design B violate hua:** logout pe missing row → 401 tha; locked B ke hisaab se 200 + no-op

**Pending / Next session objective:**
- [x] **P3 COMPLETE** — authn, ownership, roles, account mgmt, 2-token lifetime sab live & tested
- [ ] **P4: JobApplication** — entity + repo + DTOs + CRUD + ownership + status state machine (the actual product)
- [ ] Backlog: Flyway · pagination · unit/integration tests

---

## Day 11 — P4 Start: JobApplication Design (IN PROGRESS)

**Date:** 2026-12-30

**Done so far:**
- [x] Project state verified: HEAD `c54080a` (P3 + README pushed), only whitespace diff in `AuthController.java`
- [x] Step 1 Requirement: job seeker tracking applications — fields (`company`, `role`, `jobUrl`, `location`, `status`, `notes`, `appliedAt`, `updatedAt`, owner) + CRUD/status scenarios
- [x] Step 2/3 Learn: **`@ManyToOne`** (many applications → one user), **`@JoinColumn(name="user_id", nullable=false)`** (FK + NOT NULL), EAGER default noted for later LAZY discussion, `String status` now → enum in Module 6 (VARCHAR column stays intact)
- [x] **Design locked: Option B = `404 Not Found`** for `GET/PUT/DELETE /applications/{id}` when row missing OR owned by another user (same response → no existence leak via guessable sequential IDs). Deliberate per-resource difference from User endpoints (403).

**Pending (next step):**
- [ ] `entity/JobApplication.java` (student writes — Step 4, recipe = User/RefreshToken + `@ManyToOne User user`)
- [ ] `JobApplicationRepository` (`findByUserId`) → DTOs → service (404 ownership) → controller → tests
- [ ] Later: status state machine + filters + FK/user-delete handling

**Note:** *owner aayega sirf `@AuthenticationPrincipal` stamp se — client body se `userId` kabhi nahi (spoofing impossible). List = `findByUserId(currentUserId)`, `findAll()` kabhi nahi.*

---

## Overall 3-Project Roadmap

- [ ] **Project 1: JobTrackr** ← CURRENT (Foundation → Intermediate → Professional)
- [ ] Project 2: ShopFlow (transactions, ACID, locking, consistency)
- [ ] Project 3: LinkPulse (scale, caching, async, event-driven)

**Parallel tracks:** DSA (30–45 min) · CS Fundamentals / System Design (20–30 min)
