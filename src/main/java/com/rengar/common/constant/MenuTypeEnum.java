package com.rengar.common.constant;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 菜单类型枚举
 * <p>
 * API 交互使用整数（1=菜单, 2=按钮），数据库 MySQL ENUM 存储字符串（'menu', 'button'）。
 */
@Getter
public enum MenuTypeEnum {

    MENU(1, "menu"),
    BUTTON(2, "button");

    @JsonValue
    private final int code;

    @EnumValue
    private final String dbValue;

    MenuTypeEnum(int code, String dbValue) {
        this.code = code;
        this.dbValue = dbValue;
    }

    @JsonCreator
    public static MenuTypeEnum fromValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            int intVal = number.intValue();
            if (number.doubleValue() != intVal) {
                throw new IllegalArgumentException("Invalid menu type value: " + value);
            }
            for (MenuTypeEnum item : values()) {
                if (item.code == intVal) {
                    return item;
                }
            }
        } else if (value instanceof String str) {
            String trimmed = str.trim();
            for (MenuTypeEnum item : values()) {
                if (item.dbValue.equalsIgnoreCase(trimmed) || String.valueOf(item.code).equals(trimmed)) {
                    return item;
                }
            }
        }
        throw new IllegalArgumentException("Invalid menu type value: " + value);
    }
}
