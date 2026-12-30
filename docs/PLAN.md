# JobTrackr — Master Plan & Daily Tracker

> **Rule:** roz subah ye file kholo → aaj ke goals tick karo → raat ko EOD review.
> LEARNING-LOG = *kya seekha* (past) · **ye file = *kya karna hai* (future)** · NOTES/ARCHITECTURE = reference.
>
> **Capacity:** 5–6 hrs/day · **Max 3 goals/day** · pending = agle din roll over · session-end = mentor writes 4 docs.

---

## 1. PROJECT TIMELINE (start → end)

**Active start:** 2026-12-07 (Day 02 — MySQL connect) · **Assumption:** 5–6 hrs/day, ~6 days/week

| Phase | Kaam | Dates | Status |
|---|---|---|---|
| **P1 — Foundation** | setup, register, exceptions, GETs, LocalDateTime | Dec 07 – Dec 16 | ✅ DONE (Day 01-06) |
| **P2 — JWT Auth** | JwtService, login, filter, SecurityConfig, 401 | Dec 17 – Dec 20 | ✅ DONE (Day 07) |
| **P3 — Security hardening** | authorization, roles, account mgmt, refresh token | Dec 21 – Dec 29 | ✅ DONE (Day 08–10) |
| **P4 — Core domain** | **JobApplication** entity + CRUD + status machine | Dec 30 – Jan 06 | 🔄 design locked (Day 11), code pending |
| **P5 — Quality** | Flyway, pagination, filters, unit + integration tests | Jan 04 – Jan 11 | 📋 |
| **P6 — Insights + polish** | dashboard stats, API docs, logging, final review | Jan 12 – Jan 18 | 📋 |
| **Buffer** | slippage, revision, interviews prep | Jan 19 – Jan 24 | 📋 |

### 🎯 TARGET END: ~2027-01-24 (full JobTrackr, portfolio-ready)

> Dates **estimates** hain — EOD LEFT roll-over se drift ho sakta hai; weekly review mein adjust karna.

---

## 2. BUILD STATUS (ab tak vs baaki)

### ✅ Done (Day 01–10 — commits `f2fe4e0` → `8a51087` + logout)
- Foundation: layered arch, MySQL, register + validation + BCrypt, exception layer (9 handlers), GET by id/list, LocalDateTime
- JWT: `JwtService`, login endpoint, `JwtAuthenticationFilter`, `SecurityConfig` (stateless + route rules + 401 entry point) — **fully tested**
- P3 (Day 08–10): ownership 403 · account mgmt (update/change-pwd/delete) · login validation fix · roles (admin-only list) · **2-token lifetime (refresh + idempotent logout)** — all tested
- Docs ×4 + GitHub + run config

### 📊 Count
| | Modules | Status |
|---|---|---|
| Foundation features | 6/6 | ✅ 100% |
| Security features | 5/5 | ✅ 100% (authn+authz+account+roles+refresh/logout) |
| Product domain (JobApplication) | 0/6 | 📋 0% — **the actual product abhi nahi bana** |
| Engineering quality | 0/5 | 📋 0% |

**Biggest gap:** JobTrackr ka *dil* (job applications) abhi exist hi nahi — abhi tak sirf users + auth bana hai. **P4 design locked (Day 11: 404 ownership + `@ManyToOne`), entity likhna baaki.**

---

## 3. FULL FUNCTIONALITY TODO (pure project ka checklist)

### A. Foundation ✅ (DONE)
- [x] Project setup + MySQL + layered architecture
- [x] User registration (validation, duplicate check, BCrypt)
- [x] Exception layer — 7 handlers (400/404×2/409×2/401/500)
- [x] GET by id + GET list + LocalDateTime timestamps

### B. Security & Identity ✅ (P2 + P3 complete)
- [x] JWT login + filter + protected routes (authn)
- [x] **Authorization (ownership)** — user apna hi data dekhe → 403
- [x] Roles: admin vs user — list endpoint admin-only (fresh DB check)
- [x] Update profile / change password / delete account
- [x] Refresh token + logout (2-token lifetime, idempotent logout) — **Day 10**

### C. JobApplication — THE PRODUCT 📋 (P4)
- [ ] `JobApplication` entity + `job_applications` table (company, role, jobUrl, location, status, notes, appliedAt, updatedAt)
- [ ] Create application (POST, own data)
- [ ] List my applications + get one + update + delete
- [ ] **Status state machine:** Wishlist → Applied → Screening → Interview → Offer / Rejected / Withdrawn (illegal transition = 400)
- [ ] Filters: by status, by company (search), sort by date
- [ ] Ownership rules on every application route

### D. Insights 📋 (P5-P6)
- [ ] Pagination (Pageable) — list endpoints
- [ ] Dashboard stats: counts by status, applications per month (timeline), response rate

### E. Engineering Quality 📋 (P5)
- [ ] Flyway migrations (replace ddl-auto=update)
- [ ] Unit tests: service layer (JUnit + Mockito)
- [ ] Integration tests: MockMvc (register/login/protected/tampered + application flows)
- [ ] API docs (Swagger/OpenAPI)
- [ ] Consistent logging (levels, no secrets)

### F. Optional / Future 📌
- [ ] Dockerize + deploy (render/fly.io)
- [ ] GitHub Actions CI (tests on push)
- [ ] Rate limiting on login (brute-force protection)

---

## 4. MODULE BACKLOG (phases ke andar chhote steps + estimate)

| # | Module | Steps | Est. | Status |
|---|---|---|---|---|
| 1 | Authorization (ownership) | concept → stamp read in service → ownership rules (403) → test A-tries-B | ~1 session | ✅ DONE (Day 08) |
| 2 | Account mgmt | update profile + change password (old verify!) + delete own account | ~1 session | ✅ DONE (Day 09) |
| 3 | Roles (admin/user) | role column → fresh DB check → admin-only list | ~1 session | ✅ DONE (Day 09) |
| 4 | Refresh token / logout | 2-token strategy (access 15m / refresh 7d) + idempotent logout | ~1 session | ✅ DONE (Day 10) |
| 5 | JobApplication entity | entity + repo + DTOs + migration + CRUD tests | ~2 sessions | ⏳ design locked (404 + `@ManyToOne`), entity pending |
| 6 | Status state machine | enum + transition rules + 400 on illegal | ~1 session | 📋 |
| 7 | Filters + pagination | status/company filter, Pageable | ~½–1 session | 📋 |
| 8 | Flyway | V1/V2 files + baseline + ddl-auto=none | ~1 session | 📋 |
| 9 | Unit tests | service tests (happy + edge) | ~1 session | 📋 |
| 10 | Integration tests | MockMvc full flows | ~1–2 sessions | 📋 |
| 11 | Dashboard stats | aggregate queries + endpoint | ~1 session | 📋 |
| 12 | API docs + polish | Swagger + logging review + final E2E | ~1 session | 📋 |

**Total remaining ≈ 12–14 sessions ≈ 2.5–3 weeks @ 5-6 hrs/day** → aligns with P3–P6 dates above.

---

## 5. DAILY PLAN

### Timeline template (roz ka din)

```
[Block 1 — 2 hrs]  Concept + design   (mentor story → check questions → decide)
[Block 2 — 2 hrs]  Code               (tiny steps → review → next)
[Block 2.5 — 1 hr] Test + debug       (run app, all cases, root-cause fixes)
[Block 3 — 1 hr]  Docs + commit       (EOD review, PLAN update, session-end 4 files)
```

### Daily entry (copy karo)

```
## DD Mon — Day NN
Focus: <module # + name>          Time: __ hrs

Goals (max 3):
- [ ] ...
- [ ] ...
- [ ] ...

EOD review:
- DONE:    ...
- LEFT:    ... (→ roll over, update module status if needed)
- BLOCKED: ... (root cause, not symptom)
- Note:    ... (1 line — naya kya samjha)
```

### ▶ Current entry

#### 20 Dec 2026 — Day 08 ✅ (authorization done)
Focus: Day 07 wrap + Master PLAN + **Authorization (ownership) END-TO-END**
Time: ~3 hrs

Goals:
- [x] Day 07 docs ×3 + commit `7f3d76e` pushed
- [x] PLAN.md (master plan — timeline, full todo, daily template)
- [x] Authorization concept story → design (check order + B1 list decision) → code → tests

EOD review:
- DONE: **Module 1 (ownership)** — `@AuthenticationPrincipal` + service rule + `ForbiddenException` + handler #8; tests: own → 200, other's → 403, no token → 401; flow check cleared (4-blank exercise fixed filter/controller gaps)
- LEFT: account management (update/change password/delete) → roles → refresh token
- BLOCKED: —
- Bugs fixed: inverted condition (`!equals`), repeat `Long ==` trap, 401-language on 403 message
- Note: **ab tak ka biggest realization — product (JobApplication) abhi bana hi nahi; P4 = real milestone**

#### 25–26 Dec 2026 — Day 09 ✅ (P3 modules 2 + 3)
Focus: Account management (3 features) + Roles END-TO-END
Time: ~5 hrs (2 din)

Goals:
- [x] Update profile — `PUT /users/{id}` (5 checks, email self-exclusion, record accessor lesson)
- [x] Change password — `matches()` old verify, handler #9, login 500 root-cause fix (stack trace)
- [x] Delete account — `@DeleteMapping`, old-token-404 proof
- [x] Roles — role column, MySQL CLI, admin-only list (Option A), B1 live

EOD review:
- DONE: **Module 2** (`d292ba7`, `c20ae33`, `f269932`) + **Module 3** (`dd599f4`) — sab tested (401/403/404/409/400 sab statuses live)
- LEFT: **Module 4: refresh token + logout** (story suni, code pending) → P4 JobApplication
- BLOCKED: —
- Bugs: copy-paste controller (getUserById), role-check vanished during fix, `paswrod` typo → 500; mentor misread (student caught)
- Note: *token stateless hai — password change/delete se nahi marta; asli logout = refresh token revoke (module 4)*

#### 27–29 Dec 2026 — Day 10 ✅ (P3 Module 4 — P3 COMPLETE)
Focus: 2-token lifetime strategy (refresh token + logout) END-TO-END
Time: ~3 sessions

Goals:
- [x] Config: access 15 min / refresh 7 din (`jwt.refresh-expiration`)
- [x] `RefreshToken` entity + repo · login returns `{accessToken, refreshToken}` + DB row
- [x] `POST /auth/refresh` (5 steps, anti-enumeration 401s, permitAll) — 6 tests
- [x] `POST /auth/logout` (Option B idempotent, reuse `RefreshRequest`, permitAll) — 7 tests

EOD review:
- DONE: **Module 4** (`8a51087` refresh part 1 + final commit logout/docs) — **P3 poora ✅**
- LEFT: **P4: JobApplication** (the actual product — entity + CRUD + ownership + status machine)
- BLOCKED: —
- Bugs: expiry no-op (assign), UUID before matches, `@Value` double, `getId()` vs `getUserId()` (identity hijack!), `userRepository.delete(Boolean)` + inverted `isEmpty()` + wrong delete target, 401 on logout missing row (B violation), 401 msg mismatch
- Note: *access = OTP (unrecallable → chhota); refresh = OTP banane ki power (revocable → logout pe delete)*

#### 30 Dec 2026 — Day 11 🔄 (P4 start — design locked, code pending)
Focus: JobApplication requirement + `@ManyToOne` concept + ownership status decision
Time: ~1 hr

Goals:
- [x] Requirement + scenarios + field list (company, role, jobUrl, location, status, notes, appliedAt, updatedAt, owner)
- [x] Learn `@ManyToOne` + `@JoinColumn(nullable=false)` (FK, EAGER default, String status → enum later)
- [x] **Lock Option B = 404** for GET/PUT/DELETE `/applications/{id}` (missing OR other's = same response)
- [ ] `entity/JobApplication.java` → repo → DTOs → service → controller → tests

EOD review:
- DONE: design locked + docs/README updated; git clean after commit
- LEFT: P4 implementation (starts at `entity/JobApplication.java`)
- BLOCKED: —
- Note: *owner sirf stamp se (client body se `userId` nahi); list = `findByUserId`, `findAll()` kabhi nahi*

---

## 6. RULES

1. Roz subah PLAN kholo → max 3 goals → raat ko EOD review (2 min honest)
2. LEFT = roll over + module table mein status update
3. Session-end = mentor writes 4 files (LEARNING-LOG · NOTES · ARCHITECTURE · PLAN) + 1 commit
4. Dates estimates hain — weekly review mein re-align karo (har Sunday)
5. Feature tab ✅ jab **test pass + dry run/explain** ho (copy = pending, LEARNING-LOG rule)
