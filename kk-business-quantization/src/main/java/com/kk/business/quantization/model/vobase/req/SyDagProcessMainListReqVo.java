package com.kk.business.quantization.model.vobase.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import com.kk.common.base.model.BasePage;
/**
 * <p>
 * DAG执行实例主表列表查询实体
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Data
@Schema(description = "DAG执行实例主表列表查询实体")
public class SyDagProcessMainListReqVo extends BasePage{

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
    * 状态(0:待执行,1:执行中,2:成功,3:失败,4:已挂起)
    */
    @Schema(description = "状态(0:待执行,1:执行中,2:成功,3:失败,4:已挂起)")
    private String status;

    /**
    * 状态列表（可选，与单状态条件同时传入时取交集）
    */
    @Schema(description = "状态列表（可选，0:待执行,1:执行中,2:成功,3:失败,4:已挂起）")
    private List<String> statusList;

}
