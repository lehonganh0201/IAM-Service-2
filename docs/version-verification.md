# Version Verification

| Thành phần | Version chọn | Nguồn xác minh | Lý do chọn |
|---|---:|---|---|
| Java | 21 LTS | Oracle Java SE Support Roadmap; OpenJDK JDK 21 page | Java 21 là LTS, Spring Boot 3.5 yêu cầu tối thiểu Java 17 nên Java 21 ổn định cho backend. |
| Spring Boot | 3.5.15 | Spring Blog “Spring Boot 3.5.15 available now”; Spring Boot 3.5 docs | Chọn 3.5.15 thay vì 4.x để giữ tương thích ổn định với Spring Security 6.x và springdoc 2.x. |
| Spring Security | 6.5.11 | Spring Boot 3.5.15 managed dependency coordinates | Được Spring Boot BOM quản lý, gồm oauth2-resource-server/jose và method security. |
| Keycloak Server | 26.6.3 | Keycloak Docker getting started dùng quay.io/keycloak/keycloak:26.6.3; Keycloak release notes latest | Bản Keycloak server mới trong docs latest, chạy bằng container Quarkus. |
| keycloak-admin-client | 26.0.9 | Keycloak Admin Client docs; Maven Central/Sonatype | Client libraries có lịch release riêng từ Keycloak 26; 26.0.9 là bản client mới xác minh trên Maven Central. |
| springdoc-openapi | 2.8.17 | springdoc GitHub releases | Bản 2.x mới cho Spring Boot 3.x. Không dùng springdoc 3.x vì bản này dành cho Spring Boot 4.x. |
| PostgreSQL | 18.4 | PostgreSQL release notes; Docker official Postgres image | Dùng postgres:18.4-alpine cho local Docker. |
| Flyway | 11.7.2 | Spring Boot 3.5.15 managed dependency coordinates | Dùng version do Spring Boot BOM quản lý, thêm flyway-database-postgresql theo module Flyway mới. |
| Logback | 1.5.34 | Spring Boot 3.5.15 managed dependency coordinates; Logback manual | Spring Boot starter logging quản lý Logback, cấu hình Time/Size based rolling. |
