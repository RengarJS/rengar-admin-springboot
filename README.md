# Rengar Admin Spring Boot 后台管理系统

基于 **Spring Boot 4 + MySQL 8 + Redis + MyBatis-Plus** 构建的现代化后台管理服务，1:1 还原 `rengar-admin-fastapi`，所有接口路径、请求/响应参数、状态码、JWT/Redis 缓存策略、MySQL 表结构与权限控制完全一致。

## 技术栈

- **Java**: 21
- **框架**: Spring Boot 4.2.1 (Web MVC / Validation / Data Redis)
- **持久层**: MyBatis-Plus 3.5.19 + MySQL 8
- **缓存**: Redis (StringRedisTemplate / Lettuce)
- **鉴权**: Sa-Token 1.46.0（Spring Boot 4 Starter + Redis Template + JWT Simple 模式）+ Spring Security Crypto (BCrypt `$2b$`)
- **文档**: Springdoc OpenAPI 3 (Swagger UI `/docs`)

## 目录结构

```text
src/main/java/com/rengar/
├── RengarAdminSpringbootApplication.java
├── common/
│   ├── constant/        # 常量、StatusEnum、MenuTypeEnum
│   ├── dto/             # BasePageRequest、BasePageResponse、BasePrimaryKeyRequest
│   ├── entity/          # BaseEntity（自增主键 + UTC 时间自动填充）
│   ├── exception/       # BusinessException、GlobalExceptionHandler
│   ├── response/        # ApiResponse、ResponseUtil
│   └── util/            # CaptchaImageUtil、PageUtil、PasswordUtil
├── config/              # CORS、JWT、MyBatis-Plus、OpenAPI、Redis 检查、Sa-Token 配置
├── init/                # sync_data、sync_api 与 sync_user 初始化任务
├── security/            # Sa-Token StpInterfaceImpl、@CurrentUser 与参数解析器
└── module/
    ├── auth/            # 登录、详情、登出、修改密码
    ├── captcha/         # 图形验证码生成与校验
    ├── menu/            # 菜单树、按钮列表、菜单增删改查
    ├── api/             # 接口分页、启用列表、增删改查
    ├── role/            # 角色分页、启用列表、菜单配置、接口配置、增删改查
    └── user/            # 用户分页、详情、密码重置、增删改查
```

## 快速启动

### 1. 环境配置

复制配置模板并填写 MySQL、Redis 及 JWT 密钥（与 `rengar-admin-fastapi` 环境变量名完全一致）：

```bash
cp env/.env.example env/.env.dev
```

### 2. 初始化数据库与基础数据

推荐在空库中运行 `sync_data` 任务，自动执行 [rengar_admin.sql](src/main/resources/db/rengar_admin.sql) 完成建表及菜单、权限、角色、默认管理员等初始数据同步（注意：该 SQL 会重建同名表，请在空库或确认可覆盖数据时执行）：

```bash
# 执行 db/rengar_admin.sql 同步数据库表结构与初始数据
./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_data"

# 增量同步受控接口到 apis 表（按 method + path 幂等更新，保留既有 ID 与启停状态）
./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_api"
```

如果已有表结构、仅需单独初始化默认管理员账号，可运行 `sync_user`：

```bash
# 创建默认管理员角色与账号（admin / admin@2027）
./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_user"
```

### 3. 启动服务

```bash
# 默认加载 dev 环境（env/.env.dev），监听 8000 端口
./mvnw spring-boot:run

# 指定 prod 环境
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

启动后访问 Swagger 文档：`http://127.0.0.1:8000/docs`
