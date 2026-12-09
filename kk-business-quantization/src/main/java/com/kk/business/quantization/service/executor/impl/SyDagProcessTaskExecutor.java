package com.kk.business.quantization.service.executor.impl;

import com.kk.business.quantization.config.SystemConfig;
import com.kk.business.quantization.constant.DagConstant;
import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.constant.TaskExecutorCodeEnum;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.dao.entity.SyDagNode;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.dao.entity.SyDagProcessTask;
import com.kk.business.quantization.service.IDagProcessService;
import com.kk.business.quantization.service.ISyDagNodeService;
import com.kk.business.quantization.service.ISyDagProcessFlowService;
import com.kk.business.quantization.service.ISyDagProcessTaskService;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.common.exception.BusinessException;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.Map;

/**
 * DAG执行实例子任务执行器
 * 由调度任务驱动：objectId为sy_dag_process_task的主键，按节点定义beanId反射获取节点执行器执行单个分页子任务。
 * 执行成功时回写流程节点的子任务统计，最后一个子任务成功时节点置成功并触发流程推进任务；
 * 执行失败超过最大重试次数时把所在流程节点置为失败并触发流程推进任务，
 * 执行实例状态判定统一由SyDagProcessMainTaskExecutor处理。
 */
@Service("SyDagProcessTaskExecutor")
@Slf4j
public class SyDagProcessTaskExecutor implements ITaskExecutor {

    private static final Logger logger = LogManager.getLogger(SyDagProcessTaskExecutor.class);

    @Resource
    private ISyDagProcessTaskService syDagProcessTaskService;
    @Resource
    private ISyDagNodeService syDagNodeService;
    @Resource
    private ISyDagProcessFlowService syDagProcessFlowService;
    @Resource
    private IDagProcessService dagProcessService;
    @Resource
    private ApplicationContext applicationContext;

    /**
     * 执行DAG实例子任务
     * @param task 调度任务实体，objectId为DAG实例子任务编码
     */
    @Override
    public void executeTask(CollectionTask task) {
        String logKey = "SyDagProcessTaskExecutor;" + task.getObjectId()+";"+task.getTaskId();
        LogUtil.info(logger, logKey, "DAG实例子任务开始执行 | taskId={}", task.getObjectId());
        if (task == null || StringUtils.isBlank(task.getObjectId())) {
            LogUtil.info(logger, logKey, "DAG实例子任务参数为空，跳过执行");
            return;
        }

        SyDagProcessTask processTask = syDagProcessTaskService.getById(task.getObjectId());
        if (processTask == null ) {
            if(task.getRunCount()>SystemConfig.MAX_RUN_COUNT) {
                LogUtil.info(logger, logKey, "DAG实例子任务不存在，跳过执行");
                return;
            }
            throw new BusinessException("DAG实例子任务不存在");
        }

        // 子任务已结束（成功/失败）时不再重复执行，避免流程节点子任务统计重复扣减
        if (DagProcessStatusConstant.STATUS_SUCCESS.equals(processTask.getStatus())
                || DagProcessStatusConstant.STATUS_FAILED.equals(processTask.getStatus())) {
            LogUtil.info(logger, logKey, "DAG实例子任务已结束，跳过执行 | status={}", processTask.getStatus());
            return;
        }

        // 节点执行器信息来自节点定义（子任务表不冗余执行器字段）
        SyDagNode node = syDagNodeService.selectDagNodeByNodeCode(processTask.getNodeCode());
        if (node == null) {
            LogUtil.error(logger, logKey, "DAG节点定义不存在，子任务跳过执行 | nodeCode={}", processTask.getNodeCode());
            return;
        }

        // 记录子任务执行中状态（本次执行次数取调度任务已完成次数+1）
        Date now = new Date();
        processTask.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
        processTask.setRunTime(now);
      //  processTask.setRunCount((task.getRunCount() == null ? 0 : task.getRunCount()) + 1);
        syDagProcessTaskService.updateById(processTask);

        LogUtil.info(logger, logKey, "DAG实例子任务开始执行 | invokeCode={} | batchIndex={}/{}",
                node.getBeanId(), processTask.getBatchIndex(), processTask.getBatchTotal());

        // 通过IOC反射获取节点执行器执行单个分页子任务
        ITaskExecutor nodeExecutor = (ITaskExecutor) applicationContext.getBean(node.getBeanId());
        CollectionTask nodeTask = new CollectionTask();
        nodeTask.setTaskId(task.getTaskId());
        nodeTask.setName(task.getName());
        nodeTask.setObjectId(task.getObjectId());
        nodeTask.setInvokeCode(task.getInvokeCode());
        nodeTask.setInvokeMethod(task.getInvokeMethod());
        nodeTask.setInvokeParams(processTask.getRunParam());
        nodeTask.setRunCount(processTask.getRunCount());
        nodeExecutor.executeTask(nodeTask);

        // 节点执行成功：更新子任务状态并回写流程子任务统计
        processTask.setStatus(DagProcessStatusConstant.STATUS_SUCCESS);
        processTask.setFinishTime(new Date());
        processTask.setExMessage(null);
        syDagProcessTaskService.updateById(processTask);

        LogUtil.info(logger, logKey, "DAG实例子任务执行完成 | batchIndex={}/{}",
                processTask.getBatchIndex(), processTask.getBatchTotal());
        finishFlowSubTask(processTask);
    }

    /**
     * 子任务执行失败处理
     * 超过最大重试次数时标记子任务失败并将所在流程节点置为失败，同时触发流程推进任务；
     * 未超过时沿用默认的重试信息回写。执行实例状态由流程推进任务统一判定
     * @param task 执行失败的调度任务实体（exMsg已写入异常信息）
     */
    @Override
    public void executeError(CollectionTask task) {
        String logKey ="SyDagProcessTaskExecutor;executeError;";
        if (task == null || StringUtils.isBlank(task.getObjectId())) {
            return;
        }
        logKey = logKey + task.getObjectId()+";"+task.getTaskId();

        SyDagProcessTask processTask = syDagProcessTaskService.getById(task.getObjectId());
        if (processTask == null) {
            return;
        }

        // 子任务已结束（成功/失败）时不再回写重试信息，避免流程节点子任务统计重复扣减
        if (DagProcessStatusConstant.STATUS_SUCCESS.equals(processTask.getStatus())
                || DagProcessStatusConstant.STATUS_FAILED.equals(processTask.getStatus())) {
            LogUtil.info(logger, logKey, "DAG实例子任务已结束，忽略失败回写 | status={}",
                    processTask.getStatus());
            return;
        }

        int runCount = task.getRunCount() == null ? 0 : task.getRunCount();
        boolean exceedMaxRetry = runCount >= SystemConfig.MAX_RUN_COUNT;
        processTask.setExMessage(task.getExMsg());
        processTask.setRunCount(runCount);
        if (exceedMaxRetry) {
            // 超过最大重试次数：子任务终止，更新子任务状态并将流程节点置为失败（不回写子任务统计）
            processTask.setStatus(DagProcessStatusConstant.STATUS_FAILED);

            LogUtil.error(logger, logKey, "DAG实例子任务超过最大重试次数({})，标记失败 | exMessage={}",
                    SystemConfig.MAX_RUN_COUNT, task.getExMsg());
            // 流程节点置为执行失败（不回写子任务统计，仅更新节点状态与异常信息）
            failProcessFlow(processTask, logKey);
            // 触发流程推进任务，由SyDagProcessMainTaskExecutor统一判定执行实例状态
            createFlowAdvanceTask(processTask.getProcessId());
        }else {
            // 未超过最大重试次数：保持待执行状态，等待调度器按重试时间再次执行
            processTask.setStatus(DagProcessStatusConstant.STATUS_PENDING);
        }

        syDagProcessTaskService.updateById(processTask);
        LogUtil.error(logger, logKey, "DAG实例子任务执行失败，等待重试 | runCount={} | exMessage={}",
                runCount, task.getExMsg());
    }

    /**
     * 子任务终止失败时把所在流程节点置为执行失败
     * 只更新节点状态、完成时间与异常信息，不回写子任务统计；以「节点状态非成功/失败」为条件更新，避免覆盖已结束节点
     * @param processTask 实例子任务
     * @param logKey 日志关键字
     */
    private void failProcessFlow(SyDagProcessTask processTask, String logKey) {
        String processFlowId = resolveProcessFlowId(processTask, logKey);
        if (StringUtils.isBlank(processFlowId)) {
            return;
        }

        boolean flowFailed = syDagProcessFlowService.lambdaUpdate()
                .eq(SyDagProcessFlow::getProcessFlowId, processFlowId)
                .notIn(SyDagProcessFlow::getStatus, DagProcessStatusConstant.STATUS_SUCCESS,
                        DagProcessStatusConstant.STATUS_FAILED)
                .set(SyDagProcessFlow::getStatus, DagProcessStatusConstant.STATUS_FAILED)
                .set(SyDagProcessFlow::getExMessage, processTask.getExMessage())
                .update();
        if (flowFailed) {
            LogUtil.error(logger, logKey, "DAG实例子任务终止失败，流程节点标记失败 | processFlowId={} | exMessage={}",
                    processFlowId, processTask.getExMessage());
        } else {
            LogUtil.info(logger, logKey, "DAG流程节点已结束，跳过失败标记 | processFlowId={}", processFlowId);
        }
    }

    /**
     * 子任务执行成功时回写流程节点的子任务统计（失败时只置节点状态，不回写统计）
     * 1. 按流程节点编号将待执行子任务数减1、已完成子任务数加1（SQL自减避免并发覆盖）
     * 2. 以「流程节点编号 + 待执行子任务数=0」为条件更新流程节点为成功，更新行数为0说明还有子任务未完成或已被并发处理，不触发流程推进
     * @param processTask 实例子任务
     */
    private void finishFlowSubTask(SyDagProcessTask processTask) {
        String logKey = buildLogKey(processTask);
        String processFlowId = resolveProcessFlowId(processTask, logKey);
        if (StringUtils.isBlank(processFlowId)) {
            return;
        }

        // 按流程节点编号回写子任务统计：待执行子任务数减1、已完成子任务数加1
        syDagProcessFlowService.lambdaUpdate()
                .eq(SyDagProcessFlow::getProcessFlowId, processFlowId)
                .setSql("sub_task_pre_count = IFNULL(sub_task_pre_count, 0) - 1")
                .setSql("sub_task_finish_count = IFNULL(sub_task_finish_count, 0) + 1")
                .update();

        // 条件更新流程节点状态：待执行子任务数归0且节点尚未结束时才更新，更新行数为0说明无需推进流程
        boolean flowFinished = syDagProcessFlowService.lambdaUpdate()
                .eq(SyDagProcessFlow::getProcessFlowId, processFlowId)
                .eq(SyDagProcessFlow::getSubTaskPreCount, 0)
                .notIn(SyDagProcessFlow::getStatus, DagProcessStatusConstant.STATUS_SUCCESS,
                        DagProcessStatusConstant.STATUS_FAILED)
                .set(SyDagProcessFlow::getStatus, DagProcessStatusConstant.STATUS_SUCCESS)
                .set(SyDagProcessFlow::getFinishTime, new Date())
                .set(SyDagProcessFlow::getExMessage, null)
                .update();
        if (!flowFinished) {
            // 仍有待执行子任务，或最后一个子任务已被并发处理，无需触发流程推进
            LogUtil.info(logger, logKey, "DAG实例子任务统计已回写，流程节点未全部完成，不触发流程推进 | processFlowId={}",
                    processFlowId);
            return;
        }

        LogUtil.info(logger, logKey, "DAG实例流程节点子任务全部执行完成 | processFlowId={}", processFlowId);
        // 流程节点已成功，生成流程推进调度任务拆分下个节点
        createFlowAdvanceTask(processTask.getProcessId());
    }

    /**
     * 获取子任务对应的流程节点编号
     * 子任务未记录流程节点编号（历史数据）时，按执行实例+节点编码兜底查询
     * @param processTask 实例子任务
     * @param logKey 日志关键字
     * @return 流程节点编号，取不到时返回null
     */
    private String resolveProcessFlowId(SyDagProcessTask processTask, String logKey) {
        if (StringUtils.isNotBlank(processTask.getProcessFlowId())) {
            return processTask.getProcessFlowId();
        }
        SyDagProcessFlow processFlow = syDagProcessFlowService.selectByProcessIdAndNodeCode(
                processTask.getProcessId(), processTask.getNodeCode());
        if (processFlow == null) {
            LogUtil.error(logger, logKey, "DAG实例流程节点不存在，子任务统计未回写 | processId={} | nodeCode={}",
                    processTask.getProcessId(), processTask.getNodeCode());
            return null;
        }
        return processFlow.getProcessFlowId();
    }

    /**
     * 生成流程推进调度任务（执行器为SyDagProcessMainTaskExecutor，objectId为执行实例编码）
     * 节点成功时由该执行器拆分下个流程节点，节点存在失败子任务时由该执行器判定节点失败与执行实例状态
     * 实例已结束（成功、失败、挂起）时不再生成
     * @param processId 执行实例编码
     */
    private void createFlowAdvanceTask(String processId) {
        SyDagProcessMain processMain = dagProcessService.getProcessMainById(processId);
        if (processMain == null || (!DagProcessStatusConstant.STATUS_PENDING.equals(processMain.getStatus())
                && !DagProcessStatusConstant.STATUS_RUNNING.equals(processMain.getStatus()))) {
            return;
        }

        Date now = new Date();
        CollectionTask nextTask = new CollectionTask();
        nextTask.setName("DAG流程推进-" + processId);
        nextTask.setObjectId(processId);
        nextTask.setInvokeCode(TaskExecutorCodeEnum.DAG_PROCESS_MAIN.getCode());
        nextTask.setInvokeParams(JsonUtil.getJSONString(Map.of("processId", processId)));
        nextTask.setPreRunTime(now);
        // 调度任务渠道与执行实例保持一致（来自DAG主表配置）
        nextTask.setChannel(processMain.getChannel());
        nextTask.setCreateId(DagConstant.DEFAULT_CREATE_ID);
        nextTask.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
        // 统一由generateTask入库（创建时间、执行次数、任务编号由该方法处理）
        generateTask(nextTask);
    }

    /**
     * 构建日志关键字
     */
    private String buildLogKey(SyDagProcessTask processTask) {
        return "SyDagProcessTaskExecutor;" + processTask.getProcessId() + ";"
                + processTask.getNodeCode() + ";" + processTask.getProcessTaskId()
                + ";" + processTask.getBatchIndex();
    }
}
