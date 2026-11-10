package com.kk.business.quantization.model.vobase.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import com.kk.common.base.model.BasePage;
/**
 * <p>
 * DAG执行实例流程表列表查询实体
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Data
@Schema(description = "DAG执行实例流程表列表查询实体")
public class SyDagProcessFlowListReqVo extends BasePage{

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
    * 预执行时间开始
    */
    @Schema(description ="预执行时间开始")
    private Date preRunTimeStart;
    /**
    * 预执行时间结束
    */
    @Schema(description ="预执行时间结束")
    private Date preRunTimeEnd;

    /**
    * 执行时间开始
    */
    @Schema(description ="执行时间开始")
    private Date runTimeStart;
    /**
    * 执行时间结束
    */
    @Schema(description ="执行时间结束")
    private Date runTimeEnd;

    /**
    * 完成时间开始
    */
    @Schema(description ="完成时间开始")
    private Date finishTimeStart;
    /**
    * 完成时间结束
    */
    @Schema(description ="完成时间结束")
    private Date finishTimeEnd;

    /**
    * 异常信息
    */
    @Schema(description = "异常信息")
    private String exMessage;
    /**
    * 创建时间开始
    */
    @Schema(description ="创建时间开始")
    private Date createTimeStart;
    /**
    * 创建时间结束
    */
    @Schema(description ="创建时间结束")
    private Date createTimeEnd;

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
