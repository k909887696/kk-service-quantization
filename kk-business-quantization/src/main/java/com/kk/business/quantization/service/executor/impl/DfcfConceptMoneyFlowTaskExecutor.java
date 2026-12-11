package com.kk.business.quantization.service.executor.impl;

import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.dao.mapper.ConceptMoneyFlowMapper;
import com.kk.business.quantization.model.po.dfcf.DfcfConceptDailyVo;
import com.kk.business.quantization.model.po.dfcf.DfcfConceptMoneyFlowVo;
import com.kk.business.quantization.model.po.dfcf.DfcfData;
import com.kk.business.quantization.model.po.tushare.ConceptVo;
import com.kk.business.quantization.service.IConceptMoneyFlowService;
import com.kk.business.quantization.service.IConceptService;
import com.kk.business.quantization.service.ITradeCalService;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.IDfcfDataApi;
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
 * 东方财富概念资金流向息任务执行器
 */
@Service("DfcfConceptMoneyFlowTaskExecutor")
@Slf4j
public class DfcfConceptMoneyFlowTaskExecutor implements ITaskExecutor {

    @Resource
    public IDfcfDataApi dfcfDataApi;
    @Resource
    public IConceptMoneyFlowService conceptMoneyFlowService;

    @Resource
    public IConceptService conceptService;
    @Resource
    public ITradeCalService tradeCalService;

    /**
     * 下载数据
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        DfcfConceptMoneyFlowVo vo = (DfcfConceptMoneyFlowVo) JsonUtil.parseObject(params,DfcfConceptMoneyFlowVo.class);
        List<ConceptMoneyFlow> data = new ArrayList<>();

        if((vo.getIds()==null || vo.getIds().size()<=0) && StringUtils.isBlank(vo.getConceptId()))
            return ;
        if(vo.getIds() ==null)
        {
            vo.setIds(new ArrayList<>());
        }
        if(StringUtils.isNotBlank(vo.getConceptId()))
            vo.getIds().add(vo.getConceptId());
        for (String id : vo.getIds())
        {
            if(StringUtils.isBlank(id))
                continue;
            vo.setConceptId(id);
            DfcfData<ConceptMoneyFlow> res =  dfcfDataApi.conceptMoneyFlow(vo);
            if(res != null) {
                data.addAll(res.getData());
            }
        }

        //插入db
        conceptMoneyFlowService.insertConceptMoneyFlowBatchSomeColumn(data);
    }
}
