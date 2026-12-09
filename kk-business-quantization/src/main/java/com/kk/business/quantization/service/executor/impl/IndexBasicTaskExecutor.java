package com.kk.business.quantization.service.executor.impl;

import com.kk.business.quantization.dao.entity.IndexBasic;
import com.kk.business.quantization.model.po.tushare.IndexBasicVo;
import com.kk.business.quantization.model.po.tushare.TushareData;
import com.kk.business.quantization.service.IIndexBasicService;
import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.third.ITushareDataApi;
import com.kk.common.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 指数基本信息
 */
@Service("IndexBasicTaskExecutor")
@Slf4j
public class IndexBasicTaskExecutor implements ITaskExecutor {

    @Resource
    public ITushareDataApi tushareDataApi;
    @Resource
    public IIndexBasicService indexBasicService;


    /**
     * 下载数据
     * @param params
     */
    @Override
    public void executeTask(CollectionTask task) {
        if (task == null) return;
        String params = task.getInvokeParams();
        if(StringUtils.isBlank(params)) return ;
        IndexBasicVo vo = (IndexBasicVo) JsonUtil.parseObject(params,IndexBasicVo.class);
        List<IndexBasic> data = new ArrayList<>();

        TushareData<IndexBasic> res =  tushareDataApi.indexBasic(vo);
        data.addAll(res.getData());
        //插入db
        indexBasicService.insertIndexBasicBatchSomeColumn(data);
    }


}
