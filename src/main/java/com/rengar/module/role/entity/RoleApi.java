package com.rengar.module.role.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色-接口关联实体，对应表 roles_apis（基于 method + path 绑定）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("roles_apis")
public class RoleApi extends BaseEntity {

    @TableField("role_id")
    private Integer roleId;

    @TableField("api_method")
    private String apiMethod = "POST";

    @TableField("api_path")
    private String apiPath;
}
