package com.rengar.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Token 配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.token")
public class TokenProperties {

    private long expireMinutes = 60L;
}
