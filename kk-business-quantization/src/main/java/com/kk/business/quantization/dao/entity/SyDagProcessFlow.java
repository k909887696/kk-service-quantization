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
 * DAG执行实例流程表
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Data
@TableName("sy_dag_process_flow")
@Schema(description = "DAG执行实例流程表")
public class SyDagProcessFlow implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 实例流程编码
    */
    @Schema(description = "实例流程编码")
    @TableId("process_flow_id")
    private String processFlowId;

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
    * DAG流程编码
    */
    @Schema(description = "DAG流程编码")
    @TableField("dag_flow_id")
    private String dagFlowId;

    /**
    * 节点编码
    */
    @Schema(description = "节点编码")
    @TableField("node_code")
    private String nodeCode;

    /**
    * 节点名称
    */
    @Schema(description = "节点名称")
    @TableField("node_name")
    private String nodeName;

    /**
    * 状态(0:待执行,1:执行中,2:成功,3:失败)
    */
    @Schema(description = "状态(0:待执行,1:执行中,2:成功,3:失败)")
    @TableField("status")
    private String status;

    /**
    * 执行参数(JSON)
    */
    @Schema(description = "执行参数(JSON)")
    @TableField("run_param")
    private String runParam;

    /**
    * 子任务总数
    */
    @Schema(description = "子任务总数")
    @TableField("sub_task_count")
    private Integer subTaskCount;

    /**
    * 待执行子任务数
    */
    @Schema(description = "待执行子任务数")
    @TableField("sub_task_pre_count")
    private Integer subTaskPreCount;

    /**
    * 已完成子任务数
    */
    @Schema(description = "已完成子任务数")
    @TableField("sub_task_finish_count")
    private Integer subTaskFinishCount;

    /**
    * 预执行时间
    */
    @Schema(description = "预执行时间")
    @TableField("pre_run_time")
    private Date preRunTime;

    /**
    * 执行时间
    */
    @Schema(description = "执行时间")
    @TableField("run_time")
    private Date runTime;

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
    * 下级节点
    */
    @Schema(description = "下级节点")
    @TableField("next_node_code")
    private String nextNodeCode;

    /**
    * 上级节点
    */
    @Schema(description = "上级节点")
    @TableField("pre_node_code")
    private String preNodeCode;


}
