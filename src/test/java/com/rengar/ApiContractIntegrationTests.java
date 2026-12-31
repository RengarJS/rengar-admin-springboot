package com.rengar;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.AppConstants;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.util.PasswordUtil;
import com.rengar.common.util.RsaCryptoUtil;
import com.rengar.init.ApiSyncService;
import com.rengar.module.api.entity.Api;
import com.rengar.module.api.mapper.ApiMapper;
import com.rengar.module.menu.entity.Menu;
import com.rengar.module.menu.mapper.MenuMapper;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.entity.RoleApi;
import com.rengar.module.role.entity.RoleMenu;
import com.rengar.module.role.mapper.RoleApiMapper;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.role.mapper.RoleMenuMapper;
import com.rengar.module.user.entity.User;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserMapper;
import com.rengar.module.user.mapper.UserRoleMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 端到端 API 契约集成测试：验证全部 35 个接口及解耦后的 RBAC 鉴权与 rengar-admin-fastapi 1:1 一致
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiContractIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private RoleMenuMapper roleMenuMapper;

    @Autowired
    private RoleApiMapper roleApiMapper;

    @Autowired
    private MenuMapper menuMapper;

    @Autowired
    private ApiMapper apiMapper;

    @Autowired
    private ApiSyncService apiSyncService;

    @Test
    void openApiDocsContainsAll36Endpoints() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode paths = objectMapper.readTree(result.getResponse().getContentAsString()).get("paths");
        List<String> expectedPaths = List.of(
                "/auth/public-key", "/auth/login", "/auth/detail", "/auth/logout", "/auth/password",
                "/captcha/generate", "/captcha/verify",
                "/user/add", "/user/list/page", "/user/detail", "/user/edit", "/user/password", "/user/delete",
                "/role/add", "/role/list/page", "/role/list/enabled",
                "/role/config", "/role/config/detail", "/role/api/config", "/role/api/config/detail",
                "/role/detail", "/role/edit", "/role/delete",
                "/menu/add", "/menu/tree", "/menu/edit", "/menu/detail", "/menu/delete",
                "/menu/button/list", "/menu/button/tree/enabled",
                "/api/add", "/api/list/page", "/api/detail",
                "/api/edit", "/api/delete", "/api/list/enabled"
        );
        for (String expected : expectedPaths) {
            assertTrue(paths.has(expected), "Missing OpenAPI path: " + expected);
        }
    }

    @Test
    void unauthenticatedAndValidationResponsesMatchFastApiContract() throws Exception {
        mockMvc.perform(post("/auth/detail"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("401"))
                .andExpect(jsonPath("$.message").value("unauthorized"))
                .andExpect(jsonPath("$.data").value(nullValue()));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"123\",\"captchaToken\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("-1"))
                .andExpect(jsonPath("$.message").value("请求参数验证失败"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void incrementalApiSyncIsIdempotentAndMatches29ManagedApis() {
        ApiSyncService.SyncResult syncResult = apiSyncService.syncApis();
        assertEquals(29, syncResult.discovered());
        assertEquals(0, syncResult.created());
        assertEquals(0, syncResult.updated());
    }

    @Test
    void fullEndToEndCrudAuthAndRbacFlow() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        String adminUsername = "itadm_" + suffix;
        String normalUsername = "itusr_" + suffix;
        String createdUsername = "itnew_" + suffix;
        String roleName = "测试角色_" + suffix;
        String apiPath = "/it/api/" + suffix;

        Integer tempAdminRoleId = null;
        Integer tempAdminUserId = null;
        Integer tempNormalUserId = null;
        Integer createdUserId = null;
        Integer createdRoleId = null;
        Integer createdMenuId = null;
        Integer createdButtonId = null;
        Integer createdApiId = null;

        try {
            // 准备临时管理员角色与账号
            Role adminRole = new Role();
            adminRole.setName("临时超管_" + suffix);
            adminRole.setStatus(StatusEnum.ENABLED);
            adminRole.setSort(99);
            adminRole.setIsAdmin(true);
            roleMapper.insert(adminRole);
            tempAdminRoleId = adminRole.getId();

            User adminUser = new User();
            adminUser.setUsername(adminUsername);
            adminUser.setPassword(PasswordUtil.hash("admin@2027"));
            adminUser.setStatus(StatusEnum.ENABLED);
            userMapper.insert(adminUser);
            tempAdminUserId = adminUser.getId();

            UserRole adminUr = new UserRole();
            adminUr.setUserId(tempAdminUserId);
            adminUr.setRoleId(tempAdminRoleId);
            userRoleMapper.insert(adminUr);

            // 1. 生成滑块拼图验证码 & 校验原子消费
            MvcResult captchaRes = mockMvc.perform(post("/captcha/generate"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("000000"))
                    .andExpect(jsonPath("$.data.captchaId").isNotEmpty())
                    .andReturn();
            String captchaId1 = objectMapper.readTree(captchaRes.getResponse().getContentAsString())
                    .path("data").path("captchaId").asString();
            String storedJson1 = redisTemplate.opsForValue().get(AppConstants.REDIS_CAPTCHA_PREFIX + captchaId1);
            assertNotNull(storedJson1);
            int targetX1 = objectMapper.readTree(storedJson1).path("x").asInt();

            MvcResult verifyRes1 = mockMvc.perform(post("/captcha/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "captchaId", captchaId1,
                                    "x", targetX1 + 3,
                                    "duration", 620
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.captchaToken").isNotEmpty())
                    .andReturn();
            String verifiedToken1 = objectMapper.readTree(verifyRes1.getResponse().getContentAsString())
                    .path("data").path("captchaToken").asString();
            assertNotNull(redisTemplate.opsForValue().get(AppConstants.REDIS_CAPTCHA_TOKEN_PREFIX + verifiedToken1));
            redisTemplate.delete(AppConstants.REDIS_CAPTCHA_TOKEN_PREFIX + verifiedToken1);

            // 二次校验同一验证码应失败
            mockMvc.perform(post("/captcha/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "captchaId", captchaId1,
                                    "x", targetX1
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("验证码已过期或不存在"));

            // 2. 管理员登录 & /auth/detail
            String token = loginAndGetToken(adminUsername, "admin@2027");

            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(tempAdminUserId))
                    .andExpect(jsonPath("$.data.username").value(adminUsername))
                    .andExpect(jsonPath("$.data.codes").isArray());

            // 3. Api CRUD（含 group & method）
            mockMvc.perform(post("/api/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "name", "测试接口_" + suffix,
                                    "group", "测试分组",
                                    "method", "post",
                                    "path", apiPath,
                                    "status", 1
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            Api createdApi = apiMapper.selectOne(
                    new LambdaQueryWrapper<Api>().eq(Api::getMethod, "POST").eq(Api::getPath, apiPath)
            );
            assertNotNull(createdApi);
            assertEquals("测试分组", createdApi.getGroup());
            createdApiId = createdApi.getId();

            mockMvc.perform(post("/api/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "current", 1,
                                    "size", 10,
                                    "group", "测试分组",
                                    "method", "POST",
                                    "path", apiPath,
                                    "status", 1
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.total").value(1))
                    .andExpect(jsonPath("$.data.records[0].path").value(apiPath))
                    .andExpect(jsonPath("$.data.records[0].group").value("测试分组"))
                    .andExpect(jsonPath("$.data.records[0].method").value("POST"));

            mockMvc.perform(post("/api/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdApiId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.path").value(apiPath));

            mockMvc.perform(post("/api/edit")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "id", createdApiId,
                                    "name", "更新接口_" + suffix,
                                    "group", "测试分组",
                                    "method", "POST",
                                    "path", apiPath,
                                    "status", 1
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            mockMvc.perform(post("/api/list/enabled")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());

            // 4. Menu CRUD（已移除 permissionId）
            mockMvc.perform(post("/menu/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "name", "测试菜单_" + suffix,
                                    "sort", 10,
                                    "status", 1,
                                    "type", 1,
                                    "parentId", 0
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            Menu createdMenu = menuMapper.selectOne(
                    new LambdaQueryWrapper<Menu>().eq(Menu::getName, "测试菜单_" + suffix)
            );
            assertNotNull(createdMenu);
            createdMenuId = createdMenu.getId();

            mockMvc.perform(post("/menu/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "name", "测试按钮_" + suffix,
                                    "sort", 1,
                                    "status", 1,
                                    "type", 2,
                                    "parentId", createdMenuId
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            Menu createdButton = menuMapper.selectOne(
                    new LambdaQueryWrapper<Menu>().eq(Menu::getName, "测试按钮_" + suffix)
            );
            assertNotNull(createdButton);
            createdButtonId = createdButton.getId();

            mockMvc.perform(post("/menu/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdMenuId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(createdMenuId))
                    .andExpect(jsonPath("$.data.permissionId").doesNotExist());

            // 5. Role CRUD + 菜单配置 + 接口配置（method + path）
            mockMvc.perform(post("/role/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "name", roleName,
                                    "status", 1,
                                    "sort", 5
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            Role createdRole = roleMapper.selectOne(
                    new LambdaQueryWrapper<Role>().eq(Role::getName, roleName)
            );
            assertNotNull(createdRole);
            createdRoleId = createdRole.getId();

            mockMvc.perform(post("/role/config")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "id", createdRoleId,
                                    "menuIds", List.of(createdMenuId, createdButtonId)
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            mockMvc.perform(post("/role/config/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdRoleId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data", containsInAnyOrder(createdMenuId, createdButtonId)));

            // 6. 创建普通用户绑定该角色，验证未配置 API 前 403，配置后 200
            mockMvc.perform(post("/user/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "username", createdUsername,
                                    "password", encryptPassword("pass123456"),
                                    "status", 1,
                                    "roleIds", List.of(createdRoleId)
                            ))))
                    .andExpect(status().isOk());

            User createdUser = userMapper.selectOne(
                    new LambdaQueryWrapper<User>().eq(User::getUsername, createdUsername)
            );
            assertNotNull(createdUser);
            createdUserId = createdUser.getId();

            String normalToken = loginAndGetToken(createdUsername, "pass123456");

            // 菜单 codes 正常返回
            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + normalToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.codes", containsInAnyOrder(
                            createdMenu.getCode(), createdButton.getCode()
                    )));

            // 尚未配置 /user/list/page 接口 -> 403
            mockMvc.perform(post("/user/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + normalToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"current\":1,\"size\":10}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("用户无权访问该接口"));

            // 通过 /role/api/config 绑定 POST /user/list/page
            mockMvc.perform(post("/role/api/config")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "id", createdRoleId,
                                    "apis", List.of(Map.of("method", "post", "path", "/user/list/page"))
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            mockMvc.perform(post("/role/api/config/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdRoleId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].method").value("POST"))
                    .andExpect(jsonPath("$.data[0].path").value("/user/list/page"));

            // 绑定后可访问 /user/list/page，但未绑定的 /role/list/page 仍 403
            mockMvc.perform(post("/user/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + normalToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"current\":1,\"size\":10}"))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/role/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + normalToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"current\":1,\"size\":10}"))
                    .andExpect(status().isForbidden());

            // 7. 禁用角色后：立刻失去接口访问权（403）且 /auth/detail 返回空 codes
            mockMvc.perform(post("/role/edit")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "id", createdRoleId,
                                    "name", roleName,
                                    "status", 0,
                                    "sort", 5
                            ))))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/user/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + normalToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"current\":1,\"size\":10}"))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + normalToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.codes", empty()));

            // 8. 无角色用户访问受控接口 -> 403
            User noRoleUser = new User();
            noRoleUser.setUsername(normalUsername);
            noRoleUser.setPassword(PasswordUtil.hash("pass123456"));
            noRoleUser.setStatus(StatusEnum.ENABLED);
            userMapper.insert(noRoleUser);
            tempNormalUserId = noRoleUser.getId();

            String noRoleToken = loginAndGetToken(normalUsername, "pass123456");
            mockMvc.perform(post("/user/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + noRoleToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"current\":1,\"size\":10}"))
                    .andExpect(status().isForbidden());

            // 9. 管理员修改自己密码 + 登出后原 token 失效
            mockMvc.perform(post("/auth/password")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "oldPassword", encryptPassword("admin@2027"),
                                    "newPassword", encryptPassword("admin2026")
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("401"));

            // 10. 清理删除验证（删除角色级联清理 roles_apis & roles_menus）
            String cleanupToken = loginAndGetToken(adminUsername, "admin2026");
            mockMvc.perform(post("/user/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cleanupToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdUserId))))
                    .andExpect(status().isOk());
            createdUserId = null;

            mockMvc.perform(post("/menu/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cleanupToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdButtonId))))
                    .andExpect(status().isOk());
            createdButtonId = null;

            mockMvc.perform(post("/menu/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cleanupToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdMenuId))))
                    .andExpect(status().isOk());
            createdMenuId = null;

            mockMvc.perform(post("/role/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cleanupToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdRoleId))))
                    .andExpect(status().isOk());
            assertEquals(0L, roleApiMapper.selectCount(new LambdaQueryWrapper<RoleApi>().eq(RoleApi::getRoleId, createdRoleId)));
            createdRoleId = null;

            mockMvc.perform(post("/api/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cleanupToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdApiId))))
                    .andExpect(status().isOk());
            createdApiId = null;
        } finally {
            if (createdUserId != null) {
                StpUtil.logout(createdUserId);
                userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, createdUserId));
                userMapper.deleteById(createdUserId);
            }
            if (tempNormalUserId != null) {
                StpUtil.logout(tempNormalUserId);
                userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, tempNormalUserId));
                userMapper.deleteById(tempNormalUserId);
            }
            if (tempAdminUserId != null) {
                StpUtil.logout(tempAdminUserId);
                userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, tempAdminUserId));
                userMapper.deleteById(tempAdminUserId);
            }
            if (createdRoleId != null) {
                roleApiMapper.delete(new LambdaQueryWrapper<RoleApi>().eq(RoleApi::getRoleId, createdRoleId));
                roleMenuMapper.delete(new LambdaQueryWrapper<RoleMenu>().eq(RoleMenu::getRoleId, createdRoleId));
                roleMapper.deleteById(createdRoleId);
            }
            if (tempAdminRoleId != null) {
                roleApiMapper.delete(new LambdaQueryWrapper<RoleApi>().eq(RoleApi::getRoleId, tempAdminRoleId));
                roleMenuMapper.delete(new LambdaQueryWrapper<RoleMenu>().eq(RoleMenu::getRoleId, tempAdminRoleId));
                roleMapper.deleteById(tempAdminRoleId);
            }
            if (createdButtonId != null) {
                menuMapper.deleteById(createdButtonId);
            }
            if (createdMenuId != null) {
                menuMapper.deleteById(createdMenuId);
            }
            if (createdApiId != null) {
                apiMapper.deleteById(createdApiId);
            }
        }
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult captchaRes = mockMvc.perform(post("/captcha/generate"))
                .andExpect(status().isOk())
                .andReturn();
        String captchaId = objectMapper.readTree(captchaRes.getResponse().getContentAsString())
                .path("data").path("captchaId").asString();
        String storedJson = redisTemplate.opsForValue().get(AppConstants.REDIS_CAPTCHA_PREFIX + captchaId);
        assertNotNull(storedJson);
        int targetX = objectMapper.readTree(storedJson).path("x").asInt();

        MvcResult verifyRes = mockMvc.perform(post("/captcha/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "captchaId", captchaId,
                                "x", targetX,
                                "duration", 500
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.captchaToken").isNotEmpty())
                .andReturn();
        String captchaToken = objectMapper.readTree(verifyRes.getResponse().getContentAsString())
                .path("data").path("captchaToken").asString();

        MvcResult loginRes = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", encryptPassword(password),
                                "captchaToken", captchaToken
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        return objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .path("data").path("token").asString();
    }

    private String encryptPassword(String plainText) throws Exception {
        MvcResult keyRes = mockMvc.perform(post("/auth/public-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publicKey").isNotEmpty())
                .andReturn();
        String publicKey = objectMapper.readTree(keyRes.getResponse().getContentAsString())
                .path("data").path("publicKey").asString();
        return RsaCryptoUtil.encrypt(plainText, publicKey);
    }
}
