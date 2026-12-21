package com.rengar.module.role.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色实体，对应表 roles
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("roles")
public class Role extends BaseEntity {

    private String name;

    private StatusEnum status = StatusEnum.ENABLED;

    private Integer sort = 1;

    @TableField("is_admin")
    private Boolean isAdmin = false;
}
