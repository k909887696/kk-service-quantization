package com.kk.business.quantization.service.impl;

import com.kk.business.quantization.config.SystemConfig;
import com.kk.business.quantization.constant.DagConstant;
import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.constant.SerialNoType;
import com.kk.business.quantization.constant.TaskExecutorCodeEnum;
import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.dto.DagRunParams;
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
import com.kk.business.quantization.service.executor.impl.SyDagProcessMainTaskExecutor;
import com.kk.business.quantization.utils.DagCommonUtil;
import com.kk.business.quantization.utils.SerialNoUtil;
import com.kk.common.utils.CronUtil;
import com.kk.common.utils.DagRetryIntervalUtil;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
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

    private static final Logger logger = LogManager.getLogger(DagProcessServiceImpl.class);

    /**
     * 实例异常信息的执行节点编码前缀，执行层抛出与失败处理记录共用同一格式
     */
    private static final String NODE_EX_MESSAGE_PREFIX = "节点[";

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
    @Resource
    private SyDagProcessMainTaskExecutor syDagProcessMainTaskExecutor;



    // TODO: DagDependencyGraph待实现

    @Override
    public SyDagProcessMain executeDagMain(String dagId) {
        // 1. 查询DAG主表
        SyDagMain dagMain = syDagMainService.getById(dagId);
        if (dagMain == null) {
            throw new RuntimeException("DAG主表不存在: " + dagId);
        }

        // 2. 创建执行实例
        SyDagProcessMain processMain = new SyDagProcessMain();
        String processId = SerialNoUtil.getSingleNextId(SerialNoType.DAG_PROCESS_MAIN, "yyyyMM");
        processMain.setProcessId(processId);
        Date baseRunTime = dagMain.getPreRunTime() == null ? new Date() : dagMain.getPreRunTime();
        processMain.setDagId(dagId);
        processMain.setStatus(DagProcessStatusConstant.STATUS_PENDING); // 待执行
        // runParams 通过运算得出（处理tradeDate等枚举值），运算结果为空时保留主表原值
        DagRunParams runParams = dagRunParamCalculator.calculateRunParams(dagMain);
        runParams.setBaseTime(DateUtil.date2String(baseRunTime, DateUtil.PATTERN_STANDARD10H));
        processMain.setProcessName(dagMain.getDagName()+ DagCommonUtil.dagNames(runParams));
        processMain.setRunParams(runParams == null ? dagMain.getRunParams() : JsonUtil.getJSONString(runParams));
        processMain.setPreRunTime(new Date());
        processMain.setRunCount(0);
        processMain.setCreateTime(new Date());
        processMain.setCreateId(DagConstant.DEFAULT_CREATE_ID);
        processMain.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
        // 执行渠道沿用DAG主表配置，向下传递到实例子任务及其调度任务
        processMain.setChannel(dagMain.getChannel());
        syDagProcessMainService.insertSyDagProcessMain(processMain);

        // 3. 查询DAG流程
        List<SyDagFlow> flowList = syDagFlowService.selectDagFlowListByDagId(dagId);

        // 4. 生成实例流程记录（只创建flow，不创建task）
        if (!flowList.isEmpty()) {
            // 主表配置的原始执行参数，作为实例流程节点的参数缺省值

            generateFlowRecords(processMain, flowList, runParams);
        }
        // 5. 创建执行实例任务
        CollectionTask collectionTask = new CollectionTask();
        collectionTask.setName(processMain.getProcessName());
        collectionTask.setObjectId(processId);
        collectionTask.setInvokeCode(TaskExecutorCodeEnum.DAG_PROCESS_MAIN.getCode());
        collectionTask.setChannel(processMain.getChannel());
        collectionTask.setPreRunTime(new Date());
        collectionTask.setCreateTime(new Date());
        collectionTask.setCreateId(DagConstant.DEFAULT_CREATE_ID);
        collectionTask.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
        syDagProcessMainTaskExecutor.generateTask(collectionTask);

        // 6. 执行成功后计算主表下次执行时间：以主表预执行时间为基准按cron计算，无cron时按重试间隔顺延，并清零执行次数
        Date nextBaseTime = resolveNextRunBaseTime(baseRunTime);
        Date nextRunTime = calculateNextRunTime(dagMain.getRunCron(), nextBaseTime);
        if (nextRunTime == null) {
            nextRunTime = DateUtil.addDate(nextBaseTime, Calendar.SECOND, SystemConfig.DAG_RETRY_DELAY_SECONDS);
        }
        syDagMainService.updateExMsgAndPreRunTime(dagId, null, nextRunTime, 0);

        log.info("DAG执行实例创建完成: processId={}, dagId={}, nextRunTime={}", processId, dagId, nextRunTime);
        return processMain;
    }

    /**
     * 计算下次执行时间的基准时间：取主表预执行时间，
     * 停服或长期未调度后预执行时间已过期，若仍以它为基准，
     * 调度器每次扫描都会命中并连续补跑
     * @param preRunTime 主表预执行时间
     * @return 基准时间
     */
    private Date resolveNextRunBaseTime(Date preRunTime) {
        Date now = new Date();
        return preRunTime == null || preRunTime.after(now) ? now : preRunTime;
    }

    /**
     * 根据cron表达式计算下次执行时间
     * @param runCron cron表达式
     * @param baseTime 计算基准时间（为空时取当前时间）
     * @return 下次执行时间，cron为空或非法时返回null
     */
    private Date calculateNextRunTime(String runCron, Date baseTime) {
        if (StringUtils.isBlank(runCron)) {
            return null;
        }
        Date base = baseTime == null ? new Date() : baseTime;
        Date nextRunTime = CronUtil.getNextExecutionDate(runCron, base);
        if (nextRunTime == null) {
            log.warn("cron表达式非法，按重试间隔顺延: runCron={}, baseTime={}", runCron, base);
        }
        return nextRunTime;
    }

    /**
     * 生成实例流程记录（只创建flow，不创建task）
     * @param processMain 执行实例
     * @param flowList DAG流程配置
     * @param runParams 本次执行运算后的参数（取基准时间）
     * @param mainConfigParams 主表配置的执行参数（作为节点参数缺省值）
     */
    private void generateFlowRecords(SyDagProcessMain processMain, List<SyDagFlow> flowList,
                                     DagRunParams runParams) {
        String dagId = processMain.getDagId();
        String processId = processMain.getProcessId();
        Date now = new Date();

        // 为每个节点生成流程记录
        for (SyDagFlow flow : flowList) {
            String nodeCode = flow.getNodeCode();
            SyDagNode node = syDagNodeService.selectDagNodeByNodeCode(nodeCode);
            if (node == null) {
                //log.warn("节点不存在: nodeCode={}", nodeCode);
                continue;
            }
            DagRunParams nodeRunParams = (DagRunParams)JsonUtil.parseObject(flow.getRunParams(), DagRunParams.class);
            if (nodeRunParams == null) {
                nodeRunParams = new DagRunParams();
            }
            // 流程节点未配置的字段沿用DAG主表参数，节点显式配置的字段优先
            nodeRunParams = dagRunParamCalculator.fillMissingRunParams(nodeRunParams, runParams);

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

            processFlow.setRunParam(JsonUtil.getJSONString(nodeRunParams));
            processFlow.setPreRunTime(now);
            processFlow.setCreateTime(now);
            processFlow.setCreateId(DagConstant.DEFAULT_CREATE_ID);
            processFlow.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
            syDagProcessFlowService.insertSyDagProcessFlow(processFlow);
        }
    }

    @Override
    public void executeProcessMain(String processId) {
        // 编排逻辑已改造为标准执行器，Service层委托调用，事务仍由API层控制
        //syDagProcessMainTaskExecutor.executeProcessMain(processId);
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
        String logKey = "handleNodeSuccess;" + processTaskId;
        checkAndCompleteProcess(task.getProcessId(), logKey);
    }

    @Override
    public void handleNodeFailure(String processTaskId, Exception e) {
        SyDagProcessTask task = syDagProcessTaskService.getById(processTaskId);
        if (task == null) {
            return;
        }

        // TODO: 重试策略待实现（dagRetryStrategy未定义），目前直接标记为失败
        // 超过最大重试次数，标记为失败
        task.setStatus(DagProcessStatusConstant.STATUS_FAILED); // 失败
        // 任务异常不设置完成时间，因为任务没有真正完成
        // 只记录异常消息和关键字，完整堆栈通过ELK查询
        String exMessage = buildExMessage(e);
        task.setExMessage(exMessage);
        syDagProcessTaskService.updateById(task);

        // 记录历史
        recordTaskHistory(task);

        // 标记整个DAG失败
        String logKey = "handleNodeFailure;" + processTaskId;
        markProcessFailed(task.getProcessId(), buildExMessage(e, task.getNodeCode()), logKey);

        LogUtil.error(logger, logKey, "DAG节点执行失败 | nodeCode={} | exMessage={}",
                task.getNodeCode(), e.getMessage());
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
            history.setProcessFlowId(task.getProcessFlowId());
            history.setDagId(task.getDagId());
            history.setNodeCode(task.getNodeCode());
            history.setTopNodeCode(task.getTopNodeCode());
            history.setRunParam(task.getRunParam());
            history.setPreRunTime(task.getPreRunTime());
            history.setRunCount(task.getRunCount());
            history.setCreateTime(task.getCreateTime());
            history.setCreateId(task.getCreateId());
            history.setCreateName(task.getCreateName());
            history.setFinishTime(task.getFinishTime());
            history.setExMessage(task.getExMessage());
            history.setChannel(task.getChannel());
            history.setBatchIndex(task.getBatchIndex());
            history.setBatchTotal(task.getBatchTotal());
            syDagProcessTaskHisService.save(history);
        } catch (Exception e) {
            log.error("记录DAG任务历史异常", e);
        }
    }

    /**
     * 检查并标记DAG执行完成
     */
    @Override
    public void checkAndCompleteProcess(String processId, String logKey) {
        // 查询所有流程节点
        List<SyDagProcessFlow> allFlows = syDagProcessFlowService.selectByProcessId(processId);
        if (allFlows == null || allFlows.isEmpty()) {
            return;
        }

        // 检查是否所有流程节点都已完成
        boolean allCompleted = allFlows.stream()
                .allMatch(f -> DagProcessStatusConstant.STATUS_SUCCESS.equals(f.getStatus()));
        boolean hasFailed = allFlows.stream()
                .anyMatch(f -> DagProcessStatusConstant.STATUS_FAILED.equals(f.getStatus()));

        if (allCompleted) {
            // 所有节点执行完成
            SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
            if (processMain != null) {
                processMain.setStatus(DagProcessStatusConstant.STATUS_SUCCESS);
                processMain.setFinishTime(new Date());
                syDagProcessMainService.updateById(processMain);
                LogUtil.info(logger, logKey, "DAG执行完成");
            }
        } else if (hasFailed) {
            // 失败信息带上失败节点编码，便于在实例上直接定位到具体节点
            String failedNodeCodes = allFlows.stream()
                    .filter(f -> DagProcessStatusConstant.STATUS_FAILED.equals(f.getStatus()))
                    .map(SyDagProcessFlow::getNodeCode)
                    .filter(StringUtils::isNotBlank)
                    .distinct()
                    .collect(Collectors.joining(","));
            markProcessFailed(processId, StringUtils.isBlank(failedNodeCodes)
                    ? "部分节点执行失败" : NODE_EX_MESSAGE_PREFIX + failedNodeCodes + "]执行失败", logKey);
        }
    }

    /**
     * 标记DAG执行失败
     */
    private void markProcessFailed(String processId, String exMessage, String logKey) {
        SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
        if (processMain != null) {
            processMain.setStatus(DagProcessStatusConstant.STATUS_FAILED);
            // DAG执行失败不设置完成时间，因为执行没有真正完成
            processMain.setExMessage(exMessage);
            syDagProcessMainService.updateById(processMain);
            LogUtil.error(logger, logKey, "DAG执行失败 | exMessage={}", exMessage);
        }
    }

    @Override
    public SyDagProcessMain getProcessMainById(String processId) {
        return syDagProcessMainService.getById(processId);
    }

    @Override
    public void updateProcessMain(SyDagProcessMain processMain) {
        syDagProcessMainService.updateById(processMain);
    }

    @Override
    public void handleProcessFailureWithoutTransaction(String processId, Exception e) {
        String logKey = "handleProcessFailure;" + processId;
        // 执行层抛出的包装异常已带节点编码前缀，取原始异常记录，避免节点信息与cause重复
        if (e.getMessage() != null && e.getMessage().startsWith(NODE_EX_MESSAGE_PREFIX)
                && e.getCause() instanceof Exception cause) {
            e = cause;
        }
        try {
            SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
            if (processMain == null) {
                LogUtil.info(logger, logKey, "DAG执行实例不存在");
                return;
            }

            // 执行事务已回滚；当前第一个可执行流程即本次执行的节点，按其保存失败记录
            SyDagProcessFlow executingFlow = syDagProcessFlowService.selectFirstExecutableByProcessId(processId);
            String nodeCode = executingFlow == null ? null : executingFlow.getNodeCode();
            if (executingFlow != null) {
                handleProcessFlowFailure(executingFlow.getProcessFlowId(), e, logKey);
            }

            // 失败次数+1
            int failCount = (processMain.getRunCount() == null ? 0 : processMain.getRunCount()) + 1;
            processMain.setRunCount(failCount);

            // 只记录异常消息和关键字（含执行节点编码），完整堆栈通过ELK查询
            String exMessage = buildExMessage(e, nodeCode);
            processMain.setExMessage(exMessage);
            processMain.setRunTime(new Date());

            LogUtil.info(logger, logKey, "DAG执行实例执行失败 | nodeCode={} | failCount={} | exMessage={}",
                    nodeCode, failCount, e.getMessage());

            // 检查是否超过最大重试次数
            if (DagRetryIntervalUtil.isExceedMaxRetry(failCount)) {
                // 超过最大重试次数，挂起任务
                processMain.setStatus(DagProcessStatusConstant.STATUS_SUSPENDED);
                processMain.setFinishTime(new Date());
                LogUtil.info(logger, logKey, "DAG执行实例超过最大重试次数({})，已挂起",
                        DagRetryIntervalUtil.getMaxRetryCount());
            } else {
                // 未超过最大重试次数，计算下次执行时间
                Date nextRunTime = DagRetryIntervalUtil.calculateNextRunTime(failCount);
                processMain.setPreRunTime(nextRunTime);
                processMain.setStatus(DagProcessStatusConstant.STATUS_PENDING);

                String intervalDesc = DagRetryIntervalUtil.getIntervalDescription(failCount);
                LogUtil.info(logger, logKey, "DAG执行实例将在{}后重试 | failCount={} | nextRunTime={}",
                        intervalDesc, failCount, nextRunTime);
            }

            // 更新执行实例
            syDagProcessMainService.updateById(processMain);

        } catch (Exception ex) {
            LogUtil.error(logger, logKey, "处理DAG执行实例失败异常 | exMessage={} | exception={}",
                    ex.getMessage(), ExceptionUtils.getStackTrace(ex));
            // 失败记录写入异常也必须抛出，避免流程状态与实例重试信息只提交一部分
            throw ex;
        }
    }

    /**
     * 处理流程节点执行成功
     */
    private void handleProcessFlowSuccess(String processFlowId, Object result, String logKey) {
        SyDagProcessFlow processFlow = syDagProcessFlowService.getById(processFlowId);
        if (processFlow == null) {
            return;
        }

        // 更新流程状态为成功
        processFlow.setStatus(DagProcessStatusConstant.STATUS_SUCCESS);
        processFlow.setFinishTime(new Date());
        processFlow.setExMessage(null);
        syDagProcessFlowService.updateById(processFlow);

        LogUtil.info(logger, logKey, "DAG流程节点执行成功 | nodeCode={}", processFlow.getNodeCode());

        // 检查是否所有流程节点都已完成
        checkAndCompleteProcess(processFlow.getProcessId(), logKey);
    }

    /**
     * 在执行事务回滚后的失败处理事务中保存流程节点失败信息
     */
    private void handleProcessFlowFailure(String processFlowId, Exception e, String logKey) {
        SyDagProcessFlow processFlow = syDagProcessFlowService.getById(processFlowId);
        if (processFlow == null) {
            return;
        }

        // 更新流程状态为失败
        processFlow.setStatus(DagProcessStatusConstant.STATUS_FAILED);
        // 流程节点异常不设置完成时间，因为节点没有真正完成
        // 只记录异常消息和关键字，完整堆栈通过ELK查询
        String exMessage = buildExMessage(e);
        processFlow.setExMessage(exMessage);
        syDagProcessFlowService.updateById(processFlow);

        LogUtil.error(logger, logKey, "DAG流程节点执行失败 | nodeCode={} | exMessage={}",
                processFlow.getNodeCode(), e.getMessage());
    }

    /**
     * 构建异常信息（只记录关键字，不记录完整堆栈）
     * @param e 异常
     * @return 格式化的异常信息
     */
    private String buildExMessage(Exception e) {
        if (e == null) {
            return null;
        }
        // 异常类名 + 异常消息
        StringBuilder sb = new StringBuilder();
        sb.append(e.getClass().getSimpleName());
        if (StringUtils.isNotBlank(e.getMessage())) {
            sb.append(": ").append(e.getMessage());
        }
        // 如果有cause，也记录cause的关键信息
        Throwable cause = e.getCause();
        if (cause != null) {
            sb.append(" | Caused by: ").append(cause.getClass().getSimpleName());
            if (StringUtils.isNotBlank(cause.getMessage())) {
                sb.append(": ").append(cause.getMessage());
            }
        }
        return sb.toString();
    }

    /**
     * 构建带执行节点编码的异常信息，用于DAG执行实例（一个实例包含多个节点）定位失败节点
     * @param e 异常
     * @param nodeCode 执行节点编码，为空时不拼前缀
     * @return 格式化的异常信息
     */
    private String buildExMessage(Exception e, String nodeCode) {
        return formatNodeExMessage(nodeCode, buildExMessage(e));
    }

    /**
     * 异常信息拼接执行节点编码前缀，便于多节点DAG在实例上定位失败节点
     * @param nodeCode 执行节点编码，为空时保持原文
     * @param message 原始异常信息
     * @return 带节点编码的异常信息
     */
    private static String formatNodeExMessage(String nodeCode, String message) {
        if (StringUtils.isBlank(nodeCode)) {
            return message;
        }
        return NODE_EX_MESSAGE_PREFIX + nodeCode + "]执行失败: " + message;
    }
}
