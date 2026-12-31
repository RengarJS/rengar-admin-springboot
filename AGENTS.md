# 项目维护指南

## 项目概况

- 本项目是 Rengar Admin 的 Java / Spring Boot 后端实现，基于 **Java 21**、**Spring Boot 4.2.1**（Web MVC / Validation / Data Redis）、**MyBatis-Plus 3.5.19**（`mybatis-plus-spring-boot4-starter`）、**MySQL 8**、**Redis**（Lettuce / `StringRedisTemplate`）、**Sa-Token 1.46.0**（`sa-token-spring-boot4-starter` + `sa-token-redis-template` + `sa-token-jwt`）与 **Springdoc OpenAPI 3** 构建。
- 目标是与 `rengar-admin-fastapi` 保持 **1:1 接口与数据契约一致**：全部 35 个接口的路径、请求/响应字段、业务码、HTTP 状态码、MySQL 表结构与权限控制必须严格对齐，可无缝对接同一份 MySQL 数据库与前端项目。
- 使用 Maven Wrapper（`./mvnw`）构建与测试，使用 Lombok 减少样板代码。
- 目录结构（根包 `com.rengar`）：
  - `common/`：常量与枚举（`constant/`）、通用分页/主键 DTO（`dto/`）、实体基类（`entity/BaseEntity`）、业务异常与全局异常处理（`exception/`）、统一响应（`response/`）和工具类（`util/`）。
  - `config/`：CORS、JWT 属性、MyBatis-Plus、OpenAPI、Redis 启动检查与 Sa-Token 配置。
  - `security/`：Sa-Token 权限数据源（`StpInterfaceImpl`）、`@CurrentUser` 注解与参数解析器（`CurrentUserArgumentResolver`）及 `UserInfo`。
  - `init/`：命令行初始化任务（`InitTaskRunner`、`DataSyncService`、`ApiSyncService`、`UserSyncService`）。
  - `module/`：按业务领域划分的 `auth`、`captcha`、`user`、`role`、`menu`、`api` 六个模块，每模块包含 `controller/`、`service/`、`dto/`、`entity/`、`mapper/`。
  - `src/main/resources/`：`application.yaml`、环境配置（`application-{dev,test,prod}.yaml`）、本地覆盖模板（`application-local.yaml.example`）与 `db/rengar_admin.sql`。

## 开发约定

- **Spring Boot 4 / Jackson 3 注意事项**：
  - 本项目使用 Spring Boot 4 内置的 **Jackson 3**，核心类包路径为 `tools.jackson.databind.*`（如 `ObjectMapper`、`JsonNode`），注解包路径仍为 `com.fasterxml.jackson.annotation.*`（如 `@JsonAlias`、`@JsonValue`、`@JsonCreator`）；不要混用旧版 `com.fasterxml.jackson.databind.*`。
  - WebMvc 测试注解位于 `org.springframework.boot.webmvc.test.autoconfigure.*`（而非 Spring Boot 3 的 `org.springframework.boot.test.autoconfigure.web.servlet.*`）。
- **包结构与依赖注入**：
  - 所有业务模块必须位于 `com.rengar.module.<模块>` 下：`MybatisPlusConfig` 的 `@MapperScan("com.rengar.module.*.mapper")` 以及 `SaTokenConfigure`、`ApiSyncService` 的拦截与路由扫描均依赖 `com.rengar.module` 包前缀。
  - 统一使用构造器注入（`@RequiredArgsConstructor` + `private final`）；DTO 使用 `@Data` 与 Jakarta Validation 注解（`@Valid`、`@NotBlank`、`@Size` 等）。
  - 需要兼容 snake_case 入参的驼峰字段应标注 `@JsonAlias("snake_case")`，与 FastAPI 行为一致。
- **环境配置加载**：采用 Spring Boot 标准多环境 YAML，`application.yaml` 设置 `spring.profiles.default: dev`，支持通过 `SPRING_PROFILES_ACTIVE` 或 `-Dspring.profiles.active` 切换 `dev` / `test` / `prod`；`application-dev.yaml` 通过 `optional:classpath:application-local.yaml` 自动加载 Git 忽略的本地覆盖配置（且在 `pom.xml` 中排除出最终 JAR），`test` / `prod` 通过环境变量、启动参数或外部配置文件覆盖占位符。`dev` 默认监听 `127.0.0.1:8000`，`test` / `prod` 默认监听 `0.0.0.0:8000`。
- **统一响应与异常**：
  - Controller 统一返回 `ApiResponse<T>`，通过 `ResponseUtil.success(...)` / `fail(...)` / `unauth(...)` 构造（成功码 `"000000"`，失败码 `"-1"`，未认证 `"401"`）。
  - 业务错误抛出 `BusinessException`（如 `badRequest`、`notFound`、`forbidden`、`unauthorized`），由 `GlobalExceptionHandler` 统一映射为 HTTP 状态码与 `ApiResponse`。参数校验或反序列化失败统一返回 HTTP 400 和 `"请求参数验证失败"`。
- **实体、枚举与密码**：
  - 数据库实体继承 `BaseEntity`（自增 `id`，`created_at` / `updated_at` 由 `MybatisPlusConfig` 的 `MetaObjectHandler` 以 UTC 自动填充，JDBC 连接同样固定 `serverTimezone=UTC`）。
  - `StatusEnum`（API `0/1` <-> DB `'disabled'/'enabled'`）与 `MenuTypeEnum`（API `1/2` <-> DB `'menu'/'button'`）通过 `@JsonValue` / `@JsonCreator` 和 MyBatis-Plus `@EnumValue`（`MybatisEnumTypeHandler`）完成双端转换，修改时不要破坏双向映射。
  - 密码哈希统一使用 `PasswordUtil`（BCrypt `$2b$`），确保与 FastAPI / NestJS 共享用户表兼容。
- **核心业务不变量**：
  - 菜单 `code` 由 `MenuService` 自动生成（`menu0001` / `btn0001`），更新时不修改，存在子项时禁止删除。
  - 超级管理员角色（`isAdmin=true`）禁止修改、删除或重配菜单/接口。

## 认证、RBAC 与 Sa-Token 约定

- **Sa-Token 模式**：启用 `StpLogicJwtForSimple`（JWT Simple 模式），通过 `Authorization: Bearer <token>` 传递令牌，登录态、注销与踢下线由 Redis 持久化管理；`sa-token.jwt-secret-key` 复用 `app.jwt.secret-key`，`app.jwt.expire-minutes` 在 `SaTokenConfigure` 启动时同步为 Sa-Token `timeout`。
- **拦截与默认拒绝 RBAC**：
  - `SaTokenConfigure` 拦截 `com.rengar.module` 下的业务 Controller，自动放行 `OPTIONS` 预检以及 Swagger / OpenAPI / Spring 内置端点。
  - 公开接口（`/auth/login` 与 `/captcha/**`）须标注 `@SaIgnore`；仅需登录校验的接口限于 `/auth/**` 与 `/captcha/**`，通过 `@CurrentUser UserInfo` 注入当前用户。
  - 其余 `com.rengar.module` 接口均强制校验：用户存在且未禁用 -> 超级管理员（`AppConstants.ADMIN_ROLE_CODE`）直接放行 -> 按 `(method, path)` 校验接口已入 `apis` 表且未禁用（未入表默认 403）-> 通过 `StpInterfaceImpl` 校验 `roles_apis` 权限 `METHOD:PATH`。
- **会话失效与验证码**：
  - 登出、修改密码、禁用或删除用户时必须调用 `StpUtil.logout(userId)` 撤销该用户所有已签发令牌。
  - 滑块验证码使用 Redis 键 `captcha:{id}` 与 `captcha:token:{token}`（TTL 120 秒），通过 `redisTemplate.opsForValue().getAndDelete(...)` 原子消费防止重放。
- **接口变更同步**：新增或调整受控业务接口时，务必维护类上的 `@Tag(name = ...)` 与方法上的 `@Operation(summary = ...)`（`ApiSyncService` 据此生成 `group` 与 `name`），随后运行 `sync_api` 同步到 `apis` 表，并同步检查 `src/main/resources/db/rengar_admin.sql` 和 `ApiContractIntegrationTests`。

## 数据库初始化与任务脚本

- `InitTaskRunner` 提供三个命令行初始化任务（执行后自动退出应用）：
  - `sync_data`：执行 `src/main/resources/db/rengar_admin.sql`（**会先 `DROP TABLE IF EXISTS` 重建表并导入基础数据**，具破坏性，仅限空库或明确允许覆盖数据时执行）。
  - `sync_api`：扫描 `com.rengar.module` 下除 `/auth/**`、`/captcha/**` 外的路由，按 `(method, path)` 幂等增量同步到 `apis` 表，保留既有记录 ID 与手动启停状态；对已不存在于代码的旧接口仅打印警告不自动删除。
  - `sync_user`：幂等创建默认超级管理员角色与账号（`admin` / `admin@2027`）。
- 本项目未集成 Flyway / Liquibase；表结构以 `rengar-admin-fastapi` 为准，涉及结构变更时需同步维护 `src/main/resources/db/rengar_admin.sql`。

## 受保护的文件

除非用户明确要求修改对应内容，否则不要修改、删除或覆盖以下文件：

- `src/main/resources/application-local.yaml`、`src/main/resources/application-local.yml` 及其他被 Git 忽略的本地环境文件或凭据文件；不要输出、提交或复制其中的敏感值。
- `.mvn/`、`mvnw`、`mvnw.cmd`（Maven Wrapper）及 `HELP.md`。
- `pom.xml` 中的 `<version>` 以及 Spring Boot 4 / MyBatis-Plus / Sa-Token 等核心框架版本（三者存在 Spring Boot 4 适配联动），不要借机升级无关依赖。
- `AGENTS.md`。

不要提交 `target/`、`.idea/`、`.vscode/` 或本地环境文件；始终保留用户已有的未提交修改，不覆盖或回退。

## 常用命令和验证

- 启动服务：
  - `./mvnw spring-boot:run`：默认加载 `dev`（自动叠加 `application-local.yaml`），监听 `127.0.0.1:8000`，Swagger UI 地址 `http://127.0.0.1:8000/docs`。
  - `SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run`（或 `./mvnw spring-boot:run -Dspring-boot.run.profiles=prod`）：指定环境启动。
- 初始化任务：
  - `./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_api"`：增量同步受控接口。
  - `./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_data"`：执行初始化 SQL 重建表并导入基础数据（破坏性，谨慎使用）。
  - `./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_user"`：幂等初始化默认管理员角色与账号。
- 编译、测试与打包：
  - `./mvnw test-compile`：编译主代码与测试代码（不依赖外部 MySQL / Redis）。
  - `./mvnw test -Dtest=EnumAndUtilTests,MenuAndRoleUnitTests`：运行不依赖外部服务的纯单元测试。
  - `./mvnw test`：运行全量测试（包含 `RengarAdminSpringbootApplicationTests` 与 `ApiContractIntegrationTests`；**注意**：集成测试会连接当前配置指向的真实 MySQL 与 Redis 并写入/清理测试数据，运行前须确认已启动依赖服务且指向开发/测试库，严禁指向生产库）。
  - `./mvnw package -DskipTests`：打包可执行 JAR。
- 按改动范围选择验证：局部逻辑修改至少运行 `./mvnw test-compile` 及相关单元测试；涉及接口契约、鉴权或持久层修改时，在确认环境安全的前提下运行 `ApiContractIntegrationTests` 验证全部 35 个接口契约，并在回复中说明未执行的检查及原因。
