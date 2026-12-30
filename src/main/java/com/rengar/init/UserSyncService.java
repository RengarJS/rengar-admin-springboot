package com.rengar.init;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.util.PasswordUtil;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.user.entity.User;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserMapper;
import com.rengar.module.user.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 初始化默认超级管理员角色与账号（对应 rengar-admin-fastapi app/init/sync_user.py）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserSyncService {

    private final RoleMapper roleMapper;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;

    @Transactional(rollbackFor = Exception.class)
    public void syncAdminUser() {
        Role adminRole = roleMapper.selectOne(
                new LambdaQueryWrapper<Role>()
                        .eq(Role::getIsAdmin, true)
                        .last("LIMIT 1")
        );

        if (adminRole == null) {
            log.info("创建超级管理员角色...");
            adminRole = new Role();
            adminRole.setName("超级管理员");
            adminRole.setStatus(StatusEnum.ENABLED);
            adminRole.setSort(1);
            adminRole.setIsAdmin(true);
            roleMapper.insert(adminRole);
            log.info("超级管理员角色创建成功，ID: {}", adminRole.getId());
        } else {
            log.info("超级管理员角色已存在，ID: {}", adminRole.getId());
        }

        User adminUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, "admin")
                        .last("LIMIT 1")
        );

        if (adminUser == null) {
            log.info("创建管理员用户...");
            adminUser = new User();
            adminUser.setUsername("admin");
            adminUser.setPassword(PasswordUtil.hash("admin@2027"));
            adminUser.setStatus(StatusEnum.ENABLED);
            userMapper.insert(adminUser);
            log.info("管理员用户创建成功，ID: {}", adminUser.getId());
        } else {
            log.info("管理员用户已存在，ID: {}", adminUser.getId());
        }

        Long bindingCount = userRoleMapper.selectCount(
                new LambdaQueryWrapper<UserRole>()
                        .eq(UserRole::getUserId, adminUser.getId())
                        .eq(UserRole::getRoleId, adminRole.getId())
        );

        if (bindingCount == null || bindingCount == 0) {
            log.info("关联用户到管理员角色...");
            UserRole userRole = new UserRole();
            userRole.setUserId(adminUser.getId());
            userRole.setRoleId(adminRole.getId());
            userRoleMapper.insert(userRole);
            log.info("用户与管理员角色关联成功");
        } else {
            log.info("用户已关联到管理员角色");
        }

        log.info("初始化完成！管理员账号: admin，默认密码: admin@2027");
    }
}
