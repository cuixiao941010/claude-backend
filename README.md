# Claude Backend Framework

Spring Cloud 微服务基础框架，包含网关、认证鉴权、系统配置、业务示例和监控管理。

## 技术栈

| 组件 | 版本 |
|------|------|
| Java | 25 |
| Spring Boot | 3.5.14 |
| Spring Cloud | 2025.0.2 |
| Spring Cloud Alibaba | 2025.0.0.0 |
| Nacos | 3.2.1 |
| Spring Boot Admin | 3.5.6 |
| PostgreSQL | (本地) |
| Redis | 3.0.504 |

## 环境要求

- JDK 25+
- Maven 3.8+
- PostgreSQL（数据库 `base_dev`）
- Redis（端口 6379，密码 `redis`）

## 项目结构

```
backend-test/
├── common/           # 公共模块：统一响应、JWT工具、异常处理、Redis配置
├── gateway/          # API网关 (8080)：路由转发 + JWT鉴权全局过滤器
├── login-service/    # 认证服务 (8081)：用户/角色/权限管理、登录/登出/刷新Token
├── config-service/   # 配置服务 (8082)：字典类型&数据 CRUD + Redis缓存
├── biz-sample/       # 业务示例 (8083)：产品CRUD + Feign跨服务调用
├── admin-server/     # 监控中心 (8090)：Spring Boot Admin Server
├── CLAUDE.md         # AI 助手上线文文件
└── README.md         # 本文件
```

## 启动指南

### 启动顺序

> **重要：必须按顺序启动，否则服务注册会失败。**

#### 1. 启动 PostgreSQL 和 Redis

确保 PostgreSQL（端口 5432）和 Redis（端口 6379，密码 `redis`）已运行。

#### 2. 启动 Nacos

```bash
# 进入 Nacos 目录
cd D:/Project/Nacos/nacos-server-3.2.1/nacos

# 启动（standalone 模式，使用嵌入式 Derby 存储）
java -Xms512m -Xmx512m -Xmn256m \
  -Dnacos.standalone=true \
  -Dnacos.deployment.type=merged \
  -Dnacos.home=. \
  -Dloader.path=./plugins \
  --add-opens=java.base/java.lang=ALL-UNNAMED \
  --add-opens=java.base/java.lang.reflect=ALL-UNNAMED \
  --add-opens=java.base/java.util=ALL-UNNAMED \
  -jar target/nacos-server.jar \
  --spring.config.additional-location=file:./conf/ \
  --logging.config=file:./conf/nacos-logback.xml
```

#### 3. 启动后端服务

```bash
# 进入项目目录
cd D:/Project/claudeCodeTest/backend-test

# 启动 admin-server（8090）
mvn spring-boot:run -pl admin-server

# 启动 login-service（8081）
mvn spring-boot:run -pl login-service

# 启动 config-service（8082）
mvn spring-boot:run -pl config-service

# 启动 biz-sample（8083）
mvn spring-boot:run -pl biz-sample

# 启动 gateway（8080）
mvn spring-boot:run -pl gateway
```

> 每个服务在单独终端窗口中启动。或添加 `&` 在后台运行。

## 访问地址

| 界面 | 地址 | 说明 |
|------|------|------|
| Nacos 控制台 | http://localhost:8849 | 服务注册中心管理界面 |
| Spring Boot Admin | http://localhost:8090 | 微服务监控仪表盘 |
| Gateway API | http://localhost:8080 | 统一 API 入口 |

## 默认账号

| 系统 | 用户名 | 密码 |
|------|--------|------|
| Nacos | - | (未开启认证) |
| 后端管理 | admin | admin123 |

## API 文档

所有 API 统一通过 Gateway 访问：`http://localhost:8080`

### 认证接口 `/auth`

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/auth/register` | 用户注册 | 公开 |
| POST | `/auth/login` | 用户登录 | 公开 |
| POST | `/auth/logout` | 用户登出 | JWT |
| POST | `/auth/refresh` | 刷新 Token | JWT |

**注册：**
```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"user1","email":"user1@test.com","password":"123456"}'
```

**登录：**
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

返回示例：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzM4NCJ9...",
    "refreshToken": "eyJhbGciOiJIUzM4NCJ9...",
    "userId": 2,
    "username": "admin"
  }
}
```

### 用户管理 `/user`（需要 JWT + 权限）

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | `/user` | 用户列表（分页） | user:list |
| GET | `/user/{id}` | 用户详情 | user:view |
| PUT | `/user/{id}` | 更新用户 | user:edit |
| DELETE | `/user/{id}` | 删除用户 | user:delete |

```bash
# 先登录获取 token
TOKEN="<从登录接口获取>"

# 用户列表
curl http://localhost:8080/user -H "Authorization: Bearer $TOKEN"

# 用户详情
curl http://localhost:8080/user/1 -H "Authorization: Bearer $TOKEN"
```

### 字典类型 `/dict/type`（公开）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/dict/type` | 字典类型列表 |
| GET | `/dict/type/{id}` | 字典类型详情（Redis缓存） |
| POST | `/dict/type` | 创建字典类型 |
| PUT | `/dict/type/{id}` | 更新字典类型 |
| DELETE | `/dict/type/{id}` | 删除字典类型 |

```bash
# 创建
curl -X POST http://localhost:8080/dict/type \
  -H "Content-Type: application/json" \
  -d '{"name":"Gender","code":"gender","description":"User gender"}'

# 列表
curl http://localhost:8080/dict/type

# 详情（命中 Redis 缓存）
curl http://localhost:8080/dict/type/1
```

### 字典数据 `/dict/data`（公开）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/dict/data/code/{typeCode}` | 按类型编码查询 |
| GET | `/dict/data/{id}` | 字典数据详情 |
| POST | `/dict/data` | 创建字典数据 |
| PUT | `/dict/data/{id}` | 更新字典数据 |
| DELETE | `/dict/data/{id}` | 删除字典数据 |

```bash
# 创建（需要 typeId 指向已存在的字典类型）
curl -X POST http://localhost:8080/dict/data \
  -H "Content-Type: application/json" \
  -d '{"typeId":1,"label":"Male","value":"male","sortOrder":1}'

# 按类型编码查询
curl http://localhost:8080/dict/data/code/gender
```

### 产品接口 `/biz/product`（公开）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/biz/product` | 产品列表 |
| GET | `/biz/product/{id}` | 产品详情 |
| POST | `/biz/product` | 创建产品 |
| DELETE | `/biz/product/{id}` | 删除产品 |
| GET | `/biz/product/dict-demo` | Feign调用演示（调config-service） |

```bash
# 创建
curl -X POST http://localhost:8080/biz/product \
  -H "Content-Type: application/json" \
  -d '{"name":"My Product","price":99.99,"description":"test"}'

# Feign 跨服务调用示例
curl http://localhost:8080/biz/product/dict-demo
```

## 服务健康检查

```bash
# 各服务健康状态
curl http://localhost:8080/actuator/health   # gateway
curl http://localhost:8081/actuator/health   # login-service
curl http://localhost:8082/actuator/health   # config-service
curl http://localhost:8083/actuator/health   # biz-sample
curl http://localhost:8090/actuator/health   # admin-server
```

## 架构说明

```
                     http://localhost:8080
                           │
                    ┌──────┴──────┐
                    │   Gateway    │
                    │  (8080)      │
                    │  JWT Filter  │
                    └──────┬──────┘
                           │
        ┌──────────────────┼──────────────────┐
        │                  │                  │
   ┌────┴────┐      ┌──────┴──────┐    ┌─────┴─────┐
   │  Login  │      │   Config    │    │    Biz    │
   │ (8081)  │      │   (8082)    │    │  (8083)   │
   │  JPA    │      │  JPA+Cache  │    │  JPA+Feign│
   └─────────┘      └─────────────┘    └───────────┘
        │                  │                  │
        └──────────────────┼──────────────────┘
                           │
              ┌────────────┴────────────┐
              │         Nacos           │
              │     (8848/8849)         │
              │   Service Discovery     │
              └─────────────────────────┘
                           │
              ┌────────────┴────────────┐
              │     Spring Boot Admin   │
              │        (8090)           │
              │     Monitoring UI       │
              └─────────────────────────┘
```

- **Gateway** 作为唯一入口，负责路由转发和 JWT 鉴权。白名单路径（`/auth/**`、`/dict/**`、`/biz/**`）无需认证，其他请求须携带 Bearer Token。
- **所有服务**通过 Nacos 注册与发现，SBA 从 Nacos 获取服务列表进行监控。
- **biz-sample** 通过 OpenFeign 声明式调用 `config-service`，底层使用 LoadBalancer 从 Nacos 获取实例。

## 统一响应格式

所有 API 返回格式统一为：

```json
{
  "code": 200,
  "message": "操作成功",
  "data": { ... }
}
```

| code | 含义 |
|------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未登录或 Token 已过期 |
| 403 | 无权限 |
| 404 | 资源不存在 |
| 500 | 服务器内部错误 |

## 故障排查

**Nacos 控制台无法访问？**
- 确认已修改 `conf/application.properties` 中 `nacos.console.port=8849` 和 `nacos.console.ui.enabled=true`
- Nacos 3.2.1 控制台默认端口 8080 与网关冲突

**服务在 SBA 中显示 DOWN？**
- 检查服务是否添加了 `spring-boot-starter-actuator` 依赖
- 检查 `application.yml` 是否暴露了 `health,info` 端点

**SBA 出现重复实例？**
- 不要添加 `spring-boot-admin-starter-client` 依赖，Nacos 发现已足够

**Gateway 路由 503？**
- Gateway 是 WebFlux 反应式栈，`lb://service-name` 不可用
- 使用 `http://localhost:PORT` 直连 URL

**登录返回 401？**
- 确认 token 在 Authorization header 中格式为 `Bearer <token>`
- Token 默认 2 小时过期，过期后使用 `/auth/refresh` 刷新
