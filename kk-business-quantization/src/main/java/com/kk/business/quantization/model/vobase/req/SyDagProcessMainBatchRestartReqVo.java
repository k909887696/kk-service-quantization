package com.kk.business.quantization.model.vobase.req;

import java.io.Serializable;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p>
 * DAG执行实例主表批量重新执行实体
 * </p>
 *
 * @author kk
 * @since 2026-11-23
 */
@Data
@Schema(description = "DAG执行实例主表批量重新执行实体")
public class SyDagProcessMainBatchRestartReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 执行实例编码集合
    */
    @Schema(description = "执行实例编码集合")
    private List<String> processIds;

}
