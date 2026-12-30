package com.rengar.init;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 命令行初始化任务入口
 * <p>
 * 用法：
 * - 同步初始化数据：./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_data"
 * - 增量同步接口：./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_api"
 * - 同步管理员账号：./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_user"
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InitTaskRunner implements ApplicationRunner {

    @Value("${init.task:}")
    private String initTask;

    private final UserSyncService userSyncService;
    private final DataSyncService dataSyncService;
    private final ApiSyncService apiSyncService;
    private final ConfigurableApplicationContext applicationContext;

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(initTask)) {
            return;
        }

        int exitCode = 0;
        try {
            switch (initTask.trim().toLowerCase()) {
                case "sync_user" -> userSyncService.syncAdminUser();
                case "sync_data" -> dataSyncService.syncData();
                case "sync_api" -> apiSyncService.syncApis();
                default -> {
                    log.error("未知的初始化任务: {}，支持 sync_user / sync_data / sync_api", initTask);
                    exitCode = 1;
                }
            }
        } catch (Exception ex) {
            log.error("初始化任务执行失败: {}", initTask, ex);
            exitCode = 1;
        }

        int finalExitCode = exitCode;
        System.exit(SpringApplication.exit(applicationContext, () -> finalExitCode));
    }
}
