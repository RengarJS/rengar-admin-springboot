package com.rengar.common.util;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.rengar.common.dto.BasePageResponse;

import java.util.List;
import java.util.function.Function;

/**
 * MyBatis-Plus 分页结果转换工具
 */
public final class PageUtil {

    private PageUtil() {
    }

    public static <E, R> BasePageResponse<R> toPageResponse(IPage<E> page, Function<E, R> mapper) {
        long current = page.getCurrent();
        long size = page.getSize();
        long total = page.getTotal();
        long pages = size <= 0 ? 0 : (total + size - 1) / size;
        List<R> records = page.getRecords().stream().map(mapper).toList();
        return new BasePageResponse<>(current, size, total, pages, records);
    }
}
