package com.rengar.module.permission.dto;

import com.rengar.common.constant.StatusEnum;
import com.rengar.module.permission.entity.Permission;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 权限详情响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PermissionDetailResponse {

    private Integer id;
    private String name;
    private String path;
    private StatusEnum status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PermissionDetailResponse fromEntity(Permission permission) {
        return new PermissionDetailResponse(
                permission.getId(),
                permission.getName(),
                permission.getPath(),
                permission.getStatus(),
                permission.getCreatedAt(),
                permission.getUpdatedAt()
        );
    }
}
