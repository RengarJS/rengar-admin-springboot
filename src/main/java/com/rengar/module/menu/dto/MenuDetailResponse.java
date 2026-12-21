package com.rengar.module.menu.dto;

import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import com.rengar.module.menu.entity.Menu;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 菜单详情响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MenuDetailResponse {

    private Integer id;
    private String name;
    private Integer sort;
    private StatusEnum status;
    private MenuTypeEnum type;
    private Integer parentId;
    private Integer permissionId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static MenuDetailResponse fromEntity(Menu menu) {
        return new MenuDetailResponse(
                menu.getId(),
                menu.getName(),
                menu.getSort(),
                menu.getStatus(),
                menu.getType(),
                menu.getParentId(),
                menu.getPermissionId(),
                menu.getCreatedAt(),
                menu.getUpdatedAt()
        );
    }
}
