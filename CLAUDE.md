# CLAUDE.md - AI Assistant Context

## Project Overview

Spring Cloud microservice foundation framework. 6-module Maven project providing gateway, auth, config/CRUD with caching, business sample with Feign, and Spring Boot Admin monitoring — all registered via Nacos.

## Tech Stack

- **Java** 25, **Spring Boot** 3.5.14, **Spring Cloud** 2025.0.2, **Spring Cloud Alibaba** 2025.0.0.0
- **Nacos** 3.2.1 (service discovery + config), **Spring Boot Admin** 3.5.6 (monitoring)
- **PostgreSQL** (dev DB), **Redis** 3.0.504 (cache + token blacklist)
- **Spring Security** + **JWT** (jjwt 0.12.6), **Spring Data JPA**, **OpenFeign** + LoadBalancer
- **Gateway** (WebFlux reactive), all other services use **Tomcat** (Servlet)

## Module Map

| Module | Port | Stack | Purpose |
|--------|------|-------|---------|
| `common` | - | JAR | Shared: `Result<T>`, `JwtUtil`, `RedisConfig`, `GlobalExceptionHandler`, `BizException` |
| `gateway` | 8080 | WebFlux | API gateway + JWT auth global filter. Routes to all services. |
| `login-service` | 8081 | Servlet | User/Role/Permission CRUD, login/logout/refresh JWT tokens |
| `config-service` | 8082 | Servlet | Dictionary type/data CRUD with Redis cache (@Cacheable) |
| `biz-sample` | 8083 | Servlet | Demo: Product CRUD + Feign call to config-service |
| `admin-server` | 8090 | Servlet | Spring Boot Admin Server UI, discovers services via Nacos |

## Port Map

```
8080: gateway (WebFlux)
8081: login-service
8082: config-service
8083: biz-sample
8090: admin-server (SBA UI)
8848: Nacos server
8849: Nacos console UI
```

## Database Schemas (PostgreSQL `base_dev`)

- `claude_login` — sys_user, sys_role, sys_permission, join tables
- `claude_config` — sys_dict_type, sys_dict_data
- `claude_biz1` — t_product

## Key Architecture Decisions

### 1. No SBA Client dependencies
Services register **only via Nacos Discovery**. SBA server discovers them from Nacos. Adding `spring-boot-admin-starter-client` causes duplicate instances (one from Nacos `discovery`, one from direct `http-api` registration). All non-admin services use `spring-boot-starter-actuator` with `health,info` exposed.

### 2. Gateway routes use direct URLs, not `lb://`
NacosReactiveDiscoveryClient in WebFlux cannot resolve `lb://service-name`. All gateway routes use `http://localhost:PORT` direct URIs. This is a known Spring Cloud Gateway + Nacos reactive limitation.

### 3. Auth flows through Gateway only
`AuthGlobalFilter` (order -100) validates JWT at gateway. Whitelist: `/auth/**`, `/dict/**`, `/biz/**`. Valid tokens forward user info via headers: `X-User-Id`, `X-Username`, `X-Roles`, `X-Permissions`. Token blacklist checked in Redis (`token:<token>` key). login-service has `GatewayHeaderFilter` that reads these headers to build SecurityContext for `@PreAuthorize`.

### 4. Default admin user auto-created
`DataInitializer` (CommandLineRunner) seeds `admin/admin123` with ADMIN role + 4 permissions (user:list/view/edit/delete). Also seeds `testuser/test123` with no roles. Only runs if ADMIN role doesn't exist.

### 5. Redis serialization
config-service has `CacheConfig` using `GenericJackson2JsonRedisSerializer` + `JavaTimeModule` + `ObjectMapper.DefaultTyping.NON_FINAL`. Required for JPA entity caching; default Jackson serializer fails with entity proxies.

### 6. Nacos standalone mode with Derby
Nacos runs in standalone mode (`-Dnacos.standalone=true`) with embedded Derby for storage. Derby JARs in `plugins/` directory need `-Dloader.path=./plugins`. Console port changed from default 8080 to 8849 (8080 conflicts with gateway). Console UI explicitly enabled: `nacos.console.ui.enabled=true`.

## How to Build

```bash
cd D:/Project/claudeCodeTest/backend-test
mvn compile -DskipTests -pl <module> -am   # single module + dependencies
mvn compile -DskipTests                     # all modules
```

## How to Run (Single Service)

```bash
mvn spring-boot:run -pl <module>
```

All services start via Maven spring-boot:run. No fat JAR deployment in dev.

## API Summary

### Auth (login-service, via gateway :8080)
```
POST /auth/register  {username, email, password}          → {accessToken, refreshToken, userId}
POST /auth/login     {username, password}                  → {accessToken, refreshToken, userId}
POST /auth/logout    (with Bearer token)                   → void
POST /auth/refresh   {refreshToken}                        → {accessToken, refreshToken}
```

### Users (login-service, via gateway :8080, requires JWT)
```
GET    /user       (requires user:list)   → Page<SysUser>
GET    /user/{id}  (requires user:view)   → SysUser
PUT    /user/{id}  (requires user:edit)   → SysUser
DELETE /user/{id}  (requires user:delete) → void
```

### Dict Type (config-service, via gateway :8080, public)
```
GET    /dict/type          → List<SysDictType>
GET    /dict/type/{id}     → SysDictType (cached)
POST   /dict/type          → SysDictType
PUT    /dict/type/{id}     → SysDictType
DELETE /dict/type/{id}     → void
```

### Dict Data (config-service, via gateway :8080, public)
```
GET    /dict/data/code/{typeCode}  → List<SysDictData>
GET    /dict/data/{id}             → SysDictData
POST   /dict/data                  → SysDictData
PUT    /dict/data/{id}             → SysDictData
DELETE /dict/data/{id}             → void
```

### Product (biz-sample, via gateway :8080, public)
```
GET    /product              → List<Product>
GET    /product/{id}         → Product
POST   /product              → Product
DELETE /product/{id}         → void
GET    /product/dict-demo    → Feign call result from config-service
```

## Known Issues & Gotchas

1. **Gateway `lb://` not working**: Cannot use `lb://service-name` in WebFlux gateway routes. Use direct `http://localhost:port`.
2. **Nacos console on 8849 not 8080**: Changed to avoid conflict with gateway on 8080.
3. **Nacos startup**: Must use `-Dnacos.standalone=true -Dloader.path=./plugins` and multiple `--add-opens` flags for Java 25. Startup from Nacos home directory.
4. **SBA duplicate instances**: Don't add `spring-boot-admin-starter-client` to services. Nacos discovery alone is sufficient.
5. **UTF-8 in curl**: Chinese characters in JSON body may cause encoding errors in bash/curl on Windows.
6. **login-service password hashes in API response**: User endpoints return password hash field — filter at DTO layer if security-sensitive.
