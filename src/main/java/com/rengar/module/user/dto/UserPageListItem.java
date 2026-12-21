package com.rengar.module.user.dto;

import com.rengar.common.constant.StatusEnum;
import com.rengar.module.user.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户分页列表项响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPageListItem {

    private Integer id;
    private String username;
    private StatusEnum status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static UserPageListItem fromEntity(User user) {
        return new UserPageListItem(
                user.getId(),
                user.getUsername(),
                user.getStatus(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
