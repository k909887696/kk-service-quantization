package com.kk.business.quantization.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import java.util.List;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainDeleteReqVo;
import com.kk.common.base.model.PageResult;
/**
 * <p>
 * DAG执行实例主表 服务类
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
public interface ISyDagProcessMainService extends IService<SyDagProcessMain> {

    /**
    * 分批批量插入DAG执行实例主表
    * @param list 数据列表
    * @return
    */
    void insertSyDagProcessMainBatchSomeColumn(List<SyDagProcessMain> list);
    /**
    * 单条插入DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    void insertSyDagProcessMain(SyDagProcessMainAddReqVo vo);
    /**
    * 单条插入DAG执行实例主表（实体直接插入）
    * @param processMain 实体
    */
    void insertSyDagProcessMain(SyDagProcessMain processMain);
    /**
    * 更新DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    int updateSyDagProcessMain(SyDagProcessMainEditReqVo vo);
    /**
    * 单条查询DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    SyDagProcessMainResVo selectSyDagProcessMainById(SyDagProcessMainDetailsReqVo vo);
    /**
    * 删除DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    int deleteSyDagProcessMainById(SyDagProcessMainDeleteReqVo vo);
    /**
    * 分页获取DAG执行实例主表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    PageResult<SyDagProcessMainListResVo>  selectSyDagProcessMainPageList(SyDagProcessMainListReqVo vo);
    /**
    * 更新DAG执行实例主表异常信息、预执行时间和累计错误次数
    * @param processId 执行实例编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 累计执行错误次数
    * @return 更新行数
    */
    int updateExMsgAndPreRunTime(String processId, String exMessage, java.util.Date preRunTime, int runCount);
    /**
    * 更新DAG执行实例主表异常信息、预执行时间、累计错误次数，可选同时更新状态（一次update完成）
    * @param processId 实例编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 累计错误次数，由上层累加或清零后传入
    * @param status 状态（4：已挂起），null时不更新状态字段
    * @return 更新行数
    */
    int updateExMsgAndPreRunTime(String processId, String exMessage, java.util.Date preRunTime, int runCount, String status);
}

