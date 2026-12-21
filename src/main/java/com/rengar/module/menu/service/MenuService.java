package com.rengar.module.menu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.module.menu.dto.MenuAddRequest;
import com.rengar.module.menu.dto.MenuButtonListRequest;
import com.rengar.module.menu.dto.MenuButtonListResponse;
import com.rengar.module.menu.dto.MenuDetailResponse;
import com.rengar.module.menu.dto.MenuEditRequest;
import com.rengar.module.menu.dto.MenuTreeResponse;
import com.rengar.module.menu.entity.Menu;
import com.rengar.module.menu.mapper.MenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 菜单管理业务服务（与 rengar-admin-fastapi app/services/menu.py 1:1 一致）
 */
@Service
@RequiredArgsConstructor
public class MenuService {

    private final MenuMapper menuMapper;

    public ApiResponse<Boolean> add(MenuAddRequest data) {
        String code = generateUniqueCode(data.getType());

        Long existingCount = menuMapper.selectCount(
                new LambdaQueryWrapper<Menu>().eq(Menu::getCode, code)
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("Code '" + code + "' 已存在");
        }

        Menu menu = new Menu();
        menu.setName(data.getName());
        menu.setSort(data.getSort() != null ? data.getSort() : 1);
        menu.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        menu.setType(data.getType());
        menu.setParentId(data.getParentId());
        menu.setPermissionId(data.getPermissionId());
        menu.setCode(code);
        menuMapper.insert(menu);

        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> update(MenuEditRequest data) {
        Menu menu = menuMapper.selectById(data.getId());
        if (menu == null) {
            throw BusinessException.notFound("菜单不存在");
        }

        // 更新时保护 code 不被修改
        menu.setName(data.getName());
        menu.setSort(data.getSort() != null ? data.getSort() : 1);
        menu.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        menu.setType(data.getType());
        menu.setParentId(data.getParentId());
        menu.setPermissionId(data.getPermissionId());
        menuMapper.updateById(menu);

        return ResponseUtil.success(true);
    }

    public ApiResponse<MenuDetailResponse> detail(Integer id) {
        Menu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw BusinessException.notFound("菜单不存在");
        }
        return ResponseUtil.success(MenuDetailResponse.fromEntity(menu));
    }

    public ApiResponse<Boolean> remove(Integer id) {
        Menu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw BusinessException.notFound("菜单不存在");
        }

        Long subMenuCount = menuMapper.selectCount(
                new LambdaQueryWrapper<Menu>().eq(Menu::getParentId, id)
        );
        if (subMenuCount != null && subMenuCount > 0) {
            throw BusinessException.badRequest("菜单下有子菜单，不能删除");
        }

        menuMapper.deleteById(id);
        return ResponseUtil.success(true);
    }

    public ApiResponse<List<MenuTreeResponse>> tree() {
        List<Menu> allMenus = menuMapper.selectList(
                new LambdaQueryWrapper<Menu>()
                        .eq(Menu::getType, MenuTypeEnum.MENU)
                        .orderByAsc(Menu::getParentId, Menu::getSort)
        );
        return ResponseUtil.success(buildMenuTree(allMenus));
    }

    public ApiResponse<List<MenuTreeResponse>> enabledTree() {
        List<Menu> allMenus = menuMapper.selectList(
                new LambdaQueryWrapper<Menu>()
                        .eq(Menu::getStatus, StatusEnum.ENABLED)
                        .orderByAsc(Menu::getParentId, Menu::getSort)
        );
        return ResponseUtil.success(buildMenuTree(allMenus));
    }

    public ApiResponse<List<MenuButtonListResponse>> buttons(MenuButtonListRequest data) {
        List<Menu> buttons = menuMapper.selectList(
                new LambdaQueryWrapper<Menu>()
                        .eq(Menu::getParentId, data.getParentId())
                        .eq(Menu::getType, MenuTypeEnum.BUTTON)
                        .orderByAsc(Menu::getSort)
        );
        List<MenuButtonListResponse> responses = buttons.stream()
                .map(MenuButtonListResponse::fromEntity)
                .toList();
        return ResponseUtil.success(responses);
    }

    /**
     * 自动生成唯一 code：菜单以 menu 开头，按钮以 btn 开头，后跟 4 位数字（不足补 0）
     */
    String generateUniqueCode(MenuTypeEnum menuType) {
        String prefix = menuType == MenuTypeEnum.MENU ? "menu" : "btn";
        List<Menu> existingMenus = menuMapper.selectList(
                new LambdaQueryWrapper<Menu>()
                        .select(Menu::getCode)
                        .eq(Menu::getType, menuType)
                        .likeRight(Menu::getCode, prefix)
        );

        int maxNum = 0;
        Pattern pattern = Pattern.compile("^" + prefix + "(\\d{4})");
        for (Menu item : existingMenus) {
            if (item.getCode() == null) {
                continue;
            }
            Matcher matcher = pattern.matcher(item.getCode());
            if (matcher.find()) {
                int num = Integer.parseInt(matcher.group(1));
                if (num > maxNum) {
                    maxNum = num;
                }
            }
        }

        return String.format("%s%04d", prefix, maxNum + 1);
    }

    List<MenuTreeResponse> buildMenuTree(List<Menu> menus) {
        Map<Integer, MenuTreeNode> nodeMap = new LinkedHashMap<>();
        for (Menu menu : menus) {
            nodeMap.put(menu.getId(), new MenuTreeNode(menu, new ArrayList<>()));
        }

        List<MenuTreeNode> roots = new ArrayList<>();
        for (Menu menu : menus) {
            MenuTreeNode node = nodeMap.get(menu.getId());
            if (menu.getParentId() != null && menu.getParentId() == 0) {
                roots.add(node);
            } else {
                MenuTreeNode parent = nodeMap.get(menu.getParentId());
                if (parent != null) {
                    parent.children().add(node);
                }
            }
        }

        roots.sort(Comparator.comparingInt(n -> n.menu().getSort() != null ? n.menu().getSort() : 0));

        return roots.stream().map(this::convertTreeNode).toList();
    }

    private MenuTreeResponse convertTreeNode(MenuTreeNode node) {
        Menu menu = node.menu();
        List<MenuTreeResponse> children = node.children().isEmpty()
                ? null
                : node.children().stream().map(this::convertTreeNode).toList();

        return new MenuTreeResponse(
                menu.getId(),
                menu.getName(),
                menu.getSort(),
                menu.getStatus(),
                menu.getType(),
                menu.getParentId(),
                menu.getCode(),
                menu.getPermissionId(),
                menu.getCreatedAt(),
                menu.getUpdatedAt(),
                children
        );
    }

    private record MenuTreeNode(Menu menu, List<MenuTreeNode> children) {
    }
}
