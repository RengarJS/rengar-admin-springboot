package com.rengar.module.permission.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 接口权限实体，对应表 permissions
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("permissions")
public class Permission extends BaseEntity {

    private String name;

    private String path;

    private StatusEnum status = StatusEnum.ENABLED;
}
