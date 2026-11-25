package com.kk.business.quantization.service;

import com.kk.business.quantization.dao.entity.SyDagMain;
import java.util.List;
import com.kk.business.quantization.model.vobase.req.SyDagMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagMainListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagMainResVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainDeleteReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainStatusReqVo;
import com.kk.common.base.model.PageResult;
import com.baomidou.mybatisplus.extension.service.IService;
/**
 * <p>
 * DAG主表 服务类
 * </p>
 *
 * @author kk
 * @since 2026-10-23
 */
public interface ISyDagMainService extends IService<SyDagMain> {

    /**
    * 分批批量插入DAG主表
    * @param list 数据列表
    * @return
    */
    void insertSyDagMainBatchSomeColumn(List<SyDagMain> list);
    /**
    * 单条插入DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    void insertSyDagMain(SyDagMainAddReqVo vo);
    /**
    * 更新DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    int updateSyDagMain(SyDagMainEditReqVo vo);
    /**
    * 单条查询DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    SyDagMainResVo selectSyDagMainById(SyDagMainDetailsReqVo vo);
    /**
    * 删除DAG主表
    * @param vo 请求参数
    * @return 结果集
    */
    int deleteSyDagMainById(SyDagMainDeleteReqVo vo);
    /**
    * 分页获取DAG主表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    PageResult<SyDagMainListResVo>  selectSyDagMainPageList(SyDagMainListReqVo vo);
    /**
    * 更新DAG主表状态
    * @param vo 请求参数
    * @return 结果集
    */
    int updateSyDagMainStatus(SyDagMainStatusReqVo vo);
    /**
    * 更新DAG主表异常信息和预执行时间
    * @param dagId DAG编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @return 结果集
    */
    int updateExMsgAndPreRunTime(String dagId, String exMessage, java.util.Date preRunTime);

    /**
    * 更新DAG主表异常信息、预执行时间和执行次数
    * @param dagId DAG编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 执行次数，由上层累加或清零后传入
    * @return 更新行数
    */
    int updateExMsgAndPreRunTime(String dagId, String exMessage, java.util.Date preRunTime, int runCount);
    /**
    * 更新DAG主表异常信息、预执行时间、执行次数，可选同时更新状态（一次update完成）
    * @param dagId DAG编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 执行次数，由上层累加或清零后传入
    * @param status 状态（1：启用，0：禁用），null时不更新状态字段
    * @return 更新行数
    */
    int updateExMsgAndPreRunTime(String dagId, String exMessage, java.util.Date preRunTime, int runCount, String status);
}

