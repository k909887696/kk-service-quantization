package com.kk.business.quantization.serviceapi;


import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.util.List;
import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.service.ISyDagProcessMainService;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainDeleteReqVo;
import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.common.base.model.PageResult;
import com.kk.common.annotation.BaseTransactional;
import com.kk.common.exception.BusinessException;
/**
 * <p>
 * DAG执行实例主表 Api服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Service
public class SyDagProcessMainServiceApi   {

    @Resource
    public ISyDagProcessMainService syDagProcessMainService;

    /**
    * 分批批量插入DAG执行实例主表
    * @param list 数据列表
    * @return
    */
    @BaseTransactional
    public void insertSyDagProcessMainBatchSomeColumn(List<SyDagProcessMain> list)
    {
        syDagProcessMainService.insertSyDagProcessMainBatchSomeColumn(list);
    }
    /**
    * 单条插入DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public void insertSyDagProcessMain(SyDagProcessMainAddReqVo vo)
    {
        syDagProcessMainService.insertSyDagProcessMain(vo);
    }
    /**
    * 更新DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int updateSyDagProcessMain(SyDagProcessMainEditReqVo vo)
    {
        return syDagProcessMainService.updateSyDagProcessMain(vo);
    }
    /**
    * 单条查询DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public SyDagProcessMainResVo selectSyDagProcessMainById(SyDagProcessMainDetailsReqVo vo)
    {
        return syDagProcessMainService.selectSyDagProcessMainById(vo);
    }
    /**
    * 删除DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int deleteSyDagProcessMainById(SyDagProcessMainDeleteReqVo vo)
    {
        return syDagProcessMainService.deleteSyDagProcessMainById(vo);
    }
    /**
    * 分页获取DAG执行实例主表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public PageResult<SyDagProcessMainListResVo>  selectSyDagProcessMainPageList(SyDagProcessMainListReqVo vo){
        return syDagProcessMainService.selectSyDagProcessMainPageList(vo);
    }
    /**
    * 更新DAG执行实例主表异常信息、预执行时间和累计错误次数
    * @param processId 执行实例编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 累计执行错误次数
    * @return 更新行数
    */
    @BaseTransactional
    public int updateExMsgAndPreRunTime(String processId, String exMessage, java.util.Date preRunTime, int runCount)
    {
        return syDagProcessMainService.updateExMsgAndPreRunTime(processId, exMessage, preRunTime, runCount);
    }
    /**
    * 更新DAG执行实例主表异常信息、预执行时间、累计错误次数，可选同时更新状态（一次update完成）
    * @param processId 实例编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 累计错误次数，由上层累加或清零后传入
    * @param status 状态（4：已挂起），null时不更新状态字段
    * @return 更新行数
    */
    @BaseTransactional
    public int updateExMsgAndPreRunTime(String processId, String exMessage, java.util.Date preRunTime, int runCount, String status)
    {
        return syDagProcessMainService.updateExMsgAndPreRunTime(processId, exMessage, preRunTime, runCount, status);
    }
    /**
    * 重新执行DAG执行实例：一次update完成状态置待执行、清空异常信息和执行次数、预执行时间置当前时间便于立即调度，
    * 用于失败次数上限挂起后修复异常的人工恢复
    * @param processId 执行实例编码
    * @return 更新行数
    */
    @BaseTransactional
    public int restartSyDagProcessMain(String processId)
    {
        return syDagProcessMainService.updateExMsgAndPreRunTime(processId, null, new java.util.Date(), 0, DagProcessStatusConstant.STATUS_PENDING);
    }
    /**
    * 批量重新执行DAG执行实例：每个实例各一次update（状态置待执行、清空异常信息和执行次数、预执行时间置当前时间），
    * 全部在同一个事务内，任一实例更新失败则整体回滚
    * @param processIds 执行实例编码集合
    * @return 更新行数
    */
    @BaseTransactional
    public int batchRestartSyDagProcessMain(List<String> processIds)
    {
        if (processIds == null || processIds.isEmpty())
        {
            throw new BusinessException("请选择需要重新执行的DAG执行实例!");
        }
        int total = 0;
        java.util.Date now = new java.util.Date();
        for (String processId : processIds)
        {
            if (processId == null || processId.trim().isEmpty())
            {
                continue;
            }
            total += syDagProcessMainService.updateExMsgAndPreRunTime(processId, null, now, 0, DagProcessStatusConstant.STATUS_PENDING);
        }
        if (total < 1)
        {
            throw new BusinessException("没有可重新执行的DAG执行实例!");
        }
        return total;
    }



}
