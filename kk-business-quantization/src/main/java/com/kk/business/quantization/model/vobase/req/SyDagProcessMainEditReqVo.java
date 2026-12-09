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
 * DAG执行实例主表编辑实体
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Data
@Schema( description = "DAG执行实例主表编辑实体")
public class SyDagProcessMainEditReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 执行实例编码
    */
    @Schema(description = "执行实例编码")
    private String processId;
    /**
    * 执行实例名称
    */
    @Schema(description = "执行实例名称")
    private String processName;
    /**
    * 创建时间
    */
    @Schema(description = "创建时间")
    private Date createTime;
    /**
    * 创建人编号
    */
    @Schema(description = "创建人编号")
    private String createId;
    /**
    * 创建人名称
    */
    @Schema(description = "创建人名称")
    private String createName;
    /**
    * DAG主表编号
    */
    @Schema(description = "DAG主表编号")
    private String dagId;
    /**
    * 起始执行节点编号
    */
    @Schema(description = "起始执行节点编号")
    private String topNodeCode;
    /**
    * 执行实例全局参数
    */
    @Schema(description = "执行实例全局参数")
    private String runParams;
    /**
    * 执行次数(操作20次挂起报警)
    */
    @Schema(description = "执行次数(操作20次挂起报警)")
    private Integer runCount;
    /**
    * 异常信息
    */
    @Schema(description = "异常信息")
    private String exMessage;
    /**
    * 预执行时间
    */
    @Schema(description = "预执行时间")
    private Date preRunTime;
    /**
    * 执行时间
    */
    @Schema(description = "执行时间")
    private Date runTime;
    /**
    * 完成时间
    */
    @Schema(description = "完成时间")
    private Date finishTime;
    /**
    * 状态(0:待执行,1:执行中,2:成功,3:失败,4:已挂起)
    */
    @Schema(description = "状态(0:待执行,1:执行中,2:成功,3:失败,4:已挂起)")
    private String status;
    /**
    * 执行渠道
    */
    @Schema(description = "执行渠道")
    private String channel;


}
