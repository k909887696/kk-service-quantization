package com.kk.business.quantization.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.kk.business.quantization.config.SystemConfig;
import com.kk.business.quantization.constant.SerialNoType;
import com.kk.business.quantization.constant.TaskExecutorCodeEnum;
import com.kk.business.quantization.dao.entity.CollectionTaskHistory;
import com.kk.business.quantization.dao.entity.InvokeType;
import com.kk.business.quantization.dao.mapper.CollectionTaskHistoryMapper;
import com.kk.business.quantization.dao.mapper.InvokeTypeMapper;
import com.kk.business.quantization.model.vo.SelectPreExecuteTaskVo;
import com.kk.business.quantization.service.executor.impl.SyDagProcessMainTaskExecutor;
import com.kk.business.quantization.utils.SerialNoUtil;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.dao.mapper.CollectionTaskMapper;
import com.kk.business.quantization.service.ICollectionTaskService;
import com.kk.business.quantization.model.vobase.req.CollectionTaskListReqVo;
import com.kk.business.quantization.model.vobase.res.CollectionTaskListResVo;
import com.kk.business.quantization.model.vobase.req.CollectionTaskAddReqVo;
import com.kk.business.quantization.model.vobase.req.CollectionTaskEditReqVo;
import com.kk.business.quantization.model.vobase.res.CollectionTaskResVo;
import com.kk.business.quantization.model.vobase.req.CollectionTaskDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.CollectionTaskDeleteReqVo;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.BeanUtil;
import com.kk.common.exception.BusinessException;
import org.apache.commons.lang3.StringUtils;
/**
 * <p>
 * 系统设置-数据任务 服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-06-04
 */
@Service
public class CollectionTaskServiceImpl extends ServiceImpl<CollectionTaskMapper, CollectionTask> implements ICollectionTaskService {
    private static final Logger logger = LogManager.getLogger(CollectionTaskServiceImpl.class);
    @Resource
    public CollectionTaskHistoryMapper collectionTaskHistoryMapper;
    @Resource
    public InvokeTypeMapper invokeTypeMapper;
    /**
    * 分批批量插入系统设置-数据任务
    * @param list 数据列表
    * @return
    */
    @Override
    public void insertCollectionTaskBatchSomeColumn(List<CollectionTask> list)
    {

        if(list ==null || list.size()<=0) return ;
        int totalCount = list.size();
        int size = 1000;
        int index = 1;
        int totalPage = totalCount / size;
        if( totalPage * size < totalCount ) totalPage += 1;

        for(;index<=totalPage;index++)
        {
            List<CollectionTask> tempList = list.stream().skip((index-1)*size).limit(size).collect(Collectors.toList());
            //为未赋值的任务编号统一生成流水号，避免批量插入时任务主键为空
            int blankCount = (int) tempList.stream().filter(t -> StringUtils.isBlank(t.getTaskId())).count();
            if(blankCount > 0)
            {
                List<String> taskIds = SerialNoUtil.getMultiNextId(SerialNoType.COLLECTION_TASK, DateUtil.PATTERN_STANDARD02W, 10, blankCount);
                int idIndex = 0;
                for(CollectionTask model : tempList)
                {
                    if(StringUtils.isBlank(model.getTaskId()))
                    {
                        model.setTaskId(taskIds.get(idIndex));
                        idIndex++;
                    }
                }
            }
            this.baseMapper.insertBatchSomeColumn(tempList);
        }
    }

    @Override
    public void saveCollectionTask(CollectionTask vo)
    {
        String logkey = vo.getObjectId()+";"+vo.getInvokeCode();
        LogUtil.log(logger, logkey, "info", "保存任务开始{}", JsonUtil.getJSONString(vo));
        vo.setTaskId(SerialNoUtil.getSingleNextId(SerialNoType.COLLECTION_TASK, DateUtil.PATTERN_STANDARD06W));
        Date now = new Date();
        if (vo.getPreRunTime() == null) {
            vo.setPreRunTime(now);
        }
        vo.setRunCount(0);
        vo.setCreateTime(now);
        //调度渠道为空时取执行器类型上配置的渠道，执行器也未配置时使用默认渠道
        vo.setChannel(resolveChannel(vo.getChannel(), vo.getInvokeCode()));
        LogUtil.log(logger, logkey, "info", "保存任务完成{}", JsonUtil.getJSONString(vo));
        this.baseMapper.insert(vo);
    }

    /**
     * 解析调度渠道：入参渠道优先，其次取invoke_type配置的渠道，都为空时使用默认渠道
     * @param channel 入参渠道
     * @param invokeCode 执行器编码
     * @return 调度渠道
     */
    private String resolveChannel(String channel, String invokeCode)
    {
        if (StringUtils.isNotBlank(channel)) {
            return channel;
        }
        if (StringUtils.isNotBlank(invokeCode)) {
            InvokeType invokeType = invokeTypeMapper.selectById(invokeCode);
            if (invokeType != null && StringUtils.isNotBlank(invokeType.getChannel())) {
                return invokeType.getChannel();
            }
        }
        return SystemConfig.DEFAULT_TASK_CHANNEL;
    }
    /**
    * 单条插入系统设置-数据任务
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public void insertCollectionTask(CollectionTaskAddReqVo vo)
    {
        CollectionTask model = new CollectionTask();
        BeanUtil.copyProperties(vo,model);
        this.baseMapper.insert(model);
    }
    /**
    * 更新系统设置-数据任务
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int updateCollectionTask(CollectionTaskEditReqVo vo)
    {
        CollectionTask model = new CollectionTask();
        BeanUtil.copyProperties(vo,model);
        int r = this.baseMapper.updateById(model);
        if(r != 1)
        {
            throw new BusinessException("系统设置-数据任务更新失败!");
        }
        return r;
    }
    /**
    * 单条查询系统设置-数据任务
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public CollectionTaskResVo selectCollectionTaskById(CollectionTaskDetailsReqVo vo)
    {
        CollectionTask model = new CollectionTask();
        BeanUtil.copyProperties(vo,model);
        CollectionTask res = this.baseMapper.selectById(model);
        CollectionTaskResVo resVo = new CollectionTaskResVo();
        BeanUtil.copyProperties(res,resVo);
        return resVo;
    }
    /**
    * 删除系统设置-数据任务
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int deleteCollectionTaskById(CollectionTaskDeleteReqVo vo)
    {
        CollectionTask model = new CollectionTask();
        BeanUtil.copyProperties(vo,model);
        int r = this.baseMapper.deleteById(model);
        if(r != 1)
        {
            throw new BusinessException("系统设置-数据任务删除失败!");
        }
        return r;
    }

    /**
     * 按对象编号批量物理删除DAG执行实例相关任务
     * 只删DAG执行实例推进任务与实例子任务两类调度任务，避免误删其他业务对象编号相同的任务
     * @param objectIds 对象编号列表（执行实例编码、实例子任务编码）
     * @return 删除行数
     */
    @Override
    public int deleteCollectionTaskByObjectIds(List<String> objectIds)
    {
        if (objectIds == null || objectIds.isEmpty())
        {
            return 0;
        }
        // 子任务较多时分批处理，避免IN条件过长
        int batchSize = 500;
        int total = 0;
        for (int start = 0; start < objectIds.size(); start += batchSize)
        {
            List<String> batchIds = objectIds.subList(start, Math.min(start + batchSize, objectIds.size()));
            LambdaQueryWrapper<CollectionTask> wrapper = new LambdaQueryWrapper<>();
            wrapper.in(CollectionTask::getObjectId, batchIds)
                    .in(CollectionTask::getInvokeCode,
                            TaskExecutorCodeEnum.DAG_PROCESS_MAIN.getCode(),
                            TaskExecutorCodeEnum.DAG_PROCESS_TASK.getCode());
            total += this.baseMapper.delete(wrapper);
        }
        return total;
    }
    /**
    * 分页获取系统设置-数据任务结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public PageResult<CollectionTaskListResVo>  selectCollectionTaskPageList(CollectionTaskListReqVo vo){

        Page<CollectionTaskListResVo> page = new Page<>(vo.getPageIndex(),vo.getPageSize());
        Page<CollectionTaskListResVo> results = this.baseMapper.selectCollectionTaskPageList(page,vo);
        PageResult<CollectionTaskListResVo>  pageResult = new PageResult<>();

        return pageResult.convertPage(results);
    }
    /**
     * 获取需要处理的任务
     * @param vo
     * @return 任务集合
     */
    public PageResult<CollectionTask> getPreExecuteTask(SelectPreExecuteTaskVo vo)
    {
        QueryWrapper<CollectionTask> query = new QueryWrapper<>();
        Page<CollectionTask> page = new Page<>(vo.getPageIndex(),vo.getPageSize() <=0 ? 20:vo.getPageSize());

        vo.setRunCount(vo.getRunCount() == null || vo.getRunCount()<=0 ? SystemConfig.MAX_RUN_COUNT : vo.getRunCount());
        vo.setPreRunTimeEnd(vo.getPreRunTimeEnd()==null ? new Date() : vo.getPreRunTimeEnd());
        page = this.baseMapper.selectPreExecuteTask(page,vo);
        PageResult<CollectionTask>  pageResult = new PageResult<>();

        pageResult.setResult(page.getRecords());
        pageResult.setTotalCount(page.getTotal());
        pageResult.setPageIndex(vo.getPageIndex());
        pageResult.setPageSize(vo.getPageSize());
        return pageResult;
    }

    /**
     * 根据ids查询任务列表
     * @param ids
     * @return
     */
    public List<CollectionTask> getTaskByIds(List<String> ids)
    {
        QueryWrapper<CollectionTask> query = new QueryWrapper<>();

        query.in("task_id",ids);

        List<CollectionTask> list = this.baseMapper.selectList(query);
        return list;
    }

    /**
     * 重新执行一次任务
     * @param taskId 任务编号
     * @return
     */
    public void retryExecuteTask(String taskId)
    {
        CollectionTask task = this.baseMapper.selectById(taskId);
        CollectionTaskHistory history = null;
        if(task == null) {
            history = collectionTaskHistoryMapper.selectById(taskId);
            if(history==null) {
                throw new BusinessException("历史任务不存在");
            }
            BeanUtil.copyProperties(history,task);
            task.setTaskId(SerialNoUtil.getSingleNextId(SerialNoType.COLLECTION_TASK, DateUtil.PATTERN_STANDARD02W));
            task.setRunCount(0);
            task.setPreRunTime(new Date());
            this.baseMapper.insert(task);
        }else{
            task.setPreRunTime(new Date());
            task.setRunCount(0);
            this.baseMapper.updateById(task);
        }

    }


}
