package com.kk.business.quantization.model.vobase.res;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * <p>
 * 工具-日志查询 返回实体
 * </p>
 *
 * @author kk
 * @since 2026-12-29
 */
@Data
@Schema(description = "工具-日志查询返回实体")
public class LogResVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "索引名")
    private String index;

    @Schema(description = "文档ID")
    private String id;

    @Schema(description = "日志时间（ES 原始 ISO 字符串）")
    private String timestamp;

    @Schema(description = "日志等级")
    private String level;

    @Schema(description = "环境")
    private String storeEnv;

    @Schema(description = "系统名")
    private String storeName;

    @Schema(description = "关键字（traceId;关键字...）")
    private String logKey;

    @Schema(description = "日志内容")
    private String message;

    @Schema(description = "主机名")
    private String hostName;

    @Schema(description = "机器IP")
    private String ip;

    @Schema(description = "线程名")
    private String thread;

    @Schema(description = "类名")
    private String className;

    @Schema(description = "方法名")
    private String methodName;

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "行号")
    private Integer lineNumber;

    @Schema(description = "耗时（毫秒）")
    private Long elapsed;

    @Schema(description = "logger")
    private String logger;

    @Schema(description = "异常类型")
    private String exceptionClass;

    @Schema(description = "异常摘要")
    private String exceptionMessage;

    @Schema(description = "异常堆栈（仅详情返回）")
    private String exception;
}
