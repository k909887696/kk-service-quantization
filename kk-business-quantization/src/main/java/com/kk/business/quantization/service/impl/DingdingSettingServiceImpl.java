package com.kk.business.quantization.service.impl;


import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kk.business.quantization.dao.entity.DingdingSetting;
import com.kk.business.quantization.dao.mapper.DingdingSettingMapper;
import com.kk.business.quantization.service.IDingdingSettingService;
import com.kk.business.quantization.model.vobase.req.DingdingSettingListReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingListResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingAddReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingEditReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDeleteReqVo;
import com.kk.business.quantization.model.dto.DingdingSendConfig;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.BeanUtil;
import com.kk.common.utils.DingTalkUtil;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import com.kk.common.exception.BusinessException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
/**
 * <p>
 * 钉钉群机器人配置 服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-11-20
 */
@Service
public class DingdingSettingServiceImpl extends ServiceImpl<DingdingSettingMapper, DingdingSetting> implements IDingdingSettingService {

    private static final Logger logger = LogManager.getLogger(DingdingSettingServiceImpl.class);


    /**
    * 分批批量插入钉钉群机器人配置
    * @param list 数据列表
    * @return
    */
    @Override
    public void insertDingdingSettingBatchSomeColumn(List<DingdingSetting> list)
    {

        if(list ==null || list.size()<=0) return ;
        int totalCount = list.size();
        int size = 1000;
        int index = 1;
        int totalPage = totalCount / size;
        if( totalPage * size < totalCount ) totalPage += 1;

        for(;index<=totalPage;index++)
        {
            List<DingdingSetting> tempList = list.stream().skip((index-1)*size).limit(size).collect(Collectors.toList());
            this.baseMapper.insertBatchSomeColumn(tempList);
        }
    }
    /**
    * 单条插入钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public void insertDingdingSetting(DingdingSettingAddReqVo vo)
    {
        DingdingSetting model = new DingdingSetting();
        BeanUtil.copyProperties(vo,model);
        // 后端自动赋值创建时间
        model.setCreateTime(new java.util.Date());
        this.baseMapper.insert(model);
    }
    /**
    * 更新钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int updateDingdingSetting(DingdingSettingEditReqVo vo)
    {
        DingdingSetting model = new DingdingSetting();
        BeanUtil.copyProperties(vo,model);
        // 更新时不修改创建时间，置空后updateById跳过该字段
        model.setCreateTime(null);
        int r = this.baseMapper.updateById(model);
        if(r != 1)
        {
            throw new BusinessException("钉钉群机器人配置更新失败!");
        }
        return r;
    }
    /**
    * 单条查询钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public DingdingSettingResVo selectDingdingSettingById(DingdingSettingDetailsReqVo vo)
    {
        DingdingSetting model = new DingdingSetting();
        BeanUtil.copyProperties(vo,model);
        DingdingSetting res = this.baseMapper.selectById(model);
        DingdingSettingResVo resVo = new DingdingSettingResVo();
        BeanUtil.copyProperties(res,resVo);
        return resVo;
    }
    /**
    * 删除钉钉群机器人配置
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int deleteDingdingSettingById(DingdingSettingDeleteReqVo vo)
    {
        DingdingSetting model = new DingdingSetting();
        BeanUtil.copyProperties(vo,model);
        int r = this.baseMapper.deleteById(model);
        if(r != 1)
        {
            throw new BusinessException("钉钉群机器人配置删除失败!");
        }
        return r;
    }
    /**
    * 分页获取钉钉群机器人配置结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public PageResult<DingdingSettingListResVo>  selectDingdingSettingPageList(DingdingSettingListReqVo vo){

        Page<DingdingSettingListResVo> page = new Page<>(vo.getPageIndex(),vo.getPageSize());
        Page<DingdingSettingListResVo> results = this.baseMapper.selectDingdingSettingPageList(page,vo);
        PageResult<DingdingSettingListResVo>  pageResult = new PageResult<>();

        return pageResult.convertPage(results);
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
    @Override
    public void sendDingdingText(String settingId, String content, List<String> atMobiles, List<String> atUserIds, boolean isAtAll)
    {
        // 消息发送只是提醒，任何异常仅记录日志不抛出，不影响主体业务
        try
        {
            DingdingSetting setting = this.baseMapper.selectById(settingId);
            if (setting == null)
            {
                LogUtil.error(logger, settingId, "钉钉机器人配置不存在，跳过消息发送");
                return;
            }
            // 禁用的配置不发送消息
            if (!"1".equals(setting.getStatus()))
            {
                LogUtil.info(logger, settingId, "钉钉机器人配置已禁用，跳过消息发送");
                return;
            }
            if (StringUtils.isBlank(setting.getWebhook()))
            {
                LogUtil.error(logger, settingId, "钉钉机器人配置webhook地址为空，跳过消息发送");
                return;
            }
            // @参数外面未传入时，兜底使用send_config JSON中的同名字段（isAtAll以false视为未传入）；配置为空或解析失败按不@任何人处理
            DingdingSendConfig sendConfig = (DingdingSendConfig) JsonUtil.parseObject(setting.getSendConfig(), DingdingSendConfig.class);
            if (sendConfig == null)
            {
                sendConfig = new DingdingSendConfig();
            }
            if (atMobiles == null)
            {
                atMobiles = sendConfig.getAtMobiles();
            }
            if (atUserIds == null)
            {
                atUserIds = sendConfig.getAtUserIds();
            }
            if (!isAtAll)
            {
                isAtAll = Boolean.TRUE.equals(sendConfig.getIsAtAll());
            }
            DingTalkUtil.sendText(setting.getWebhook(), setting.getSecret(), content, atMobiles, atUserIds, isAtAll);
        }
        catch (Exception e)
        {
            LogUtil.error(logger, settingId, "钉钉消息发送异常 | exMessage={} | exception={}", e.getMessage(), ExceptionUtils.getStackTrace(e));
        }
    }



}
