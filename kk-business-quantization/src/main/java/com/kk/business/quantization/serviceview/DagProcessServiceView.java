package com.kk.business.quantization.serviceview;

import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.service.IDagProcessService;
import com.kk.business.quantization.serviceapi.DagProcessServiceApi;
import com.kk.common.utils.LogUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * <p>
 * DAG执行处理 View服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-10-27
 */
@Slf4j
@Service
public class DagProcessServiceView {

    private static final Logger logger = LogManager.getLogger(DagProcessServiceView.class);

    @Resource
    private IDagProcessService dagProcessService;

    @Resource
    private DagProcessServiceApi dagProcessServiceApi;

    /**
     * 执行指定DAG实例的下一个可执行节点
     * 本层不启用事务，执行事务回滚完成后再通过API独立保存失败记录
     *
     * @param processId 执行实例编码
     */
    public void executeProcessMain(String processId) {
        String logKey = "executeProcessMain;" + processId;
        try {
            // 查询执行实例
            SyDagProcessMain processMain = dagProcessService.getProcessMainById(processId);
            if (processMain == null) {
                LogUtil.info(logger, logKey, "DAG执行实例不存在");
                return;
            }

            // 检查是否已挂起
            if (DagProcessStatusConstant.STATUS_SUSPENDED.equals(processMain.getStatus())) {
                LogUtil.info(logger, logKey, "DAG执行实例已挂起，跳过执行");
                return;
            }

            // 检查预执行时间是否已到
            if (processMain.getPreRunTime() != null && processMain.getPreRunTime().after(new Date())) {
                LogUtil.info(logger, logKey, "DAG执行实例未到执行时间 | preRunTime={}", 
                        processMain.getPreRunTime());
                return;
            }

            // 调用API层executeProcessMain方法执行下一个节点（有事务控制）
            dagProcessServiceApi.executeProcessMain(processId);
            
        } catch (Exception e) {
            LogUtil.error(logger, logKey, "执行DAG实例异常 | exMessage={} | exception={}", 
                    e.getMessage(), ExceptionUtils.getStackTrace(e));
            
            // API执行事务已回滚，独立保存失败流程及实例重试信息
            dagProcessServiceApi.handleProcessFailureWithTransaction(processId, e);
        }
    }
}
