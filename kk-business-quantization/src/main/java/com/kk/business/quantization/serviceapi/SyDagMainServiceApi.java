package com.kk.business.quantization.serviceapi;


import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.util.List;
import com.kk.business.quantization.dao.entity.SyDagMain;
import com.kk.business.quantization.service.ISyDagMainService;
import com.kk.business.quantization.model.vobase.req.SyDagMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagMainListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagMainResVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainDeleteReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainStatusReqVo;
import com.kk.business.quantization.constant.DagStatusConstant;
import com.kk.common.base.model.PageResult;
import com.kk.common.annotation.BaseTransactional;
/**
 * <p>
 * DAG主表 Api服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-10-23
 */
@Service
public class SyDagMainServiceApi   {

    @Resource
    public ISyDagMainService syDagMainService;

    /**
    * 分批批量插入DAG主表
    * @param list 数据列表
    * @return
    */
    @BaseTransactional
    public void insertSyDagMainBatchSomeColumn(List<SyDagMain> list)
    {
        syDagMainService.insertSyDagMainBatchSomeColumn(list);
    }
    /**
    * 单条插入DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public void insertSyDagMain(SyDagMainAddReqVo vo)
    {
        syDagMainService.insertSyDagMain(vo);
    }
    /**
    * 更新DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int updateSyDagMain(SyDagMainEditReqVo vo)
    {
        return syDagMainService.updateSyDagMain(vo);
    }
    /**
    * 单条查询DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public SyDagMainResVo selectSyDagMainById(SyDagMainDetailsReqVo vo)
    {
        return syDagMainService.selectSyDagMainById(vo);
    }
    /**
    * 删除DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int deleteSyDagMainById(SyDagMainDeleteReqVo vo)
    {
        return syDagMainService.deleteSyDagMainById(vo);
    }
    /**
    * 分页获取DAG主表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional(readOnly = true)
    public PageResult<SyDagMainListResVo>  selectSyDagMainPageList(SyDagMainListReqVo vo){
        return syDagMainService.selectSyDagMainPageList(vo);
    }
    /**
    * 更新DAG主表状态
    * @param vo 请求参数
    * @return 结果集
    */
    @BaseTransactional
    public int updateSyDagMainStatus(SyDagMainStatusReqVo vo)
    {
        return syDagMainService.updateSyDagMainStatus(vo);
    }
    /**
    * 更新DAG主表异常信息和预执行时间
    * @param dagId DAG编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @return 结果集
    */
    @BaseTransactional
    public int updateExMsgAndPreRunTime(String dagId, String exMessage, java.util.Date preRunTime)
    {
        return syDagMainService.updateExMsgAndPreRunTime(dagId, exMessage, preRunTime);
    }

    /**
    * 更新DAG主表异常信息、预执行时间和执行次数
    * @param dagId DAG编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 执行次数，由上层累加或清零后传入
    * @return 更新行数
    */
    @BaseTransactional
    public int updateExMsgAndPreRunTime(String dagId, String exMessage, java.util.Date preRunTime, int runCount)
    {
        return syDagMainService.updateExMsgAndPreRunTime(dagId, exMessage, preRunTime, runCount);
    }
    /**
    * 更新DAG主表异常信息、预执行时间、执行次数，可选同时更新状态（一次update完成）
    * @param dagId DAG编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 执行次数，由上层累加或清零后传入
    * @param status 状态（1：启用，0：禁用），null时不更新状态字段
    * @return 更新行数
    */
    @BaseTransactional
    public int updateExMsgAndPreRunTime(String dagId, String exMessage, java.util.Date preRunTime, int runCount, String status)
    {
        return syDagMainService.updateExMsgAndPreRunTime(dagId, exMessage, preRunTime, runCount, status);
    }
    /**
    * 重新执行DAG主表：一次update完成状态置启用、清空异常信息和执行次数、预执行时间置当前时间便于立即调度，
    * 用于失败次数上限挂起后修复异常的人工恢复
    * @param dagId DAG编码
    * @return 更新行数
    */
    @BaseTransactional
    public int restartSyDagMain(String dagId)
    {
        return syDagMainService.updateExMsgAndPreRunTime(dagId, null, new java.util.Date(), 0, DagStatusConstant.ENABLED);
    }



}
