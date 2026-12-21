package com.rengar.init;

import com.rengar.common.constant.StatusEnum;
import com.rengar.module.permission.entity.Permission;
import com.rengar.module.permission.mapper.PermissionMapper;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 扫描所有业务 API 路由并同步到 permissions 表（对应 rengar-admin-fastapi app/init/sync_permission.py）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionSyncService {

    @Qualifier("requestMappingHandlerMapping")
    private final RequestMappingHandlerMapping handlerMapping;
    private final PermissionMapper permissionMapper;

    @Transactional(rollbackFor = Exception.class)
    public int syncPermissions() {
        Map<String, String> routeMap = new LinkedHashMap<>();

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            HandlerMethod handlerMethod = entry.getValue();
            if (!handlerMethod.getBeanType().getPackageName().startsWith("com.rengar.module")) {
                continue;
            }

            Set<String> patterns = entry.getKey().getPatternValues();
            if (patterns.isEmpty()) {
                continue;
            }

            Operation operation = handlerMethod.getMethodAnnotation(Operation.class);
            String name = (operation != null && StringUtils.hasText(operation.summary()))
                    ? operation.summary()
                    : handlerMethod.getMethod().getName();

            for (String path : patterns) {
                routeMap.putIfAbsent(path, name);
            }
        }

        // 清空现有权限数据并重新写入（与 FastAPI sync_permission 行为一致）
        permissionMapper.delete(null);

        for (Map.Entry<String, String> route : routeMap.entrySet()) {
            Permission permission = new Permission();
            permission.setPath(route.getKey());
            permission.setName(route.getValue());
            permission.setStatus(StatusEnum.ENABLED);
            permissionMapper.insert(permission);
        }

        log.info("权限数据已同步到数据库，共处理了 {} 个路由", routeMap.size());
        return routeMap.size();
    }
}
