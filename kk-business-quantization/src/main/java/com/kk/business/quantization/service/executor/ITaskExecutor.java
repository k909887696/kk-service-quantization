package com.kk.business.quantization.service.executor;

import com.kk.business.quantization.dao.entity.CollectionPolicy;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.model.vobase.req.CollectionTaskEditReqVo;
import com.kk.business.quantization.service.impl.CollectionTaskServiceImpl;
import com.kk.business.quantization.serviceapi.CollectionTaskServiceApi;
import com.kk.common.utils.BeanUtil;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.RetryTimeUtil;
import com.kk.common.utils.SpringContextUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 任务执行器
 */
public interface ITaskExecutor {

    /**
     * 执行任务
     * @param task 数据任务实体，运行参数从 task.invokeParams 解析
     */
    void executeTask(CollectionTask task);

    /**
     * 任务执行失败处理
     * 默认按错误次数回写执行次数、执行时间与下次执行时间（与调度器的失败处理逻辑一致）
     * 各实现类可按需重写，做自定义的失败处理
     * @param task 执行失败的任务实体（调用前需先写入异常信息 exMsg）
     */
    default void executeError(CollectionTask task) {

        //defaultExecuteError(task);
    }

    /**
     * 默认的任务失败处理逻辑：执行次数+1，回写执行时间，按重试间隔计算下次执行时间后更新任务
     * 供未重写executeError或无法获取执行器实例时使用
     * @param task 执行失败的任务实体
     */
    static void defaultExecuteError(CollectionTask task) {
        if (task == null) {
            return;
        }
        int runCount = (task.getRunCount() == null ? 0 : task.getRunCount()) + 1;
        Date now = new Date();
        task.setRunCount(runCount);
        task.setRunTime(now);
        task.setPreRunTime(DateUtil.addDate(now, Calendar.SECOND, RetryTimeUtil.mqRetryTime(runCount)));

        CollectionTaskEditReqVo reqVo = new CollectionTaskEditReqVo();
        BeanUtil.copyProperties(task, reqVo);
        SpringContextUtils.getBean(CollectionTaskServiceApi.class).updateCollectionTask(reqVo);
    }

    /**
     * 构建执行参数
     * 各实现类可重写此方法，根据节点特性处理参数
     * @param params DAG统一执行参数
     * @return 处理后的执行参数
     */
    default DagRunParams buildRunParams(DagRunParams params){
        return params;
    };

    /**
     * 拆分任务
     * @param policy
     * @return
     */
    default List<CollectionTask> splitTask(CollectionPolicy policy)
    {

        return null;
    };

    /**
     * 生成调度任务并入库
     * 创建时间、执行次数由本方法统一赋值，任务编号由任务服务（流水号）自动生成，其余属性由调用方传入
     * @param task 待入库的调度任务（名称、所属对象、执行器编码与方法、执行参数、下次执行时间、创建人等由调用方设置）
     */
    default void generateTask(CollectionTask task)
    {
        if (task == null) {
            return;
        }
        SpringContextUtils.getBean(CollectionTaskServiceImpl.class).saveCollectionTask(task);
    }

    /**
     * 根据任务策略构建调度任务（只构建不入库，由策略处理器统一批量保存）
     * @param policy 任务策略
     * @return 调度任务实体
     */
    default CollectionTask buildTask(CollectionPolicy policy)
    {
        Date d = new Date();
        CollectionTask task = new CollectionTask();

        task.setInvokeCode(policy.getInvokeCode());
        task.setInvokeMethod(policy.getInvokeMethod());
        task.setInvokeParams(policy.getInvokeParams());

        task.setObjectId(policy.getPolicyId());
        task.setPreRunTime(d);
        task.setName(policy.getName()+"-"+ DateUtil.date2String(d,DateUtil.PATTERN_STANDARD12W));
        task.setRunCount(0);

        task.setCreateId("system");
        task.setCreateName("system");
        task.setCreateTime(d);

        return task;

    }

    /**
     * 任务参数处理
     * @param params
     * @return
     */
    default String paramsHandler(String params,CollectionPolicy policy){
        return params;
    };


    /**
     * 下载数据
     * @param obj
     * @return
     */
    default Object downloadData(Object obj){
        return null;
    };

    /**
     * 保存数据
     * @param data
     */
    default  void saveDataToDB(Object data){

    };



}
