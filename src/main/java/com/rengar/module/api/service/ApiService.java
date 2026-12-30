package com.rengar.module.api.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.PageUtil;
import com.rengar.module.api.dto.ApiAddRequest;
import com.rengar.module.api.dto.ApiDetailResponse;
import com.rengar.module.api.dto.ApiEditRequest;
import com.rengar.module.api.dto.ApiListPageRequest;
import com.rengar.module.api.entity.Api;
import com.rengar.module.api.mapper.ApiMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

/**
 * 接口管理业务服务（与 rengar-admin-fastapi app/services/api.py 1:1 一致）
 */
@Service
@RequiredArgsConstructor
public class ApiService {

    private final ApiMapper apiMapper;

    public ApiResponse<Boolean> create(ApiAddRequest data) {
        String method = normalizeMethod(data.getMethod());
        String group = StringUtils.hasText(data.getGroup()) ? data.getGroup().trim() : "默认分组";

        Long existingCount = apiMapper.selectCount(
                new LambdaQueryWrapper<Api>()
                        .eq(Api::getMethod, method)
                        .eq(Api::getPath, data.getPath())
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("接口 '" + method + " " + data.getPath() + "' 已存在");
        }

        Api api = new Api();
        api.setName(data.getName());
        api.setGroup(group);
        api.setMethod(method);
        api.setPath(data.getPath());
        api.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        apiMapper.insert(api);

        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> update(ApiEditRequest data) {
        Api api = apiMapper.selectById(data.getId());
        if (api == null) {
            throw BusinessException.notFound("接口不存在");
        }

        String method = normalizeMethod(data.getMethod());
        String group = StringUtils.hasText(data.getGroup()) ? data.getGroup().trim() : "默认分组";

        Long existingCount = apiMapper.selectCount(
                new LambdaQueryWrapper<Api>()
                        .eq(Api::getMethod, method)
                        .eq(Api::getPath, data.getPath())
                        .ne(Api::getId, data.getId())
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("接口 '" + method + " " + data.getPath() + "' 已存在");
        }

        api.setName(data.getName());
        api.setGroup(group);
        api.setMethod(method);
        api.setPath(data.getPath());
        api.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        apiMapper.updateById(api);

        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> remove(Integer id) {
        Api api = apiMapper.selectById(id);
        if (api == null) {
            throw BusinessException.notFound("接口不存在");
        }

        apiMapper.deleteById(id);
        return ResponseUtil.success(true);
    }

    public ApiResponse<ApiDetailResponse> detail(Integer id) {
        Api api = apiMapper.selectById(id);
        if (api == null) {
            throw BusinessException.notFound("接口不存在");
        }
        return ResponseUtil.success(ApiDetailResponse.fromEntity(api));
    }

    public ApiResponse<BasePageResponse<ApiDetailResponse>> listPage(ApiListPageRequest pageRequest) {
        LambdaQueryWrapper<Api> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(pageRequest.getName())) {
            wrapper.like(Api::getName, pageRequest.getName());
        }
        if (StringUtils.hasText(pageRequest.getGroup())) {
            wrapper.like(Api::getGroup, pageRequest.getGroup());
        }
        if (StringUtils.hasText(pageRequest.getMethod())) {
            wrapper.like(Api::getMethod, pageRequest.getMethod().trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(pageRequest.getPath())) {
            wrapper.like(Api::getPath, pageRequest.getPath());
        }
        if (pageRequest.getStatus() != null) {
            wrapper.eq(Api::getStatus, pageRequest.getStatus());
        }
        wrapper.orderByAsc(Api::getId);

        Page<Api> page = apiMapper.selectPage(
                new Page<>(pageRequest.getCurrent(), pageRequest.getSize()),
                wrapper
        );
        return ResponseUtil.success(PageUtil.toPageResponse(page, ApiDetailResponse::fromEntity));
    }

    public ApiResponse<List<ApiDetailResponse>> listEnabled() {
        List<Api> apis = apiMapper.selectList(
                new LambdaQueryWrapper<Api>()
                        .eq(Api::getStatus, StatusEnum.ENABLED)
                        .orderByAsc(Api::getGroup, Api::getPath, Api::getMethod)
        );
        List<ApiDetailResponse> responses = apis.stream()
                .map(ApiDetailResponse::fromEntity)
                .toList();
        return ResponseUtil.success(responses);
    }

    private String normalizeMethod(String rawMethod) {
        if (!StringUtils.hasText(rawMethod)) {
            return "POST";
        }
        return rawMethod.trim().toUpperCase(Locale.ROOT);
    }
}
