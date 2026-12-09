package com.kk.business.quantization.model.vobase.res;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p>
 * DAG执行实例流程表详情返回实体
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Data
@Schema( description = "DAG执行实例流程表详情返回实体")
public class SyDagProcessFlowResVo implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
    * 实例流程编码
    */
    @Schema(description = "实例流程编码")
    private String processFlowId;
    /**
    * 执行实例编码
    */
    @Schema(description = "执行实例编码")
    private String processId;
    /**
    * DAG主表编码
    */
    @Schema(description = "DAG主表编码")
    private String dagId;
    /**
    * DAG流程编码
    */
    @Schema(description = "DAG流程编码")
    private String dagFlowId;
    /**
    * 节点编码
    */
    @Schema(description = "节点编码")
    private String nodeCode;
    /**
    * 节点名称
    */
    @Schema(description = "节点名称")
    private String nodeName;
    /**
    * 状态(0:待执行,1:执行中,2:成功,3:失败)
    */
    @Schema(description = "状态(0:待执行,1:执行中,2:成功,3:失败)")
    private String status;
    /**
    * 执行参数(JSON)
    */
    @Schema(description = "执行参数(JSON)")
    private String runParam;
    /**
    * 子任务总数
    */
    @Schema(description = "子任务总数")
    private Integer subTaskCount;
    /**
    * 待执行子任务数
    */
    @Schema(description = "待执行子任务数")
    private Integer subTaskPreCount;
    /**
    * 已完成子任务数
    */
    @Schema(description = "已完成子任务数")
    private Integer subTaskFinishCount;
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
    * 异常信息
    */
    @Schema(description = "异常信息")
    private String exMessage;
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
    * 下级节点
    */
    @Schema(description = "下级节点")
    private String nextNodeCode;
    /**
    * 上级节点
    */
    @Schema(description = "上级节点")
    private String preNodeCode;


}
