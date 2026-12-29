package com.kk.business.quantization.model.vobase.req;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * <p>
 * 工具-日志查询 详情请求实体
 * </p>
 *
 * @author kk
 * @since 2026-12-29
 */
@Data
@Schema(description = "工具-日志查询详情请求实体")
public class LogDetailReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 日志所在索引名（列表返回的 index）
     */
    @Schema(description = "索引名", example = "kk-logs-test-202612")
    @NotBlank(message = "索引名不能为空!")
    private String index;

    /**
     * 日志文档ID（列表返回的 id）
     */
    @Schema(description = "文档ID", example = "gfazwKIB6Eex5HDle_ct")
    @NotBlank(message = "文档ID不能为空!")
    private String id;
}
