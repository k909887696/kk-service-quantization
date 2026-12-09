package com.kk.business.quantization.service.impl;


import com.kk.business.quantization.constant.DagProcessStatusConstant;
import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import com.kk.business.quantization.dao.mapper.SyDagProcessFlowMapper;
import com.kk.business.quantization.service.ISyDagProcessFlowService;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDeleteReqVo;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.BeanUtil;
import com.kk.common.exception.BusinessException;
/**
 * <p>
 * DAG执行实例流程表 服务实现类
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Service
public class SyDagProcessFlowServiceImpl extends ServiceImpl<SyDagProcessFlowMapper, SyDagProcessFlow> implements ISyDagProcessFlowService {


    /**
    * 分批批量插入DAG执行实例流程表
    * @param list 数据列表
    * @return
    */
    @Override
    public void insertSyDagProcessFlowBatchSomeColumn(List<SyDagProcessFlow> list)
    {

        if(list ==null || list.size()<=0) return ;
        int totalCount = list.size();
        int size = 1000;
        int index = 1;
        int totalPage = totalCount / size;
        if( totalPage * size < totalCount ) totalPage += 1;

        for(;index<=totalPage;index++)
        {
            List<SyDagProcessFlow> tempList = list.stream().skip((index-1)*size).limit(size).collect(Collectors.toList());
            this.baseMapper.insertBatchSomeColumn(tempList);
        }
    }
    /**
    * 单条插入DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public void insertSyDagProcessFlow(SyDagProcessFlowAddReqVo vo)
    {
        SyDagProcessFlow model = new SyDagProcessFlow();
        BeanUtil.copyProperties(vo,model);
        this.baseMapper.insert(model);
    }
    /**
    * 更新DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int updateSyDagProcessFlow(SyDagProcessFlowEditReqVo vo)
    {
        SyDagProcessFlow model = new SyDagProcessFlow();
        BeanUtil.copyProperties(vo,model);
        int r = this.baseMapper.updateById(model);
        if(r != 1)
        {
            throw new BusinessException("DAG执行实例流程表更新失败!");
        }
        return r;
    }
    /**
    * 单条查询DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public SyDagProcessFlowResVo selectSyDagProcessFlowById(SyDagProcessFlowDetailsReqVo vo)
    {
        SyDagProcessFlow model = new SyDagProcessFlow();
        BeanUtil.copyProperties(vo,model);
        SyDagProcessFlow res = this.baseMapper.selectById(model);
        SyDagProcessFlowResVo resVo = new SyDagProcessFlowResVo();
        BeanUtil.copyProperties(res,resVo);
        return resVo;
    }
    /**
    * 删除DAG执行实例流程表
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public int deleteSyDagProcessFlowById(SyDagProcessFlowDeleteReqVo vo)
    {
        SyDagProcessFlow model = new SyDagProcessFlow();
        BeanUtil.copyProperties(vo,model);
        int r = this.baseMapper.deleteById(model);
        if(r != 1)
        {
            throw new BusinessException("DAG执行实例流程表删除失败!");
        }
        return r;
    }
    /**
    * 分页获取DAG执行实例流程表结果集
    * @param vo 请求参数
    * @return 结果集
    */
    @Override
    public PageResult<SyDagProcessFlowListResVo>  selectSyDagProcessFlowPageList(SyDagProcessFlowListReqVo vo){

        Page<SyDagProcessFlowListResVo> page = new Page<>(vo.getPageIndex(),vo.getPageSize());
        Page<SyDagProcessFlowListResVo> results = this.baseMapper.selectSyDagProcessFlowPageList(page,vo);
        PageResult<SyDagProcessFlowListResVo>  pageResult = new PageResult<>();

        return pageResult.convertPage(results);
    }

    @Override
    public List<SyDagProcessFlow> selectByProcessId(String processId) {
        return this.lambdaQuery()
                .eq(SyDagProcessFlow::getProcessId, processId)
                .orderByAsc(SyDagProcessFlow::getProcessFlowId)
                .list();
    }

    @Override
    public SyDagProcessFlow selectFirstPendingByProcessId(String processId) {
        return this.lambdaQuery()
                .eq(SyDagProcessFlow::getProcessId, processId)
                .eq(SyDagProcessFlow::getStatus, DagProcessStatusConstant.STATUS_PENDING)
                .orderByAsc(SyDagProcessFlow::getProcessFlowId)
                .last("LIMIT 1")
                .one();
    }

    @Override
    public SyDagProcessFlow selectFirstExecutableByProcessId(String processId) {
        return this.lambdaQuery()
                .eq(SyDagProcessFlow::getProcessId, processId)
                .in(SyDagProcessFlow::getStatus,
                    DagProcessStatusConstant.STATUS_PENDING,
                   DagProcessStatusConstant.STATUS_RUNNING,
                    DagProcessStatusConstant.STATUS_FAILED)
                .orderByAsc(SyDagProcessFlow::getProcessFlowId)
                .last("LIMIT 1")
                .one();
    }

    @Override
    public SyDagProcessFlow selectByProcessIdAndNodeCode(String processId, String nodeCode) {
        return this.lambdaQuery()
                .eq(SyDagProcessFlow::getProcessId, processId)
                .eq(SyDagProcessFlow::getNodeCode, nodeCode)
                .orderByAsc(SyDagProcessFlow::getProcessFlowId)
                .last("LIMIT 1")
                .one();
    }
}
