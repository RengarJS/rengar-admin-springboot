package com.rengar.module.role.dto;

import com.rengar.common.constant.StatusEnum;
import com.rengar.module.role.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色详情响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoleDetailResponse {

    private Integer id;
    private String name;
    private StatusEnum status;
    private Integer sort;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static RoleDetailResponse fromEntity(Role role) {
        return new RoleDetailResponse(
                role.getId(),
                role.getName(),
                role.getStatus(),
                role.getSort(),
                role.getCreatedAt(),
                role.getUpdatedAt()
        );
    }
}
