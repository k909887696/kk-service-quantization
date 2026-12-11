package com.kk.business.quantization.service.executor.impl;

import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.po.tushare.DailyBasicVo;
import com.kk.business.quantization.model.po.tushare.DailyVo;
import com.kk.business.quantization.model.po.tushare.TushareData;
import com.kk.business.quantization.model.vo.StockBasicList4InnVo;
import com.kk.business.quantization.service.IDailyBasicService;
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
import java.util.List;
import java.util.stream.Collectors;

/**
 * 个股每日指标任务执行器
 */
@Service("DailyBasicTaskExecutor")
@Slf4j
public class DailyBasicTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public IDailyBasicService dailyBasicService;

    @Resource
    public IStockBasicService stockBasicService;

    /**
     * 下载tushare 个股每日指标
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        DailyBasicVo vo = (DailyBasicVo) JsonUtil.parseObject(params,DailyBasicVo.class);
        List<DailyBasic> data = new ArrayList<>();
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
                TushareData<DailyBasic> res =  tushareDataApi.dailyBasic(vo);
                data.addAll(res.getData());
            }
        }else {
            TushareData<DailyBasic> res =  tushareDataApi.dailyBasic(vo);
            data.addAll(res.getData());
        }

        //插入db
        dailyBasicService.insertDailyBasicBatchSomeColumn(data);
    }
}
