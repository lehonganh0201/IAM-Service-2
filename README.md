# IAM Service 2

Backend IAM service bằng Spring Boot, hỗ trợ 2 chế độ xác thực:

- **Self-IDP mode**: IAM service tự xác thực bằng database nội bộ, phát hành JWT access token và refresh token.
- **Keycloak mode**: Keycloak là Identity Server; backend validate Bearer token bằng OAuth2 Resource Server, sau đó kiểm tra user/role/permission trong database IAM nội bộ.

RBAC của hệ thống **luôn lấy từ database IAM**, không phụ thuộc hoàn toàn vào role trên Keycloak.

## 1. Công nghệ sử dụng

| Thành phần | Version |
|---|---:|
| Java | 21 |
| Spring Boot | 3.5.15 |
| Spring Security | 6.5.11, do Spring Boot BOM quản lý |
| Keycloak Server | 26.6.3 |
| keycloak-admin-client | 26.0.9 |
| springdoc-openapi | 2.8.17 |
| PostgreSQL | 18.4 |
| Flyway | 11.7.2, do Spring Boot BOM quản lý |
| Logback | 1.5.34, do Spring Boot BOM quản lý |

Xem bảng xác minh tại `docs/version-verification.md`.

## 2. Kiến trúc tổng quan

```text
Client / Swagger / Postman
        |
        v
Spring Security OAuth2 Resource Server
        |
        +-- Self-IDP: validate JWT HS256 do IAM phát hành
        |
        +-- Keycloak mode: validate JWT từ Keycloak issuer
        |
        v
IAM user status check: enabled / locked / deleted
        |
        v
@PreAuthorize("hasPermission(null, 'PERMISSION_CODE')")
        |
        v
DatabasePermissionEvaluator -> permissions trong PostgreSQL
        |
        v
Controller -> Service -> Repository -> PostgreSQL
```

## 3. Cấu hình mode xác thực

Trong `application.yml`:

```yaml
app:
  identity-provider:
    type: self # hoặc keycloak
```

Hoặc dùng biến môi trường:

```bash
APP_IDP_TYPE=self
APP_IDP_TYPE=keycloak
```

## 4. Chạy PostgreSQL và Keycloak bằng Docker Compose

```bash
cp .env.example .env
# chỉnh .env nếu cần
docker compose up -d
```

Dịch vụ:

- IAM PostgreSQL: `localhost:5432`
- Keycloak PostgreSQL: `localhost:5433`
- Keycloak: `http://localhost:8081`

## 5. Chạy Spring Boot local

```bash
cp .env.example .env
source .env 2>/dev/null || true
./mvnw clean test
./mvnw spring-boot:run
```

Nếu không dùng shell hỗ trợ `source .env`, set biến môi trường thủ công hoặc cấu hình trong IDE.

Swagger UI:

```text
http://localhost:8080/swagger-ui/index.html
```

Health check:

```text
http://localhost:8080/actuator/health
```

## 6. Self-IDP mode

Đặt trong `.env`:

```bash
APP_IDP_TYPE=self
APP_ADMIN_PASSWORD=Admin@123456
APP_JWT_SECRET=<base64-secret-at-least-256-bit>
```

Khi app khởi động, Flyway seed permission/role mặc định. `SeedDataRunner` tạo tài khoản admin local/dev từ biến môi trường, không hard-code password trong source code.

Tài khoản demo local/dev theo `.env.example`:

```text
username: admin
password: Admin@123456
```

### API Auth Self-IDP

Register:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"demo","email":"demo@example.com","fullName":"Demo User","password":"Password@123"}'
```

Login:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin@123456"}'
```

Refresh:

```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H 'Content-Type: application/json' \
  -d '{"refreshToken":"<refresh_token>"}'
```

Logout:

```bash
curl -X POST http://localhost:8080/api/auth/logout \
  -H 'Content-Type: application/json' \
  -d '{"refreshToken":"<refresh_token>"}'
```

## 7. Keycloak mode

### 7.1. Tạo realm/client tự động

Sau khi `docker compose up -d`, chạy:

```bash
source .env 2>/dev/null || true
./scripts/keycloak-setup.sh
```

Script tạo:

- Realm: `iam-realm`
- Public client cho user login: `iam-user-client`
- Confidential service account client cho Admin API: `iam-admin-client`
- Gán client roles của `realm-management`: `manage-users`, `query-users`, `view-users`

### 7.2. Bật Keycloak mode

```bash
APP_IDP_TYPE=keycloak
APP_KEYCLOAK_AUTH_SERVER_URL=http://localhost:8081
APP_KEYCLOAK_REALM=iam-realm
APP_KEYCLOAK_USER_CLIENT_ID=iam-user-client
APP_KEYCLOAK_ADMIN_CLIENT_ID=iam-admin-client
APP_KEYCLOAK_ADMIN_CLIENT_SECRET=change-me-local-dev
```

### 7.3. Login URL

```bash
curl http://localhost:8080/api/auth/login
```

Response:

```json
{
  "message": "Please login via Keycloak",
  "loginUrl": "http://localhost:8081/realms/iam-realm/protocol/openid-connect/auth?..."
}
```

Client đăng nhập ở Keycloak, lấy `access_token`, sau đó gọi API protected:

```bash
curl http://localhost:8080/api/users \
  -H "Authorization: Bearer <keycloak_access_token>"
```

Backend sẽ validate token từ Keycloak, sau đó kiểm tra user có tồn tại trong bảng `users`, không locked/deleted/disabled, rồi mới kiểm tra permission từ database IAM.

## 8. API chính

### Auth

| Method | Path | Public | Mô tả |
|---|---|---:|---|
| GET | `/api/auth/login` | Có | Trả Keycloak login URL khi Keycloak mode |
| POST | `/api/auth/register` | Có | Register user |
| POST | `/api/auth/login` | Có | Self-IDP login |
| POST | `/api/auth/refresh` | Có | Refresh token |
| POST | `/api/auth/logout` | Có | Logout/revoke refresh token |

### Users

| Method | Path | Permission |
|---|---|---|
| POST | `/api/users` | USER_CREATE |
| GET | `/api/users` | USER_READ |
| GET | `/api/users/{id}` | USER_READ |
| DELETE | `/api/users/{id}` | USER_DELETE |
| PATCH | `/api/users/{id}/lock` | USER_LOCK |
| PATCH | `/api/users/{id}/unlock` | USER_UNLOCK |
| PATCH | `/api/users/{id}/reset-password` | USER_RESET_PASSWORD |
| POST | `/api/users/{id}/roles` | USER_ASSIGN_ROLE |
| DELETE | `/api/users/{id}/roles/{roleId}` | USER_ASSIGN_ROLE |

### Roles

| Method | Path | Permission |
|---|---|---|
| POST | `/api/roles` | ROLE_CREATE |
| GET | `/api/roles` | ROLE_READ |
| GET | `/api/roles/{id}` | ROLE_READ |
| PUT | `/api/roles/{id}` | ROLE_UPDATE |
| DELETE | `/api/roles/{id}` | ROLE_DELETE |
| POST | `/api/roles/{roleId}/permissions` | ROLE_ASSIGN_PERMISSION |
| DELETE | `/api/roles/{roleId}/permissions/{permissionId}` | ROLE_ASSIGN_PERMISSION |

### Permissions

| Method | Path | Permission |
|---|---|---|
| POST | `/api/permissions` | PERMISSION_CREATE |
| GET | `/api/permissions` | PERMISSION_READ |
| GET | `/api/permissions/{id}` | PERMISSION_READ |
| PUT | `/api/permissions/{id}` | PERMISSION_UPDATE |
| DELETE | `/api/permissions/{id}` | PERMISSION_DELETE |

## 9. Pagination

List API hỗ trợ:

```text
?page=0&size=10&keyword=admin&sort=createdAt,desc
```

Response:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 100,
  "totalPages": 10,
  "last": false
}
```

## 10. RBAC và hasPermission

Controller dùng method security:

```java
@PreAuthorize("hasPermission(null, 'USER_CREATE')")
```

`DatabasePermissionEvaluator` đọc permission từ database qua quan hệ:

```text
users -> user_roles -> roles -> role_permissions -> permissions
```

Có cache `userPermissions`, cache được evict khi gán/xóa role/permission hoặc lock/delete user.

## 11. Soft delete

- `DELETE` không xóa vật lý bảng chính.
- `users`, `roles`, `permissions` có cột `deleted`.
- List mặc định chỉ lấy `deleted=false`.
- Unique constraint dùng partial unique index cho bản ghi chưa deleted.

## 12. Auditor

Có `@EnableJpaAuditing` và `AuditorAware`.

Ghi nhận:

- `createdAt`
- `updatedAt`
- `createdBy`
- `updatedBy`

Nếu chưa login: `system`. Nếu đã login: lấy username từ `IamPrincipal`.

## 13. Logging

Logback rolling theo ngày và theo size:

- file hiện tại: `logs/iam-service-2.log`
- archive: `logs/archive/iam-service-2.yyyy-MM-dd.i.log.gz`
- lưu tối đa 30 ngày
- tổng dung lượng tối đa 2GB

Request logging có:

- method
- URI
- query đã mask sensitive field
- status
- duration
- requestId/correlationId

Không log password, access token, refresh token, Authorization header, Cookie, client secret.

## 14. Test

```bash
./mvnw clean test
```

Test hiện có:

- `AuthSelfIdpIntegrationTest`: login Self-IDP, reject protected API khi không có token.
- `DatabasePermissionEvaluatorTest`: kiểm tra `hasPermission` đọc permission đúng.

## 15. Branch/commit plan

```bash
git checkout -b dev

git checkout -b feature/project-bootstrap
git add .
git commit -m "feat: initialize Spring Boot IAM service"
git checkout dev
git merge --no-ff feature/project-bootstrap

git checkout -b feature/database-models
git add .
git commit -m "feat: add user role permission schema"
git checkout dev
git merge --no-ff feature/database-models

git checkout -b feature/self-idp-auth
git add .
git commit -m "feat: implement self identity provider login"
git checkout dev
git merge --no-ff feature/self-idp-auth

git checkout -b feature/keycloak-integration
git add .
git commit -m "feat: integrate Keycloak resource server and admin client"
git checkout dev
git merge --no-ff feature/keycloak-integration

git checkout -b feature/user-management
git add .
git commit -m "feat: implement user management APIs"
git checkout dev
git merge --no-ff feature/user-management

git checkout -b feature/rbac-permission-role
git add .
git commit -m "feat: implement RBAC role and permission APIs"
git checkout dev
git merge --no-ff feature/rbac-permission-role

git checkout -b feature/preauthorize-has-permission
git add .
git commit -m "feat: add custom PermissionEvaluator for hasPermission"
git checkout dev
git merge --no-ff feature/preauthorize-has-permission

git checkout -b feature/swagger-logging-readme
git add .
git commit -m "feat: configure Swagger logging and documentation"
git checkout dev
git merge --no-ff feature/swagger-logging-readme

git checkout master
git merge --no-ff dev
```

## 16. Checklist nghiệm thu

### Lệnh chạy

- [ ] `docker compose up -d`
- [ ] `./mvnw clean test`
- [ ] `./mvnw spring-boot:run`

### Self-IDP

- [ ] Register user
- [ ] Login lấy access token/refresh token
- [ ] Refresh token
- [ ] Logout revoke refresh token
- [ ] User bị khóa không login được
- [ ] User bị deleted không login được
- [ ] Protected API từ chối request không có token

### Keycloak mode

- [ ] Start Keycloak
- [ ] Tạo realm/client/admin-client bằng `scripts/keycloak-setup.sh`
- [ ] Gọi `/api/auth/login` nhận loginUrl
- [ ] Đăng nhập Keycloak lấy access token
- [ ] Gọi API protected bằng Bearer token
- [ ] User không tồn tại trong IAM database bị từ chối
- [ ] Register tạo user trên Keycloak và database IAM
- [ ] Lock user đồng bộ disabled với Keycloak
- [ ] Reset password gọi Keycloak Admin API
- [ ] Logout gọi Keycloak logout endpoint
- [ ] Refresh gọi Keycloak token endpoint với `grant_type=refresh_token`

### RBAC

- [ ] User không có USER_CREATE không gọi được API tạo user
- [ ] User có USER_MANAGER gọi được API quản lý user
- [ ] User có SYSTEM_ADMIN gọi được API quản lý role/permission
- [ ] `@PreAuthorize hasPermission()` hoạt động đúng
- [ ] PermissionEvaluator đọc quyền từ database IAM

### Logging

- [ ] Có file log theo ngày
- [ ] Có log request/response summary/exception
- [ ] Không log password/token/client secret
- [ ] Có requestId/correlationId

## 17. Lưu ý bảo mật

- Không commit `.env`.
- Không hard-code password/client secret trong source code.
- Đổi `APP_JWT_SECRET`, `APP_ADMIN_PASSWORD`, `APP_KEYCLOAK_ADMIN_CLIENT_SECRET` trước khi demo ngoài local.
- Không bật Swagger public ở production nếu không có gateway/auth bảo vệ.
- HTTPS/TLS nên được xử lý ở reverse proxy hoặc ingress trong môi trường thật.
