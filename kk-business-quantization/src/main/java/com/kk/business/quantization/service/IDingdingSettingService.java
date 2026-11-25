package com.kk.business.quantization.service;

import com.kk.business.quantization.dao.entity.DingdingSetting;
import java.util.List;
import com.kk.business.quantization.model.vobase.req.DingdingSettingListReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingListResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingAddReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingEditReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDeleteReqVo;
import com.kk.common.base.model.PageResult;
/**
 * <p>
 * 钉钉群机器人配置 服务类
 * </p>
 *
 * @author kk
 * @since 2026-11-20
 */
public interface IDingdingSettingService  {

    /**
    * 分批批量插入钉钉群机器人配置
    * @param list 数据列表
    * @return
    */
    void insertDingdingSettingBatchSomeColumn(List<DingdingSetting> list);
    /**
    * 单条插入钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    void insertDingdingSetting(DingdingSettingAddReqVo vo);
    /**
    * 更新钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    int updateDingdingSetting(DingdingSettingEditReqVo vo);
    /**
    * 单条查询钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    DingdingSettingResVo selectDingdingSettingById(DingdingSettingDetailsReqVo vo);
    /**
    * 删除钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    int deleteDingdingSettingById(DingdingSettingDeleteReqVo vo);
    /**
    * 分页获取钉钉群机器人配置结果集
    * @param vo 请求参数
    * @return 结果集
    */
    PageResult<DingdingSettingListResVo>  selectDingdingSettingPageList(DingdingSettingListReqVo vo);
    /**
    * 通过机器人配置编号发送钉钉文本消息（webhook、加签密钥从配置中查询补全）
    * 消息发送只是提醒，任何异常仅记录日志不抛出，不影响主体业务
    * @param settingId 配置编号（dingding_setting.setting_id，见DingdingSettingEnum）
    * @param content 消息内容
    * @param atMobiles @的手机号列表，null时兜底使用send_config同名字段
    * @param atUserIds @的userId列表，null时兜底使用send_config同名字段
    * @param isAtAll 是否@所有人，false时兜底使用send_config同名字段
    */
    void sendDingdingText(String settingId, String content, List<String> atMobiles, List<String> atUserIds, boolean isAtAll);
}

