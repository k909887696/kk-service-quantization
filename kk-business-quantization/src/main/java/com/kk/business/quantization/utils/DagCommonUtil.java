package com.kk.business.quantization.utils;

import com.kk.business.quantization.model.dto.DagRunParams;
import org.apache.commons.lang3.StringUtils;

/**
 * DAG通用工具类
 *
 * @author kk
 */
public class DagCommonUtil {

    private DagCommonUtil() {
    }

    /**
     * 根据DAG执行参数生成名称
     * 1. tradeDate有值时返回【tradeDate】，如：【2026-12-09】
     * 2. tradeDate为空且startDate、endDate都有值时返回【startDate至endDate】，如：【2026-12-01至2026-12-09】
     * 3. 以上条件都不满足时返回空字符串
     *
     * @param runParams DAG执行参数
     * @return DAG名称
     */
    public static String dagNames(DagRunParams runParams) {
        if (runParams == null) {
            return "";
        }
        if (StringUtils.isNotBlank(runParams.getTradeDate())) {
            return "【" + runParams.getTradeDate().trim() + "】";
        }
        String startDate = runParams.getStartDate();
        String endDate = runParams.getEndDate();
        if (StringUtils.isNotBlank(startDate) && StringUtils.isNotBlank(endDate)) {
            return "【" + startDate.trim() + "至" + endDate.trim() + "】";
        }
        return "";
    }
}
