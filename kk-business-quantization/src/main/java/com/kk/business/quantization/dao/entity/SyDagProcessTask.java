package com.kk.business.quantization.dao.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
 import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
/**
 * <p>
 * DAG执行实例任务
 * </p>
 *
 * @author kk
 * @since 2026-10-23
 */
@Data
@TableName("sy_dag_process_task")
@Schema(description = "DAG执行实例任务")
public class SyDagProcessTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 任务编号
    */
    @Schema(description = "任务编号")
    @TableId("process_task_id")
    private String processTaskId;

    /**
    * DAG流程节点编号
    */
    @Schema(description = "DAG流程节点编号")
    @TableField("process_flow_id")
    private String processFlowId;

    /**
    * 任务名称
    */
    @Schema(description = "任务名称")
    @TableField("process_task_name")
    private String processTaskName;

    /**
    * 执行实例编码
    */
    @Schema(description = "执行实例编码")
    @TableField("process_id")
    private String processId;

    /**
    * DAG主表编码
    */
    @Schema(description = "DAG主表编码")
    @TableField("dag_id")
    private String dagId;

    /**
    * 执行节点编号
    */
    @Schema(description = "执行节点编号")
    @TableField("node_code")
    private String nodeCode;

    /**
    * 起始执行节点编号
    */
    @Schema(description = "起始执行节点编号")
    @TableField("top_node_code")
    private String topNodeCode;

    /**
    * 执行参数
    */
    @Schema(description = "执行参数")
    @TableField("run_param")
    private String runParam;

    /**
    * 预执行时间
    */
    @Schema(description = "预执行时间")
    @TableField("pre_run_time")
    private Date preRunTime;

    /**
    * 执行次数（超过20次，就挂起）
    */
    @Schema(description = "执行次数（超过20次，就挂起）")
    @TableField("run_count")
    private Integer runCount;

    /**
    * 备注
    */
    @Schema(description = "备注")
    @TableField("reamrk")
    private String reamrk;

    /**
    * 创建时间
    */
    @Schema(description = "创建时间")
    @TableField("create_time")
    private Date createTime;

    /**
    * 创建人编号
    */
    @Schema(description = "创建人编号")
    @TableField("create_id")
    private String createId;

    /**
    * 创建人名称
    */
    @Schema(description = "创建人名称")
    @TableField("create_name")
    private String createName;

    /**
    * 完成时间
    */
    @Schema(description = "完成时间")
    @TableField("finish_time")
    private Date finishTime;

    /**
    * 异常信息
    */
    @Schema(description = "异常信息")
    @TableField("ex_message")
    private String exMessage;

    /**
    * 状态(0:待执行,1:执行中,2:成功,3:失败)
    */
    @Schema(description = "状态(0:待执行,1:执行中,2:成功,3:失败)")
    @TableField("status")
    private String status;

    /**
    * 执行时间
    */
    @Schema(description = "执行时间")
    @TableField("run_time")
    private Date runTime;

    /**
    * 分页批次索引
    */
    @Schema(description = "分页批次索引")
    @TableField("batch_index")
    private Integer batchIndex;

    /**
    * 分页总批次
    */
    @Schema(description = "分页总批次")
    @TableField("batch_total")
    private Integer batchTotal;

    /**
    * 执行渠道
    */
    @Schema(description = "执行渠道")
    @TableField("channel")
    private String channel;


}
