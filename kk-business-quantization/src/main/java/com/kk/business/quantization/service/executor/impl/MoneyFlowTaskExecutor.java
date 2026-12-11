package com.kk.business.quantization.service.executor.impl;

import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.po.tushare.DailyVo;
import com.kk.business.quantization.model.po.tushare.MoneyFlowVo;
import com.kk.business.quantization.model.po.tushare.TushareData;
import com.kk.business.quantization.model.vo.StockBasicList4InnVo;
import com.kk.business.quantization.service.IMoneyFlowService;
import com.kk.business.quantization.service.IStockBasicService;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.ITushareDataApi;
import com.kk.common.base.model.BasePage;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 个股资金流向任务执行器
 */
@Service("MoneyFlowTaskExecutor")
@Slf4j
public class MoneyFlowTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public IMoneyFlowService moneyFlowService;

    @Resource
    public IStockBasicService stockBasicService;

    /**
     * 下载tushare日线行情数据
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        MoneyFlowVo vo = (MoneyFlowVo) JsonUtil.parseObject(params,MoneyFlowVo.class);
        List<MoneyFlow> data = new ArrayList<>();
        if((StringUtils.isNotBlank(vo.getTsCode()) || (vo.getIds() !=null && vo.getIds().size() >0) )&& StringUtils.isBlank(vo.getTradeDate()))  //ts_code存在的情况 且 trade_date不存在
        {

            if(vo.getIds() ==null)
            {
                vo.setIds(new ArrayList<>());
            }
            if(StringUtils.isNotBlank(vo.getTsCode()))
                vo.getIds().add(vo.getTsCode());
            for (int i=0;i<vo.getIds().size();i++)
            {
                vo.setTsCode(vo.getIds().get(i));
                TushareData<MoneyFlow> res =  tushareDataApi.moneyFlow(vo);
                data.addAll(res.getData());
            }
        }else {
            TushareData<MoneyFlow> res =  tushareDataApi.moneyFlow(vo);
            data.addAll(res.getData());
        }

        //插入db
        moneyFlowService.insertMoneyFlowBatchSomeColumn(data);
    }
}
