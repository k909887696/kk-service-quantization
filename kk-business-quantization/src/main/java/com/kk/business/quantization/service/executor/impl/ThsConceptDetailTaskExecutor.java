package com.kk.business.quantization.service.executor.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kk.business.quantization.dao.entity.CollectionPolicy;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.dao.entity.Concept;
import com.kk.business.quantization.dao.entity.ConceptDetail;
import com.kk.business.quantization.dao.mapper.ConceptDetailMapper;
import com.kk.business.quantization.model.po.tushare.ConceptDetailVo;
import com.kk.business.quantization.model.po.tushare.ConceptVo;
import com.kk.business.quantization.model.po.tushare.TushareData;
import com.kk.business.quantization.service.IConceptDetailService;
import com.kk.business.quantization.service.IConceptService;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.ITushareDataApi;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 概念基本信息任务执行器
 */
@Service("ThsConceptDetailTaskExecutor")
@Slf4j
public class ThsConceptDetailTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public IConceptDetailService conceptDetailService;
    @Resource
    public ConceptDetailMapper conceptDetailMapper;
    @Resource
    public IConceptService conceptService;


    /**
     * 下载数据
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        ConceptDetailVo vo = (ConceptDetailVo) JsonUtil.parseObject(params,ConceptDetailVo.class);
        List<ConceptDetail> data = new ArrayList<>();

        if((vo.getIds()==null || vo.getIds().size()<=0) && StringUtils.isBlank(vo.getId()))
            return ;
        if(vo.getIds() ==null)
        {
            vo.setIds(new ArrayList<>());
        }
        if(StringUtils.isNotBlank(vo.getId()))
            vo.getIds().add(vo.getId());
        for (String id : vo.getIds())
        {
            if(StringUtils.isBlank(id))
                continue;
            vo.setTsCode(id);
            TushareData<ConceptDetail> res =  tushareDataApi.thsMember(vo);
            data.addAll(res.getData());
        }

        if("cover".equals(vo.getUpdateType()))
        {
            LambdaQueryWrapper<ConceptDetail> query = new LambdaQueryWrapper<>();
            query.in(ConceptDetail::getConceptId,vo.getIds());
            conceptDetailMapper.delete(query);
        }

        //插入db
        conceptDetailService.insertConceptDetailBatchSomeColumn(data);
        conceptDetailMapper.updateSymbolByConceptIds(vo.getIds());
        conceptDetailMapper.updateConceptNameByConceptIds(vo.getIds());

    }

}
