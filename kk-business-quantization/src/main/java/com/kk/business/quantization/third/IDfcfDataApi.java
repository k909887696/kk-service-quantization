package com.kk.business.quantization.third;

import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.po.dfcf.DfcfConceptDailyVo;
import com.kk.business.quantization.model.po.dfcf.DfcfConceptMoneyFlowVo;
import com.kk.business.quantization.model.po.dfcf.DfcfData;
import com.kk.business.quantization.model.po.dfcf.DfcfFundFlowHistoryVo;
import com.kk.business.quantization.model.po.dfcf.DfcfFundFlowRankVo;
import com.kk.business.quantization.model.po.dfcf.DfcfStockDaily;
import com.kk.business.quantization.model.po.dfcf.DfcfStockFundFlow;
import com.kk.business.quantization.model.po.dfcf.DfcfStockFundFlowHistory;
import com.kk.business.quantization.model.po.dfcf.DfcfStockKlineVo;
import com.kk.business.quantization.model.po.dfcf.DfcfStockQuote;
import com.kk.business.quantization.model.po.dfcf.DfcfStockQuoteVo;
import com.kk.business.quantization.model.po.tushare.ConceptDetailVo;
import com.kk.business.quantization.model.po.tushare.ConceptVo;

/**
 * @Author: kk
 * @Date: 2021/12/11 11:22
 *  对接 东方财富 数据接口
 */
public interface IDfcfDataApi {


    /**
     * 获取概念信息
     * @param vo
     * @return
     */
    DfcfData<Concept> concept(ConceptVo vo);

    /**
     * 获取概念明细信息
     * @param vo
     * @return
     */
    DfcfData<ConceptDetail> conceptDetail(ConceptDetailVo vo);

    /**
     * 获取东方财富概念日线行情
     * @param vo
     * @return
     */
    DfcfData<ConceptDaily> conceptDaily(DfcfConceptDailyVo vo);

    /**
     * 获取东方财富概念资金流向
     * @param vo
     * @return
     */
    DfcfData<ConceptMoneyFlow> conceptMoneyFlow(DfcfConceptMoneyFlowVo vo);

    /**
     * 获取东方财富个股实时行情（push2 stock/get）
     * @param vo
     * @return
     */
    DfcfStockQuote stockQuote(DfcfStockQuoteVo vo);

    /**
     * 获取东方财富个股K线（push2his kline/get）
     * @param vo
     * @return
     */
    DfcfData<DfcfStockDaily> stockDaily(DfcfStockKlineVo vo);

    /**
     * 获取东方财富个股资金流榜单（push2 clist/get，支持今日/3日/5日/10日）
     * @param vo
     * @return
     */
    DfcfData<DfcfStockFundFlow> stockFundFlowRank(DfcfFundFlowRankVo vo);

    /**
     * 获取东方财富个股历史逐日资金流（push2his fflow/daykline/get）
     * @param vo
     * @return
     */
    DfcfData<DfcfStockFundFlowHistory> stockFundFlowHistory(DfcfFundFlowHistoryVo vo);

}
