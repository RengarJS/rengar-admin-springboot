package com.rengar.module.menu.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 菜单/按钮实体，对应表 menus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("menus")
public class Menu extends BaseEntity {

    private String name;

    private Integer sort = 1;

    private StatusEnum status = StatusEnum.ENABLED;

    private MenuTypeEnum type;

    @TableField("parent_id")
    private Integer parentId;

    private String code;

    @TableField(value = "permission_id", updateStrategy = FieldStrategy.ALWAYS)
    private Integer permissionId;
}
