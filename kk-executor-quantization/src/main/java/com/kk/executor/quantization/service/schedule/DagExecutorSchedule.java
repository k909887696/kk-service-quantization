package com.kk.executor.quantization.service.schedule;

import com.kk.business.quantization.constant.DagStatusConstant;
import com.kk.business.quantization.model.vobase.req.SyDagMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagMainListResVo;
import com.kk.business.quantization.serviceapi.DagProcessServiceApi;
import com.kk.business.quantization.serviceapi.SyDagMainServiceApi;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.CronUtil;
import com.kk.common.utils.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * DAG执行调度器
 * 负责扫描待执行的DAG主表，创建执行实例并启动执行
 * 调用链：DagExecutorSchedule -> DagProcessServiceApi -> IDagProcessService -> DagProcessServiceImpl
 * <p>
 * 调度策略：由XXL-JOB每分钟触发一次，每次处理一页（100条）
 * 查询条件：status=启用、pre_run_time <= 当前时间
 * 重试机制：执行异常后更新pre_run_time为10秒后，并记录异常信息
 * 成功机制：执行成功后根据cron表达式计算下次执行时间
 */
@Slf4j
@Component
public class DagExecutorSchedule {

    private static final Logger logger = LogManager.getLogger(DagExecutorSchedule.class);
    private static final String LOG_KEY = "DagExecutorSchedule";
    /**
     * 重试间隔（10秒，单位：毫秒）
     */
    private static final long RETRY_DELAY_MS = 10 * 1000L;

    @Resource
    private SyDagMainServiceApi syDagMainServiceApi;
    @Resource
    private DagProcessServiceApi dagProcessServiceApi;

    /**
     * 调度入口：扫描待执行的DAG
     * 由XXL-JOB每分钟触发一次，每次处理一页数据
     */
    public void schedule() {
        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG执行调度开始扫描");

        try {
            // 查询待执行的DAG（通过ServiceApi调用），每次只处理一页
            List<SyDagMainListResVo> dagList = selectPendingDagMainPage();
            if (dagList == null || dagList.isEmpty()) {
                LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "没有待执行的DAG");
                return;
            }

            LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "{}|{}", "待执行任务数量", dagList.size());

            for (SyDagMainListResVo dag : dagList) {
                String dagLogKey = LOG_KEY + ";" + dag.getDagId();
                try {
                    LogUtil.logInfoXxlAnd4j(logger, dagLogKey, "{}|{}|{}",
                            "发现待执行DAG", dag.getDagId(), dag.getDagName());

                    // 创建并启动执行实例（通过ServiceApi调用）
                    dagProcessServiceApi.createAndStartProcess(dag.getDagId());

                    // 执行成功，根据cron表达式计算下次执行时间
                    Date nextRunTime = calculateNextRunTime(dag.getRunCron());
                    if (nextRunTime != null) {
                        syDagMainServiceApi.updateExMsgAndPreRunTime(dag.getDagId(), null, nextRunTime);
                        LogUtil.logInfoXxlAnd4j(logger, dagLogKey, "{}|{}",
                                "已设置下次执行时间", nextRunTime);
                    }

                } catch (Exception e) {
                    LogUtil.logErrorXxlAnd4j(logger, dagLogKey, "{}|{}",
                            "DAG执行调度异常", dag.getDagId());
                    log.error("DAG执行调度异常: dagId={}", dag.getDagId(), e);
                    // 记录异常信息并设置下次重试时间
                    Date nextRetryTime = new Date(System.currentTimeMillis() + RETRY_DELAY_MS);
                    syDagMainServiceApi.updateExMsgAndPreRunTime(dag.getDagId(), e.getMessage(), nextRetryTime);
                    LogUtil.logInfoXxlAnd4j(logger, dagLogKey, "{}|{}",
                            "已设置下次重试时间", nextRetryTime);
                }
            }
        } catch (Exception e) {
            LogUtil.logErrorXxlAnd4j(logger, LOG_KEY, "DAG执行调度扫描异常");
            log.error("DAG执行调度扫描异常", e);
        }

        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG执行调度扫描完成");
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
     * 查询一页待执行的DAG主表（status=启用、pre_run_time <= 当前时间）
     * @return DAG主表列表
     */
    private List<SyDagMainListResVo> selectPendingDagMainPage() {
        SyDagMainListReqVo reqVo = new SyDagMainListReqVo();
        reqVo.setPageIndex(1);
        reqVo.setPageSize(100);
        reqVo.setStatus(DagStatusConstant.ENABLED);
        // 只查询预执行时间已到达的DAG
        reqVo.setPreRunTimeEnd(new Date());

        PageResult<SyDagMainListResVo> pageResult = syDagMainServiceApi.selectSyDagMainPageList(reqVo);
        if (pageResult == null || pageResult.getResult() == null) {
            return null;
        }
        return pageResult.getResult();
    }

    /**
     * 执行DAG实例中的下一个可执行节点
     */
    public void executeNextNodes(String processId) {
        if (StringUtils.isBlank(processId)) {
            return;
        }
        dagProcessServiceApi.executeNextNodes(processId);
    }

    /**
     * 重试失败的节点
     */
    public void retryFailedNodes() {
        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG失败节点重试扫描开始");
        dagProcessServiceApi.retryFailedNodes();
        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG失败节点重试扫描完成");
    }
}
