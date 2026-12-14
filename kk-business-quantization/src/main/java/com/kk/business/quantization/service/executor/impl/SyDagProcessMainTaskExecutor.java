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
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.service.IDagProcessService;
import com.kk.business.quantization.service.ISyDagNodeService;
import com.kk.business.quantization.service.ISyDagProcessFlowService;
import com.kk.business.quantization.service.ISyDagProcessMainService;
import com.kk.business.quantization.service.ISyDagProcessTaskService;
import com.kk.business.quantization.service.dag.DagRunParamCalculator;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.utils.DagCommonUtil;
import com.kk.common.utils.BeanUtil;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DAG执行实例执行器
 * 负责把执行实例中第一个可执行节点按分页拆分为DAG实例子任务（sy_dag_process_task），
 * 并为每个子任务生成一条调度任务（collection_task），由调度器统一驱动SyDagProcessTaskExecutor执行。
 * 子任务执行成功由子任务执行器回写节点统计与节点成功状态；子任务执行失败超过重试次数时由子任务执行器把节点置为失败，
 * 本执行器负责拆分下个可执行节点，并统一判定执行实例状态（完成/失败）；
 * 流程推进任务自身执行失败超过最大重试次数时，把执行实例置为失败并记录异常信息（不设置完成时间）。
 */
@Service("SyDagProcessMainTaskExecutor")
@Slf4j
public class SyDagProcessMainTaskExecutor implements ITaskExecutor {

    private static final Logger logger = LogManager.getLogger(SyDagProcessMainTaskExecutor.class);

    @Resource
    private ISyDagProcessMainService syDagProcessMainService;
    @Resource
    private ISyDagProcessFlowService syDagProcessFlowService;
    @Resource
    private ISyDagNodeService syDagNodeService;
    @Resource
    private ISyDagProcessTaskService syDagProcessTaskService;
    @Resource
    private DagRunParamCalculator dagRunParamCalculator;
    @Resource
    private ApplicationContext applicationContext;
    /**
     * 执行实例状态判定（DagProcessServiceImpl依赖本执行器生成调度任务，用@Lazy打破循环依赖）
     */
    @Lazy
    @Resource
    private IDagProcessService dagProcessService;

    /**
     * 调度任务入口，objectId为执行实例编码
     * @param task 调度任务实体
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null || StringUtils.isBlank(task.getObjectId())) {
            return;
        }
        executeProcessMain(task,task.getObjectId());
    }

    /**
     * 流程推进任务执行失败处理
     * 未超过最大重试次数时由调度器按重试时间再次执行；超过最大重试次数时把执行实例置为失败并记录异常信息，
     * 执行失败不设置完成时间（异常信息只记录消息，完整堆栈通过ELK查询）
     * @param task 执行失败的调度任务实体（exMsg已写入异常信息）
     */
    @Override
    public void executeError(CollectionTask task) {
        String logKey = "SyDagProcessMainTaskExecutor;executeError;";
        if (task == null || StringUtils.isBlank(task.getObjectId())) {
            return;
        }
        logKey = logKey + task.getObjectId()+";"+task.getTaskId();

        int runCount = task.getRunCount() == null ? 0 : task.getRunCount();
        if (runCount < SystemConfig.MAX_RUN_COUNT) {
            // 未超过最大重试次数：等待调度器按重试时间再次执行
            LogUtil.error(logger, logKey, "DAG流程推进任务执行失败，等待重试 | runCount={} | exMessage={}",
                    runCount, task.getExMsg());
            return;
        }

        // 超过最大重试次数：执行实例置为失败并记录异常信息，执行失败不设置完成时间
        String exMessage = "流程推进任务执行失败: " + StringUtils.defaultString(task.getExMsg());
        boolean processFailed = syDagProcessMainService.lambdaUpdate()
                .eq(SyDagProcessMain::getProcessId, task.getObjectId())
                .notIn(SyDagProcessMain::getStatus, DagProcessStatusConstant.STATUS_SUCCESS,
                        DagProcessStatusConstant.STATUS_FAILED, DagProcessStatusConstant.STATUS_SUSPENDED)
                .set(SyDagProcessMain::getStatus, DagProcessStatusConstant.STATUS_FAILED)
                .set(SyDagProcessMain::getExMessage, exMessage)
                .update();
        if (processFailed) {
            LogUtil.error(logger, logKey, "DAG流程推进任务超过最大重试次数({})，执行实例标记失败 | exMessage={}",
                    SystemConfig.MAX_RUN_COUNT, exMessage);
        } else {
            LogUtil.info(logger, logKey, "DAG执行实例已结束或已挂起，跳过失败标记 | processId={}", task.getObjectId());
        }
    }

    /**
     * 流程推进：按第一个可执行节点拆分下个流程节点的子任务；
     * 节点已失败时判定执行实例失败，没有可执行节点时判定执行实例完成
     * @param task 触发本次推进的调度任务（流程推进任务）
     * @param processId 执行实例编码
     */
    public void executeProcessMain(CollectionTask task,String processId) {
        String logKey = "executeProcessMain;" + processId;

        // 查询执行实例
        SyDagProcessMain processMain = syDagProcessMainService.getById(processId);
        if (processMain == null) {
            LogUtil.info(logger, logKey, "DAG执行实例不存在");
            return;
        }

        // 已挂起或已结束的实例不再拆分
        if (DagProcessStatusConstant.STATUS_SUSPENDED.equals(processMain.getStatus())
                || DagProcessStatusConstant.STATUS_SUCCESS.equals(processMain.getStatus())
                || DagProcessStatusConstant.STATUS_FAILED.equals(processMain.getStatus())) {
            LogUtil.info(logger, logKey, "DAG执行实例已结束或已挂起，跳过拆分 | status={}", processMain.getStatus());
            return;
        }

        // 查询第一个待执行、执行中或失败待重试的流程节点
        SyDagProcessFlow processFlow = syDagProcessFlowService.selectFirstExecutableByProcessId(processId);
        if (processFlow == null) {
            // 没有可执行节点：由执行器统一判定执行实例是否全部完成
            dagProcessService.checkAndCompleteProcess(processId, logKey);
            LogUtil.info(logger, logKey, "DAG执行实例没有待执行的节点，已判定执行实例状态");
            return;
        }
        // 节点已终止失败（子任务执行器已置节点失败）：统一判定执行实例失败，不再重新拆分该节点
        if (DagProcessStatusConstant.STATUS_FAILED.equals(processFlow.getStatus())) {
            dagProcessService.checkAndCompleteProcess(processId, logKey);
            LogUtil.info(logger, logKey, "DAG节点执行失败且已终止，已判定执行实例状态 | nodeCode={}",
                    processFlow.getNodeCode());
            return;
        }

        // 存在待执行子任务时由子任务继续推进，避免重复拆分子任务
        int preTaskCount = processFlow.getSubTaskPreCount() == null ? 0 : processFlow.getSubTaskPreCount();
        if (preTaskCount > 0) {
            LogUtil.info(logger, logKey, "DAG节点存在待执行子任务，等待子任务执行完成 | nodeCode={} | 待执行子任务数={}",
                    processFlow.getNodeCode(), preTaskCount);
            return;
        }

        String nodeCode = processFlow.getNodeCode();
        logKey = logKey + ";" + nodeCode + ";" + processFlow.getProcessFlowId();

        // 拆分前先抢占节点（仅非执行中的节点可抢占），避免调度轮询与流程推进任务并发重复拆分同一节点
        boolean claimed = syDagProcessFlowService.lambdaUpdate()
                .eq(SyDagProcessFlow::getProcessFlowId, processFlow.getProcessFlowId())
                .ne(SyDagProcessFlow::getStatus, DagProcessStatusConstant.STATUS_RUNNING)
                .set(SyDagProcessFlow::getStatus, DagProcessStatusConstant.STATUS_RUNNING)
                .set(SyDagProcessFlow::getRunTime, new Date())
                .update();
        if (!claimed) {
            LogUtil.info(logger, logKey, "DAG节点已被其他调度触发拆分，跳过本次拆分 | nodeCode={}", nodeCode);
            return;
        }

        try {
            // 查询节点定义信息
            SyDagNode node = syDagNodeService.selectDagNodeByNodeCode(nodeCode);
            if (node == null) {
                throw new RuntimeException("节点不存在: " + nodeCode);
            }

            // 通过beanId从Spring容器获取ITaskExecutor实例
            ITaskExecutor executor = (ITaskExecutor) applicationContext.getBean(node.getBeanId());

            // 运算节点执行参数（处理tradeDate等枚举值并计算总页数）
            DagRunParams params = calculateRunParams(processFlow, nodeCode);

            // 按分页拆分子任务
            List<SyDagProcessTask> processTaskList = buildProcessTasks(processMain, processFlow,
                    executor, params,task);

            syDagProcessTaskService.insertSyDagProcessTaskBatchSomeColumn(processTaskList);

            // 每个子任务生成一条调度任务，统一由SyDagProcessTaskExecutor执行器的generateTask入库
            // （任务编号、创建时间、执行次数由该方法的任务服务统一处理）
            ITaskExecutor processTaskExecutor = (ITaskExecutor) applicationContext
                    .getBean(TaskExecutorCodeEnum.DAG_PROCESS_TASK.getCode());
            for (SyDagProcessTask processTask : processTaskList) {
                processTaskExecutor.generateTask(buildCollectionTask(processTask, node.getMethodName()));
            }

            // 回写流程节点的子任务统计并置为执行中
            Date now = new Date();
            processFlow.setSubTaskCount(processTaskList.size());
            processFlow.setSubTaskPreCount(processTaskList.size());
            processFlow.setSubTaskFinishCount(0);
            processFlow.setRunParam(JsonUtil.getJSONString(params));
            processFlow.setNodeName(processFlow.getNodeName()+ DagCommonUtil.dagNames(params));
            processFlow.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
            processFlow.setRunTime(now);
            processFlow.setExMessage(null);
            syDagProcessFlowService.updateById(processFlow);

            // 执行实例置为执行中
            if(processMain.getRunTime()==null) {
                processMain.setRunTime(now);
            }
            processMain.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
            syDagProcessMainService.updateById(processMain);

            LogUtil.info(logger, logKey, "DAG节点已拆分实例子任务 | subTaskCount={}", processTaskList.size());
            dagProcessService.checkAndCompleteProcess(processId, logKey);

        } catch (Exception e) {
            LogUtil.error(logger, logKey, "DAG节点拆分子任务异常 | nodeCode={} | exMessage={} | exception={}",
                    nodeCode, e.getMessage(), ExceptionUtils.getStackTrace(e));

            // 异常信息带上执行节点编码后抛出（保留cause），调度器直接取message写入实例异常信息
            throw new RuntimeException("节点[" + nodeCode + "]执行失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析并运算流程节点的执行参数
     * @param processFlow 流程节点
     * @param nodeCode 节点编码
     * @return 运算后的执行参数
     */
    private DagRunParams calculateRunParams(SyDagProcessFlow processFlow, String nodeCode) {
        DagRunParams params = (DagRunParams) JsonUtil.parseObject(processFlow.getRunParam(), DagRunParams.class);
        if (params == null) {
            params = new DagRunParams();
        }
        // 总页数缺省或非法时先运算执行参数（与processMain一样，处理tradeDate等枚举值）
        if (params.getTotalPages() == null || params.getTotalPages() <= 0) {
            params = dagRunParamCalculator.calculateRunParams(nodeCode, params);
        }
        if (params.getTotalPages() == null || params.getTotalPages() <= 0) {
            params.setTotalPages(1);
        }
        return params;
    }

    /**
     * 按分页拆分DAG实例子任务
     * 日期天数分页与执行器id分页两个维度组合生成子任务：pageSize>0时按执行器返回的id列表
     * 按pageSize分页，每个id分页再按日期天数分页；ids为空或pageSize非法时只按日期天数分页
     * @param processMain 执行实例
     * @param processFlow 流程节点
     * @param executor 节点执行器
     * @param params 执行参数
     * @return 子任务列表
     */
    private List<SyDagProcessTask> buildProcessTasks(SyDagProcessMain processMain, SyDagProcessFlow processFlow,
                                                      ITaskExecutor executor,
                                                     DagRunParams params,CollectionTask task) {
        // 日期天数分页
        int datePages = params.getTotalPages() == null || params.getTotalPages() <= 0 ? 1 : params.getTotalPages();
        // 执行器id分页结果，不按id拆分时只有一页（元素为null，表示沿用参数原有ids）
        List<List<String>> idPages = buildIdPages(executor, task, params);


        int batchTotal = datePages * idPages.size();
        List<SyDagProcessTask> processTaskList = new ArrayList<>();
        Date now = new Date();
        int batchIndex = 0;
        for (List<String> subIds : idPages) {
            for (int pageIndex = 0; pageIndex < datePages; pageIndex++) {
                // 按分页生成子任务执行参数，由节点执行器格式化后落库
                DagRunParams pageParams = buildPageParams(params, pageIndex);
                if (subIds != null) {
                    pageParams.setIds(subIds);
                }
                DagRunParams executeParams = executor.buildRunParams(pageParams);

                SyDagProcessTask processTask = new SyDagProcessTask();
                processTask.setProcessTaskName(processFlow.getNodeName()+DagCommonUtil.dagNames(executeParams) + "【" + (batchIndex + 1) + "/" + batchTotal + "】");
                processTask.setProcessId(processMain.getProcessId());
                // 记录所属流程节点，子任务列表按该编号关联查询
                processTask.setProcessFlowId(processFlow.getProcessFlowId());
                processTask.setDagId(processMain.getDagId());
                processTask.setNodeCode(processFlow.getNodeCode());
                processTask.setTopNodeCode(processFlow.getNodeCode());
                processTask.setRunParam(JsonUtil.getJSONString(executeParams));
                processTask.setPreRunTime(now);
                processTask.setRunCount(0);
                processTask.setCreateTime(now);
                processTask.setCreateId(DagConstant.DEFAULT_CREATE_ID);
                processTask.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
                processTask.setStatus(DagProcessStatusConstant.STATUS_PENDING);
                processTask.setBatchIndex(batchIndex);
                processTask.setBatchTotal(batchTotal);
                // 执行渠道沿用执行实例（来自DAG主表配置）
                processTask.setChannel(processMain.getChannel());
                processTaskList.add(processTask);
                batchIndex++;
            }
        }
        params.setTotalPages(batchTotal);
        return processTaskList;
    }

    /**
     * 执行器id分页：pageSize>0时取执行器返回的id列表按pageSize分组；
     * ids为空或pageSize非法时返回单页（元素为null，表示不覆盖参数原有ids）
     * @param executor 节点执行器
     * @param task 流程节点
     * @param params 执行参数
     * @return id分页列表
     */
    private List<List<String>> buildIdPages(ITaskExecutor executor, CollectionTask task, DagRunParams params) {
        Integer pageSize = params.getPageSize();
        if (pageSize == null || pageSize <= 0) {
            return Collections.singletonList(null);
        }
        // 执行器按任务参数返回需要拆分的id
        List<String> splitIds = executor.getSplitIds(task);
        if (splitIds == null || splitIds.isEmpty()) {
            return Collections.singletonList(null);
        }
        List<List<String>> idPages = new ArrayList<>();
        for (int fromIndex = 0; fromIndex < splitIds.size(); fromIndex += pageSize) {
            int toIndex = Math.min(fromIndex + pageSize, splitIds.size());
            idPages.add(new ArrayList<>(splitIds.subList(fromIndex, toIndex)));
        }
        return idPages;
    }

    /**
     * 为单个子任务生成调度任务（只构建不入库，创建时间、执行次数与任务编号由generateTask统一处理）
     * @param processTask 实例子任务
     * @param invokeMethod 节点执行器方法名（来自节点定义，子任务表不冗余执行器字段）
     * @return 调度任务实体
     */
    private CollectionTask buildCollectionTask(SyDagProcessTask processTask, String invokeMethod) {
        CollectionTask collectionTask = new CollectionTask();
        collectionTask.setName(processTask.getProcessTaskName());
        collectionTask.setObjectId(processTask.getProcessTaskId());
        collectionTask.setInvokeCode(TaskExecutorCodeEnum.DAG_PROCESS_TASK.getCode());
        collectionTask.setInvokeMethod(invokeMethod);
        collectionTask.setInvokeParams(processTask.getRunParam());
        collectionTask.setPreRunTime(processTask.getPreRunTime());
        // 调度任务渠道与实例子任务保持一致（来自DAG主表配置）
        collectionTask.setChannel(processTask.getChannel());
        collectionTask.setCreateId(DagConstant.DEFAULT_CREATE_ID);
        collectionTask.setCreateName(DagConstant.DEFAULT_CREATE_NAME);
        return collectionTask;
    }

    /**
     * 按日期天数生成指定页的执行参数：未指定tradeDate时按pageIndex取日期区间中的一天
     * @param params 原始参数
     * @param pageIndex 当前页索引（从0开始）
     * @return 本页执行参数
     */
    private DagRunParams buildPageParams(DagRunParams params, int pageIndex) {
        DagRunParams executeParams = new DagRunParams();
        //BeanUtil.copyProperties(params, executeParams);
        executeParams.setPageIndex(pageIndex);

       if (StringUtils.isBlank(params.getTradeDate())
                && StringUtils.isNotBlank(params.getStartDate())
                && StringUtils.isNotBlank(params.getEndDate())) {
            Date startDate = parseRunParamDate(params.getStartDate());
            Date endDate = parseRunParamDate(params.getEndDate());
            if (startDate == null || endDate == null || pageIndex < 0) {
                return executeParams;
            }
            Date targetDate = DateUtil.addDate(startDate, Calendar.DAY_OF_MONTH, pageIndex);
            if (targetDate.after(endDate)) {
                return executeParams;
            }

            String pattern = params.getStartDate().contains("-")
                    ? DateUtil.PATTERN_STANDARD10H : DateUtil.PATTERN_STANDARD08W;
            executeParams.setTradeDate(DateUtil.date2String(targetDate, pattern));
        }else {
           executeParams.setTradeDate(params.getTradeDate());
       }
        return executeParams;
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
}
