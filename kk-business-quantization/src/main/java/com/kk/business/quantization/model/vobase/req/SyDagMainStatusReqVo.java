package com.kk.business.quantization.model.vobase.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * <p>
 * DAG主表状态更新实体
 * </p>
 *
 * @author kk
 * @since 2026-10-23
 */
@Data
@Schema(description = "DAG主表状态更新实体")
public class SyDagMainStatusReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * DAG编码
     */
    @Schema(description = "DAG编码")
    private String dagId;

    /**
     * 状态（1：启用，0：禁用）
     */
    @Schema(description = "状态（1：启用，0：禁用）")
    private String status;
}
