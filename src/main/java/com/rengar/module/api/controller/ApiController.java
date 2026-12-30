package com.rengar.module.api.controller;

import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.dto.BasePrimaryKeyRequest;
import com.rengar.common.response.ApiResponse;
import com.rengar.module.api.dto.ApiAddRequest;
import com.rengar.module.api.dto.ApiDetailResponse;
import com.rengar.module.api.dto.ApiEditRequest;
import com.rengar.module.api.dto.ApiListPageRequest;
import com.rengar.module.api.service.ApiService;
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
 * 接口管理控制器
 */
@Tag(name = "接口")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final ApiService apiService;

    @Operation(summary = "新增接口")
    @PostMapping("/add")
    public ApiResponse<Boolean> add(@Valid @RequestBody ApiAddRequest request) {
        return apiService.create(request);
    }

    @Operation(summary = "接口列表")
    @PostMapping("/list/page")
    public ApiResponse<BasePageResponse<ApiDetailResponse>> listPage(
            @Valid @RequestBody ApiListPageRequest request
    ) {
        return apiService.listPage(request);
    }

    @Operation(summary = "接口详情")
    @PostMapping("/detail")
    public ApiResponse<ApiDetailResponse> detail(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return apiService.detail(request.getId());
    }

    @Operation(summary = "更新接口")
    @PostMapping("/edit")
    public ApiResponse<Boolean> update(@Valid @RequestBody ApiEditRequest request) {
        return apiService.update(request);
    }

    @Operation(summary = "删除接口")
    @PostMapping("/delete")
    public ApiResponse<Boolean> remove(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return apiService.remove(request.getId());
    }

    @Operation(summary = "获取启用的接口")
    @PostMapping("/list/enabled")
    public ApiResponse<List<ApiDetailResponse>> enabledList() {
        return apiService.listEnabled();
    }
}
