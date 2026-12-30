# Java Backend Notes — JobTrackr

> Har concept: What → Why → Kahan use hota hai. Chhota aur practical. Copy nahi, samajh ke likha hua.

---

## 1. Spring Boot Startup Flow

- `main()` → `SpringApplication.run()` → Spring context banata hai → embedded Tomcat start hota hai port 8080 pe.
- `@SpringBootApplication` = 3 annotations ka shortcut:
  - `@SpringBootConfiguration` — "ye class Spring ki configuration hai" (bare `@Configuration` jaisa)
  - `@EnableAutoConfiguration` — dependencies dekh ke auto config classes ON karta hai (web starter mila → Tomcat + Jackson auto-config)
  - `@ComponentScan` — isi package aur uske neeche ke sab components (`@RestController`, `@Service`, etc.) ko scan karta hai. Isliye main class ka package = root package rakhte hain.
- `application.properties` = Spring Boot ki settings file. `spring.application.name=jobtrackr` sirf app ka naam hai.

## 2. REST Controller

- `@RestController` = `@Controller` + `@ResponseBody` — har method ka return value directly HTTP response body mein jaati hai (Jackson se JSON/ string bana ke).
- `@GetMapping("/api/v1/hello")` — GET request is path par aaye to ye method chale.
- URL versioning (`/api/v1/`) — real APIs mein badalte hain, isliye version prefix rakhte hain.

## 3. ResponseEntity

- Response ka **control** deta hai — status code + body dono hum decide karte hain.
- `ResponseEntity.status(200).body(x)` — 200 explicitly likhna optional hai (GET ke liye default wahi hai).
- Plain `return "Hello"` se sirf body jaati hai, status default rehta hai.

## 4. Map vs Fixed Response Structure

- `Map<String, String>` = **koi bhi key**, **koi bhi value** daal sakte ho. Compiler kuch nahi rokta — `put("status", 123)` chup-chaap chal jayega (agar type `String` na hoti to aur bhi bura).
- Fixed API contract chahiye — jo JSON bahar aana chahiye, sirf wahi aaye:
  - Missing key → JSON mein field gayab
  - Extra/wrong key → contract toot gaya
  - Typo (`"satatus"`) → compiler nahi pakdega
- **Rule:** Jiska structure compile-time pe fixed hai (API contract), uske liye Map nahi — type use karo.

## 5. Java Records ✅ (practical done)

- Syntax: `record StatusResponse(String status, String application) {}` — `class` jaisa **keyword**, file ka prefix nahi.
- Compiler khud banata hai: canonical constructor, getters (field-name wale — `status()`, `getStatus()` nahi), `equals`, `hashCode`, `toString`.
- **Immutable** — fields final, **koi setter nahi**. Isliye DTO ke liye perfect.
- Record = **compile-time pe structure fixed**. Map = runtime pe. API contract compile pe fix honi chahiye.
- Usage: `new StatusResponse("UP", "JobTrackr")` — sirf data, koi HTTP/endpoint idea object ko nahi (separation of concerns).

## 5A. Full Request→Response Dry Run (JobTrackr status API) ✅

```
Client (Postman/browser)
  → HTTP request localhost:8080/api/v1/status (GET)
  → Tomcat (port 8080 pe app-start pe bind hota hai, tab tak sunta hai)
  → Spring DispatcherServlet: @GetMapping value se method match
  → status(): new StatusResponse("UP","JobTrackr") → heap mein object (sirf 2 fields, bas)
  → Jackson (MappingJackson2HttpMessageConverter):
        object → JSON string + Content-Type: application/json header
  → ResponseEntity: status code 200 + body
  → Tomcat → Client
```

**Yaad rakh:** Tomcat = delivery boy (sirf request/response le bhej). Jackson = translator (object↔JSON). Spring = coordinator (kaun karega decide).

**Postman mein do alag cheezein:** Request Headers (client bhejta hai — Accept) vs Response Headers (server bhejta hai — Content-Type).

## 5B. MySQL Connection Setup ✅

**Problem:** starter-data-jpa + MySQL connector the, but config nahi — isliye pehle `DataSourceAutoConfiguration` exclude kiya (warna `Failed to configure a DataSource: 'url' attribute is not specified` → app start hi nahi hoti).

**Setup (jab real feature aaya):**
1. Database banao (DBeaver/Workbench): `CREATE DATABASE jobtrackr;`
2. `application.properties`:
   - `spring.datasource.url=jdbc:mysql://localhost:3306/jobtrackr`
   - `spring.datasource.username=root`
   - `spring.datasource.password=...`
   - Driver class ki zaroorat nahi — auto-detect (connector classpath pe hai)
3. Exclusion + unused import hatao → app restart

**Startup log se padhna:**
- `HikariPool-1 - Start completed` = **MySQL connection live** (Hikari = default connection pool — pehle se connections ready rakhta hai, har request pe naye nahi banata)
- `Database version: 8.0.36` = Hibernate ne server identify kiya
- `Found 0 JPA repository interfaces` = abhi koi repository nahi (normal)
- `Initialized JPA EntityManagerFactory` = JPA layer ready
- `spring.jpa.open-in-view` warning = abhi ignore (transactions chapter)

**Environment rule:** Run config = Java 21 (Temurin). IntelliJ default galat JDK de sakta hai — Project Structure + Edit Configurations dono check karo.

## 6. DTO (Entity vs DTO)

- **DTO** = Data Transfer Object — API ke bahar jaane/andar aane ke data ka **contract**.
- **Entity** = database table ka Java representation (JPA `@Entity`).
- DTO kyun alag: (a) API contract stable rakho, DB schema change se API na toote; (b) sensitive field (passwordHash!) leak na ho; (c) validation alag layer pe.
- Package rule: `com.jobtrackr.dto` — controller ke saath nahi, kyunki DTO layer-crossing objects hain (controller ↔ service dono use karte hain).

## 7. Password Hashing vs Encryption

- Encryption **reversible** (key se wapas mil sakta hai) — passwords ke liye galat.
- Hashing **one-way** — password nahi, uska fingerprint store karte hain. Login par phir se hash karke compare.
- (Implementation Spring Security ke saath — aage)

## 8. Layered Architecture (intro)

```
Controller → Service → Repository → Database
```
- Controller: HTTP/JSON + validation ka interface — DB ko chhune nahi
- Service: business rules (jaise "duplicate application allowed nahi")
- Repository: SQL/JPA queries
- (Abhi sirf Controller hai — layer tab aayegi jab pehli real feature baat hogi)

---

## 9. Exception Handling Layer ✅

**Flow:** `throw` in service → remaining code SKIPPED → Spring finds handler by TYPE → status + JSON body → client.

**Checked vs Unchecked:**
- Checked (`extends Exception`) — compiler FORCES `throws`/try-catch everywhere (chain reaction). For expected errors like file-not-found.
- Unchecked (`extends RuntimeException`) — no throws needed. For bugs (`NullPointerException`) + business situations.
- Our choice: `RuntimeException` — business exceptions, no throws pollution.

**Custom exceptions > generic:**
```java
ValidationException("Name field is missing")      → handler → 400
DuplicateEmailException("Email already registered") → handler → 409
```
- Dispatch by TYPE (compile-safe), NOT message string matching (fragile — message change breaks silently).
- Generic `IllegalArgumentException` catch = might catch Spring/Jackson internal bugs → shows as 400 → real bug hidden.

**@RestControllerAdvice** = central error desk for ALL controllers (no try-catch per controller):
```java
@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(ValidationException.class) → 400 + ErrorResponse
    @ExceptionHandler(DuplicateEmailException.class) → 409 + ErrorResponse
}
```

**Response rules:**
- Error body also JSON (consistent): `{"message": "..."}` via `ErrorResponse` record — not raw String (text/plain = inconsistent).
- Status code = whose fault: 4xx = client, 5xx = server. 500 for client mistake = false alarms in monitoring.

**Custom exception recipe:** `class X extends RuntimeException` + constructor with `super(message)`.

**Handler specificity (5-handler matrix in JobTrackr):**
| Exception | Status |
|---|---|
| ValidationException | 400 |
| NotFoundException | 404 |
| NoResourceFoundException | 404 (unknown URL — Day 06 fix) |
| DuplicateEmailException / DataIntegrityViolationException | 409 |
| ResponseStatusException (login fail) | 401 (Day 07) |
| Exception.class (catch-all) | 500 + server log |
- Spring picks **most specific match**: exact type > parent type (ValidationException beats Exception.class — else 400 kabhi aata hi nahi).
- Catch-all = consistent contract for unexpected bugs. Client gets fixed message (no internals leak), server gets full stack trace via `log.error("msg", ex)`.

**Logger (SLF4J):**
```java
import org.slf4j.Logger;              // NOT java.util.logging.Logger (auto-import trap!)
private static final Logger log = LoggerFactory.getLogger(ThisClass.class);
log.error("Something broke", ex);      // ex → stack trace in server log
```
- Levels: ERROR > WARN > INFO > DEBUG. Spring Boot startup logs isi se aati hain (Logback = implementation, built-in).

## 12. Optional + NPE ✅

- **NPE (NullPointerException):** null reference pe method/field access → crash. Java ka sabse common bug.
- **`Optional<T>`:** "ya to value hai, ya khaali" — null-check ko API level pe force karta hai:
```java
Optional<User> result = repo.findById(id);   // inherited from JpaRepository
if (result.isEmpty()) throw new NotFoundException("User not found");
User user = result.get();                     // pehle check, phir extract
```
- Return null (ambiguous: not-found ya bug?) = bad design → throw typed exception instead.

## 13. URL Pattern + @PathVariable ✅

- Code: `@GetMapping("/api/v1/users/{id}")` — `{id}` = placeholder (pattern)
- Request: `GET /api/v1/users/3` — actual value
- Method: `getUser(@PathVariable Long id)` — URL segment → parameter
- GET success = **200** (201 = only for CREATE)
- Response DTO (`UserResponse`): sirf client-needed fields — **passwordHash kabhi nahi** (hashed bhi credential hai)

## 14. LocalDateTime + datetime(6) ✅

- Timestamps **kabhi String mein nahi** — String = text compare, dates = chronology:
```
"12/14/2026" vs "12/9/2026"  →  position 3: '1' < '9'  →  Dec 14 pehle ❌ (lexicographic)
2026-12-14 vs 2026-12-09     →  datetime compare → Dec 9 pehle ✅
```
- Set at creation: `LocalDateTime.now()` (service mein — hardcode hatao)
- Entity field: `LocalDateTime createdAt` → Hibernate maps to MySQL `datetime(6)` automatically
- `ddl-auto=update` **existing column ka type alter NAHI karta** (constraints jaisa hi limitation) → dev mein drop + recreate
- JSON: Jackson default ISO-8601 → `"2026-12-14T17:07:25.353674"` (zero config)

## 15. findAll + List + Loop Conversion ✅

```java
List<User> all = userRepository.findAll();          // inherited — ENTITIES (passwordHash ke saath)
List<UserResponse> result = new ArrayList<>();      // empty DTO list
for (User u : all) {
    result.add(new UserResponse(u.getId(), ...));   // convert one by one
}
return result;                                       // controller ko DTOs milte hain
```
- `findAll()` → `List<User>` (**entity**, response nahi) — conversion service ka kaam
- for-each: har element **ek baar** = `size()` iterations (size()-1 nahi)
- Empty table → empty list → `[]` + 200 (exception nahi)

## 16. Same Path, Different Method ✅

```
POST /api/v1/users  →  register
GET  /api/v1/users  →  list
GET  /api/v1/users/{id}  →  get one
```
- Conflict **nahi** — Spring dispatches on **path + HTTP method** dono. REST standard: same resource, different operations.

**Two-layer duplicate defense (JobTrackr):**
1. Service check → friendly 409 (normal case)
2. DB `UNIQUE` constraint → rejects INSERT if race condition misses service check → `DataIntegrityViolationException` → 409 handler

**Rules for error handlers:**
- Never send raw exception message if it contains internals (SQL, constraint names, table structure) → fixed friendly message.
- `@ExceptionHandler` method ka exception parameter OPTIONAL hai — jab message use na ho, hata do.
- Race conditions manually test nahi hote → wo integration tests ka kaam.

**`ddl-auto` values + LIMITATION (verified live):**
| Value | Kaam |
|---|---|
| create | har start pe naya (data loss!) |
| create-drop | banao start pe, delete band pe |
| update | naye tables/columns ADD karo (existing ka data safe) |
| validate | sirf check karo match hai ya nahi |
| none | kuch mat karo |
- ⚠️ `update` **existing table mein naya CONSTRAINT nahi add karta** — sirf tables/columns. Nayi table pe constraints aate hain. Isliye real teams **Flyway** (migration files = source of truth) use karti hain.

## 10. Spring Beans (@Configuration + @Bean) ✅

- Third-party classes (BCryptPasswordEncoder) can't be annotated → define method that RETURNS the object:
```java
@Configuration  class AppConfig { @Bean BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); } }
```
- Startup pe method chalta hai → object container mein bean ban jata hai → constructor injection se milta hai.
- Error "required a bean of type X that could not be found" = kisi ne object maanga, koi banaya nahi.

## 11. Git/GitHub Workflow ✅

- Commit = checkpoint when feature complete + TESTED (not every save, not broken code).
- Push = upload checkpoint to GitHub.
- **Secrets NEVER in git:** `application.properties` gitignored; password = `${MYSQL_PASSWORD}` env var (IntelliJ run config).
- gh CLI: repo create/delete; `delete_repo` scope needs `gh auth refresh -s delete_repo` (browser device flow).

## 17. JWT (JSON Web Token) — jjwt 0.12.7 ✅

- **Stateless auth:** server beech mein kuch yaad nahi rakhta (session nahi) — har request apna proof (token) khud laati hai.
- **Anatomy:** `header.payload.signature` — teeno Base64Url, dots se alag.
  - header: `{"alg":"HS256"}` — verifier ko batata hai kaunsa algorithm use karna hai
  - payload = **claims**: `{"sub":"4","iat":...,"exp":...}` — sub = userId, iat/exp = timestamps
  - signature: `HMAC(header.payload, SECRET)` — **mohar/fingerprint** (JSON nahi, raw hash bytes → decode karke kuch khaas nahi milta)
- `exp − iat` = `jwt.expiration` (hamara: 86400000 ms = 24h) — verified live.
- **Generate:** `Jwts.builder().subject(...).issuedAt(...).expiration(...).signWith(key, Jwts.SIG.HS256).compact()`
- **Verify:** `Jwts.parser().verifyWith(key).build().parseSignedClaims(token)` → signature + expiry dono check → **galat pe throw** (catch caller ka kaam)
- **Secret:** HS256 ke liye ≥32 bytes (chhota → `WeakKeyException`); `@Value("${jwt.secret}")` se properties file mein (gitignored — code mein kabhi hardcode nahi)
- **`Key` vs `SecretKey`:** `Keys.hmacShaKeyFor()` `javax.crypto.SecretKey` return karta hai — jjwt ka `verifyWith` sirf `(SecretKey)` / `(PublicKey)` leta hai; parent type `java.security.Key` se **overload match hi nahi hota** (compile error ka asli wajah yahi thi).
- **Encoded ≠ encrypted:** payload koi bhi *parh* sakta hai (base64 = code, lock nahi), but *badal* nahi sakta — signature toot jayega.

## 18. Security Filter Chain + JwtAuthenticationFilter ✅

- Spring Security har request ko apni **filter line** se guzarta hai: CORS → CSRF → session → `UsernamePasswordAuthenticationFilter` → **AuthorizationFilter** (route rules yahan lagte hain). Ye line hi hamara `securityFilterChain` bean configure karti hai.
- **Filter world ≠ MVC world:** filter mein phenki exception kabhi `@RestControllerAdvice` tak nahi pahunchti → **filter khud catch kare**; status decide karne wali layer alag hai (filter = stamp ya no-stamp, SecurityConfig = 401).
- `OncePerRequestFilter` → sirf `doFilterInternal` override karna padta hai (baaki boilerplate base class). `filterChain.doFilter(req, res)` = **"meri baari khatir, request aage bhejo"** — bhool gaye to request wahin marr jayegi (koi response nahi → client hang).
- **Stamp (the trick):**
  ```java
  new UsernamePasswordAuthenticationToken(userId, null, List.of())   // principal, credentials=null, authorities=[]
  SecurityContextHolder.getContext().setAuthentication(auth)
  ```
  - credentials `null` — token ne identity already prove kar li; password kabhi saath nahi
  - authorities `[]` — roles abhi nahi (baad mein)
  - `SecurityContext` **ThreadLocal** hai → filter aur controller **same thread** → stamp wahan bhi dikhta hai
- Bad token → filter ke andar try/catch → `log.warn` → **no stamp** → request anonymous → route rules decide karenge.
- **Position matters:** `addFilterBefore(yourFilter, UsernamePasswordAuthenticationFilter.class)` — stamp tab tak ban jaye jab tak authorization checks na chalein. Plain `@Component` filter security line ke BAAD chalta (bahut late).

## 19. SecurityConfig Rules ✅

```java
.authorizeHttpRequests(auth -> auth
    .requestMatchers(HttpMethod.POST, "/api/v1/users").permitAll()
    .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
    .anyRequest().authenticated())
```
- **First-match-wins** (switch jaisa): `anyRequest()` SAB kuch match karta hai → **hamesha LAST**. Beech mein daala → baaki rules **dead code** (hamara live bug: login ki permitAll dead → login pe 401 = chicken-egg wapas).
- **permitAll (public)** = woh jo identity *banate* hain: register + login — token se *pehle* chahiye (chicken-egg: token ke liye login, login ke liye token nahi).
- `HttpMethod + path` matcher zaroori: `POST /users` (register, public) vs `GET /users` (list, protected) — **same path, different method**.
- **`SessionCreationPolicy.STATELESS`:** HTTP session kabhi nahi — warna form-login style server-side memory ban jati hai (JWT philosophy ka ulta).
- **CSRF off** = safe kyunki (a) koi cookie/session nahi → attacker ko "ride" karne ko kuch nahi, (b) token header mein aata hai (browser auto-send nahi karta).

## 20. 401 vs 403 + AuthenticationEntryPoint ✅

| Status | Kya kehta hai |
|---|---|
| **401 Unauthorized** | identity hi nahi hai / token invalid → *"authenticate karo pehle"* |
| **403 Forbidden** | identity hai, permission nahi → *"jaanta hoon kaun ho, andar nahi"* |

- Default entry point = **403 + empty body** (Spring ka default) → client ko kuch nahi milta.
- Custom: `.exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {...}))` → **401 + JSON** `{"message":"Unauthorized"}`.
- Raw response writing (filter/advice world): `res.setStatus(401)` + `res.setContentType("application/json")` + `res.getWriter().write(json)` — Jackson yahan nahi chalta (seedha string).
- **Lambda rule:** `(params) -> body` — method declaration (`void commence(...) -> {}`) DOBARA likhna nahi. Interface mein 1 method ho = functional interface = lambda direct chal sakta hai.
- Dono audiences alag: `getWriter().write` = **client** ke liye body, `log.warn` = **developer** ke liye console (ek line mein mix mat karo).

## 21. Authorization (Ownership) ✅

**Authentication vs Authorization (THE classic):**
- **Authentication (authn)** = WHO are you? → filter + token (Day 07) — proves identity
- **Authorization (authz)** = WHAT may you do? → permission checks (Day 08)
- Login ≠ permission: login sirf *identity* prove karta hai, *access* nahi
- Hamare app ke 2 authorization types:
  1. **Route-level** (SecurityConfig): `permitAll` vs `authenticated` — "kya logged-in hona zaroori hai"
  2. **Ownership** (service): "kya ye CHEEZ tumhari hai" — business rule → **SERVICE** layer (decision maker)

**@AuthenticationPrincipal:**
- Spring Security annotation → SecurityContext se principal padh ke controller param mein inject
- Kaam karta hai kyunki filter ne `UsernamePasswordAuthenticationToken(userId, ...)` mein principal = userId (Long) rakha tha
- `@PathVariable` jaisa — declare karo, Spring bhar deta hai (SecurityContext ThreadLocal → same thread → controller ko milta hai)

**Ownership compare = DONO values ALAG sources se:**
| Value | Source | Meaning |
|---|---|---|
| `id` (path) | client URL — **attacker-controlled** | "kya chahiye" (what you want) |
| `currentUserId` | stamp — **signature-protected** | "kaun ho" (who you really are) |
- Ownership = inka compare → mismatch → 403. Attacker URL mein kuch bhi likh sakta hai; **stamp fake nahi kar sakta** (signature).

**Token carries IDENTITY only** (`sub` + iat + exp) — **kabhi permissions nahi** → permission HAMARA code deta hai (service rules + roles aage). Bearer token = "who" not "what".

**401 vs 403 (final, both LIVE):**
- **401** = identity UNKNOWN (no/garbage token) → *"authenticate karo"* (entry point Day 07)
- **403** = identity KNOWN, permission DENIED (not your data / not your role) → `ForbiddenException` handler #8
- Status + message ek hi story sunao: "Unauthorized Credentials" jaisa 403 pe 401-language = confuse

**Layer roles (authorization):**
- Filter = stamp maker, **NOT judge** — kabhi 200/401/403 deta hi nahi; sirf stamp-or-skip + continue
- Controller = messenger (stamp padhta hai, dono id pass)
- Service = decision maker (ownership rule yahin)
- Repository = ownership ka idea hi nahi (pure SQL) → rule repository mein KABHI nahi

**Order decision:** `findById` → ownership → `isEmpty` (kept)
- Security: ownership `isEmpty` se pehle → non-self id hamesha 403 (even nonexistent) → **no enumeration leak** ("kya id 7 exist karti hai" pata nahi chalta)
- Cost: deny pe 1 extra DB query (Option A = ownership first to bachata) — hamare scale pe acceptable

**Java trap (REPEAT lesson):** `Long ==/!=` = REFERENCE compare, value nahi; cache sirf -128..127 → ids >127 pe chup-chaap bug (user apne hi profile pe 403) → **object types pe hamesha `.equals()`**

**Bug of the day:** condition ULTA (`if(currentUserId.equals(id)) throw`) = "agar ye TUMHARA data → forbidden" = authorization INVERSE (apna band, doosron ka khula) → rule: ***throw TAB jab resource tumhara NAHI ho*** → `!currentUserId.equals(id)`

**Signature change rule:** params badle → **caller + callee DONO** update ("cannot be applied to given types" = caller purane shape mein)

## 22. Account Management (update / change password / delete) ✅

**REST verbs (4 complete):** GET=read · POST=create · **PUT=update (full replace)** · **DELETE=delete**
- PUT = client poora naya state bhejta hai (PATCH = partial — abhi PUT)
- DELETE mein **body nahi** — sab path (`{id}`) mein

**Update profile:**
- `UserUpdateRequest(name, email)` record — **password kabhi nahi** (alag feature, dono kabhi mix nahi)
- Email uniqueness **self-exclusion:** `findByEmail` apna hi record la sakta → rule: `existing != null && !existing.getId().equals(currentUserId)` → sirf **doosron ka** email 409, apna same = OK
- Order: validation → ownership → 404 → 409 → apply+save

**Change password:**
- `BCryptPasswordEncoder.matches(rawPassword, hash)` = **verify** (salt hash ke andar hota hai, re-hash karke compare). `encode` = banata, `matches` = check. **Raw ko hash se kabhi direct string-compare mat karo.**
- Do password: old (verify) + new (encode) — old galat → **403** (identity hai, proof nahi; 401 = identity hi nahi — locked decision)
- Client ka ek typo = 500 na ho → **processing se pehle validate** (boundary rule)

**Delete account:**
- `@DeleteMapping` + `userRepository.delete(user)` (Spring Data inherited — repo mein extra code nahi)
- Ownership first → 404 (double-delete clean) → delete

**Stateless ka asli baat (bada lesson):**
- Password change / account delete → **purana JWT abhi bhi valid** (24h) — filter DB-blind hai (sirf signature+expiry)
- Token ≠ password. **Asli logout/revocation = module 4** (refresh token DB se delete)

## 23. Roles (ADMIN vs USER) ✅

**Authorization ke 3 dimensions:**
1. Login check (401) — SecurityConfig
2. Ownership (403) — "ye cheez tumhari?" — service
3. **Role (403)** — "tum kaunsi category ke ho?" — service ← naya

**Schema:** `role` column (default USER) · `ddl-auto=update` khud add karta hai · purane rows **NULL**

**Least privilege:** register pe hamesha `"USER"` — naya bande ko kam se kam power (promote tab tak nahi jab tak explicitly na karo). NULL = zero power (safe default).

**Design: Option A (fresh DB) vs Option B (token claim):**
| | A — DB se har request | B — token mein role |
|---|---|---|
| Fresh | ✅ demote turant | ❌ purana role 24h (stale) |
| Cost | 1 extra query | 0 |
- **A locked** — Day 08 rule: *token = identity only, never permissions* + extra query humare scale pe free

**Check order:** caller load → role check → **baad mein** `findAll` (deny pehle, poora table non-admin ke liye mat load)

**NULL-safe string compare:** `"ADMIN".equals(role)` — **literal aage** → NULL pe `false`, NPE nahi. Ulta (`role.equals(...)`) → NULL role = crash 500. (Same family: `null || isBlank` — null ko kabhi method tak mat pahunchne do.)

**MySQL CLI (basics):** `mysql -u root -p` (PATH broken ho toh full path `...\MySQL Server 8.0\bin\mysql.exe`) → `USE jobtrackr;` → queries → `exit`. Har statement `;`. Password typing pe dikhta nahi (normal). Admin seed: `UPDATE users SET role='ADMIN' WHERE id=4;`

## 24. Debugging: Stack Trace Reading ✅

**Symptom vs root cause:** 500 "Something went wrong" = catch-all ka **mask**; asli cheez console mein `log.error` ke saath.

**Top 3 lines padho (neeche-scroll mat karo pehle):**
```
java.lang.IllegalArgumentException: rawPassword cannot be null   ← exception + reason
    at BCryptPasswordEncoder.matches(...)                        ← kaunsi library
    at AuthService.login(AuthService.java:42)                   ← HAMARI line — yahi fix karo
```

**Live case:** client ne `"paswrod"` (typo) bheja → Jackson ne ignore kiya → `password=null` → `matches(null)` → BCrypt ne `IllegalArgumentException` phenka → catch-all 500. **Fix = validation boundary pe** (null/blank → 400) — `matches()` tak null na pahunche.

**Alag cheez — wrong URL:** unmatched path → route rules → entry point **401** (code bug NAHI — request controller tak gayi hi nahi). 401-route-issue vs 500-code-issue dono alag hain.

## 25. Two-Token Strategy: Refresh + Logout ✅

**Problem (ek hi token ka):** chhota rakho → baar-baar login; bada rakho → chori ka token der tak chalta hai; aur logout sirf client ka kaam tha (server ko pata hi nahi).

**Solution — 2 tokens:**

| | Access Token | Refresh Token |
|---|---|---|
| Life | **15 min** (`jwt.expiration=900000`) | **7 din** (`jwt.refresh-expiration=604800000`) |
| Kaam | har API request | sirf **naya access** banana |
| DB copy | **nahi** (stateless JWT) | **haan** (`refresh_tokens` table) |
| Value | signed JWT (`sub`+`iat`+`exp`) | random `UUID.randomUUID().toString()` |

- **Refresh JWT kyun nahi?** Uski validity DB decide karti hai (`findByToken` + `expiresAt`) — signature ki zaroorat nahi. Access self-contained hai (`exp` token ke andar), refresh = **DB batata hai**.
- **Production note:** refresh ko DB mein hash karke rakhte hain (password jaise) — yahan learning scope mein plain.
- **`Long userId` (plain), `@ManyToOne` nahi** — JPA relation P4 (JobApplication) mein aayegi; abhi module chhota rakha.

**Naye Java APIs:**
- `UUID.randomUUID().toString()` — unpredictable unique random string (import `java.util.UUID`)
- `@Value("${jwt.refresh-expiration}") Long x` — constructor param pe (field pe dobara mat lagana)
- `LocalDateTime.now().plus(Duration.ofMillis(x))` — **`plus()` immutable**: naya object return karta hai → **`LocalDateTime expiresAt = ...` assign zaroori**, warna no-op
- `expiresAt.isBefore(LocalDateTime.now())` — datetime compare (objects pe `<` nahi chalte)

**`POST /auth/refresh` (5 steps):** blank → 400 · `findByToken` null → 401 · expired → 401 · `userRepository.findById(getUserId()).isEmpty()` (ghost user) → 401 · else `jwtService.generateToken(getUserId())` → 200 `{accessToken}`.
- ⚠️ **`getId()` vs `getUserId()`:** `getId()` = refresh ROW ka PK (`1,2,3...`), `getUserId()` = asli user (`4`). Galat id = **identity hijack** (`sub=1` = doosra user!)
- **Anti-enumeration:** teeno 401 ka **same message** `"Invalid Refresh Token!"` — unknown / expired / deleted-user ka farak na batao
- **Chicken-egg (again):** `/auth/refresh` + `/auth/logout` = `permitAll` — jab access expire ho, tabhi ye chahiye

**`POST /auth/logout` — idempotent (Option B locked):**
- `RefreshRequest` **reuse** (same `{refreshToken}` shape), `LogoutResponse(String message)`
- blank → 400 · row mili → `refreshTokenRepository.delete(row)` · row na mili → **kuch nahi, 200** (already logged out)
- **A (401) vs B (200):** 401 ka matlab "proof do", par logout ko proof chahiye hi nahi — uska kaam = *ensure* karna ("token dead hai"), jo already true hai. **Refresh = produce (fail → 401) · Logout = ensure (already ensured → 200)**. A se attacker ko validity oracle milta hai (200 = real token tha)
- **Rule:** malformed request (blank) → 400, well-formed but unknown/dead token → 200 (logout) / 401 (refresh)
- **`userRepository` logout mein bilkul nahi** — delete hota hai **refresh token row**, user account nahi

**Stateless ka final lesson (OTP analogy):**
- Access = OTP: ek baar bheja → **wapas nahi bulaya ja sakta** → isliye 15 min
- Refresh = OTP banane ki power: server ke control mein → **logout pe maara**
- **Logout ke baad chor ka purana access token apni expiry (max 15 min) tak chalega** — filter DB-blind hai. Matlab logout = *instant kill* nahi, *maximum 15-min leak* (accepted stateless JWT trade-off)

**Spring Data trap:** `JpaRepository` se `delete(entity)` / `deleteById(id)` inherited hain — custom `void delete(Boolean)` likhna galat hai. Spring Data **method name se query banata hai** → aise method app startup par hi fail ho sakte hain. Aur `Optional.isEmpty()` = **`true` matlab row NAHI mili** — variable naam dhyan se rakho (`isPresent()` = existence).

## 26. JPA Relations + Enumerable-ID Ownership (P4 design) ✅

**Why `@ManyToOne` now (not plain `Long userId` like `refresh_tokens`):**
- One `User` → many `JobApplication` rows ("many" side holds the reference)
- Hibernate creates `user_id` **foreign key** → `users(id)` — DB itself guarantees owner exists
- Java side: `application.getUser().getName()` works (full object), not just a bare number
- `@JoinColumn(name = "user_id", nullable = false)` — fixes FK column name + **NOT NULL** constraint (every application must have an owner)
- Default fetch = **EAGER** (owner loaded with application) — fine now; `LAZY` is a later performance topic

**Owner source rule (anti-spoofing):**
- Owner comes **only from `@AuthenticationPrincipal` stamp** (`userRepository.findById(currentUserId)`)
- Request DTO has **no `userId` field** → attacker cannot submit `"userId": 6` to create/edit someone else's data

**403 vs 404 for ownership (per-resource decision):**
- User endpoints (Day 08): **403** — non-self id denied, consistent with "identity exists, permission denied"
- Application endpoints (Day 11): **404** — `application not found` for **both** missing row AND other user's row
- **Why:** application IDs (`1, 2, 3...`) are easily guessable → 403 would confirm *"ID exists, just not yours"* = existence oracle. Same response for both cases = **zero leak**
- List endpoint: `findByUserId(currentUserId)` — **`findAll()` never** (would leak every user's applications)

**Relation consequence to handle later:** deleting a `User` with existing applications is **blocked by the FK constraint** → needs cascade / cleanup / soft-delete decision. (Similar to `deleteAccount` not yet cleaning `refresh_tokens`.)

**Status field plan:** `String status` now (known type) → replaced by an **enum** in Module 6 (status state machine). Underlying DB column stays `VARCHAR`, so no table breakage.

## Interview One-Liners (collect karte jao)

- *Why DTO?* — API contract alag rakhna + entity se sensitive data leak rokna.
- *Hashing vs encryption?* — One-way vs reversible; password me hashing.
- *JWT vs session?* — Session: server yaad rakhta hai (state, scale mein shared store chahiye); JWT: server stateless, token khud proof — har request verify hoti hai.
- *401 vs 403?* — 401 = identity nahi (authenticate karo); 403 = identity hai, permission nahi.
- *Token mein password kyun nahi?* — Token localStorage mein ghanto tak rehta hai; usme credential rakhna = leak risk. Signature hi proof hai.
- *Tampered token?* — Payload badal diya → signature mismatch → verify throw karta hai → 401.
- *Filter aur Controller ke exceptions alag kyun?* — Filter MVC advice se pehle chalta hai; unka exception advice tak pahunchta hi nahi.
- *Why short-lived access + long-lived refresh?* — Access stateless (unrecallable) → chhota; refresh revocable (DB) → logout pe delete. Trade-off: max leak = access TTL.
- *Why is logout idempotent (200 on invalid token)?* — End state already achieved ("token dead"), so nothing failed; 401 would leak token validity to an attacker.
