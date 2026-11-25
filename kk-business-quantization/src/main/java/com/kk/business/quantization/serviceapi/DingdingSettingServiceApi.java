package com.kk.business.quantization.serviceapi;


import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.util.List;
import com.kk.business.quantization.dao.entity.DingdingSetting;
import com.kk.business.quantization.service.IDingdingSettingService;
import com.kk.business.quantization.model.vobase.req.DingdingSettingListReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingListResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingAddReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingEditReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDeleteReqVo;
import com.kk.common.base.model.PageResult;
import com.kk.common.annotation.BaseTransactional;
/**
 * <p>
 * 钉钉群机器人配置 Api服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-11-20
 */
@Service
public class DingdingSettingServiceApi   {

    @Resource
    public IDingdingSettingService dingdingSettingService;

    /**
    * 分批批量插入钉钉群机器人配置
    * @param list 数据列表
    * @return
    */
    @BaseTransactional
    public void insertDingdingSettingBatchSomeColumn(List<DingdingSetting> list)
    {
        dingdingSettingService.insertDingdingSettingBatchSomeColumn(list);
    }
    /**
    * 单条插入钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public void insertDingdingSetting(DingdingSettingAddReqVo vo)
    {
        dingdingSettingService.insertDingdingSetting(vo);
    }
    /**
    * 更新钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int updateDingdingSetting(DingdingSettingEditReqVo vo)
    {
        return dingdingSettingService.updateDingdingSetting(vo);
    }
    /**
    * 单条查询钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public DingdingSettingResVo selectDingdingSettingById(DingdingSettingDetailsReqVo vo)
    {
        return dingdingSettingService.selectDingdingSettingById(vo);
    }
    /**
    * 删除钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int deleteDingdingSettingById(DingdingSettingDeleteReqVo vo)
    {
        return dingdingSettingService.deleteDingdingSettingById(vo);
    }
    /**
    * 分页获取钉钉群机器人配置结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public PageResult<DingdingSettingListResVo>  selectDingdingSettingPageList(DingdingSettingListReqVo vo){
        return dingdingSettingService.selectDingdingSettingPageList(vo);
    }
    /**
    * 通过机器人配置编号发送钉钉文本消息（webhook、加签密钥从配置中查询补全）
    * 消息发送只是提醒，任何异常仅记录日志不抛出，不影响主体业务
    * @param settingId 配置编号（dingding_setting.setting_id，见DingdingSettingEnum）
    * @param content 消息内容
    * @param atMobiles @的手机号列表，null时兜底使用send_config同名字段
    * @param atUserIds @的userId列表，null时兜底使用send_config同名字段
    * @param isAtAll 是否@所有人，false时兜底使用send_config同名字段
    */
    @BaseTransactional(readOnly = true)
    public void sendDingdingText(String settingId, String content, List<String> atMobiles, List<String> atUserIds, boolean isAtAll)
    {
        dingdingSettingService.sendDingdingText(settingId, content, atMobiles, atUserIds, isAtAll);
    }



}
