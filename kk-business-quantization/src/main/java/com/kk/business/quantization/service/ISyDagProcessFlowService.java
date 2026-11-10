package com.kk.business.quantization.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import java.util.List;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDeleteReqVo;
import com.kk.common.base.model.PageResult;
/**
 * <p>
 * DAG执行实例流程表 服务类
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
public interface ISyDagProcessFlowService extends IService<SyDagProcessFlow> {

    /**
    * 分批批量插入DAG执行实例流程表
    * @param list 数据列表
    * @return
    */
    void insertSyDagProcessFlowBatchSomeColumn(List<SyDagProcessFlow> list);
    /**
    * 单条插入DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    void insertSyDagProcessFlow(SyDagProcessFlowAddReqVo vo);
    /**
    * 更新DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    int updateSyDagProcessFlow(SyDagProcessFlowEditReqVo vo);
    /**
    * 单条查询DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    SyDagProcessFlowResVo selectSyDagProcessFlowById(SyDagProcessFlowDetailsReqVo vo);
    /**
    * 删除DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    int deleteSyDagProcessFlowById(SyDagProcessFlowDeleteReqVo vo);
    /**
    * 分页获取DAG执行实例流程表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    PageResult<SyDagProcessFlowListResVo>  selectSyDagProcessFlowPageList(SyDagProcessFlowListReqVo vo);
}

