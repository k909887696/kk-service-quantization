package com.kk.business.quantization.dao.mapper;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import com.kk.common.dao.mapper.RootMapper;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowListReqVo;
/**
 * <p>
 * DAG执行实例流程表 Mapper 接口
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
public interface SyDagProcessFlowMapper extends RootMapper<SyDagProcessFlow> {
     /**
     * 查询DAG执行实例流程表列表
     */
     Page<SyDagProcessFlowListResVo> selectSyDagProcessFlowPageList(Page page, SyDagProcessFlowListReqVo syDagProcessFlowListReqVo);
}
