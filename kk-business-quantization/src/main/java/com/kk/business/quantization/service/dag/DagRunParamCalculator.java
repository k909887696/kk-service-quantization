package com.kk.business.quantization.service.dag;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.kk.business.quantization.config.SystemConfig;
import com.kk.business.quantization.constant.DagTradeDateEnum;
import com.kk.business.quantization.dao.entity.SyDagMain;
import com.kk.business.quantization.dao.entity.SyDagNode;
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.service.ISyDagNodeService;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Calendar;
import java.util.Date;

/**
 * DAG执行参数运算类
 * 负责通过nodeCode反射获取ITaskExecutor实现类，运算执行实例全局参数
 */
@Slf4j
@Component
public class DagRunParamCalculator {

    @Resource
    private ISyDagNodeService syDagNodeService;
    @Resource
    private ApplicationContext applicationContext;

    /**
     * 计算执行实例全局参数（通用方法）
     * 处理tradeDate等枚举值，并按ids或日期范围计算totalPages
     * @param nodeCode 节点编码
     * @param runParams 执行参数对象
     * @return 运算后的执行参数对象（与原对象同一实例，参数为空时返回null）
     */
    public DagRunParams calculateRunParams(String nodeCode, DagRunParams runParams) {
        if (runParams == null) {
            return new DagRunParams();
        }

        // 处理通用枚举值（如tradeDate = Today）
        //Today匹配忽略大小写
        if (DagTradeDateEnum.TODAY.getCode().equalsIgnoreCase(runParams.getTradeDate())) {
            runParams.setTradeDate(DateUtil.date2String(resolveToday(DateUtil.string2Date(runParams.getBaseTime(), DateUtil.PATTERN_STANDARD10H)), DateUtil.PATTERN_STANDARD10H));
        }
        long pages =0 ;

        int dayCount = calculateDateDays(runParams.getStartDate(), runParams.getEndDate());
        pages = dayCount;

        runParams.setTotalPages((int) Math.min(Integer.MAX_VALUE, pages));
        runParams.setPageIndex(0);

        return runParams;

    }

    /**
     * 计算执行实例全局参数（兼容旧方法）
     * 解析DAG主表中的执行参数JSON后运算，时间枚举以主表预执行时间为基准
     * @param dagMain DAG主表实体
     * @return 运算后的执行参数对象，主表参数为空时返回null
     */
    public DagRunParams calculateRunParams(SyDagMain dagMain) {
        if (dagMain == null) {
            return new DagRunParams();
        }
        DagRunParams runParams = (DagRunParams)JsonUtil.parseObject(dagMain.getRunParams(), DagRunParams.class);
        if (runParams != null) {
            // 基准时间取主表预执行时间，为空时运算中按当前时间兜底
            runParams.setBaseTime(DateUtil.date2String(dagMain.getPreRunTime(), DateUtil.PATTERN_STANDARD10H));
        }
        return calculateRunParams(dagMain.getNodeCode(), runParams);
    }



    /**
     * 用DAG主表参数补全流程节点参数：节点已设置的字段优先，节点为null的字段取主表的
     * 通过JSON合并实现，DagRunParams新增字段无需改本方法
     * 传入的应是主表配置的原始参数，分页总页数等派生值仍由节点自身参数重新运算
     * @param nodeParams 流程节点参数
     * @param mainRunParams 主表参数
     * @return 合并后的流程节点参数（新对象，不修改入参）
     */
    public DagRunParams fillMissingRunParams(DagRunParams nodeParams, DagRunParams mainRunParams) {
        if (mainRunParams == null) {
            return nodeParams == null ? new DagRunParams() : nodeParams;
        }
        // 主表参数打底，再用节点参数覆盖同名字段；
        // 序列化不输出null字段，所以节点未设置的字段不会覆盖主表，无需逐字段判断
        JSONObject mergedParams = JSON.parseObject(JsonUtil.getJSONString(mainRunParams));
        if (nodeParams != null) {
            mergedParams.putAll(JSON.parseObject(JsonUtil.getJSONString(nodeParams)));
        }
        return (DagRunParams)JsonUtil.parseObject(mergedParams.toJSONString(), DagRunParams.class);
    }

    /**
     * 计算totalPages：存在有效ids时按ids个数除以pageSize向上取整；
     * 否则按日期天数直接赋值，两者都没有时保留原值
     */
    private void calculateTotalPages(DagRunParams params) {
        Integer pageSize = params.getPageSize();
        long idCount = params.getIds() == null ? 0 : params.getIds().stream()
                .count();
        long pages;
        if (idCount > 0) {
            if (pageSize == null || pageSize <= 0) {
                return;
            }
            pages = idCount / pageSize + (idCount % pageSize == 0 ? 0 : 1);
        } else {
            int dayCount = calculateDateDays(params.getStartDate(), params.getEndDate());
            if (dayCount == 0) {
                return;
            }
            pages = dayCount;
        }
        params.setTotalPages((int) Math.min(Integer.MAX_VALUE, pages));
        params.setPageIndex(0);
    }

    /**
     * 计算startDate到endDate包含的自然日天数（含首尾；日期倒置或格式不合法返回0）
     * @return 包含的天数
     */
    private int calculateDateDays(String startDateText, String endDateText) {
        Date startDate = parseDate(startDateText);
        Date endDate = parseDate(endDateText);
        if (startDate == null || endDate == null || endDate.before(startDate)) {
            return 0;
        }
        long days = (endDate.getTime() - startDate.getTime()) / (24L * 60 * 60 * 1000) + 1;
        return (int) Math.min(Integer.MAX_VALUE, days);
    }

    /**
     * 解析日期，兼容yyyy-MM-dd与yyyyMMdd两种格式
     * @return 解析后的日期，空值或格式不合法返回null
     */
    private Date parseDate(String dateText) {
        if (StringUtils.isBlank(dateText)) {
            return null;
        }
        String value = dateText.trim();
        String pattern = value.contains("-") ? DateUtil.PATTERN_STANDARD10H : DateUtil.PATTERN_STANDARD08W;
        if (!DateUtil.isValidDate(value, pattern)) {
            return null;
        }
        Date date = DateUtil.string2Date(value, pattern);
        return DateUtil.date2String(date, pattern).equals(value) ? date : null;
    }

    /**
     * 计算Today对应的日期：以传入的基准时间为准（为空时取当前时间），
     * 仅当基准时间为当天时，按当前时间的小时判断，cutoff时刻前当日日线尚未收盘，取前一天；
     * 历史日期保持原日期不变
     * @param baseTime 基准时间（DAG主表预执行时间）
     * @return Today对应的日期
     */
    private Date resolveToday(Date baseTime) {
        Date now = baseTime == null ? new Date() : baseTime;
        Date currentTime = new Date();
        if (isSameDay(now, currentTime)) {
            Calendar currentCalendar = Calendar.getInstance();
            currentCalendar.setTime(currentTime);
            if (currentCalendar.get(Calendar.HOUR_OF_DAY) < SystemConfig.DAG_TODAY_CUTOFF_HOUR) {
                return DateUtil.addDate(now, Calendar.DAY_OF_MONTH, -1);
            }
        }
        return now;
    }

    /**
     * 判断两个日期是否为同一天
     */
    private boolean isSameDay(Date date1, Date date2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTime(date1);
        Calendar cal2 = Calendar.getInstance();
        cal2.setTime(date2);
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR)
                && cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
}
