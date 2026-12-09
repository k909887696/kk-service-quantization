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

    /**
     * 根据processId查询DAG执行实例流程列表（按主键排序）
     * @param processId 执行实例ID
     * @return DAG执行实例流程列表
     */
    List<SyDagProcessFlow> selectByProcessId(String processId);

    /**
     * 查询执行实例中第一个待执行的流程节点（按主键排序）
     * @param processId 执行实例ID
     * @return 第一个待执行的流程节点，如果没有则返回null
     */
    SyDagProcessFlow selectFirstPendingByProcessId(String processId);

    /**
     * 查询执行实例中第一个待执行、执行中或失败待重试的流程节点（按主键排序）
     * 支持分页续传及失败重试，避免跳过失败节点执行后续流程
     * @param processId 执行实例ID
     * @return 第一个可执行的流程节点，如果没有则返回null
     */
    SyDagProcessFlow selectFirstExecutableByProcessId(String processId);

    /**
     * 根据执行实例ID与节点编码查询实例流程记录（按主键排序取第一条）
     * 子任务执行完成后按实例与节点回写子任务统计
     * @param processId 执行实例ID
     * @param nodeCode 节点编码
     * @return 实例流程记录，不存在则返回null
     */
    SyDagProcessFlow selectByProcessIdAndNodeCode(String processId, String nodeCode);
}

