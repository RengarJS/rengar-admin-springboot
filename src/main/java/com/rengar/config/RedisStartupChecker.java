package com.rengar.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 应用启动时检查 Redis 连接状态（对应 FastAPI app_lifespan 检查）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisStartupChecker {

    private final StringRedisTemplate stringRedisTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void checkRedisOnStartup() {
        try {
            String pong = stringRedisTemplate.execute((RedisConnection connection) -> connection.ping());
            if ("PONG".equalsIgnoreCase(pong)) {
                log.info("Redis连接成功");
            } else {
                log.warn("Redis连接异常，PING响应: {}", pong);
            }
        } catch (Exception ex) {
            log.error("Redis连接失败，请检查Redis服务是否正常运行: {}", ex.getMessage());
        }
    }
}
