package com.rengar.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 通用分页响应模型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BasePageResponse<T> {

    private long current;
    private long size;
    private long total;
    private long pages;
    private List<T> records;
}
