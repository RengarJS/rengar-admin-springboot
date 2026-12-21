package com.rengar.module.menu.dto;

import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import com.rengar.module.menu.entity.Menu;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 按钮列表项响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MenuButtonListResponse {

    private Integer id;
    private String name;
    private Integer sort;
    private StatusEnum status;
    private MenuTypeEnum type;
    private Integer parentId;
    private String code;
    private Integer permissionId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static MenuButtonListResponse fromEntity(Menu menu) {
        return new MenuButtonListResponse(
                menu.getId(),
                menu.getName(),
                menu.getSort(),
                menu.getStatus(),
                menu.getType(),
                menu.getParentId(),
                menu.getCode(),
                menu.getPermissionId(),
                menu.getCreatedAt(),
                menu.getUpdatedAt()
        );
    }
}
