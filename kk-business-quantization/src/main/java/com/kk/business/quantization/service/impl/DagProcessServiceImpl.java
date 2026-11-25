package com.kk.business.quantization.service.impl;

import com.kk.business.quantization.constant.DagConstant;
import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.constant.SerialNoType;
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
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.utils.SerialNoUtil;
import com.kk.common.utils.BeanUtil;
import com.kk.common.utils.DagRetryIntervalUtil;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.ApplicationContext;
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
    private ApplicationContext applicationContext;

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
                //log.warn("节点不存在: nodeCode={}", nodeCode);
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
            // runParam 通过运算得出（与processMain一样，处理tradeDate等枚举值）
            String calculatedRunParam = dagRunParamCalculator.calculateRunParams(flow.getNodeCode(), flow.getRunParams());
            processFlow.setRunParam(calculatedRunParam);
            processFlow.setPreRunTime(now);
            processFlow.setCreateTime(now);
            processFlow.setCreateId(DagConstant.DEFAULT_CREATE_ID);
            processFlow.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
            syDagProcessFlowService.insertSyDagProcessFlow(processFlow);
        }
    }

    @Override
    public void executeProcessMain(String processId) {
        String logKey = "executeProcessMain;" + processId;
        
        // 查询执行实例
        SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
        if (processMain == null) {
            LogUtil.info(logger, logKey, "DAG执行实例不存在");
            return;
        }

        // 检查是否已挂起
        if (DagProcessStatusConstant.STATUS_SUSPENDED.equals(processMain.getStatus())) {
            LogUtil.info(logger, logKey, "DAG执行实例已挂起，跳过执行");
            return;
        }

        // 查询第一个待执行、执行中或失败待重试的流程节点，避免跳过失败节点
        // RUNNING状态表示上次执行到一半（分页场景），需要继续执行
        SyDagProcessFlow processFlow = syDagProcessFlowService.selectFirstExecutableByProcessId(processId);
        if (processFlow == null) {
            LogUtil.info(logger, logKey, "DAG执行实例没有待执行的节点");
            return;
        }

        String nodeCode = processFlow.getNodeCode();
        logKey = logKey + ";" + nodeCode + ";" + processFlow.getProcessFlowId();
        
        try {
            // 统一在方法最后更新processFlow，这里先设置初始状态
            Date now = new Date();
            if (!DagProcessStatusConstant.STATUS_RUNNING.equals(processFlow.getStatus())) {
                processFlow.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
                processFlow.setRunTime(now);
            }

            // 更新执行实例状态为执行中
            processMain.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
            syDagProcessMainService.updateById(processMain);

            LogUtil.info(logger, logKey, "开始执行DAG节点");
            
            // 查询节点定义信息
            SyDagNode node = syDagNodeService.selectDagNodeByNodeCode(nodeCode);
            if (node == null) {
                throw new RuntimeException("节点不存在: " + nodeCode);
            }
            
            // 使用processFlow中的执行参数
            String runParam = processFlow.getRunParam();
            
            // 通过beanId从Spring容器获取ITaskExecutor实例
            ITaskExecutor executor = (ITaskExecutor) applicationContext.getBean(node.getBeanId());
            
            // 解析DAG执行参数
            DagRunParams params = (DagRunParams) JsonUtil.parseObject(runParam, DagRunParams.class);
            if (params == null) {
                params = new DagRunParams();
            }
            
            // 总页数缺省或非法时按1页处理，统一走分页执行路径
            Integer totalPages = params.getTotalPages() == null || params.getTotalPages() <= 0
                    ? 1 : params.getTotalPages();
            params.setTotalPages(totalPages);
            Integer currentPageIndex = params.getPageIndex() == null ? 0 : params.getPageIndex();
            
            // 格式化可能修改原对象，使用BeanUtil复制执行参数，避免影响processFlow后续页数推进
            DagRunParams executeParams = new DagRunParams();
            BeanUtil.copyProperties(params, executeParams);
            executeParams.setPageIndex(currentPageIndex);
            assignExecuteParams(params, executeParams, totalPages, currentPageIndex);

            DagRunParams resultParams = executor.buildRunParams(executeParams);
            String resultParamsJson = JsonUtil.getJSONString(resultParams);
            LogUtil.info(logger, logKey, "DAG节点开始执行 | totalPages={} | currentPageIndex={} | formattedParams={}",
                    totalPages, currentPageIndex, resultParamsJson);
            executor.executeTask(resultParamsJson);
            
            LogUtil.info(logger, logKey, "DAG节点当前页执行完成 | pageIndex={}/{}", 
                    currentPageIndex + 1, totalPages);
            
            // 判断是否是最后一页
            if (params.getPageIndex() >= totalPages) {
                // 最后一页执行完成，标记为SUCCESS
                LogUtil.info(logger, logKey, "DAG节点所有分页执行完成 | totalPages={}", totalPages);
                processFlow.setStatus(DagProcessStatusConstant.STATUS_SUCCESS);
                processFlow.setFinishTime(now);
                processFlow.setExMessage(null);
            } else {
                // 不是最后一页，更新pageIndex并保存回processFlow，等待下次触发
                processFlow.setRunParam(JsonUtil.getJSONString(params));

                // 保持RUNNING状态，不修改status
                processFlow.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
                LogUtil.info(logger, logKey, "DAG节点还有剩余页数，已更新pageIndex，等待下次触发 | nextPageIndex={}",
                        currentPageIndex + 1);
            }

            // 统一在方法最后更新processFlow（只执行一次update）
            syDagProcessFlowService.updateById(processFlow);

            // 如果状态是SUCCESS，检查是否所有流程节点都已完成
            if (DagProcessStatusConstant.STATUS_SUCCESS.equals(processFlow.getStatus())) {
                checkAndCompleteProcess(processFlow.getProcessId(), logKey);
            }

        } catch (Exception e) {
            LogUtil.error(logger, logKey, "DAG节点执行异常 | nodeCode={} | exMessage={} | exception={}",
                    nodeCode, e.getMessage(), ExceptionUtils.getStackTrace(e));

            // 异常信息带上执行节点编码后抛出（保留cause），调度器直接取message写入实例异常信息
            throw e;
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
        String logKey = "handleNodeSuccess;" + processTaskId;
        checkAndCompleteProcess(task.getProcessId(), logKey);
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
        // 任务异常不设置完成时间，因为任务没有真正完成
        // 只记录异常消息和关键字，完整堆栈通过ELK查询
        String exMessage = buildExMessage(e);
        task.setExMessage(exMessage);
        task.setRetryCount(retryCount);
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
    private void checkAndCompleteProcess(String processId, String logKey) {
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
     * 按分页规则给执行参数赋值：优先切分ids，否则按pageIndex取日期区间中的一天
     * @param params 原始参数
     * @param executeParams 本次执行参数
     * @param totalPages 总页数
     * @param pageIndex 当前页索引（从0开始）
     */
    private void assignExecuteParams(DagRunParams params, DagRunParams executeParams, int totalPages, int pageIndex) {
        params.setPageIndex(pageIndex+1);
        List<String> ids = params.getIds() == null ? Collections.emptyList() : params.getIds().stream()
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
        if (!ids.isEmpty() && totalPages > 0) {
            Integer pageSize = params.getPageSize();
            if (pageSize == null || pageSize <= 0 || pageIndex < 0) {
                params.setPageIndex(totalPages);
                return;
            }
            long fromIndex = (long) pageIndex * pageSize;
            if (fromIndex >= ids.size()) {
                params.setPageIndex(totalPages);
                return;
            }
            int toIndex = (int) Math.min(ids.size(), fromIndex + pageSize);
            executeParams.setIds(new ArrayList<>(ids.subList((int) fromIndex, toIndex)));

        }
        else if (StringUtils.isBlank(params.getTradeDate())
                && StringUtils.isNotBlank(params.getStartDate())
                && StringUtils.isNotBlank(params.getEndDate())) {
            Date startDate = parseRunParamDate(params.getStartDate());
            Date endDate = parseRunParamDate(params.getEndDate());
            if (startDate == null || endDate == null || pageIndex < 0) {
                params.setPageIndex(totalPages);
                return;
            }
            Date targetDate = DateUtil.addDate(startDate, Calendar.DAY_OF_MONTH, pageIndex);
            if (targetDate.after(endDate)) {
                params.setPageIndex(totalPages);
                return;
            }

            String pattern = params.getStartDate().contains("-")
                    ? DateUtil.PATTERN_STANDARD10H : DateUtil.PATTERN_STANDARD08W;
            executeParams.setTradeDate(DateUtil.date2String(targetDate, pattern));
        }


    }

    /**
     * 解析执行参数日期，兼容yyyy-MM-dd与yyyyMMdd
     * @return 解析后的日期，空值或格式不合法返回null
     */
    private Date parseRunParamDate(String dateText) {
        if (StringUtils.isBlank(dateText)) {
            return null;
        }
        String value = dateText.trim();
        String pattern = value.contains("-") ? DateUtil.PATTERN_STANDARD10H : DateUtil.PATTERN_STANDARD08W;
        if (!DateUtil.isValidDate(value, pattern)) {
            return null;
        }
        Date date = DateUtil.string2Date(value, pattern);
        return DateUtil.date2String(date, pattern).equals(value) ? date : null;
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
