package com.rengar.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户-角色关联实体，对应表 users_roles
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("users_roles")
public class UserRole extends BaseEntity {

    @TableField("user_id")
    private Integer userId;

    @TableField("role_id")
    private Integer roleId;
}
