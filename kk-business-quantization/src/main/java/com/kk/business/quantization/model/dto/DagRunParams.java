package com.kk.business.quantization.model.dto;

import lombok.Data;
import java.util.List;

/**
 * DAG执行参数统一结构类
 * 对应 dag_main.run_params 的 JSON 结构
 */
@Data
public class DagRunParams {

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


