package com.kk.executor.quantization.service.jobhandler;

import com.kk.executor.quantization.service.schedule.DagExecutorSchedule;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

/**
 * DAG执行调度XXL-JOB Handler
 */
@Component
public class DagExecutorScheduleXxlJob {

    private static final Logger logger = LoggerFactory.getLogger(DagExecutorScheduleXxlJob.class);

    @Resource
    private DagExecutorSchedule dagExecutorSchedule;

    /**
     * DAG执行调度主入口
     * 扫描待执行的DAG主表，创建执行实例
     */
    @XxlJob(value = "dagExecutorJobHandler")
    public void dagExecutorJobHandler() {
        logger.info("DAG执行调度XXL-JOB开始执行");
        try {
            dagExecutorSchedule.schedule();
            XxlJobHelper.handleSuccess(XxlJobHelper.getJobId() + "-success");
        } catch (Exception e) {
            logger.error("DAG执行调度XXL-JOB执行异常", e);
            XxlJobHelper.handleFail(e.getMessage());
        }
        logger.info("DAG执行调度XXL-JOB执行完成");
    }

    /**
     * DAG失败节点重试调度
     * 扫描并重试执行失败的节点
     */
    @XxlJob(value = "dagRetryJobHandler")
    public void dagRetryJobHandler() {
        logger.info("DAG失败节点重试XXL-JOB开始执行");
        try {
            dagExecutorSchedule.retryFailedNodes();
            XxlJobHelper.handleSuccess(XxlJobHelper.getJobId() + "-retry-success");
        } catch (Exception e) {
            logger.error("DAG失败节点重试XXL-JOB执行异常", e);
            XxlJobHelper.handleFail(e.getMessage());
        }
        logger.info("DAG失败节点重试XXL-JOB执行完成");
    }
}
