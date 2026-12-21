package com.rengar.module.user.dto;

import com.rengar.common.constant.StatusEnum;
import com.rengar.module.user.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户详情响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDetailResponse {

    private Integer id;
    private String username;
    private StatusEnum status;
    private List<Integer> roleIds;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static UserDetailResponse fromEntity(User user, List<Integer> roleIds) {
        return new UserDetailResponse(
                user.getId(),
                user.getUsername(),
                user.getStatus(),
                roleIds,
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
