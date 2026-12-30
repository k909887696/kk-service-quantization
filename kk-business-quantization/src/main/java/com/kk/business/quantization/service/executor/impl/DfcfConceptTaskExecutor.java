package com.kk.business.quantization.service.executor.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kk.business.quantization.dao.entity.Concept;
import com.kk.business.quantization.dao.mapper.ConceptMapper;
import com.kk.business.quantization.model.po.dfcf.DfcfData;
import com.kk.business.quantization.model.po.tushare.ConceptVo;
import com.kk.business.quantization.service.IConceptService;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.IDfcfDataApi;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 东方财富概念基本信息任务执行器
 */
@Service("DfcfConceptTaskExecutor")
@Slf4j
public class DfcfConceptTaskExecutor implements ITaskExecutor {

    private static final Logger logger = LogManager.getLogger(DfcfConceptTaskExecutor.class);

    @Resource
    public IDfcfDataApi dfcfDataApi;
    @Resource
    public IConceptService conceptService;
    @Resource
    public ConceptMapper conceptMapper;


    /**
     * 下载数据
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String logKey = "DfcfConceptTaskExecutor;" + task.getObjectId() + ";" + task.getTaskId();
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        ConceptVo vo = (ConceptVo) JsonUtil.parseObject(params,ConceptVo.class);
        List<Concept> data = new ArrayList<>();

        DfcfData<Concept> res =  dfcfDataApi.concept(vo);
        if("cover".equals(vo.getUpdateType()))
        {
            LambdaQueryWrapper<Concept> query = new LambdaQueryWrapper<>();
            query.eq(Concept::getSrc,"90");
            conceptMapper.delete(query);
        }
        data.addAll(res.getData());

        LogUtil.info(logger, logKey, "东方财富概念基本信息任务返回概念个数 | count={}", data.size());
        
        //插入db
        conceptService.insertConceptBatchSomeColumn(data);
    }


}
