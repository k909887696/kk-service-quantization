package com.kk.business.quantization.serviceapi;


import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.util.List;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import com.kk.business.quantization.service.ISyDagProcessFlowService;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDeleteReqVo;
import com.kk.common.base.model.PageResult;
import com.kk.common.annotation.BaseTransactional;
/**
 * <p>
 * DAG执行实例流程表 Api服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Service
public class SyDagProcessFlowServiceApi   {

    @Resource
    public ISyDagProcessFlowService syDagProcessFlowService;

    /**
    * 分批批量插入DAG执行实例流程表
    * @param list 数据列表
    * @return
    */
    @BaseTransactional
    public void insertSyDagProcessFlowBatchSomeColumn(List<SyDagProcessFlow> list)
    {
        syDagProcessFlowService.insertSyDagProcessFlowBatchSomeColumn(list);
    }
    /**
    * 单条插入DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public void insertSyDagProcessFlow(SyDagProcessFlowAddReqVo vo)
    {
        syDagProcessFlowService.insertSyDagProcessFlow(vo);
    }
    /**
    * 更新DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int updateSyDagProcessFlow(SyDagProcessFlowEditReqVo vo)
    {
        return syDagProcessFlowService.updateSyDagProcessFlow(vo);
    }
    /**
    * 单条查询DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public SyDagProcessFlowResVo selectSyDagProcessFlowById(SyDagProcessFlowDetailsReqVo vo)
    {
        return syDagProcessFlowService.selectSyDagProcessFlowById(vo);
    }
    /**
    * 删除DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int deleteSyDagProcessFlowById(SyDagProcessFlowDeleteReqVo vo)
    {
        return syDagProcessFlowService.deleteSyDagProcessFlowById(vo);
    }
    /**
    * 分页获取DAG执行实例流程表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public PageResult<SyDagProcessFlowListResVo>  selectSyDagProcessFlowPageList(SyDagProcessFlowListReqVo vo){
        return syDagProcessFlowService.selectSyDagProcessFlowPageList(vo);
    }



}
