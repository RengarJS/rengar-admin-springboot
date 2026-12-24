package com.rengar.init;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;

/**
 * 执行 db/rengar_admin.sql 同步数据库表结构与初始化数据（对应 rengar-admin-fastapi app/init/sync_data.py）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataSyncService {

    private static final String SQL_RESOURCE_PATH = "db/rengar_admin.sql";

    private final DataSource dataSource;

    public void syncData() throws Exception {
        ClassPathResource resource = new ClassPathResource(SQL_RESOURCE_PATH);
        if (!resource.exists()) {
            throw new IllegalStateException("SQL 文件不存在: classpath:" + SQL_RESOURCE_PATH);
        }

        log.info("开始同步初始化 SQL 数据: classpath:{}", SQL_RESOURCE_PATH);
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(
                    connection,
                    new EncodedResource(resource, StandardCharsets.UTF_8)
            );
        }
        log.info("数据库初始化数据同步完成！");
    }
}
