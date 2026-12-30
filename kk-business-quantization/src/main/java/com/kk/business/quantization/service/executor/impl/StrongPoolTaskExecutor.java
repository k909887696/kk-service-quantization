package com.kk.business.quantization.service.executor.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kk.business.quantization.constant.CorssTypeType;
import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.dto.*;
import com.kk.business.quantization.model.po.tushare.DailyKdjVo;
import com.kk.business.quantization.model.vo.*;
import com.kk.business.quantization.service.*;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.ITushareDataApi;
import com.kk.business.quantization.utils.StochasticOscillatorUtil;
import com.kk.business.quantization.utils.htmlUtil;
import com.kk.common.base.email.EmailSendMsg;
import com.kk.common.base.email.EmailUtil;
import com.kk.common.base.model.PageResult;
import com.kk.common.exception.BusinessException;
import com.kk.common.utils.DateUtil;
import com.kk.common.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import javax.swing.text.html.HTMLDocument;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 强势股池运算数据任务执行器
 */
@Service("StrongPoolTaskExecutor")
@Slf4j
public class StrongPoolTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public IDailyService dailyService;
    @Resource
    public IKdjCrossService kdjCrossService;
    @Resource
    public ITradeCalService tradeCalService;
    @Resource
    public IConceptDailyService conceptDailyService;
    @Resource
    public EmailUtil emailUtil;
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
        StrongPoolTaskExecutorVo vo = (StrongPoolTaskExecutorVo) JsonUtil.parseObject(params,StrongPoolTaskExecutorVo.class);

        if(StringUtils.isBlank(vo.getTradeDate())) {
            throw new BusinessException("交易日期为空！");
        }
        StringBuilder html = new StringBuilder();
        //获取强势概念
        List<String> conceptIds = new ArrayList<>();
        Date n = new Date();
        TradeCal startTradeCal = tradeCalService.getRecentlyOpenByDay(vo.getTradeDate(),20,"asc");
        TradeCal endTradeCal = tradeCalService.getRecentlyOpenByDay(vo.getTradeDate(),1,"desc");
        SearchDailyLeaderVo searchDailyLeaderVo = new SearchDailyLeaderVo();
        searchDailyLeaderVo.setStartDate(startTradeCal.getCalDate());
        searchDailyLeaderVo.setEndDate(endTradeCal.getCalDate());
        searchDailyLeaderVo.setPageIndex(1);
        searchDailyLeaderVo.setPageSize(20);
        PageResult<DailyLeaderDto> conceptLeaderList = conceptDailyService.selectConceptLeaderListByRange(searchDailyLeaderVo);
        LinkedHashMap head = new LinkedHashMap(){{
                        put("tsCode","代码");
                        put("name","名称");
                        put("high","区间最高价");
                        put("low","区间最低价");
                        put("startClose","开盘价");
                        put("endClose","收盘价");
                        put("rangePct","区间涨幅");
                        put("rollBackPct","区间回撤");
                        put("maxPct","区间最大涨幅");
        }};
        List<LinkedHashMap<String,Object>> dataList = new ArrayList<>();
        if(conceptLeaderList != null && conceptLeaderList.getResult() != null)
        {
            for(DailyLeaderDto dto : conceptLeaderList.getResult())
            {
                LinkedHashMap item = new LinkedHashMap(){{
                    put("tsCode",dto.getTsCode());
                    put("name",dto.getName());
                    put("high",dto.getHigh());
                    put("low",dto.getLow());
                    put("startClose",dto.getStartClose());
                    put("endClose",dto.getEndClose());
                    put("rangePct",dto.getRangePct());
                    put("rollBackPct",dto.getRollBackPct());
                    put("maxPct",dto.getMaxPct());
                    put("style","background-color: #50e3e3;");
                }};
                dataList.add(item);
                conceptIds.add(dto.getTsCode());
                searchDailyLeaderVo.setPageSize(5);
                searchDailyLeaderVo.setConceptId(dto.getTsCode());
                PageResult<DailyLeaderDto> stockLeaderList = dailyService.selectStockLeader(searchDailyLeaderVo);
                if(stockLeaderList !=null && stockLeaderList.getResult() !=null)
                {
                    for (DailyLeaderDto sdto : stockLeaderList.getResult()) {
                        LinkedHashMap sitem = new LinkedHashMap() {{
                            put("tsCode", sdto.getTsCode());
                            put("name", sdto.getName());
                            put("high", sdto.getHigh());
                            put("low", sdto.getLow());
                            put("startClose", sdto.getStartClose());
                            put("endClose", sdto.getEndClose());
                            put("rangePct", sdto.getRangePct());
                            put("rollBackPct", sdto.getRollBackPct());
                            put("maxPct", sdto.getMaxPct());
                        }};
                        dataList.add(sitem);
                    }
                }
            }
        }

        //获取强势概念下 kdj 运算的股票：强势概念为空时不能放开概念条件查询，否则会查出全市场股票
        if(!conceptIds.isEmpty())
        {
            SearchDailyVo stockBasicListVo = new SearchDailyVo();
            stockBasicListVo.setConceptIds(conceptIds);
            stockBasicListVo.setTradeDate(vo.getTradeDate());
            stockBasicListVo.setCrossType(CorssTypeType.UP);
            stockBasicListVo.setPageIndex(1);
            stockBasicListVo.setPageSize(30);
            PageResult<DailyKdjDto>  stockBasicListDtoPageResult = dailyService.getPageResultEx(stockBasicListVo);
            if(stockBasicListDtoPageResult != null && stockBasicListDtoPageResult.getResult() != null)
            {
                List<String> kdjCrossTsCodes = stockBasicListDtoPageResult.getResult().stream().map(t->t.getTsCode()).collect(Collectors.toList());

                LinkedHashMap stockHead = new LinkedHashMap(){{
                    put("tsCode","代码");
                    put("name","名称");
                    put("high","最高价");
                    put("low","最低价");
                    put("open","开盘价");
                    put("close","收盘价");
                    put("pctChg","涨幅");
                    put("amount","成交额 （千元）");

                }};
                List<LinkedHashMap<String,Object>> stockDataList = new ArrayList<>();

                for (DailyKdjDto sDto :stockBasicListDtoPageResult.getResult()) {


                            LinkedHashMap item = new LinkedHashMap() {
                                {
                                    put("tsCode", sDto.getTsCode());
                                    put("name", sDto.getName());


                                    put("high", sDto.getHigh());
                                    put("low", sDto.getLow());
                                    put("open", sDto.getOpen());
                                    put("close", sDto.getClose());
                                    put("pctChg", sDto.getPctChg());
                                    put("amount", sDto.getAmount());

                                }
                            };
                            stockDataList.add(item);



                }
                StringBuilder stockTable= htmlUtil.genHtmlTable(String.format("%s ~ %s 期间强势股中KDJ交叉点",startTradeCal.getCalDate(),endTradeCal.getCalDate()),stockHead,stockDataList);
                html.append(stockTable);
            }
        }
        else
        {
            log.warn("未查询到强势概念，跳过强势股中KDJ交叉点查询 | tradeDate={} | startDate={} | endDate={}",
                    vo.getTradeDate(), startTradeCal.getCalDate(), endTradeCal.getCalDate());
        }
        StringBuilder table= htmlUtil.genHtmlTable(String.format("%s ~ %s 期间强势股",startTradeCal.getCalDate(),endTradeCal.getCalDate()),head,dataList);


        html.append(table);
        EmailSendMsg msg = new EmailSendMsg();
        msg.setFrom("909887696@qq.com");
        msg.setText(html.toString());
        msg.setSubject("quantization-邮件通知");
        msg.setTo(new ArrayList<String>(){{add("909887696@qq.com");}});
        emailUtil.sendMimeMail(msg);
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
