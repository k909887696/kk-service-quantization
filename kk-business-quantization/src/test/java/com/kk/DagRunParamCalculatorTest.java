package com.kk;

import com.kk.business.quantization.config.SystemConfig;
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.service.dag.DagRunParamCalculator;
import com.kk.common.utils.DateUtil;
import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;

import static org.junit.Assert.*;

/**
 * 验证Today枚举运算，以及ids/日期范围计算totalPages的分页规则。
 */
public class DagRunParamCalculatorTest {

    private final DagRunParamCalculator calculator = new DagRunParamCalculator();

    @Test
    public void todayMatchesIgnoreCaseAndRespectsCutoff() {
        String expected = DateUtil.date2String(expectedToday(), DateUtil.PATTERN_STANDARD10H);
        for (String code : new String[]{"Today", "today", "TODAY", "tOdAy"}) {
            DagRunParams params = new DagRunParams();
            params.setTradeDate(code);

            DagRunParams result = calculator.calculateRunParams(null, params);

            assertEquals("大小写变体[" + code + "]应运算为同一日期",
                    expected, result.getTradeDate());
        }
    }

    @Test
    public void explicitDateIsNotTouched() {
        DagRunParams params = new DagRunParams();
        params.setTradeDate("2026-11-24");

        DagRunParams result = calculator.calculateRunParams(null, params);

        assertEquals("2026-11-24", result.getTradeDate());
    }

    @Test
    public void missingTradeDateStaysNull() {
        DagRunParams result = calculator.calculateRunParams(null, new DagRunParams());

        assertNull(result.getTradeDate());
    }

    @Test
    public void nullRunParamsReturnedAsIs() {
        assertNull(calculator.calculateRunParams(null, (DagRunParams) null));
    }

    @Test
    public void totalPagesUsesIdsWhenNoDateRange() {
        DagRunParams params = new DagRunParams();
        params.setIds(Arrays.asList("000001.SZ", "600000.SH", "300750.SZ"));
        params.setPageSize(2);
        params.setTotalPages(99);

        assertEquals(Integer.valueOf(2), calculate(params).getTotalPages());
    }

    @Test
    public void totalPagesUsesInclusiveDateDaysWhenNoIds() {
        DagRunParams params = new DagRunParams();
        params.setIds(Collections.emptyList());
        params.setStartDate("2026-11-01");
        params.setEndDate("2026-11-03");
        params.setPageSize(2);

        assertEquals(Integer.valueOf(3), calculate(params).getTotalPages());
    }

    @Test
    public void idsTakePriorityOverDateRange() {
        DagRunParams params = new DagRunParams();
        params.setIds(Arrays.asList("000001.SZ", "600000.SH", "300750.SZ"));
        params.setStartDate("2026-11-01");
        params.setEndDate("2026-11-03");
        params.setPageSize(4);

        assertEquals(Integer.valueOf(1), calculate(params).getTotalPages());
    }

    @Test
    public void exactDivisionDoesNotAddExtraPage() {
        DagRunParams params = new DagRunParams();
        params.setIds(Arrays.asList("1", "2", "3", "4"));
        params.setPageSize(2);

        assertEquals(Integer.valueOf(2), calculate(params).getTotalPages());
    }

    @Test
    public void blankIdsIgnoredAndCompactDatesSupported() {
        DagRunParams params = new DagRunParams();
        params.setIds(Arrays.asList(null, "", "  ", "\t"));
        params.setStartDate("20261101");
        params.setEndDate("20261103");
        params.setPageSize(2);

        assertEquals(Integer.valueOf(3), calculate(params).getTotalPages());
    }

    @Test
    public void invalidDateRangeFallsBackToIds() {
        DagRunParams params = new DagRunParams();
        params.setIds(Arrays.asList("1", "2", "3"));
        params.setStartDate("2026-11-03");
        params.setEndDate("2026-11-01");
        params.setPageSize(2);

        assertEquals(Integer.valueOf(2), calculate(params).getTotalPages());
    }

    @Test
    public void invalidPageSizePreservesTotalPages() {
        for (Integer pageSize : Arrays.asList(null, 0, -1)) {
            DagRunParams params = new DagRunParams();
            params.setIds(Arrays.asList("1", "2", "3"));
            params.setPageSize(pageSize);
            params.setTotalPages(7);

            assertEquals(Integer.valueOf(7), calculate(params).getTotalPages());
        }
    }

    @Test
    public void dateDaysDoNotRequirePageSize() {
        for (Integer pageSize : Arrays.asList(null, 0, -1)) {
            DagRunParams params = new DagRunParams();
            params.setIds(Collections.emptyList());
            params.setStartDate("2026-11-01");
            params.setEndDate("2026-11-03");
            params.setPageSize(pageSize);
            params.setTotalPages(7);

            assertEquals(Integer.valueOf(3), calculate(params).getTotalPages());
        }
    }

    @Test
    public void noIdsAndNoDateRangePreservesTotalPages() {
        DagRunParams params = new DagRunParams();
        params.setIds(Collections.emptyList());
        params.setStartDate("");
        params.setEndDate(null);
        params.setPageSize(10);
        params.setTotalPages(7);

        assertEquals(Integer.valueOf(7), calculate(params).getTotalPages());
    }

    /**
     * 执行参数运算
     */
    private DagRunParams calculate(DagRunParams params) {
        return calculator.calculateRunParams(null, params);
    }

    /**
     * 按cutoff规则计算期望日期：当前小时小于cutoff取前一天，否则当天
     */
    private Date expectedToday() {
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        if (calendar.get(Calendar.HOUR_OF_DAY) < SystemConfig.DAG_TODAY_CUTOFF_HOUR) {
            return DateUtil.addDate(now, Calendar.DAY_OF_MONTH, -1);
        }
        return now;
    }
}
