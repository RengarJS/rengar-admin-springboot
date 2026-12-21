package com.rengar.module.menu.dto;

import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 菜单树节点响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MenuTreeResponse {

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
    private List<MenuTreeResponse> children;
}
