package com.kk.executor.quantization.service.schedule;

import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.constant.DagStatusConstant;
import com.kk.business.quantization.constant.DingdingSettingEnum;
import com.kk.business.quantization.config.SystemConfig;
import com.kk.business.quantization.model.vobase.req.SyDagMainListReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainStatusReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagMainListResVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowListResVo;
import com.kk.business.quantization.serviceapi.DagProcessServiceApi;
import com.kk.business.quantization.serviceapi.DingdingSettingServiceApi;
import com.kk.business.quantization.serviceapi.SyDagMainServiceApi;
import com.kk.business.quantization.serviceapi.SyDagProcessFlowServiceApi;
import com.kk.business.quantization.serviceapi.SyDagProcessMainServiceApi;
import com.kk.common.base.model.PageResult;
import com.kk.common.trace.TraceData;
import com.kk.common.utils.CronUtil;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.LogUtil;
import com.kk.common.utils.RetryTimeUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * DAG执行调度器
 * 负责扫描待执行的DAG主表，创建执行实例并启动执行
 * 调用链：DagExecutorSchedule -> DagProcessServiceApi -> IDagProcessService
 * <p>
 * 调度策略：由XXL-JOB每分钟触发一次，每次处理一页（100条）
 * 查询条件：status=启用、pre_run_time <= 当前时间、run_count <= SystemConfig.MAX_DAG_RUN_COUNT
 * 重试机制：DAG主表异常后按SystemConfig.DAG_RETRY_DELAY_SECONDS（10秒）重试；执行实例按错误次数使用RetryTimeUtil计算秒级间隔
 * 失败上限：DAG主表失败累计到SystemConfig.MAX_DAG_RUN_COUNT（20次）时挂起（状态置禁用）并发送钉钉消息通知
 * 成功机制：执行成功后根据cron表达式计算下次执行时间（无cron时默认重试间隔后），并清零执行次数
 */
@Slf4j
@Component
public class DagExecutorSchedule {

    private static final Logger logger = LogManager.getLogger(DagExecutorSchedule.class);
    private static final String LOG_KEY = "DagExecutorSchedule";

    @Resource
    private SyDagMainServiceApi syDagMainServiceApi;
    @Resource
    private DagProcessServiceApi dagProcessServiceApi;
    @Resource
    private SyDagProcessMainServiceApi syDagProcessMainServiceApi;
    @Resource
    private SyDagProcessFlowServiceApi syDagProcessFlowServiceApi;
    @Resource
    private DingdingSettingServiceApi dingdingSettingServiceApi;

    /**
     * 调度入口：扫描待执行的DAG
     * 由XXL-JOB每分钟触发一次，每次处理一页数据
     */
    public void scheduleDagMain() {
        String logKey = "scheduleDagMain;";
        LogUtil.logInfoXxlAnd4j(logger, logKey, "DAG执行调度开始扫描");

        try {
            // 查询待执行的DAG（通过ServiceApi调用），每次只处理一页
            List<SyDagMainListResVo> dagList = selectPendingDagMainPage();
            if (dagList == null || dagList.isEmpty()) {
                LogUtil.logInfoXxlAnd4j(logger, logKey, "没有待执行的DAG");
                return;
            }

            LogUtil.logInfoXxlAnd4j(logger, logKey, "{}|{}", "待执行任务数量", dagList.size());

            for (SyDagMainListResVo dag : dagList) {
                String dagLogKey = logKey + ";" + dag.getDagId();
                try {
                    LogUtil.logInfoXxlAnd4j(logger, dagLogKey, "{}|{}|{}",
                            "发现待执行DAG", dag.getDagId(), dag.getDagName());

                    // 调用API层executeDagMain方法创建执行实例及实例流程记录
                    dagProcessServiceApi.executeDagMain(dag.getDagId());

                    // 执行成功，根据cron表达式计算下次执行时间（无cron时默认重试间隔后），并清零执行次数
                    Date nextRunTime = calculateNextRunTime(dag.getRunCron());
                    if (nextRunTime == null) {
                        nextRunTime = DateUtil.addDate(new Date(), Calendar.SECOND, SystemConfig.DAG_RETRY_DELAY_SECONDS);
                    }
                    syDagMainServiceApi.updateExMsgAndPreRunTime(dag.getDagId(), null, nextRunTime, 0);

                } catch (Exception e) {
                    LogUtil.logErrorXxlAnd4j(logger, dagLogKey, "{}|{}",
                            "DAG执行调度扫描异常:|"+e.getMessage()+"|"+ ExceptionUtils.getStackTrace(e), dag.getDagId());

                    // API执行事务已回滚，在外层累加执行次数后独立更新异常信息、重试时间和次数
                    int runCount = (dag.getRunCount() == null ? 0 : dag.getRunCount()) + 1;
                    Date nextRetryTime = DateUtil.addDate(new Date(), Calendar.SECOND, SystemConfig.DAG_RETRY_DELAY_SECONDS);
                    syDagMainServiceApi.updateExMsgAndPreRunTime(dag.getDagId(), e.getMessage(), nextRetryTime, runCount);

                    // 失败累计到上限时挂起DAG（状态置禁用，不再被扫描），并发送钉钉消息通知
                    if (runCount > SystemConfig.MAX_DAG_RUN_COUNT) {

                        dingdingSettingServiceApi.sendDingdingText(DingdingSettingEnum.DAG_EXCUTOR.getSettingId(),
                                "【scheduleDagMain】:【" + dag.getDagId() + "】" + e.getMessage(), null, null, false);
                    }

                }
            }
        } catch (Exception e) {
            LogUtil.logErrorXxlAnd4j(logger, logKey, "DAG执行调度扫描异常:|"+e.getMessage()+"|"+ ExceptionUtils.getStackTrace(e));
            //log.error("DAG执行调度扫描异常", e);
        }

        LogUtil.logInfoXxlAnd4j(logger, logKey, "DAG执行调度扫描完成");
    }

    /**
     * 根据cron表达式计算下次执行时间
     * @param runCron cron表达式
     * @return 下次执行时间
     */
    private Date calculateNextRunTime(String runCron) {
        if (StringUtils.isBlank(runCron)) {
            return null;
        }
        return CronUtil.getNextExecutionDate(runCron);
    }

    /**
     * 查询一页待执行的DAG主表（status=启用、pre_run_time <= 当前时间、run_count <= SystemConfig.MAX_DAG_RUN_COUNT）
     * @return DAG主表列表
     */
    private List<SyDagMainListResVo> selectPendingDagMainPage() {
        SyDagMainListReqVo reqVo = new SyDagMainListReqVo();
        reqVo.setPageIndex(1);
        reqVo.setPageSize(100);
        reqVo.setStatus(DagStatusConstant.ENABLED);
        reqVo.setRunCountMax(SystemConfig.MAX_DAG_RUN_COUNT);
        // 只查询预执行时间已到达的DAG
        reqVo.setPreRunTimeEnd(DateUtil.date2String(new Date(), DateUtil.PATTERN_STANDARD19H));

        PageResult<SyDagMainListResVo> pageResult = syDagMainServiceApi.selectSyDagMainPageList(reqVo);
        if (pageResult == null || pageResult.getResult() == null) {
            return null;
        }
        return pageResult.getResult();
    }





    /**
     * 调度执行DAG实例中的待执行节点
     * 由XXL-JOB定时触发，扫描sy_dag_process_main表中待执行或执行中的记录
     * 直接调用API层执行下一个节点，在本层catch中独立更新失败信息
     * 累计错误次数达到SystemConfig.MAX_PROCESS_RUN_COUNT时挂起实例并发送钉钉消息通知
     */
    public void scheduleDagProcessMain() {
        String logKey = "scheduleDagProcessMain;";
        LogUtil.logInfoXxlAnd4j(logger, logKey, "DAG执行实例节点执行调度开始扫描");

        try {
            // 查询待执行或执行中的DAG实例（status in (0,1)、pre_run_time <= 当前时间）
            List<SyDagProcessMainListResVo> processMainList = selectPendingProcessMainPage();
            if (processMainList == null || processMainList.isEmpty()) {
                LogUtil.logInfoXxlAnd4j(logger, logKey, "没有待执行的DAG执行实例");
                return;
            }

            LogUtil.logInfoXxlAnd4j(logger, logKey, "{}|{}",
                    "待执行DAG实例数量", processMainList.size());

            for (SyDagProcessMainListResVo processMain : processMainList) {
                String processLogKey = logKey + ";" + processMain.getProcessId();
                try {
                    LogUtil.logInfoXxlAnd4j(logger, processLogKey, "{}|{}|{}",
                            "发现待执行DAG实例", processMain.getProcessId(), processMain.getProcessName());

                    // 调用API层executeProcessMain方法执行下一个节点
                    dagProcessServiceApi.executeProcessMain(processMain.getProcessId());
                    Date nextRetryTime = DateUtil.addDate(new Date(), Calendar.SECOND, RetryTimeUtil.mqRetryTime(0));
                    syDagProcessMainServiceApi.updateExMsgAndPreRunTime(processMain.getProcessId(), null, nextRetryTime, 0);

                } catch (Exception e) {
                    LogUtil.logErrorXxlAnd4j(logger, processLogKey,
                            "{}|{}|{}",
                            "DAG执行实例节点执行异常:|" + e.getMessage() + "|" + ExceptionUtils.getStackTrace(e),
                            processMain.getProcessId(), processMain.getProcessName());

                    // API执行事务已回滚，按累计错误次数计算秒级重试间隔
                    int runCount = (processMain.getRunCount() == null ? 0 : processMain.getRunCount()) + 1;
                    Date nextRetryTime = DateUtil.addDate(new Date(), Calendar.SECOND, RetryTimeUtil.mqRetryTime(runCount));


                    String traceId = TraceData.traceId.get() != null ? TraceData.traceId.get() : "N/A";
                    String exPrefix = "【" + traceId + "】";
                    String exMessageWithPrefix = exPrefix + e.getMessage();

                    // 失败累计到上限时挂起实例（状态置已挂起，不再被扫描），并发送钉钉消息通知；与非挂起共用一次update
                    if (runCount >= SystemConfig.MAX_PROCESS_RUN_COUNT) {
                        syDagProcessMainServiceApi.updateExMsgAndPreRunTime(processMain.getProcessId(), exMessageWithPrefix, nextRetryTime, runCount,
                                DagProcessStatusConstant.STATUS_SUSPENDED);
                        dingdingSettingServiceApi.sendDingdingText(DingdingSettingEnum.DAG_EXCUTOR.getSettingId(),
                                "【scheduleDagProcessMain】:【" + processMain.getProcessId() + "】【" + processMain.getProcessName() + "】【" + traceId + "】" + e.getMessage(), null, null, false);
                    } else {
                        syDagProcessMainServiceApi.updateExMsgAndPreRunTime(processMain.getProcessId(), exMessageWithPrefix, nextRetryTime, runCount);
                    }
                    // 更新成功后继续处理下一个实例，更新异常交由外层catch处理
                }
            }
        } catch (Exception e) {
            LogUtil.logErrorXxlAnd4j(logger, logKey,
                    "DAG执行实例节点执行调度扫描异常:|" + e.getMessage() + "|" + ExceptionUtils.getStackTrace(e));
        }

        LogUtil.logInfoXxlAnd4j(logger, logKey, "DAG执行实例节点执行调度扫描完成");
    }

    /**
     * 查询一页待执行或执行中的DAG实例（status in (0,1)、pre_run_time <= 当前时间）
     * @return DAG执行实例列表
     */
    private List<SyDagProcessMainListResVo> selectPendingProcessMainPage() {
        SyDagProcessMainListReqVo reqVo = new SyDagProcessMainListReqVo();
        reqVo.setPageIndex(1);
        reqVo.setPageSize(100);
        reqVo.setStatusList(List.of(DagProcessStatusConstant.STATUS_PENDING, DagProcessStatusConstant.STATUS_RUNNING));
        // 只查询预执行时间已到达的DAG执行实例
        reqVo.setPreRunTimeEnd(new Date());

        PageResult<SyDagProcessMainListResVo> pageResult = syDagProcessMainServiceApi.selectSyDagProcessMainPageList(reqVo);
        if (pageResult == null || pageResult.getResult() == null) {
            return null;
        }
        return pageResult.getResult();
    }
}
