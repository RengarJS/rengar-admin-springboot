package com.rengar.module;

import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.exception.BusinessException;
import com.rengar.module.menu.dto.MenuTreeResponse;
import com.rengar.module.menu.entity.Menu;
import com.rengar.module.menu.mapper.MenuMapper;
import com.rengar.module.menu.service.MenuService;
import com.rengar.module.role.dto.RoleApiItem;
import com.rengar.module.role.dto.RoleConfigApiRequest;
import com.rengar.module.role.dto.RoleConfigMenuRequest;
import com.rengar.module.role.dto.RoleEditRequest;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.mapper.RoleApiMapper;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.role.mapper.RoleMenuMapper;
import com.rengar.module.role.service.RoleService;
import com.rengar.module.user.mapper.UserRoleMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MenuAndRoleUnitTests {

    @Mock
    private MenuMapper menuMapper;

    @InjectMocks
    private MenuService menuService;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private RoleMenuMapper roleMenuMapper;

    @Mock
    private RoleApiMapper roleApiMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @InjectMocks
    private RoleService roleService;

    @Test
    void menuTreeBuildsHierarchyAndSortsRoots() {
        Menu root2 = new Menu();
        root2.setId(2);
        root2.setName("系统管理");
        root2.setSort(2);
        root2.setParentId(0);
        root2.setType(MenuTypeEnum.MENU);
        root2.setStatus(StatusEnum.ENABLED);
        root2.setCode("menu0002");

        Menu root1 = new Menu();
        root1.setId(1);
        root1.setName("首页");
        root1.setSort(1);
        root1.setParentId(0);
        root1.setType(MenuTypeEnum.MENU);
        root1.setStatus(StatusEnum.ENABLED);
        root1.setCode("menu0001");

        Menu child = new Menu();
        child.setId(3);
        child.setName("用户管理");
        child.setSort(1);
        child.setParentId(2);
        child.setType(MenuTypeEnum.MENU);
        child.setStatus(StatusEnum.ENABLED);
        child.setCode("menu0003");

        when(menuMapper.selectList(any())).thenReturn(List.of(root2, root1, child));

        List<MenuTreeResponse> tree = menuService.tree().getData();
        assertEquals(2, tree.size());
        assertEquals(1, tree.get(0).getId());
        assertNull(tree.get(0).getChildren());
        assertEquals(2, tree.get(1).getId());
        assertNotNull(tree.get(1).getChildren());
        assertEquals(1, tree.get(1).getChildren().size());
        assertEquals(3, tree.get(1).getChildren().get(0).getId());
    }

    @Test
    void adminRoleCannotBeModifiedDeletedOrConfigured() {
        Role adminRole = new Role();
        adminRole.setId(1);
        adminRole.setName("超级管理员");
        adminRole.setIsAdmin(true);
        when(roleMapper.selectById(1)).thenReturn(adminRole);

        RoleEditRequest editReq = new RoleEditRequest();
        editReq.setId(1);
        editReq.setName("其他名称");
        BusinessException editEx = assertThrows(BusinessException.class, () -> roleService.update(editReq));
        assertEquals(HttpStatus.BAD_REQUEST, editEx.getStatus());
        assertEquals("不能修改管理员角色", editEx.getMessage());

        BusinessException removeEx = assertThrows(BusinessException.class, () -> roleService.remove(1));
        assertEquals(HttpStatus.BAD_REQUEST, removeEx.getStatus());
        assertEquals("不能删除管理员角色", removeEx.getMessage());

        RoleConfigMenuRequest configReq = new RoleConfigMenuRequest();
        configReq.setId(1);
        configReq.setMenuIds(List.of(1));
        BusinessException configEx = assertThrows(BusinessException.class, () -> roleService.configMenu(configReq));
        assertEquals(HttpStatus.BAD_REQUEST, configEx.getStatus());
        assertEquals("管理员角色禁止修改", configEx.getMessage());

        RoleConfigApiRequest apiConfigReq = new RoleConfigApiRequest();
        apiConfigReq.setId(1);
        apiConfigReq.setApis(List.of(new RoleApiItem("POST", "/user/list/page")));
        BusinessException apiConfigEx = assertThrows(BusinessException.class, () -> roleService.configApis(apiConfigReq));
        assertEquals(HttpStatus.BAD_REQUEST, apiConfigEx.getStatus());
        assertEquals("管理员角色禁止修改", apiConfigEx.getMessage());
    }
}
