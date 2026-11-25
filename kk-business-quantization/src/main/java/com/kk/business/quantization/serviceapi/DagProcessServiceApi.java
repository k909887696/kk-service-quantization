package com.kk.business.quantization.serviceapi;

import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.service.IDagProcessService;
import com.kk.common.annotation.BaseTransactional;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;

import java.util.Date;

/**
 * <p>
 * DAG执行处理 Api服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-10-27
 */
@Service
public class DagProcessServiceApi {

    @Resource
    private IDagProcessService dagProcessService;

    /**
     * 执行DAG主表，创建执行实例及实例流程记录
     *
     * @param dagId DAG主表编码
     * @return 创建的DAG执行实例
     */
    @BaseTransactional
    public SyDagProcessMain executeDagMain(String dagId) {
        return dagProcessService.executeDagMain(dagId);
    }

    /**
     * 执行指定DAG实例的下一个可执行节点（有事务控制）
     * 由无事务的调度器或View层调用，保证每个processFlow的执行具有事务原子性
     *
     * @param processId 执行实例编码
     */
    @BaseTransactional
    public void executeProcessMain(String processId) {
        // 调用Service层executeProcessMain方法执行下一个节点（有事务）
        dagProcessService.executeProcessMain(processId);
    }

    /**
     * 处理节点执行成功
     *
     * @param processTaskId 任务编码
     * @param result        执行结果
     */
    @BaseTransactional
    public void handleNodeSuccess(String processTaskId, Object result) {
        dagProcessService.handleNodeSuccess(processTaskId, result);
    }

    /**
     * 处理节点执行失败
     *
     * @param processTaskId 任务编码
     * @param e             异常
     */
    @BaseTransactional
    public void handleNodeFailure(String processTaskId, Exception e) {
        dagProcessService.handleNodeFailure(processTaskId, e);
    }

    /**
     * 在独立事务中保存流程失败记录及DAG执行实例重试信息
     * 由无事务的调度器或View层在执行事务回滚完成后的catch中调用
     * 
     * @param processId 执行实例编码
     * @param e 异常
     */
    @BaseTransactional(propagation = Propagation.REQUIRES_NEW)
    public void handleProcessFailureWithTransaction(String processId, Exception e) {
        dagProcessService.handleProcessFailureWithoutTransaction(processId, e);
    }
}
