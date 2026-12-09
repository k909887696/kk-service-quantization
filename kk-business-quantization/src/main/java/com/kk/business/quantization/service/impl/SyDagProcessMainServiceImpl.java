package com.kk.business.quantization.service.impl;


import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import com.kk.business.quantization.dao.entity.SyDagProcessTask;
import com.kk.business.quantization.dao.entity.SyDagProcessTaskHis;
import com.kk.business.quantization.dao.mapper.SyDagProcessMainMapper;
import com.kk.business.quantization.dao.mapper.SyDagProcessFlowMapper;
import com.kk.business.quantization.dao.mapper.SyDagProcessTaskHisMapper;
import com.kk.business.quantization.dao.mapper.SyDagProcessTaskMapper;
import com.kk.business.quantization.service.ICollectionTaskService;
import com.kk.business.quantization.service.ISyDagProcessMainService;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainDeleteReqVo;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.BeanUtil;
import com.kk.common.exception.BusinessException;
import org.apache.commons.lang3.StringUtils;
/**
 * <p>
 * DAG执行实例主表 服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Service
public class SyDagProcessMainServiceImpl extends ServiceImpl<SyDagProcessMainMapper, SyDagProcessMain> implements ISyDagProcessMainService {

    @Resource
    private SyDagProcessFlowMapper syDagProcessFlowMapper;
    @Resource
    private SyDagProcessTaskMapper syDagProcessTaskMapper;
    @Resource
    private SyDagProcessTaskHisMapper syDagProcessTaskHisMapper;
    @Resource
    private ICollectionTaskService collectionTaskService;


    /**
    * 分批批量插入DAG执行实例主表
    * @param list 数据列表
    * @return
    */
    @Override
    public void insertSyDagProcessMainBatchSomeColumn(List<SyDagProcessMain> list)
    {

        if(list ==null || list.size()<=0) return ;
        int totalCount = list.size();
        int size = 1000;
        int index = 1;
        int totalPage = totalCount / size;
        if( totalPage * size < totalCount ) totalPage += 1;

        for(;index<=totalPage;index++)
        {
            List<SyDagProcessMain> tempList = list.stream().skip((index-1)*size).limit(size).collect(Collectors.toList());
            this.baseMapper.insertBatchSomeColumn(tempList);
        }
    }
    /**
    * 单条插入DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public void insertSyDagProcessMain(SyDagProcessMainAddReqVo vo)
    {
        SyDagProcessMain model = new SyDagProcessMain();
        BeanUtil.copyProperties(vo,model);
        // 后端自动赋值创建时间
        model.setCreateTime(new java.util.Date());
        this.baseMapper.insert(model);
    }
    /**
    * 单条插入DAG执行实例主表（实体直接插入）
    * @param processMain 实体
    */
    @Override
    public void insertSyDagProcessMain(SyDagProcessMain processMain)
    {
        this.baseMapper.insert(processMain);
    }
    /**
    * 更新DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int updateSyDagProcessMain(SyDagProcessMainEditReqVo vo)
    {
        SyDagProcessMain model = new SyDagProcessMain();
        BeanUtil.copyProperties(vo,model);
        // 创建时间不参与更新，updateById忽略null保持库里原值
        model.setCreateTime(null);
        int r = this.baseMapper.updateById(model);
        if(r != 1)
        {
            throw new BusinessException("DAG执行实例主表更新失败!");
        }
        return r;
    }
    /**
    * 单条查询DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public SyDagProcessMainResVo selectSyDagProcessMainById(SyDagProcessMainDetailsReqVo vo)
    {
        SyDagProcessMain model = new SyDagProcessMain();
        BeanUtil.copyProperties(vo,model);
        SyDagProcessMain res = this.baseMapper.selectById(model);
        SyDagProcessMainResVo resVo = new SyDagProcessMainResVo();
        BeanUtil.copyProperties(res,resVo);
        return resVo;
    }
    /**
    * 删除DAG执行实例主表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int deleteSyDagProcessMainById(SyDagProcessMainDeleteReqVo vo)
    {
        SyDagProcessMain model = new SyDagProcessMain();
        BeanUtil.copyProperties(vo,model);
        // 删除执行实例时先级联物理删除关联的调度任务、实例任务、历史任务和流程记录，避免残留孤儿数据
        if (StringUtils.isNotBlank(model.getProcessId()))
        {
            deleteProcessRelations(model.getProcessId());
        }
        int r = this.baseMapper.deleteById(model);
        if(r != 1)
        {
            throw new BusinessException("DAG执行实例主表删除失败!");
        }
        return r;
    }

    /**
    * 物理删除执行实例的关联数据：调度任务、实例子任务、实例历史任务、实例流程记录
    * @param processId 执行实例编码
    */
    private void deleteProcessRelations(String processId)
    {
        // 先取实例子任务编码，实例推进任务与子任务调度任务都以它们作为object_id
        List<SyDagProcessTask> processTaskList = syDagProcessTaskMapper.selectList(
                new LambdaQueryWrapper<SyDagProcessTask>()
                        .eq(SyDagProcessTask::getProcessId, processId));
        List<String> taskObjectIds = new ArrayList<>();
        taskObjectIds.add(processId);
        for (SyDagProcessTask processTask : processTaskList)
        {
            if (StringUtils.isNotBlank(processTask.getProcessTaskId()))
            {
                taskObjectIds.add(processTask.getProcessTaskId());
            }
        }
        collectionTaskService.deleteCollectionTaskByObjectIds(taskObjectIds);
        // 显式物理删除：Mapper.delete + LambdaQueryWrapper 生成 DELETE 语句，先删子任务与历史任务
        syDagProcessTaskMapper.delete(new LambdaQueryWrapper<SyDagProcessTask>()
                .eq(SyDagProcessTask::getProcessId, processId));
        syDagProcessTaskHisMapper.delete(new LambdaQueryWrapper<SyDagProcessTaskHis>()
                .eq(SyDagProcessTaskHis::getProcessId, processId));
        // 流程记录最后删，避免子任务关联悬空
        syDagProcessFlowMapper.delete(new LambdaQueryWrapper<SyDagProcessFlow>()
                .eq(SyDagProcessFlow::getProcessId, processId));
    }
    /**
    * 分页获取DAG执行实例主表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public PageResult<SyDagProcessMainListResVo>  selectSyDagProcessMainPageList(SyDagProcessMainListReqVo vo){

        Page<SyDagProcessMainListResVo> page = new Page<>(vo.getPageIndex(),vo.getPageSize());
        Page<SyDagProcessMainListResVo> results = this.baseMapper.selectSyDagProcessMainPageList(page,vo);
        PageResult<SyDagProcessMainListResVo>  pageResult = new PageResult<>();

        return pageResult.convertPage(results);
    }
    /**
    * 更新DAG执行实例主表异常信息、预执行时间和累计错误次数
    * @param processId 执行实例编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 累计执行错误次数
    * @return 更新行数
    */
    @Override
    public int updateExMsgAndPreRunTime(String processId, String exMessage, java.util.Date preRunTime, int runCount)
    {
        return updateExMsgAndPreRunTime(processId, exMessage, preRunTime, runCount, null);
    }

    /**
    * 更新DAG执行实例主表异常信息、预执行时间、累计错误次数，可选同时更新状态（一次update完成）
    * @param processId 实例编码
    * @param exMessage 异常信息
    * @param preRunTime 预执行时间
    * @param runCount 累计错误次数，由上层累加或清零后传入
    * @param status 状态（4：已挂起），null时不更新状态字段
    * @return 更新行数
    */
    @Override
    public int updateExMsgAndPreRunTime(String processId, String exMessage, java.util.Date preRunTime, int runCount, String status)
    {
        UpdateWrapper<SyDagProcessMain> wrapper = new UpdateWrapper<>();
        wrapper.set("ex_message", exMessage)
                .set("pre_run_time", preRunTime)
                .set("run_count", runCount);
        // 新加字段未传入时不更新
        if (status != null)
        {
            wrapper.set("status", status);
        }
        wrapper.eq("process_id", processId);
        int r = this.baseMapper.update(null, wrapper);
        if(r < 1)
        {
            throw new BusinessException("DAG执行实例主表异常信息、预执行时间和累计错误次数更新失败!");
        }
        return r;
    }



}
