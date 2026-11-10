package com.kk.business.quantization.service.impl;

import com.kk.business.quantization.constant.DagConstant;
import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.constant.SerialNoType;
import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowAddReqVo;
import com.kk.business.quantization.service.IDagProcessService;
import com.kk.business.quantization.service.ISyDagMainService;
import com.kk.business.quantization.service.ISyDagFlowService;
import com.kk.business.quantization.service.ISyDagNodeService;
import com.kk.business.quantization.service.ISyDagProcessMainService;
import com.kk.business.quantization.service.ISyDagProcessTaskService;
import com.kk.business.quantization.service.ISyDagProcessTaskHisService;
import com.kk.business.quantization.service.ISyDagProcessFlowService;
import com.kk.business.quantization.service.dag.DagRunParamCalculator;
import com.kk.business.quantization.utils.SerialNoUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * DAG执行处理服务实现
 */
@Slf4j
@Service
public class DagProcessServiceImpl implements IDagProcessService {

    @Resource
    private ISyDagMainService syDagMainService;
    @Resource
    private ISyDagFlowService syDagFlowService;
    @Resource
    private ISyDagNodeService syDagNodeService;
    @Resource
    private ISyDagProcessMainService syDagProcessMainService;
    @Resource
    private ISyDagProcessTaskService syDagProcessTaskService;
    @Resource
    private ISyDagProcessTaskHisService syDagProcessTaskHisService;
    @Resource
    private ISyDagProcessFlowService syDagProcessFlowService;
    @Resource
    private DagRunParamCalculator dagRunParamCalculator;

    // TODO: DagDependencyGraph待实现

    @Override
    public SyDagProcessMain createAndStartProcess(String dagId) {
        // 1. 查询DAG主表
        SyDagMain dagMain = syDagMainService.getById(dagId);
        if (dagMain == null) {
            throw new RuntimeException("DAG主表不存在: " + dagId);
        }

        // 2. 创建执行实例
        SyDagProcessMain processMain = new SyDagProcessMain();
        String processId = SerialNoUtil.getSingleNextId(SerialNoType.DAG_PROCESS_MAIN, "yyyyMM");
        processMain.setProcessId(processId);
        processMain.setProcessName(dagMain.getDagName());
        processMain.setDagId(dagId);
        processMain.setStatus(DagProcessStatusConstant.STATUS_PENDING); // 待执行
        // runParams 通过运算得出（处理tradeDate等枚举值）
        processMain.setRunParams(dagRunParamCalculator.calculateRunParams(dagMain));
        processMain.setPreRunTime(new Date());
        processMain.setRunCount(0);
        processMain.setCreateTime(new Date());
        processMain.setCreateId(DagConstant.DEFAULT_CREATE_ID);
        processMain.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
        syDagProcessMainService.insertSyDagProcessMain(processMain);

        // 3. 查询DAG流程
        List<SyDagFlow> flowList = syDagFlowService.selectDagFlowListByDagId(dagId);

        // 4. 生成实例流程记录（只创建flow，不创建task）
        if (!flowList.isEmpty()) {
            generateFlowRecords(processMain, flowList);
        }

        log.info("DAG执行实例创建完成: processId={}, dagId={}", processId, dagId);
        return processMain;
    }

    /**
     * 生成实例流程记录（只创建flow，不创建task）
     */
    private void generateFlowRecords(SyDagProcessMain processMain, List<SyDagFlow> flowList) {
        String dagId = processMain.getDagId();
        String processId = processMain.getProcessId();
        Date now = new Date();

        // 为每个节点生成流程记录
        for (SyDagFlow flow : flowList) {
            String nodeCode = flow.getNodeCode();
            SyDagNode node = syDagNodeService.selectDagNodeByNodeCode(nodeCode);
            if (node == null) {
                log.warn("节点不存在: nodeCode={}", nodeCode);
                continue;
            }

            // 创建实例流程记录
            SyDagProcessFlowAddReqVo processFlow = new SyDagProcessFlowAddReqVo();
            String processFlowId = SerialNoUtil.getSingleNextId(SerialNoType.DAG_PROCESS_FLOW, "yyyyMM");
            processFlow.setProcessFlowId(processFlowId);
            processFlow.setProcessId(processId);
            processFlow.setDagId(dagId);
            processFlow.setDagFlowId(flow.getDagFlowId());
            processFlow.setNodeCode(nodeCode);
            processFlow.setNodeName(node.getNodeName());
            // 上下级节点直接取dag_flow的配置
            processFlow.setPreNodeCode(flow.getPreNodeCode());
            processFlow.setNextNodeCode(flow.getNextNodeCode());
            processFlow.setStatus(DagProcessStatusConstant.STATUS_PENDING); // 待执行
            // runParam 从执行实例主表取（已计算过）
            processFlow.setRunParam(flow.getRunParams());
            processFlow.setPreRunTime(now);
            processFlow.setCreateTime(now);
            processFlow.setCreateId(DagConstant.DEFAULT_CREATE_ID);
            processFlow.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
            syDagProcessFlowService.insertSyDagProcessFlow(processFlow);
        }
    }

    @Override
    public void executeNextNodes(String processId) {
        // 查询执行实例
        SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
        if (processMain == null) {
            log.error("DAG执行实例不存在: {}", processId);
            return;
        }

        // 查询所有待执行和执行中的任务
        List<SyDagProcessTask> allTasks = syDagProcessTaskService.selectDagProcessTaskByProcessId(processId);

        // 获取已完成的节点
        Set<String> completedNodes = allTasks.stream()
                .filter(t -> DagProcessStatusConstant.STATUS_SUCCESS.equals(t.getStatus()))
                .map(SyDagProcessTask::getNodeCode)
                .collect(Collectors.toSet());

        // 获取已失败的节点
        Set<String> failedNodes = allTasks.stream()
                .filter(t -> DagProcessStatusConstant.STATUS_FAILED.equals(t.getStatus()))
                .map(SyDagProcessTask::getNodeCode)
                .collect(Collectors.toSet());

        // 如果有失败的节点，不再继续执行
        if (!failedNodes.isEmpty()) {
            log.warn("DAG存在失败节点，暂停执行: processId={}, failedNodes={}", processId, failedNodes);
            return;
        }

        // 查找当前可执行的节点
        List<SyDagProcessTask> pendingTasks = allTasks.stream()
                .filter(t -> DagProcessStatusConstant.STATUS_PENDING.equals(t.getStatus()))
                .collect(Collectors.toList());

        // 查询DAG流程
        List<SyDagFlow> flowList = syDagFlowService.selectDagFlowListByDagId(processMain.getDagId());

        // 检查每个待执行节点是否满足前置依赖（dagDependencyGraph待实现）
        for (SyDagProcessTask task : pendingTasks) {
            // boolean canExecute = dagDependencyGraph.isExecutable(task.getNodeCode(), flowList, completedNodes);
            // if (canExecute) {
            //     executeNodeTask(task);
            // }
            executeNodeTask(task);
        }
    }

    @Override
    public void executeNodeTask(SyDagProcessTask task) {
        String processTaskId = task.getProcessTaskId();
        String nodeCode = task.getNodeCode();
        String processId = task.getProcessId();

        try {
            log.info("开始执行DAG节点: processTaskId={}, nodeCode={}", processTaskId, nodeCode);

            // 更新任务状态为执行中
            task.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
            task.setRunTime(new Date());
            task.setRunCount(task.getRunCount() + 1);
            syDagProcessTaskService.updateById(task);

            // 更新执行实例当前节点
            SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
            if (processMain != null) {
                processMain.setStatus(DagProcessStatusConstant.STATUS_RUNNING); // 执行中
                syDagProcessMainService.updateById(processMain);
            }

            // 查询节点信息
            SyDagNode node = syDagNodeService.selectDagNodeByNodeCode(nodeCode);
            if (node == null) {
                throw new RuntimeException("节点不存在: " + nodeCode);
            }

            // 检查是否需要分页处理（待实现）
            // String runParams = task.getRunParam();

            // TODO: 反射执行节点（dagNodeExecutor待实现）
            // Object result = dagNodeExecutor.execute(node, runParams);
            Object result = null;
            log.info("DAG节点执行完成占位: nodeCode={}", nodeCode);

            // 处理成功
            handleNodeSuccess(processTaskId, result);

        } catch (Exception e) {
            log.error("DAG节点执行异常: processTaskId={}, nodeCode={}", processTaskId, nodeCode, e);
            handleNodeFailure(processTaskId, e);
        }
    }

    @Override
    public void handleNodeSuccess(String processTaskId, Object result) {
        SyDagProcessTask task = syDagProcessTaskService.getById(processTaskId);
        if (task == null) {
            return;
        }

        // 更新任务状态为成功
        task.setStatus(DagProcessStatusConstant.STATUS_SUCCESS);
        task.setFinishTime(new Date());
        task.setExMessage(null);
        syDagProcessTaskService.updateById(task);

        // 记录历史
        recordTaskHistory(task);

        log.info("DAG节点执行成功: processTaskId={}, nodeCode={}", processTaskId, task.getNodeCode());

        // 检查是否所有节点都已完成
        checkAndCompleteProcess(task.getProcessId());
    }

    @Override
    public void handleNodeFailure(String processTaskId, Exception e) {
        SyDagProcessTask task = syDagProcessTaskService.getById(processTaskId);
        if (task == null) {
            return;
        }

        int retryCount = task.getRetryCount() + 1;

        // TODO: 重试策略待实现（dagRetryStrategy未定义），目前直接标记为失败
        // 超过最大重试次数，标记为失败
        task.setStatus(DagProcessStatusConstant.STATUS_FAILED); // 失败
        task.setFinishTime(new Date());
        task.setExMessage(ExceptionUtils.getStackTrace(e));
        task.setRetryCount(retryCount);
        syDagProcessTaskService.updateById(task);

        // 记录历史
        recordTaskHistory(task);

        // 标记整个DAG失败
        markProcessFailed(task.getProcessId(), e.getMessage());

        log.error("DAG节点执行失败: processTaskId={}, nodeCode={}",
                processTaskId, task.getNodeCode());
    }

    @Override
    public void retryFailedNodes() {
        // 扫描需要重试的任务（预执行时间已到，状态为待执行，且重试次数>0）
        List<SyDagProcessTask> retryTasks = syDagProcessTaskService.selectRetryDagProcessTaskList();

        log.info("扫描到需要重试的DAG节点任务数量: {}", retryTasks.size());

        for (SyDagProcessTask task : retryTasks) {
            executeNodeTask(task);
        }
    }

    /**
     * 记录任务历史
     */
    private void recordTaskHistory(SyDagProcessTask task) {
        try {
            SyDagProcessTaskHis history = new SyDagProcessTaskHis();
            history.setProcessTaskId(task.getProcessTaskId());
            history.setProcessTaskName(task.getProcessTaskName());
            history.setProcessId(task.getProcessId());
            history.setDagId(task.getDagId());
            history.setNodeCode(task.getNodeCode());
            history.setTopNodeCode(task.getTopNodeCode());
            history.setPreProcessTaskId(task.getPreProcessTaskId());
            history.setNextProcessTaskId(task.getNextProcessTaskId());
            history.setPreNodeCode(task.getPreNodeCode());
            history.setNextNodeCode(task.getNextNodeCode());
            history.setRunParam(task.getRunParam());
            history.setPreRunTime(task.getPreRunTime());
            history.setRunCount(task.getRunCount());
            //history.setRetryCount(task.getRetryCount());
            history.setCreateTime(task.getCreateTime());
            history.setCreateId(task.getCreateId());
            history.setCreateName(task.getCreateName());
            history.setFinishTime(task.getFinishTime());
            history.setExMessage(task.getExMessage());
            syDagProcessTaskHisService.save(history);
        } catch (Exception e) {
            log.error("记录DAG任务历史异常", e);
        }
    }

    /**
     * 检查并标记DAG执行完成
     */
    private void checkAndCompleteProcess(String processId) {
        List<SyDagProcessTask> allTasks = syDagProcessTaskService.selectDagProcessTaskByProcessId(processId);

        // 检查是否所有任务都已完成
        boolean allCompleted = allTasks.stream().allMatch(t -> DagProcessStatusConstant.STATUS_SUCCESS.equals(t.getStatus()));
        boolean hasFailed = allTasks.stream().anyMatch(t -> DagProcessStatusConstant.STATUS_FAILED.equals(t.getStatus()));

        if (allCompleted) {
            // 所有节点执行完成
            SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
            if (processMain != null) {
                processMain.setStatus(DagProcessStatusConstant.STATUS_SUCCESS); // 成功
                processMain.setFinishTime(new Date());
                syDagProcessMainService.updateById(processMain);
                log.info("DAG执行完成: processId={}", processId);
            }
        } else if (hasFailed) {
            markProcessFailed(processId, "部分节点执行失败");
        }
    }

    /**
     * 标记DAG执行失败
     */
    private void markProcessFailed(String processId, String exMessage) {
        SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
        if (processMain != null) {
            processMain.setStatus(DagProcessStatusConstant.STATUS_FAILED); // 失败
            processMain.setFinishTime(new Date());
            processMain.setExMessage(exMessage);
            syDagProcessMainService.updateById(processMain);
            log.error("DAG执行失败: processId={}, exMessage={}", processId, exMessage);
        }
    }
}
