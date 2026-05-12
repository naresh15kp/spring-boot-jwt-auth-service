# spring-boot-jwt-auth-service

> A production-grade **JWT authentication & authorization service** built with **Spring Boot 4**, **Spring Security 6**, **Spring Modulith**, and **Java 21** — designed around **Hexagonal / Clean Architecture** with selected **DDD** touches.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.x-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![Spring Security](https://img.shields.io/badge/Spring%20Security-6.x-green?logo=springsecurity)](https://spring.io/projects/spring-security)
[![JWT](https://img.shields.io/badge/JWT-JJWT%200.12-blue?logo=jsonwebtokens)](https://github.com/jwtk/jjwt)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## ✨ What this project demonstrates

This is a portfolio service intended to showcase real-world skills, not a tutorial. Highlights:

| Area | What you'll find |
|---|---|
| **Security** | Stateless JWT auth, BCrypt password hashing, RFC 7807 `ProblemDetail` error responses, no user enumeration on bad credentials. |
| **Architecture** | Hexagonal layout (`api` → `application` → `domain`, with `infrastructure` adapting to the outside) verified by Spring Modulith. |
| **Spring Boot 4** | Functional `SecurityFilterChain`, `@ConfigurationProperties` records with JSR‑380 validation, `spring-boot-starter-webmvc`. |
| **JJWT 0.12.x** | Modern fluent API (`Jwts.builder().signWith(key, Jwts.SIG.HS256)`), strict validation including `iss`. |
| **Clean Code** | Lombok-trimmed records for DTOs, intention-revealing aggregate methods, package-private visibility where it makes sense. |
| **Operations** | Actuator health/info endpoints, externalized config (`JWT_SECRET`, `DB_URL`, …), Dockerfile, dev profile with H2 for zero-setup demo. |

---

## 🏛️ Architecture

```
com.expert.inventory.identity
│
├── api/                       ← thin web adapter (controllers, exception handler)
│   ├── AuthController
│   ├── MeController
│   └── GlobalExceptionHandler
│
├── application/               ← use-cases + their I/O contracts
│   ├── AuthenticationService
│   ├── JpaUserDetailsService
│   ├── RegisterRequest / LoginRequest / AuthResponse  (records)
│
├── domain/                    ← pure business model
│   ├── User (aggregate root)
│   ├── Role
│   ├── UserRepository / RoleRepository
│   └── UserAlreadyExistsException
│
└── infrastructure/            ← framework-facing adapters
    ├── SecurityConfig         (functional SecurityFilterChain, STATELESS)
    ├── JwtAuthenticationFilter
    ├── JwtService             (JJWT)
    ├── JwtProperties          (@ConfigurationProperties record + @Validated)
    └── CustomAuthenticationEntryPoint   (RFC 7807 ProblemDetail)
```

Dependency arrows always point **inward**: `infrastructure → application → domain` and `api → application → domain`. Verified with Spring Modulith.

---

## 🚀 Quick start

### Prerequisites
- JDK **21+**
- Maven **3.9+** (the included wrapper works)

### Run with H2 (zero setup)
```bash
./mvnw spring-boot:run
```
The `dev` profile is active by default and uses an in-memory H2 database. The service starts on **http://localhost:8086**.

### Run against PostgreSQL
```bash
SPRING_PROFILES_ACTIVE=prod \
DB_URL=jdbc:postgresql://localhost:5432/inventory_identity \
DB_USERNAME=postgres \
DB_PASSWORD=postgres \
JWT_SECRET=$(openssl rand -base64 48) \
./mvnw spring-boot:run
```

### Run with Docker
```bash
docker build -t spring-boot-jwt-auth-service .
docker run -p 8086:8086 \
  -e JWT_SECRET=$(openssl rand -base64 48) \
  spring-boot-jwt-auth-service
```

---

## 🔌 API

Base URL: `http://localhost:8086`

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | public | Register a new user, returns a JWT. |
| `POST` | `/api/v1/auth/login`    | public | Authenticate by username **or** email, returns a JWT. |
| `GET`  | `/api/v1/me`            | Bearer | Echo the current authenticated principal. |
| `GET`  | `/actuator/health`      | public | Liveness/readiness probe. |

### Register
```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "username": "naresh",
  "email":    "naresh@example.com",
  "password": "Secret123"
}
```
**201 Created**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType":   "Bearer",
  "expiresIn":   3600,
  "username":    "naresh"
}
```

### Login
```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "usernameOrEmail": "naresh",
  "password":        "Secret123"
}
```

### Calling a protected endpoint
```http
GET /api/v1/me
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

### Error contract — RFC 7807

Every error is a `application/problem+json` payload:
```json
{
  "type":      "urn:problem-type:invalid-credentials",
  "title":     "Invalid credentials",
  "status":    401,
  "detail":    "The supplied credentials are not valid",
  "instance":  "/api/v1/auth/login",
  "timestamp": "2026-05-12T07:14:33Z"
}
```

A ready-to-execute IntelliJ HTTP client script is provided in [`api.http`](./api.http) — covers happy paths, validation errors, duplicate users, wrong password, missing token, tampered token, and actuator.

---

## 🔐 Security model

- **Stateless** sessions — no `JSESSIONID`, no server-side session store.
- **JWT** signed with **HS256** (256-bit secret loaded from `security.jwt.secret`, base64-encoded).
- Claims: `sub`, `iat`, `exp`, `iss`, plus a custom `roles` array.
- **`JwtAuthenticationFilter`** sits before `UsernamePasswordAuthenticationFilter`; invalid/missing tokens are silently ignored so the authorization rules decide what to do.
- **`CustomAuthenticationEntryPoint`** + **`AccessDeniedHandler`** convert every security failure to RFC 7807 JSON.
- **Passwords** hashed with `BCryptPasswordEncoder` (cost 10 by default).
- **No user enumeration** — `BadCredentialsException` and `UsernameNotFoundException` both return the same generic 401.

---

## 🧰 Configuration

All knobs in `application.yaml` are overridable via environment variables.

| Property | Env var | Default |
|---|---|---|
| `server.port` | `SERVER_PORT` | `8086` |
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/inventory_identity` |
| `spring.datasource.username` | `DB_USERNAME` | `postgres` |
| `spring.datasource.password` | `DB_PASSWORD` | `postgres` |
| `security.jwt.secret` | `JWT_SECRET` | dev-only base64 secret |
| `security.jwt.issuer` | `JWT_ISSUER` | `inventory-identity-service` |
| `security.jwt.expiration` | `JWT_EXPIRATION_MS` | `3600000` (1 h) |

> ⚠️ **Always override `JWT_SECRET` in production.** Generate one with `openssl rand -base64 48`.

---

## 🧪 Tests

```bash
./mvnw test
```

Test scope:
- `JwtServiceTest` – pure unit test, no Spring context.
- `AuthenticationServiceTest` – Mockito-based use-case test.
- `InventoryIdentityServiceApplicationTests` – context-load smoke test (uses Testcontainers PostgreSQL; needs Docker).

---

## 🗺️ Roadmap

- [ ] Refresh tokens + token revocation list (Redis)
- [ ] OAuth2 / OIDC provider mode
- [ ] Account lock after N failed attempts (Bucket4j)
- [ ] OpenAPI 3 spec + Swagger UI
- [ ] Domain events: `UserRegistered`, `UserLoggedIn` published via Spring Modulith
- [ ] Helm chart

---

## 📦 Tech stack

- **Java 21** (records, pattern matching, `var`)
- **Spring Boot 4.0**, **Spring Framework 7**, **Spring Security 6**
- **Spring Modulith 2.0** for module-boundary verification
- **Spring Data JPA** + **Hibernate 7**
- **PostgreSQL 16** (prod) / **H2** (dev)
- **JJWT 0.12.6**
- **Lombok**, **Bean Validation 3.0**
- **JUnit 5**, **Mockito**, **Testcontainers**

---

## 📄 License

Released under the [MIT License](LICENSE).

---

## 🙋 Author

**Naresh Kumar** — built as a portfolio piece to demonstrate modern Spring Boot security practices.
PRs and issues welcome.

