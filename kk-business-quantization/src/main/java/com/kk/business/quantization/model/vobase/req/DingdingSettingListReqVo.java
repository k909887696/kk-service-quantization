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
 * 钉钉群机器人配置列表查询实体
 * </p>
 *
 * @author kk
 * @since 2026-11-20
 */
@Data
@Schema(description = "钉钉群机器人配置列表查询实体")
public class DingdingSettingListReqVo extends BasePage{

    private static final long serialVersionUID = 1L;

    /**
    * 配置编号
    */
    @Schema(description = "配置编号")
    private String settingId;
    /**
    * 机器人名称（如：DAG调度告警群）
    */
    @Schema(description = "机器人名称（如：DAG调度告警群）")
    private String name;
    /**
    * 机器人完整webhook地址（含access_token）
    */
    @Schema(description = "机器人完整webhook地址（含access_token）")
    private String webhook;
    /**
    * 加签密钥（为空表示不加签，走关键词或IP白名单）
    */
    @Schema(description = "加签密钥（为空表示不加签，走关键词或IP白名单）")
    private String secret;
    /**
    * 发送配置(JSON字符串，代码中解析)，如：{\"atMobiles\":[\"13800000000\"],\"atUserIds\":[\"user1\"],\"isAtAll\":false}，后续新增配置项直接扩展JSON，无需加字段
    */
    @Schema(description = "发送配置(JSON字符串，代码中解析)，如：{\"atMobiles\":[\"13800000000\"],\"atUserIds\":[\"user1\"],\"isAtAll\":false}，后续新增配置项直接扩展JSON，无需加字段")
    private String sendConfig;
    /**
    * 状态（1：启用，0：禁用）
    */
    @Schema(description = "状态（1：启用，0：禁用）")
    private String status;
    /**
    * 备注
    */
    @Schema(description = "备注")
    private String remark;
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



}
