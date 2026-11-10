package com.kk.business.quantization.service;

import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.dao.entity.SyDagProcessTask;

/**
 * DAG执行处理服务接口
 */
public interface IDagProcessService {

    /**
     * 创建并启动DAG执行实例
     *
     * @param dagId DAG主表编码
     * @return 创建的DAG执行实例
     */
    SyDagProcessMain createAndStartProcess(String dagId);

    /**
     * 执行指定DAG实例的下一个可执行节点
     *
     * @param processId 执行实例编码
     */
    void executeNextNodes(String processId);

    /**
     * 执行DAG节点任务
     *
     * @param task DAG执行实例任务
     */
    void executeNodeTask(SyDagProcessTask task);

    /**
     * 处理节点执行成功
     *
     * @param processTaskId 任务编码
     * @param result        执行结果
     */
    void handleNodeSuccess(String processTaskId, Object result);

    /**
     * 处理节点执行失败
     *
     * @param processTaskId 任务编码
     * @param e             异常
     */
    void handleNodeFailure(String processTaskId, Exception e);

    /**
     * 扫描并重试失败的节点
     */
    void retryFailedNodes();
}
