package com.rengar.module.api.dto;

import com.rengar.common.constant.StatusEnum;
import com.rengar.module.api.entity.Api;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 接口详情响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiDetailResponse {

    private Integer id;
    private String name;
    private String group;
    private String method;
    private String path;
    private StatusEnum status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ApiDetailResponse fromEntity(Api api) {
        return new ApiDetailResponse(
                api.getId(),
                api.getName(),
                api.getGroup(),
                api.getMethod(),
                api.getPath(),
                api.getStatus(),
                api.getCreatedAt(),
                api.getUpdatedAt()
        );
    }
}
