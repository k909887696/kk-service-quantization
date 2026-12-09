package com.kk.business.quantization.service;

import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.dao.entity.SyDagProcessTask;

/**
 * DAG执行处理服务接口
 */
public interface IDagProcessService {

    /**
     * 执行DAG主表，创建执行实例及实例流程记录
     *
     * @param dagId DAG主表编码
     * @return 创建的DAG执行实例
     */
    SyDagProcessMain executeDagMain(String dagId);

    /**
     * 执行指定DAG实例的下一个可执行节点
     *
     * @param processId 执行实例编码
     */
    void executeProcessMain(String processId);

    /**
     * 检查并标记DAG执行完成（所有流程节点成功则置实例成功，存在失败则置实例失败）
     *
     * @param processId 执行实例编码
     * @param logKey 日志关键字
     */
    void checkAndCompleteProcess(String processId, String logKey);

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
     * 处理DAG执行实例失败（本方法不声明事务，由API层提供独立事务）
     * 在执行事务回滚后保存失败流程及异常信息，失败次数+1并计算下次执行时间
     * 超过最大重试次数则挂起任务
     *
     * @param processId 执行实例编码
     * @param e 异常
     */
    void handleProcessFailureWithoutTransaction(String processId, Exception e);

    /**
     * 根据ID查询DAG执行实例主表
     *
     * @param processId 执行实例编码
     * @return DAG执行实例主表
     */
    SyDagProcessMain getProcessMainById(String processId);

    /**
     * 更新DAG执行实例主表
     *
     * @param processMain DAG执行实例主表
     */
    void updateProcessMain(SyDagProcessMain processMain);
}
