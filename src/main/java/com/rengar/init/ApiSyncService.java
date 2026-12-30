package com.rengar.init;

import com.rengar.common.constant.StatusEnum;
import com.rengar.module.api.entity.Api;
import com.rengar.module.api.mapper.ApiMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * 增量幂等同步接口服务（对应 rengar-admin-fastapi app/init/sync_api.py）
 * 扫描所有受 RBAC 保护的业务接口，按 (method, path) 增量同步到 apis 表，保留既有记录 ID 与手动启停状态。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiSyncService {

    private static final Set<String> IGNORED_METHODS = Set.of("HEAD", "OPTIONS");

    @Qualifier("requestMappingHandlerMapping")
    private final RequestMappingHandlerMapping handlerMapping;
    private final ApiMapper apiMapper;

    @Transactional(rollbackFor = Exception.class)
    public SyncResult syncApis() {
        Map<String, DiscoveredApi> discoveredMap = collectBusinessApis();

        List<Api> existingRows = apiMapper.selectList(null);
        Map<String, Api> existingMap = new LinkedHashMap<>();
        for (Api row : existingRows) {
            String key = row.getMethod().toUpperCase(Locale.ROOT) + ":" + row.getPath();
            existingMap.put(key, row);
        }

        int createdCount = 0;
        int updatedCount = 0;

        for (Map.Entry<String, DiscoveredApi> entry : discoveredMap.entrySet()) {
            DiscoveredApi item = entry.getValue();
            Api existing = existingMap.get(entry.getKey());
            if (existing == null) {
                Api entity = new Api();
                entity.setName(item.name());
                entity.setGroup(item.group());
                entity.setMethod(item.method());
                entity.setPath(item.path());
                entity.setStatus(StatusEnum.ENABLED);
                apiMapper.insert(entity);
                createdCount++;
            } else {
                boolean changed = false;
                if (!item.name().equals(existing.getName())) {
                    existing.setName(item.name());
                    changed = true;
                }
                if (!item.group().equals(existing.getGroup())) {
                    existing.setGroup(item.group());
                    changed = true;
                }
                if (!item.method().equals(existing.getMethod())) {
                    existing.setMethod(item.method());
                    changed = true;
                }
                if (changed) {
                    apiMapper.updateById(existing);
                    updatedCount++;
                }
            }
        }

        List<String> staleKeys = new ArrayList<>();
        for (String key : new TreeSet<>(existingMap.keySet())) {
            if (!discoveredMap.containsKey(key)) {
                staleKeys.add(key);
            }
        }

        log.info(
                "接口增量同步完成：扫描 {} 个受控接口，新增 {} 条，更新 {} 条，保留既有记录 ID 与状态。",
                discoveredMap.size(),
                createdCount,
                updatedCount
        );
        if (!staleKeys.isEmpty()) {
            log.warn(
                    "检测到 {} 条数据库接口在当前路由中已不存在（未自动删除，请按需人工清理）：{}",
                    staleKeys.size(),
                    staleKeys
            );
        }

        return new SyncResult(discoveredMap.size(), createdCount, updatedCount, staleKeys.size());
    }

    private Map<String, DiscoveredApi> collectBusinessApis() {
        List<DiscoveredApi> discovered = new ArrayList<>();

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            HandlerMethod handlerMethod = entry.getValue();
            if (!handlerMethod.getBeanType().getPackageName().startsWith("com.rengar.module")) {
                continue;
            }

            Set<String> paths = entry.getKey().getPatternValues();
            Set<RequestMethod> methods = entry.getKey().getMethodsCondition().getMethods();
            if (paths.isEmpty() || methods.isEmpty()) {
                continue;
            }

            Tag tagAnnotation = handlerMethod.getBeanType().getAnnotation(Tag.class);
            String group = (tagAnnotation != null && StringUtils.hasText(tagAnnotation.name()))
                    ? truncate(tagAnnotation.name().trim(), 50)
                    : "默认分组";

            Operation operationAnnotation = handlerMethod.getMethodAnnotation(Operation.class);

            for (String path : paths) {
                if (path.startsWith("/auth/") || path.startsWith("/captcha/")) {
                    continue;
                }
                String name = (operationAnnotation != null && StringUtils.hasText(operationAnnotation.summary()))
                        ? truncate(operationAnnotation.summary().trim(), 50)
                        : truncate(path, 50);

                for (RequestMethod requestMethod : methods) {
                    String method = requestMethod.name().toUpperCase(Locale.ROOT);
                    if (IGNORED_METHODS.contains(method)) {
                        continue;
                    }
                    discovered.add(new DiscoveredApi(name, group, method, path));
                }
            }
        }

        discovered.sort(Comparator.comparing(DiscoveredApi::group)
                .thenComparing(DiscoveredApi::path)
                .thenComparing(DiscoveredApi::method));

        Map<String, DiscoveredApi> result = new LinkedHashMap<>();
        for (DiscoveredApi item : discovered) {
            result.putIfAbsent(item.method() + ":" + item.path(), item);
        }
        return result;
    }

    private String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }

    private record DiscoveredApi(String name, String group, String method, String path) {
    }

    public record SyncResult(int discovered, int created, int updated, int stale) {
    }
}
