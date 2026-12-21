package com.rengar.module.role.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色-菜单关联实体，对应表 roles_menus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("roles_menus")
public class RoleMenu extends BaseEntity {

    @TableField("role_id")
    private Integer roleId;

    @TableField("menu_id")
    private Integer menuId;
}
