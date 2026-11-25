package com.kk;

import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.service.executor.impl.DailyTaskExecutor;
import com.kk.business.quantization.service.executor.impl.StockDayKdjTaskExecutor;
import com.kk.common.utils.DateUtil;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

/**
 * 验证日线执行器buildRunParams对全部日期字段统一去掉"-"（tushare入参为yyyyMMdd）。
 */
public class DailyTaskExecutorParamTest {

    private final DailyTaskExecutor executor = new DailyTaskExecutor();
    private final StockDayKdjTaskExecutor stockDayKdjExecutor = new StockDayKdjTaskExecutor();

    @Test
    public void allDateFieldsRemoveSeparator() {
        DagRunParams params = new DagRunParams();
        params.setTradeDate("2026-11-24");
        params.setStartDate("2026-11-01");
        params.setEndDate("2026-11-24");

        DagRunParams result = executor.buildRunParams(params);

        assertEquals("20261124", result.getTradeDate());
        assertEquals("20261101", result.getStartDate());
        assertEquals("20261124", result.getEndDate());
    }

    @Test
    public void compactDateAndBlankValueKeepAsIs() {
        DagRunParams params = new DagRunParams();
        params.setTradeDate("20261124");
        params.setStartDate("");
        params.setEndDate(null);

        DagRunParams result = executor.buildRunParams(params);

        assertEquals("20261124", result.getTradeDate());
        assertEquals("", result.getStartDate());
        assertNull(result.getEndDate());
    }

    @Test
    public void sharedDateFormatterHandlesBlankAndCompactValues() {
        assertEquals("20261124", DateUtil.formatDateParam("2026-11-24"));
        assertEquals("20261124", DateUtil.formatDateParam("20261124"));
        assertEquals("", DateUtil.formatDateParam(""));
        assertEquals("   ", DateUtil.formatDateParam("   "));
        assertNull(DateUtil.formatDateParam(null));
    }

    @Test
    public void stockDayKdjExecutorUsesSharedDateFormatter() {
        DagRunParams params = new DagRunParams();
        params.setTradeDate("2026-11-24");
        params.setStartDate("2026-11-01");
        params.setEndDate("2026-11-24");

        DagRunParams result = stockDayKdjExecutor.buildRunParams(params);

        assertEquals("20261124", result.getTradeDate());
        assertEquals("20261101", result.getStartDate());
        assertEquals("20261124", result.getEndDate());
    }

    @Test
    public void nonDateFieldsAreNotTouched() {
        DagRunParams params = new DagRunParams();
        params.setIds(Arrays.asList("000001.SZ", "600000.SH"));
        params.setPageIndex(2);
        params.setPageSize(100);
        params.setTotalPages(5);
        params.setTradeDate("2026-11-24");

        DagRunParams result = executor.buildRunParams(params);

        assertEquals(Arrays.asList("000001.SZ", "600000.SH"), result.getIds());
        assertEquals(Integer.valueOf(2), result.getPageIndex());
        assertEquals(Integer.valueOf(100), result.getPageSize());
        assertEquals(Integer.valueOf(5), result.getTotalPages());
        assertEquals("20261124", result.getTradeDate());
    }
}
