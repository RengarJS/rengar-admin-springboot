package com.rengar.common.constant;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 通用启用/禁用状态枚举
 * <p>
 * API 交互使用整数（0=disabled, 1=enabled），数据库 MySQL ENUM 存储字符串（'disabled', 'enabled'）。
 */
@Getter
public enum StatusEnum {

    DISABLED(0, "disabled"),
    ENABLED(1, "enabled");

    @JsonValue
    private final int code;

    @EnumValue
    private final String dbValue;

    StatusEnum(int code, String dbValue) {
        this.code = code;
        this.dbValue = dbValue;
    }

    @JsonCreator
    public static StatusEnum fromValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            int intVal = number.intValue();
            if (number.doubleValue() != intVal) {
                throw new IllegalArgumentException("Invalid status value: " + value);
            }
            for (StatusEnum item : values()) {
                if (item.code == intVal) {
                    return item;
                }
            }
        } else if (value instanceof String str) {
            String trimmed = str.trim();
            for (StatusEnum item : values()) {
                if (item.dbValue.equalsIgnoreCase(trimmed) || String.valueOf(item.code).equals(trimmed)) {
                    return item;
                }
            }
        }
        throw new IllegalArgumentException("Invalid status value: " + value);
    }
}
