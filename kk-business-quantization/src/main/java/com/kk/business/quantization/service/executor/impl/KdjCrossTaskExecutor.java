package com.kk.business.quantization.service.executor.impl;

import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.model.dto.DailyKdjDto;
import com.kk.business.quantization.model.po.tushare.DailyKdjVo;
import com.kk.business.quantization.model.vo.SearchDailyVo;
import com.kk.business.quantization.model.vo.StockBasicList4InnVo;
import com.kk.business.quantization.service.*;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.ITushareDataApi;
import com.kk.business.quantization.utils.StochasticOscillatorUtil;
import com.kk.common.base.model.PageResult;
import com.kk.common.exception.BusinessException;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 日线kdj交叉数据任务执行器
 */
@Service("KdjCrossTaskExecutor")
@Slf4j
public class KdjCrossTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public IDailyService dailyService;
    @Resource
    public IKdjCrossService kdjCrossService;
    @Resource
    public ITradeCalService tradeCalService;
    @Resource
    public IStockDayKdjService stockDayKdjService;
    @Resource
    public IStockBasicService stockBasicService;
    /**
     * 下载数据
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        DailyKdjVo vo = (DailyKdjVo) JsonUtil.parseObject(params,DailyKdjVo.class);
        List<KdjCross> data = new ArrayList<>();

        if(StringUtils.isBlank(vo.getTradeDate())) {
            throw new BusinessException("交易日期为空！");
        }
        if(StringUtils.isBlank(vo.getKdjType()))
            vo.setKdjType("9_3_3");
        String nowDateStr = StringUtils.isNotBlank(vo.getTradeDate()) ? vo.getTradeDate(): DateUtil.date2String(new Date(),DateUtil.PATTERN_STANDARD08W);
        TradeCal endOpenDate = tradeCalService.getRecentlyOpenByDay(nowDateStr,1,"desc");
        TradeCal startOpenDate = tradeCalService.getRecentlyOpenByDay(nowDateStr,2,"asc");
        SearchDailyVo svo = new SearchDailyVo();
        svo.setStartDate(startOpenDate.getCalDate());
        svo.setEndDate(endOpenDate.getCalDate());

        svo.setPageIndex(1);
        svo.setPageSize(50000);
        PageResult<DailyKdjDto> dailyKdjList = dailyService.getPageResultEx(svo);
        if(dailyKdjList==null||dailyKdjList.getTotalCount()<=0) return ;
        List<String> ids = dailyKdjList.getResult().stream().map(t->t.getTsCode()).collect(Collectors.toList());
        for (String code : ids)
        {
           List<DailyKdjDto> templist =  dailyKdjList.getResult().stream().filter(t->t.getTsCode().equals(code))
                   .sorted(Comparator.comparing(DailyKdjDto::getTradeDate))
                   .collect(Collectors.toList());
           String crossType = StochasticOscillatorUtil.IsKDJCrossAndType(templist);
           if(StringUtils.isNotBlank(crossType))
           {
               KdjCross kdjCross = new KdjCross();
               kdjCross.setCrossType(crossType);
               kdjCross.setTsCode(templist.get(1).getTsCode());
               kdjCross.setTradeDate(templist.get(1).getTradeDate());
               kdjCross.setAnalysisType(vo.getKdjType());
               data.add(kdjCross);
           }
        }
        //插入db
        kdjCrossService.insertKdjCrossBatchSomeColumn(data);
    }
    @Override
    public DagRunParams buildRunParams(DagRunParams params){
        //tushare日期入参为yyyyMMdd，tradeDate/startDate/endDate统一去掉"-"
        params.setTradeDate(DateUtil.formatDateParam(params.getTradeDate()));
        params.setStartDate(DateUtil.formatDateParam(params.getStartDate()));
        params.setEndDate(DateUtil.formatDateParam(params.getEndDate()));
        return params;
    }
    /**
     * 获取拆分股票代码列表：查询全部股票代码
     * @param task 待拆分的调度任务
     * @return 股票代码列表
     */
    @Override
    public List<String> getSplitIds(CollectionTask task) {
        int pageSize = 50000, pageIndex = 1;
        StockBasicList4InnVo basePage = new StockBasicList4InnVo();
        basePage.setPageIndex(pageIndex);
        basePage.setPageSize(pageSize);
        PageResult<StockBasic> stockBasicPageResult = stockBasicService.getStockBasicPageResult(basePage);
        if (stockBasicPageResult == null || stockBasicPageResult.getTotalCount() <= 0) {
            return null;
        }
        List<StockBasic> stockBasicList = stockBasicPageResult.getResult();
        if (stockBasicPageResult.getTotalCount() > pageSize) {
            long sbPage = stockBasicPageResult.getTotalCount() / pageSize;
            if (sbPage * pageSize < stockBasicPageResult.getTotalCount()) {
                sbPage++;
            }
            for (pageIndex++; pageIndex <= sbPage; pageIndex++) {
                basePage.setPageIndex(pageIndex);
                basePage.setPageSize(pageSize);
                PageResult<StockBasic> tempS = stockBasicService.getStockBasicPageResult(basePage);
                if (tempS != null && tempS.getTotalCount() > 0) {
                    stockBasicList.addAll(tempS.getResult());
                }
            }
        }
        return stockBasicList.stream().map(StockBasic::getTsCode).collect(Collectors.toList());
    }
}
