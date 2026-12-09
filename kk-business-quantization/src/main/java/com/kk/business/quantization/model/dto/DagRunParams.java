package com.kk.business.quantization.model.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;
import java.util.Date;
import java.util.List;

/**
 * DAG执行参数统一结构类
 * 对应 dag_main.run_params 的 JSON 结构
 */
@Data
public class DagRunParams {

    /**
     * 基准时间（取DAG主表预执行时间，用于tradeDate=Today等时间枚举的运算；为空时取当前时间）
     * 只用于参数运算，不写入执行参数的JSON
     */
    private String baseTime;

    /**
     * 执行对象id列表
     */
    private List<String> ids;

    /**
     * 处理开始时间
     */
    private String startDate;

    /**
     * 处理结束时间
     */
    private String endDate;

    /**
     * 处理的时间（支持枚举值，如 Today）
     */
    private String tradeDate;
    /**
     * 分页索引
     */
    private Integer pageIndex;

    /**
     * 分页大小
     */
    private Integer pageSize;

    /**
     * 总页数（用于分页遍历控制）
     */
    private Integer totalPages;
}


