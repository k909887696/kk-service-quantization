package com.kk.executor.quantization.service.jobhandler;

import com.kk.common.utils.LogUtil;
import com.kk.executor.quantization.service.schedule.DagExecutorSchedule;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

/**
 * DAG执行调度XXL-JOB Handler
 */
@Component
public class DagExecutorScheduleXxlJob {

    private static final Logger logger = LogManager.getLogger(DagExecutorScheduleXxlJob.class);
    private static final String LOG_KEY = "DagExecutorScheduleXxlJob";

    @Resource
    private DagExecutorSchedule dagExecutorSchedule;

    /**
     * DAG执行调度主入口
     * 扫描待执行的DAG主表，通过调度器调用API层executeDagMain方法创建执行实例
     */
    @XxlJob(value = "scheduleDagMain")
    public void scheduleDagMain() {
        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG执行调度XXL-JOB开始执行");
        try {
            dagExecutorSchedule.scheduleDagMain();
            XxlJobHelper.handleSuccess(XxlJobHelper.getJobId() + "-success");
        } catch (Exception e) {
            LogUtil.logErrorXxlAnd4j(logger, LOG_KEY, "DAG执行调度XXL-JOB执行异常:|" + e.getMessage());
        }
        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG执行调度XXL-JOB执行完成");
    }

    /**
     * DAG执行实例节点执行调度
     * 扫描待执行的DAG执行实例(processMain)，由调度器直接调用API执行，并在catch中更新失败信息
     */
    @XxlJob(value = "scheduleDagProcessMain")
    public void scheduleDagProcessMain() {
        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG执行实例节点执行XXL-JOB开始执行");
        try {
            dagExecutorSchedule.scheduleDagProcessMain();
            XxlJobHelper.handleSuccess(XxlJobHelper.getJobId() + "-success");
        } catch (Exception e) {
            LogUtil.logErrorXxlAnd4j(logger, LOG_KEY, "DAG执行实例节点执行XXL-JOB执行异常:|" + e.getMessage());
        }
        LogUtil.logInfoXxlAnd4j(logger, LOG_KEY, "DAG执行实例节点执行XXL-JOB执行完成");
    }

}
