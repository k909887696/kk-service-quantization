package com.kk.business.quantization.service.executor.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.dao.entity.CollectionPolicy;
import com.kk.business.quantization.dao.entity.CollectionTaskHistory;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.dao.entity.SyDagProcessTask;
import com.kk.business.quantization.dao.entity.SyDagProcessTaskHis;
import com.kk.business.quantization.dao.mapper.CollectionTaskHistoryMapper;
import com.kk.business.quantization.dao.mapper.SyDagProcessFlowMapper;
import com.kk.business.quantization.dao.mapper.SyDagProcessMainMapper;
import com.kk.business.quantization.dao.mapper.SyDagProcessTaskHisMapper;
import com.kk.business.quantization.dao.mapper.SyDagProcessTaskMapper;
import com.kk.business.quantization.model.vo.CleanDataVo;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.ITushareDataApi;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;



import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 清理历史数据
 */
@Service("CleanDataTaskExecutor")
@Slf4j
public class CleanDataTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public CollectionTaskHistoryMapper collectionTaskHistoryMapper;
    @Resource
    private SyDagProcessMainMapper syDagProcessMainMapper;
    @Resource
    private SyDagProcessFlowMapper syDagProcessFlowMapper;
    @Resource
    private SyDagProcessTaskMapper syDagProcessTaskMapper;
    @Resource
    private SyDagProcessTaskHisMapper syDagProcessTaskHisMapper;


    /**
     * 清理数据
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        CleanDataVo vo = (CleanDataVo) JsonUtil.parseObject(params,CleanDataVo.class);
        Date cutoffTime = DateUtil.addDate(new Date(), Calendar.DATE,-1*vo.getHoldDataDay());

        //清理历史任务
        LambdaQueryWrapper<CollectionTaskHistory> cthQuery = new LambdaQueryWrapper<>();
        cthQuery.le(CollectionTaskHistory::getCreateTime,cutoffTime);
        collectionTaskHistoryMapper.delete(cthQuery);

        //清理DAG执行实例及其流程记录、子任务、历史任务
        cleanDagProcessData(cutoffTime);
    }

    /**
     * 清理到期的DAG执行实例数据
     * 只清理执行成功的实例，失败、待执行、执行中、已挂起的实例保留，便于排查问题和人工恢复
     * @param cutoffTime 保留截止时间，创建时间早于该时间的实例才清理
     */
    private void cleanDagProcessData(Date cutoffTime) {
        int pageSize = 500;
        // 每批500条，最多1000轮，避免异常情况下死循环
        for (int round = 0; round < 1000; round++) {
            List<SyDagProcessMain> expiredList = syDagProcessMainMapper.selectList(
                    new LambdaQueryWrapper<SyDagProcessMain>()
                            .select(SyDagProcessMain::getProcessId)
                            .le(SyDagProcessMain::getCreateTime, cutoffTime)
                            .eq(SyDagProcessMain::getStatus, DagProcessStatusConstant.STATUS_SUCCESS)
                            .last("LIMIT " + pageSize));
            if (expiredList == null || expiredList.isEmpty()) {
                break;
            }
            List<String> processIds = expiredList.stream()
                    .map(SyDagProcessMain::getProcessId)
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.toList());
            if (processIds.isEmpty()) {
                break;
            }

            // 显式物理删除：Mapper.delete + LambdaQueryWrapper 生成 DELETE 语句，先删子任务与历史任务再删流程记录
            syDagProcessTaskMapper.delete(new LambdaQueryWrapper<SyDagProcessTask>()
                    .in(SyDagProcessTask::getProcessId, processIds));
            syDagProcessTaskHisMapper.delete(new LambdaQueryWrapper<SyDagProcessTaskHis>()
                    .in(SyDagProcessTaskHis::getProcessId, processIds));
            syDagProcessFlowMapper.delete(new LambdaQueryWrapper<SyDagProcessFlow>()
                    .in(SyDagProcessFlow::getProcessId, processIds));
            boolean removed = syDagProcessMainMapper.delete(new LambdaQueryWrapper<SyDagProcessMain>()
                    .in(SyDagProcessMain::getProcessId, processIds)) > 0;
            log.info("清理DAG执行实例数据: processCount={}, holdDataDayCutoff={}", processIds.size(), cutoffTime);

            // 本批不足页大小或主表未删除成功时结束，避免重复扫描
            if (processIds.size() < pageSize || !removed) {
                break;
            }
        }
    }
    @Override
    public String paramsHandler(String params, CollectionPolicy policy) {
        if(StringUtils.isBlank(params)) return params;
        CleanDataVo vo = (CleanDataVo) JsonUtil.parseObject(params,CleanDataVo.class);

        if("today".equals(vo.getCleanDate()))
        {
            vo.setCleanDate(DateUtil.date2String(new Date(),DateUtil.PATTERN_STANDARD08W));
        }
        return JsonUtil.getJSONString(vo);
    }

}
