package com.kk.business.quantization.third.impl;

import com.kk.business.quantization.config.ThirdDataConfig;
import com.kk.business.quantization.constant.DfcfFieldsMap;
import com.kk.business.quantization.dao.entity.*;
import com.kk.business.quantization.model.po.dfcf.*;
import com.kk.business.quantization.model.po.tushare.ConceptDetailVo;
import com.kk.business.quantization.model.po.tushare.ConceptVo;
import com.kk.business.quantization.third.IDfcfDataApi;
import com.kk.business.quantization.utils.ThridDataUtils;
import com.kk.common.exception.BusinessException;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.LogUtil;
import com.kk.common.utils.MapperUtils;
import com.kk.common.utils.httpUtil;
import com.kk.common.web.advice.LogResponseAdvice;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;


import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: kk
 * @Date: 2021/12/11 11:26
 * 东方财富接口
 */
@Service
@Slf4j
public class DfcfDataApiImpl implements IDfcfDataApi {

    private Logger logger = LogManager.getLogger(LogResponseAdvice.class);
    @Resource
    public ThirdDataConfig thirdDataConfig;
    @Resource
    public MapperUtils mapperUtils;

    private String dfcfResutlHandler(String result,String cb)
    {

        if (StringUtils.isBlank(result)) {
            LogUtil.error(logger, "dfcfResutlHandler", "东方财富接口返回内容为空 | cb={}", cb);
            throw new BusinessException("东方财富接口返回内容为空！");
        }
        if (StringUtils.isNotBlank(cb)) {
            result = result.replace(cb,"");
        }
        result = result.replace("(","");
        result = result.replace(");","");
        return result;
    }

    /**
     * 获取概念信息
     * @param vo
     * @return
     */
    @Override
    public DfcfData<Concept> concept(ConceptVo vo)
    {
        Map<String, Object> params = new HashMap<>();

        String reqUrl = thirdDataConfig.getDfcfApiUrl()
                +"api/qt/clist/get?po=1&np=1&ut=bd1d9ddb04089700cf9c27f6f7426281&fltt=2&invt=2&fid=f3&fs=m:90+t:3+f:!50&=1584861859282&fields=f1,f2,f3,f4,f5,f6,f7,f8,f9,f10,f12,f13,f14,f15,f16,f17,f18,f20,f21,f23,f24,f25,f26,f22,f33,f11,f62,f128,f136,f115,f152,f124,f107,f104,f105,f140,f141,f207,f222"
                +String.format("&cb=%s&pn=1&pz=%s",thirdDataConfig.getDfcfCb(),5000);
        String resStr = httpUtil.httpRestRequest(params,reqUrl,String.class);
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());
        DfcfBaseRes resObj= (DfcfBaseRes) JsonUtil.parseObject(resStr,DfcfBaseRes.class);
        if (resObj == null || resObj.getData() == null || resObj.getData().getDiff() == null) {
            LogUtil.error(logger, "concept", "东方财富概念信息接口返回数据为空 | res={}", resStr);
            throw new BusinessException("概念基本信息未查询到任何数据！");
        }
        List<Map<String,Object>> diff = ThridDataUtils.dfcfMapTranferHandler(resObj.getData().getDiff(),DfcfFieldsMap.CODE_VALUE_MAP.get(DfcfFieldsMap.DFCF_CONCEPT),null);
        List<Concept> list = mapperUtils.map(diff,Concept.class);
        if (list == null || list.isEmpty()) {
            LogUtil.error(logger, "concept", "东方财富概念信息接口解析后数据为空 | res={}", resStr);
            throw new BusinessException("概念基本信息未查询到任何数据！");
        }
        DfcfData<Concept> res = new DfcfData<>();
        res.setData(list);
        res.setTotal(resObj.getData().getTotal());
        return res;
    }


    /**
     * 获取概念明细信息
     * @param vo
     * @return
     */
    public DfcfData<ConceptDetail> conceptDetail(ConceptDetailVo vo)
    {
        Map<String, Object> params = new HashMap<>();

        String reqUrl = thirdDataConfig.getDfcfApiUrl()
                +"api/qt/clist/get?po=1&np=1&ut=b2884a393a59ad64002292a3e90d46a5&fltt=2&invt=2&fid=f62&stat=1&fields=f12,f14,f2,f3,f62,f184,f66,f69,f72,f75,f78,f81,f84,f87,f204,f205,f124&rt=53019593&_=1590587801744"
                +String.format("&cb=%s&pn=%s&pz=%s&fs=b:%s",thirdDataConfig.getDfcfCb(),1,5000,vo.getId());
        String resStr = httpUtil.httpRestRequest(params,reqUrl,String.class);
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());
        DfcfBaseRes resObj= (DfcfBaseRes) JsonUtil.parseObject(resStr,DfcfBaseRes.class);
        if (resObj == null) {
            LogUtil.warn(logger, "conceptDetail", "东方财富概念明细接口返回解析为空 | conceptId={}", vo.getId());
            return null;
        }
        Map<String, Object> defaultFields = new HashMap<>();
        defaultFields.put("conceptId",vo.getId());
        if(resObj.getData()!=null && resObj.getData().getDiff() != null) {
            List<Map<String, Object>> diff = ThridDataUtils.dfcfMapTranferHandler(resObj.getData().getDiff(), DfcfFieldsMap.CODE_VALUE_MAP.get(DfcfFieldsMap.DFCF_CONCEPT_DETAIL), defaultFields);
            List<ConceptDetail> list = mapperUtils.map(diff, ConceptDetail.class);
            DfcfData<ConceptDetail> res = new DfcfData<>();
            res.setData(list);
            res.setTotal(resObj.getData().getTotal());
            return res;
        }else {
            return null;
        }
    }

    /**
     * 获取东方财富概念日线行情
     * @param vo
     * @return
     */
    public DfcfData<ConceptDaily> conceptDaily(DfcfConceptDailyVo vo)
    {
        Map<String, Object> params = new HashMap<>();

        String reqUrl = thirdDataConfig.getDfcfHisApiUrl()
                +"api/qt/stock/kline/get?ut=fa5fd1943c7b386f172d6893dbfba10b&fields1=f1%2Cf2%2Cf3%2Cf4%2Cf5&fields2=f51%2Cf52%2Cf53%2Cf54%2Cf55%2Cf56%2Cf57%2Cf58&klt=101&fqt=1&smplmt=1524.6&_=1590670510425"
                +String.format("&cb=%s&beg=%s&end=%s&lmt=%s&secid=%s",
                thirdDataConfig.getDfcfCb(),vo.getStartDate(),vo.getEndDate(),vo.getLimit(),"90."+vo.getConceptId());
        //&cb=jQuery112402670742210902033_1584861859279&beg=20211024&end=20211224&lmt=1000000&secid=90.BK0615
        LogUtil.info(logger,"conceptDaily","{}",reqUrl);
        String resStr = httpUtil.doPost(reqUrl,"",null);
        LogUtil.info(logger,"conceptDaily","{}",resStr);
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());
        DfcfHisBaseRes resObj= (DfcfHisBaseRes) JsonUtil.parseObject(resStr,DfcfHisBaseRes.class);
        LogUtil.info(logger,"conceptDaily","{}",JsonUtil.getJSONString(resObj));

        if(resObj.getData()!=null && resObj.getData().getKlines() != null) {
            List<Map<String, Object>> diff = ThridDataUtils.dfcfKlinesHandler(resObj.getData().getKlines(), DfcfFieldsMap.CODE_VALUE_MAP.get(DfcfFieldsMap.DFCF_CONCEPT_DAILY));
            List<ConceptDaily> list = mapperUtils.map(diff, ConceptDaily.class);
            if (list != null && list.size() > 0) {
                for (int i = 1; i < list.size(); i++) {
                    list.get(i).setTradeDate(list.get(i).getTradeDate().replace("-", ""));
                    list.get(i).setChange(list.get(i).getClose() - list.get(i - 1).getClose());
                    list.get(i).setPreClose(list.get(i - 1).getClose());
                    list.get(i).setPctChg(list.get(i).getChange() / list.get(i).getOpen() * 100);
                    list.get(i).setConceptId(resObj.getData().getCode());
                }
                list.remove(0);
            }
            DfcfData<ConceptDaily> res = new DfcfData<>();
            res.setData(list);
            res.setTotal(resObj.getData().getDktotal());

            return res;
        }else {
            return null;
        }
    }

    /**
     * 获取东方财富概念资金流向
     * @param vo
     * @return
     */
    public DfcfData<ConceptMoneyFlow> conceptMoneyFlow(DfcfConceptMoneyFlowVo vo)
    {
        Map<String, Object> params = new HashMap<>();

        String reqUrl = thirdDataConfig.getDfcfHisApiUrl()
                +"api/qt/stock/fflow/daykline/get?klt=101&fields1=f1,f2,f3,f7&fields2=f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61,f62,f63,f64,f65&ut=b2884a393a59ad64002292a3e90d46a5&_=1605620437221"
                +String.format("&cb=%s&lmt=%s&secid=%s",
                thirdDataConfig.getDfcfCb(),vo.getLimit(),"90."+vo.getConceptId());
        //&cb=jQuery112402670742210902033_1584861859279&secid=90.BK0615&lmt=10000
        String resStr = httpUtil.doPost(reqUrl,"",null);
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());
        DfcfHisBaseRes resObj= (DfcfHisBaseRes) JsonUtil.parseObject(resStr,DfcfHisBaseRes.class);
        if(resObj.getData()!=null && resObj.getData().getKlines() != null) {
            List<Map<String, Object>> diff = ThridDataUtils.dfcfKlinesHandler(resObj.getData().getKlines(), DfcfFieldsMap.CODE_VALUE_MAP.get(DfcfFieldsMap.DFCF_CONCEPT_MONEY_FLOW));
            List<ConceptMoneyFlow> list = mapperUtils.map(diff, ConceptMoneyFlow.class);
            if (list != null && list.size() > 0) {
                for (int i = 0; i < list.size(); i++) {
                    list.get(i).setTradeDate(list.get(i).getTradeDate().replace("-", ""));
                    list.get(i).setCode(resObj.getData().getCode());
                    list.get(i).setName(resObj.getData().getName());
                    list.get(i).setNetMfAmount(list.get(i).getBuyElgAmount() + list.get(i).getBuyLgAmount() + list.get(i).getBuyMdAmount() + list.get(i).getBuySmAmount());
                }
            }
            DfcfData<ConceptMoneyFlow> res = new DfcfData<>();
            res.setData(list);
            res.setTotal(resObj.getData().getDktotal());

            return res;
        }else{
            return null;
        }
    }

    /**
     * 获取东方财富个股实时行情（push2 stock/get）
     * @param vo
     * @return
     */
    @Override
    public DfcfStockQuote stockQuote(DfcfStockQuoteVo vo) {
        String secid = vo == null ? null : vo.getSecid();
        if (secid == null || secid.trim().length() == 0) {
            LogUtil.info(logger, "stockQuote", "secid is empty");
            return null;
        }

        String reqUrl = thirdDataConfig.getDfcfApiUrl()
                +"api/qt/stock/get?ut=fa5fd1943c7b386f172d6893dbfba10b&fltt=2&invt=2"
                +"&fields=f43,f44,f45,f46,f47,f48,f49,f50,f51,f52,f57,f58,f60,f71,f84,f85,f86,f116,f117,f161,f168,f169,f170"
                +String.format("&secid=%s&cb=%s",secid,thirdDataConfig.getDfcfCb());
        LogUtil.info(logger, "stockQuote", "{}", reqUrl);
        String resStr = httpUtil.doPost(reqUrl,"",null);
        if (resStr == null || resStr.trim().length() == 0) {
            return null;
        }
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());

        Map<String, Object> root = JsonUtil.fromJson2Map(resStr);
        if (root == null) {
            return null;
        }
        Object rc = root.get("rc");
        if (rc == null || ((Number) rc).intValue() != 0 || !(root.get("data") instanceof Map)) {
            return null;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) root.get("data");
        List<Map<String, Object>> diff = ThridDataUtils.dfcfMapTranferHandler(
                Collections.singletonList(data),
                DfcfFieldsMap.CODE_VALUE_MAP.get(DfcfFieldsMap.DFCF_STOCK_QUOTE), null);
        List<DfcfStockQuote> list = mapperUtils.map(diff, DfcfStockQuote.class);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    /**
     * 获取东方财富个股K线（push2his kline/get）
     * @param vo
     * @return
     */
    @Override
    public DfcfData<DfcfStockDaily> stockDaily(DfcfStockKlineVo vo) {
        String secid = vo == null ? null : vo.getSecid();
        if (secid == null || secid.trim().length() == 0) {
            return null;
        }
        String beg = vo.getStartDate() == null ? "" : vo.getStartDate();
        String end = vo.getEndDate() == null ? "" : vo.getEndDate();

        String reqUrl = thirdDataConfig.getDfcfHisApiUrl()
                +"api/qt/stock/kline/get?ut=fa5fd1943c7b386f172d6893dbfba10b&fltt=2&invt=2"
                +"&fields1=f1,f2,f3,f4,f5,f6"
                +"&fields2=f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61"
                +String.format("&klt=%s&fqt=%s&cb=%s&beg=%s&end=%s&lmt=%s&secid=%s",
                vo.getKlt(),vo.getFqt(),thirdDataConfig.getDfcfCb(),beg,end,vo.getLimit(),secid);
        LogUtil.info(logger, "stockDaily", "{}", reqUrl);
        String resStr = httpUtil.doPost(reqUrl,"",null);
        if (resStr == null || resStr.trim().length() == 0) {
            return null;
        }
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());
        DfcfHisBaseRes resObj = (DfcfHisBaseRes) JsonUtil.parseObject(resStr,DfcfHisBaseRes.class);
        if (resObj == null || resObj.getRc() != 0 || resObj.getData() == null
                || resObj.getData().getKlines() == null) {
            return null;
        }

        List<Map<String, Object>> diff = ThridDataUtils.dfcfKlinesHandler(
                resObj.getData().getKlines(),
                DfcfFieldsMap.CODE_VALUE_MAP.get(DfcfFieldsMap.DFCF_STOCK_DAILY));
        List<DfcfStockDaily> list = mapperUtils.map(diff, DfcfStockDaily.class);

        Double preKPrice = resObj.getData().getPreKPrice();
        Double lastClose = null;
        for (int i = 0; i < list.size(); i++) {
            DfcfStockDaily row = list.get(i);
            row.setTsCode(resObj.getData().getCode());
            if (i == 0 && preKPrice != null) {
                row.setPreClose(preKPrice);
            } else if (lastClose != null) {
                row.setPreClose(lastClose);
            }
            lastClose = row.getClose();
        }

        DfcfData<DfcfStockDaily> res = new DfcfData<>();
        res.setData(list);
        res.setTotal(resObj.getData().getDktotal());
        return res;
    }

    private static final String FUND_FLOW_FS =
            "m:0+t:6+f:!2,m:0+t:13+f:!2,m:0+t:80+f:!2,m:1+t:2+f:!2,m:1+t:23+f:!2,m:0+t:7+f:!2,m:1+t:3+f:!2";
    private static final String FUND_FLOW_UT = "b2884a393a59ad64002292a3e90d46a5";

    private String fundFlowPeriodKey(int period) {
        switch (period) {
            case DfcfFundFlowRankVo.PERIOD_3_DAYS:
                return DfcfFieldsMap.DFCF_STOCK_FUND_FLOW_3D;
            case DfcfFundFlowRankVo.PERIOD_5_DAYS:
                return DfcfFieldsMap.DFCF_STOCK_FUND_FLOW_5D;
            case DfcfFundFlowRankVo.PERIOD_10_DAYS:
                return DfcfFieldsMap.DFCF_STOCK_FUND_FLOW_10D;
            default:
                return DfcfFieldsMap.DFCF_STOCK_FUND_FLOW_TODAY;
        }
    }

    private String fundFlowFid(int period) {
        switch (period) {
            case DfcfFundFlowRankVo.PERIOD_3_DAYS:
                return "f267";
            case DfcfFundFlowRankVo.PERIOD_5_DAYS:
                return "f164";
            case DfcfFundFlowRankVo.PERIOD_10_DAYS:
                return "f174";
            default:
                return "f62";
        }
    }

    private String fundFlowDate(String date) {
        if (date == null || date.trim().length() == 0) {
            return null;
        }
        return date.trim().replace("-", "");
    }

    /**
     * 获取东方财富个股资金流榜单（push2 clist/get，支持今日/3日/5日/10日）
     * @param vo
     * @return
     */
    @Override
    public DfcfData<DfcfStockFundFlow> stockFundFlowRank(DfcfFundFlowRankVo vo) {
        DfcfFundFlowRankVo query = vo == null ? new DfcfFundFlowRankVo() : vo;
        int period = query.getPeriod();
        Map<String, String> fieldMap = DfcfFieldsMap.CODE_VALUE_MAP.get(fundFlowPeriodKey(period));
        if (fieldMap == null) {
            return null;
        }
        String fs = query.getFs() == null || query.getFs().trim().length() == 0
                ? FUND_FLOW_FS : query.getFs();
        String fields = String.join(",", fieldMap.keySet());

        String reqUrl = thirdDataConfig.getDfcfApiUrl()
                +"api/qt/clist/get?np=1&fltt=2&invt=2&ut="+FUND_FLOW_UT
                +String.format("&pn=%s&pz=%s&po=%s&fid=%s&fs=%s&fields=%s&cb=%s",
                query.getPageIndex(),query.getPageSize(),query.isSortAsc()?0:1,
                fundFlowFid(period),fs,fields,thirdDataConfig.getDfcfCb());
        LogUtil.info(logger, "stockFundFlowRank", "{}", reqUrl);
        String resStr = httpUtil.doPost(reqUrl,"",null);
        if (resStr == null || resStr.trim().length() == 0) {
            return null;
        }
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());
        DfcfBaseRes resObj = (DfcfBaseRes) JsonUtil.parseObject(resStr,DfcfBaseRes.class);
        if (resObj == null || resObj.getRc() != 0 || resObj.getData() == null
                || resObj.getData().getDiff() == null) {
            return null;
        }

        List<Map<String, Object>> diff = ThridDataUtils.dfcfMapTranferHandler(
                resObj.getData().getDiff(), fieldMap, null);
        List<DfcfStockFundFlow> list = mapperUtils.map(diff, DfcfStockFundFlow.class);
        for (DfcfStockFundFlow row : list) {
            row.setPeriod(period);
        }
        DfcfData<DfcfStockFundFlow> res = new DfcfData<>();
        res.setData(list);
        res.setTotal(resObj.getData().getTotal());
        return res;
    }

    /**
     * 获取东方财富个股历史逐日资金流（push2his fflow/daykline/get）
     * 接口忽略 beg/end/date，先取回全量再按日期本地过滤
     * @param vo
     * @return
     */
    @Override
    public DfcfData<DfcfStockFundFlowHistory> stockFundFlowHistory(DfcfFundFlowHistoryVo vo) {
        String secid = vo == null ? null : vo.getSecid();
        if (secid == null || secid.trim().length() == 0) {
            return null;
        }

        String reqUrl = thirdDataConfig.getDfcfHisApiUrl()
                +"api/qt/stock/fflow/daykline/get?klt=101"
                +"&fields1=f1,f2,f3,f7"
                +"&fields2=f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61,f62,f63,f64,f65"
                +String.format("&ut=%s&lmt=%s&cb=%s&secid=%s",
                FUND_FLOW_UT,vo.getLimit(),thirdDataConfig.getDfcfCb(),secid);
        LogUtil.info(logger, "stockFundFlowHistory", "{}", reqUrl);
        String resStr = httpUtil.doPost(reqUrl,"",null);
        if (resStr == null || resStr.trim().length() == 0) {
            return null;
        }
        resStr = dfcfResutlHandler(resStr,thirdDataConfig.getDfcfCb());
        DfcfHisBaseRes resObj = (DfcfHisBaseRes) JsonUtil.parseObject(resStr,DfcfHisBaseRes.class);
        if (resObj == null || resObj.getRc() != 0 || resObj.getData() == null
                || resObj.getData().getKlines() == null) {
            return null;
        }

        List<Map<String, Object>> diff = ThridDataUtils.dfcfKlinesHandler(
                resObj.getData().getKlines(),
                DfcfFieldsMap.CODE_VALUE_MAP.get(DfcfFieldsMap.DFCF_STOCK_FUND_FLOW_HISTORY));
        List<DfcfStockFundFlowHistory> list = mapperUtils.map(diff, DfcfStockFundFlowHistory.class);

        String tradeDate = vo == null ? null : fundFlowDate(vo.getTradeDate());
        String startDate = vo == null ? null : fundFlowDate(vo.getStartDate());
        String endDate = vo == null ? null : fundFlowDate(vo.getEndDate());
        List<DfcfStockFundFlowHistory> result = new ArrayList<>();
        for (DfcfStockFundFlowHistory row : list) {
            row.setTsCode(resObj.getData().getCode());
            String date = row.getTradeDate() == null ? null : fundFlowDate(row.getTradeDate());
            if (date == null) {
                continue;
            }
            if (tradeDate != null && !date.equals(tradeDate)) {
                continue;
            }
            if (startDate != null && date.compareTo(startDate) < 0) {
                continue;
            }
            if (endDate != null && date.compareTo(endDate) > 0) {
                continue;
            }
            result.add(row);
        }

        DfcfData<DfcfStockFundFlowHistory> res = new DfcfData<>();
        res.setData(result);
        res.setTotal(result.size());
        return res;
    }
}
