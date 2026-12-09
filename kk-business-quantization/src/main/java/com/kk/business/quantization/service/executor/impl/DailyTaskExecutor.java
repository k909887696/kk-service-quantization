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
    public List<CollectionTask> splitTask(CollectionPolicy policy) {
        DailyVo vo = (DailyVo) JsonUtil.parseObject(policy.getInvokeParams(),DailyVo.class);

        List<CollectionTask> list = new ArrayList<>();
        if(StringUtils.isBlank(vo.getTsCode()) && StringUtils.isBlank(vo.getTradeDate()))
        {
            int pageSize = 10000,pageIndex =1;
            StockBasicList4InnVo basePage = new StockBasicList4InnVo();
            basePage.setPageIndex(pageIndex);
            basePage.setPageSize(pageSize);
            PageResult<StockBasic> stockBasicPageResult = stockBasicService.getStockBasicPageResult(basePage);
            if(stockBasicPageResult !=null && stockBasicPageResult.getTotalCount()>0 )
            {
                List<StockBasic> stockBasicList = stockBasicPageResult.getResult();
                if(stockBasicPageResult.getTotalCount()>pageSize) {
                    long sbPage = stockBasicPageResult.getTotalCount() / pageSize;
                    if (sbPage * pageSize < stockBasicPageResult.getTotalCount()) {
                        sbPage++;
                    }
                    for (pageIndex++; pageIndex <= sbPage; pageIndex++) {
                        basePage.setPageIndex(pageIndex);
                        basePage.setPageSize(pageSize);
                        PageResult<StockBasic> tempS = stockBasicService.getStockBasicPageResult(basePage);
                        if(tempS!=null && tempS.getTotalCount()>0)
                        {
                            stockBasicList.addAll(tempS.getResult());
                        }
                    }
                }
                int splitPage = stockBasicList.size() / vo.getPageSize();
                if(splitPage * vo.getPageSize() < stockBasicList.size())
                {
                    splitPage ++;
                }
                for (int i =0;i<splitPage;i++)
                {
                   List<String> tsCodeList = stockBasicList.stream()
                           .skip(i*vo.getPageSize())
                           .limit(vo.getPageSize())
                           .map(StockBasic::getTsCode).collect(Collectors.toList());
                   vo.setIds(tsCodeList);
                   vo.setPageIndex(i+1);
                   CollectionTask task = buildTask(policy);
                   task.setInvokeParams(this.paramsHandler(JsonUtil.getJSONString(vo),policy));
                   list.add(task);
                }
            }
        }else {
            CollectionTask task = buildTask(policy);
            task.setInvokeParams(this.paramsHandler(task.getInvokeParams(),policy));
            list.add(task);
        }

        return list;
    }

    @Override
    public DagRunParams buildRunParams(DagRunParams params){
        //tushare日期入参为yyyyMMdd，tradeDate/startDate/endDate统一去掉"-"
        params.setTradeDate(DateUtil.formatDateParam(params.getTradeDate()));
        params.setStartDate(DateUtil.formatDateParam(params.getStartDate()));
        params.setEndDate(DateUtil.formatDateParam(params.getEndDate()));
        return params;
    }

    @Override
    public String paramsHandler(String params,CollectionPolicy policy) {
        if(StringUtils.isBlank(params)) return params;
        DailyVo vo = (DailyVo) JsonUtil.parseObject(params,DailyVo.class);

        if("today".equals(vo.getTradeDate()))
        {
            vo.setTradeDate(DateUtil.date2String(policy.getPreRunTime(),DateUtil.PATTERN_STANDARD08W));
        }
        return JsonUtil.getJSONString(vo);
    }
}
