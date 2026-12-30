package com.rengar.module.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后端接口实体，对应表 apis
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("apis")
public class Api extends BaseEntity {

    private String name;

    @TableField("`group`")
    private String group = "默认分组";

    private String method = "POST";

    private String path;

    private StatusEnum status = StatusEnum.ENABLED;
}
