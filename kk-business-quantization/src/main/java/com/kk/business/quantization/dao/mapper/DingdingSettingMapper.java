package com.kk.business.quantization.dao.mapper;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kk.business.quantization.dao.entity.DingdingSetting;
import com.kk.common.dao.mapper.RootMapper;
import com.kk.business.quantization.model.vobase.res.DingdingSettingListResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingListReqVo;
/**
 * <p>
 * 钉钉群机器人配置 Mapper 接口
 * </p>
 *
 * @author kk
 * @since 2026-11-20
 */
public interface DingdingSettingMapper extends RootMapper<DingdingSetting> {
     /**
     * 查询钉钉群机器人配置列表
     */
     Page<DingdingSettingListResVo> selectDingdingSettingPageList(Page page, DingdingSettingListReqVo dingdingSettingListReqVo);
}
