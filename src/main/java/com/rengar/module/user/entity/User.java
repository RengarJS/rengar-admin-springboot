package com.rengar.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户实体，对应表 users
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("users")
public class User extends BaseEntity {

    private String username;

    private String password;

    private StatusEnum status = StatusEnum.ENABLED;
}
