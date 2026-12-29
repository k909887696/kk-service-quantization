package com.kk.business.quantization.model.vobase.req;

import com.kk.common.base.model.BasePage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * <p>
 * 工具-日志查询 列表请求实体
 * </p>
 *
 * @author kk
 * @since 2026-12-29
 */
@Data
@Schema(description = "工具-日志查询列表请求实体")
public class LogQueryReqVo extends BasePage {

    /**
     * 环境，通过日志索引别名区分：dev / test
     */
    @Schema(description = "环境（dev/test），必填", example = "test")
    @NotBlank(message = "环境不能为空!")
    private String env;

    /**
     * 关键字，对应 ES 字段 logKey，多个用 ; 分割后逐个全词匹配
     */
    @Schema(description = "关键字（logKey），多个用 ; 分割，全词匹配")
    private List<String> logKeys;

    /**
     * 系统名，对应 ES 字段 storeName，全词（精确）匹配
     */
    @Schema(description = "系统（storeName），全词匹配")
    private List<String> storeNames;

    /**
     * 日志等级：INFO / WARN / ERROR / DEBUG / TRACE
     */
    @Schema(description = "日志等级")
    private List<String> levels;

    /**
     * 日志内容模糊查询
     */
    @Schema(description = "日志内容（message）模糊查询")
    private String message;

    /**
     * 机器IP，精确匹配
     */
    @Schema(description = "机器IP（精确匹配）")
    private String ip;

    /**
     * 主机名，精确匹配
     */
    @Schema(description = "主机名（精确匹配）")
    private String hostName;

    /**
     * 类名，精确匹配
     */
    @Schema(description = "类名（精确匹配）")
    private String className;

    /**
     * 方法名，精确匹配
     */
    @Schema(description = "方法名（精确匹配）")
    private String methodName;

    /**
     * 线程名，精确匹配
     */
    @Schema(description = "线程名（精确匹配）")
    private String thread;

    /**
     * 开始时间，格式 yyyy-MM-dd HH:mm:ss（北京时间）
     */
    @Schema(description = "开始时间 yyyy-MM-dd HH:mm:ss", example = "2026-12-29 00:00:00")
    private String startTime;

    /**
     * 结束时间，格式 yyyy-MM-dd HH:mm:ss（北京时间）
     */
    @Schema(description = "结束时间 yyyy-MM-dd HH:mm:ss", example = "2026-12-29 23:59:59")
    private String endTime;

    /**
     * 时间排序方式：desc（默认）/ asc
     */
    @Schema(description = "时间排序 desc/asc", example = "desc")
    private String sort;
}
