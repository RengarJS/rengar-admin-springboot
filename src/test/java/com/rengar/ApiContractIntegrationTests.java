package com.rengar;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.AppConstants;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.util.PasswordUtil;
import com.rengar.module.menu.entity.Menu;
import com.rengar.module.menu.mapper.MenuMapper;
import com.rengar.module.permission.entity.Permission;
import com.rengar.module.permission.mapper.PermissionMapper;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.entity.RoleMenu;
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
 * 端到端 API 契约集成测试：验证所有 27 个接口与 rengar-admin-fastapi 1:1 一致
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
    private MenuMapper menuMapper;

    @Autowired
    private PermissionMapper permissionMapper;

    @Test
    void openApiDocsContainsAll33Endpoints() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode paths = objectMapper.readTree(result.getResponse().getContentAsString()).get("paths");
        List<String> expectedPaths = List.of(
                "/auth/login", "/auth/detail", "/auth/logout", "/auth/password",
                "/captcha/generate", "/captcha/verify",
                "/user/add", "/user/list/page", "/user/detail", "/user/edit", "/user/password", "/user/delete",
                "/role/add", "/role/list/page", "/role/list/enabled", "/role/config", "/role/config/detail",
                "/role/detail", "/role/edit", "/role/delete",
                "/menu/add", "/menu/tree", "/menu/edit", "/menu/detail", "/menu/delete",
                "/menu/button/list", "/menu/button/tree/enabled",
                "/permission/add", "/permission/list/page", "/permission/detail",
                "/permission/edit", "/permission/delete", "/permission/list/enabled"
        );
        for (String expected : expectedPaths) {
            assertTrue(paths.has(expected), "Missing OpenAPI path: " + expected);
        }
    }

    @Test
    void unauthenticatedAndValidationResponsesMatchFastApiContract() throws Exception {
        // 未认证返回 HTTP 401 + {"code":"401","message":"unauthorized","data":null}
        mockMvc.perform(post("/auth/detail"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("401"))
                .andExpect(jsonPath("$.message").value("unauthorized"))
                .andExpect(jsonPath("$.data").value(nullValue()));

        // 参数验证失败返回 HTTP 400 + {"code":"-1","message":"请求参数验证失败","data":null}
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"123\",\"captchaToken\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("-1"))
                .andExpect(jsonPath("$.message").value("请求参数验证失败"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void fullEndToEndCrudAuthAndRbacFlow() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        String adminUsername = "itadm_" + suffix;
        String normalUsername = "itusr_" + suffix;
        String createdUsername = "itnew_" + suffix;
        String roleName = "测试角色_" + suffix;
        String permPath = "/it/perm/" + suffix;

        Integer tempAdminRoleId = null;
        Integer tempAdminUserId = null;
        Integer tempNormalUserId = null;
        Integer createdUserId = null;
        Integer createdRoleId = null;
        Integer createdMenuId = null;
        Integer createdButtonId = null;
        Integer createdPermId = null;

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
            adminUser.setPassword(PasswordUtil.hash("admin2025"));
            adminUser.setStatus(StatusEnum.ENABLED);
            userMapper.insert(adminUser);
            tempAdminUserId = adminUser.getId();

            UserRole adminUr = new UserRole();
            adminUr.setUserId(tempAdminUserId);
            adminUr.setRoleId(tempAdminRoleId);
            userRoleMapper.insert(adminUr);

            // 1. 生成滑块拼图验证码 & 校验一次性消费
            MvcResult captchaRes = mockMvc.perform(post("/captcha/generate"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("000000"))
                    .andExpect(jsonPath("$.data.captchaId").isNotEmpty())
                    .andExpect(jsonPath("$.data.backgroundImage", startsWith("data:image/png;base64,")))
                    .andExpect(jsonPath("$.data.puzzleImage", startsWith("data:image/png;base64,")))
                    .andExpect(jsonPath("$.data.width").value(320))
                    .andExpect(jsonPath("$.data.height").value(160))
                    .andExpect(jsonPath("$.data.puzzleSize").value(56))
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

            // 2. 登录（使用新验证码）
            String token = loginAndGetToken(adminUsername, "admin2025");

            // 3. /auth/detail
            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(tempAdminUserId))
                    .andExpect(jsonPath("$.data.username").value(adminUsername))
                    .andExpect(jsonPath("$.data.codes").isArray());

            // 4. Permission CRUD
            mockMvc.perform(post("/permission/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "name", "测试权限_" + suffix,
                                    "path", permPath,
                                    "status", 1
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            Permission createdPerm = permissionMapper.selectOne(
                    new LambdaQueryWrapper<Permission>().eq(Permission::getPath, permPath)
            );
            assertNotNull(createdPerm);
            createdPermId = createdPerm.getId();

            mockMvc.perform(post("/permission/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "current", 1,
                                    "size", 10,
                                    "path", permPath,
                                    "status", 1
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.total").value(1))
                    .andExpect(jsonPath("$.data.records[0].path").value(permPath));

            mockMvc.perform(post("/permission/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdPermId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.path").value(permPath));

            mockMvc.perform(post("/permission/edit")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "id", createdPermId,
                                    "name", "更新权限_" + suffix,
                                    "path", permPath,
                                    "status", 1
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            mockMvc.perform(post("/permission/list/enabled")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());

            // 5. Menu CRUD + Tree + Buttons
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
            assertTrue(createdMenu.getCode().startsWith("menu"));

            mockMvc.perform(post("/menu/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "name", "测试按钮_" + suffix,
                                    "sort", 1,
                                    "status", 1,
                                    "type", 2,
                                    "parentId", createdMenuId,
                                    "permissionId", createdPermId
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            Menu createdButton = menuMapper.selectOne(
                    new LambdaQueryWrapper<Menu>().eq(Menu::getName, "测试按钮_" + suffix)
            );
            assertNotNull(createdButton);
            createdButtonId = createdButton.getId();
            assertTrue(createdButton.getCode().startsWith("btn"));

            // 删除有子节点的菜单应被拒绝
            mockMvc.perform(post("/menu/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdMenuId))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("菜单下有子菜单，不能删除"));

            mockMvc.perform(post("/menu/tree")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());

            mockMvc.perform(post("/menu/button/tree/enabled")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());

            mockMvc.perform(post("/menu/button/list")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("parentId", createdMenuId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].id").value(createdButtonId));

            mockMvc.perform(post("/menu/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdMenuId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(createdMenuId))
                    .andExpect(jsonPath("$.data.code").doesNotExist());

            // 6. Role CRUD + Config Menu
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

            mockMvc.perform(post("/role/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "current", 1,
                                    "size", 10,
                                    "name", roleName
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.total").value(1));

            mockMvc.perform(post("/role/list/enabled")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());

            // 7. User CRUD + Password + Validation
            mockMvc.perform(post("/user/add")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "username", createdUsername,
                                    "password", "pass123456",
                                    "status", 1,
                                    "roleIds", List.of(createdRoleId)
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            User createdUser = userMapper.selectOne(
                    new LambdaQueryWrapper<User>().eq(User::getUsername, createdUsername)
            );
            assertNotNull(createdUser);
            createdUserId = createdUser.getId();

            mockMvc.perform(post("/user/list/page")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "current", 1,
                                    "size", 10,
                                    "username", createdUsername
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.total").value(1))
                    .andExpect(jsonPath("$.data.records[0].roleIds").doesNotExist());

            mockMvc.perform(post("/user/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdUserId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.roleIds[0]").value(createdRoleId));

            // 两次密码不一致 -> HTTP 400
            mockMvc.perform(post("/user/password")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "id", createdUserId,
                                    "newPassword", "newpass123",
                                    "confirmPassword", "mismatch123"
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("请求参数验证失败"));

            mockMvc.perform(post("/user/password")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "id", createdUserId,
                                    "newPassword", "newpass123",
                                    "confirmPassword", "newpass123"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            // 普通用户登录后检查 /auth/detail 返回其角色菜单 codes
            String normalToken = loginAndGetToken(createdUsername, "newpass123");
            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + normalToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.codes", containsInAnyOrder(
                            createdMenu.getCode(), createdButton.getCode()
                    )));

            // 普通用户无角色访问受限接口测试（创建一个无角色普通用户）
            User noRoleUser = new User();
            noRoleUser.setUsername(normalUsername);
            noRoleUser.setPassword(PasswordUtil.hash("pass123456"));
            noRoleUser.setStatus(StatusEnum.ENABLED);
            userMapper.insert(noRoleUser);
            tempNormalUserId = noRoleUser.getId();

            // 如果 permissions 表中已配置 /user/list/page，无权限用户访问应返回 403
            Permission userListPerm = permissionMapper.selectOne(
                    new LambdaQueryWrapper<Permission>().eq(Permission::getPath, "/user/list/page").last("LIMIT 1")
            );
            if (userListPerm != null && userListPerm.getStatus() == StatusEnum.ENABLED) {
                String noRoleToken = loginAndGetToken(normalUsername, "pass123456");
                mockMvc.perform(post("/user/list/page")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + noRoleToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"current\":1,\"size\":10}"))
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.code").value("-1"))
                        .andExpect(jsonPath("$.message").value("用户无权限访问该功能"));
            }

            // 8. 管理员修改自己密码 + 登出后原 token 失效
            mockMvc.perform(post("/auth/password")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "oldPassword", "admin2025",
                                    "newPassword", "admin2026"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            // 原 token 已失效 -> 401
            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("401"));

            // 用新密码重新登录并登出
            String newToken = loginAndGetToken(adminUsername, "admin2026");
            mockMvc.perform(post("/auth/logout")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + newToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));

            mockMvc.perform(post("/auth/detail")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + newToken))
                    .andExpect(status().isUnauthorized());

            // 清理业务接口删除流程验证
            String cleanupToken = loginAndGetToken(adminUsername, "admin2026");
            mockMvc.perform(post("/user/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cleanupToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdUserId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(true));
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
            createdRoleId = null;

            mockMvc.perform(post("/permission/delete")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cleanupToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("id", createdPermId))))
                    .andExpect(status().isOk());
            createdPermId = null;
        } finally {
            // 清理测试产生的数据与 Sa-Token Redis 会话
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
                roleMenuMapper.delete(new LambdaQueryWrapper<RoleMenu>().eq(RoleMenu::getRoleId, createdRoleId));
                roleMapper.deleteById(createdRoleId);
            }
            if (tempAdminRoleId != null) {
                roleMenuMapper.delete(new LambdaQueryWrapper<RoleMenu>().eq(RoleMenu::getRoleId, tempAdminRoleId));
                roleMapper.deleteById(tempAdminRoleId);
            }
            if (createdButtonId != null) {
                menuMapper.deleteById(createdButtonId);
            }
            if (createdMenuId != null) {
                menuMapper.deleteById(createdMenuId);
            }
            if (createdPermId != null) {
                permissionMapper.deleteById(createdPermId);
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
                                "password", password,
                                "captchaToken", captchaToken
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        return objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .path("data").path("token").asString();
    }
}
