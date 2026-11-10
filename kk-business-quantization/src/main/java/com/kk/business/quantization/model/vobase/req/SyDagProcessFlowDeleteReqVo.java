package com.kk.business.quantization.model.vobase.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p>
 * DAG执行实例流程表删除实体
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Data
@Schema(description = "DAG执行实例流程表删除实体")
public class SyDagProcessFlowDeleteReqVo implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
    * 实例流程编码
    */
    @Schema(description ="实例流程编码")
    private String processFlowId;


}
