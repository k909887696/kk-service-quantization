package com.kk.business.quantization.service.executor.impl;

import com.kk.business.quantization.dao.entity.CollectionPolicy;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.dao.entity.Daily;
import com.kk.business.quantization.dao.entity.StockBasic;
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.model.po.tushare.TushareData;
import com.kk.business.quantization.model.vo.StockBasicList4InnVo;
import com.kk.business.quantization.service.IStockBasicService;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.model.po.tushare.DailyVo;
import com.kk.business.quantization.service.IDailyService;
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
import java.util.List;
import java.util.stream.Collectors;

/**
 * 日线行情任务执行器
 */
@Service("DailyTaskExecutor")
@Slf4j
public class DailyTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public IDailyService dailyService;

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
        DailyVo vo = (DailyVo) JsonUtil.parseObject(params,DailyVo.class);
        List<Daily> data = new ArrayList<>();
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
                TushareData<Daily> res =  tushareDataApi.daily(vo);
                data.addAll(res.getData());
            }
        }else {
            TushareData<Daily> res =  tushareDataApi.daily(vo);
            data.addAll(res.getData());
        }

        //插入db
        dailyService.insertDailyBatchSomeColumn(data);
    }

    @Override
    public DagRunParams buildRunParams(DagRunParams params){
        //tushare日期入参为yyyyMMdd，tradeDate/startDate/endDate统一去掉"-"
        params.setTradeDate(DateUtil.formatDateParam(params.getTradeDate()));
        params.setStartDate(DateUtil.formatDateParam(params.getStartDate()));
        params.setEndDate(DateUtil.formatDateParam(params.getEndDate()));
        return params;
    }
}
