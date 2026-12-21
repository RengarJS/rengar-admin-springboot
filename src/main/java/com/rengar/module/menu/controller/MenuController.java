package com.rengar.module.menu.controller;

import com.rengar.common.dto.BasePrimaryKeyRequest;
import com.rengar.common.response.ApiResponse;
import com.rengar.module.menu.dto.MenuAddRequest;
import com.rengar.module.menu.dto.MenuButtonListRequest;
import com.rengar.module.menu.dto.MenuButtonListResponse;
import com.rengar.module.menu.dto.MenuDetailResponse;
import com.rengar.module.menu.dto.MenuEditRequest;
import com.rengar.module.menu.dto.MenuTreeResponse;
import com.rengar.module.menu.service.MenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 菜单管理接口
 */
@Tag(name = "菜单")
@RestController
@RequestMapping("/menu")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    @Operation(summary = "新增菜单")
    @PostMapping("/add")
    public ApiResponse<Boolean> add(@Valid @RequestBody MenuAddRequest request) {
        return menuService.add(request);
    }

    @Operation(summary = "菜单树")
    @PostMapping("/tree")
    public ApiResponse<List<MenuTreeResponse>> tree() {
        return menuService.tree();
    }

    @Operation(summary = "更新菜单")
    @PostMapping("/edit")
    public ApiResponse<Boolean> update(@Valid @RequestBody MenuEditRequest request) {
        return menuService.update(request);
    }

    @Operation(summary = "菜单详情")
    @PostMapping("/detail")
    public ApiResponse<MenuDetailResponse> detail(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return menuService.detail(request.getId());
    }

    @Operation(summary = "删除菜单")
    @PostMapping("/delete")
    public ApiResponse<Boolean> remove(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return menuService.remove(request.getId());
    }

    @Operation(summary = "根据菜单ID查询子按钮")
    @PostMapping("/button/list")
    public ApiResponse<List<MenuButtonListResponse>> buttonList(@Valid @RequestBody MenuButtonListRequest request) {
        return menuService.buttons(request);
    }

    @Operation(summary = "获取已启用的菜单按钮树")
    @PostMapping("/button/tree/enabled")
    public ApiResponse<List<MenuTreeResponse>> buttonTreeEnabled() {
        return menuService.enabledTree();
    }
}
