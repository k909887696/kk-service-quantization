package com.kk.business.quantization.serviceapi;

import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.service.IDagProcessService;
import com.kk.common.annotation.BaseTransactional;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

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
     * 创建并启动DAG执行实例
     *
     * @param dagId DAG主表编码
     * @return 创建的DAG执行实例
     */
    @BaseTransactional
    public SyDagProcessMain createAndStartProcess(String dagId) {
        return dagProcessService.createAndStartProcess(dagId);
    }

    /**
     * 执行指定DAG实例的下一个可执行节点
     *
     * @param processId 执行实例编码
     */
    @BaseTransactional
    public void executeNextNodes(String processId) {
        dagProcessService.executeNextNodes(processId);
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
     * 扫描并重试失败的节点
     */
    @BaseTransactional
    public void retryFailedNodes() {
        dagProcessService.retryFailedNodes();
    }
}
