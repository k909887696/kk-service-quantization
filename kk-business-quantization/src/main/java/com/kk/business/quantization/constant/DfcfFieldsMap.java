package com.kk.business.quantization.constant;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @Author: kk
 * @Date: 2021/12/11 14:59
 */
public class DfcfFieldsMap {

    /**
     *  东方财富 概念
     */
    public static final String DFCF_CONCEPT = "dfcf_concept";
    /**
     * 东方财富 概念明细
     */
    public static final String DFCF_CONCEPT_DETAIL = "dfcf_concept_detail";
    /**
     * 东方财富 概念日线行情
     */
    public static final String DFCF_CONCEPT_DAILY = "dfcf_concept_daily";
    /**
     * 东方财富 概念资金流向
     */
    public static final String DFCF_CONCEPT_MONEY_FLOW = "dfcf_concept_money_flow";
    /**
     * 东方财富 日线行情
     */
    public static final String DFCF_DAILY = "dfcf_daily";
    /**
     * 东方财富 个股实时行情
     */
    public static final String DFCF_STOCK_QUOTE = "dfcf_stock_quote";
    /**
     * 东方财富 个股K线
     */
    public static final String DFCF_STOCK_DAILY = "dfcf_stock_daily";
    /**
     * 东方财富 个股资金流今日榜
     */
    public static final String DFCF_STOCK_FUND_FLOW_TODAY = "dfcf_stock_fund_flow_today";
    /**
     * 东方财富 个股资金流3日榜
     */
    public static final String DFCF_STOCK_FUND_FLOW_3D = "dfcf_stock_fund_flow_3d";
    /**
     * 东方财富 个股资金流5日榜
     */
    public static final String DFCF_STOCK_FUND_FLOW_5D = "dfcf_stock_fund_flow_5d";
    /**
     * 东方财富 个股资金流10日榜
     */
    public static final String DFCF_STOCK_FUND_FLOW_10D = "dfcf_stock_fund_flow_10d";
    /**
     * 东方财富 个股历史逐日资金流
     */
    public static final String DFCF_STOCK_FUND_FLOW_HISTORY = "dfcf_stock_fund_flow_history";




    /********
     * flow type code-value key map
     */
    public static final Map<String, HashMap<String,String>> CODE_VALUE_MAP = new HashMap<>();

    static {
        CODE_VALUE_MAP.put(DFCF_CONCEPT,new HashMap<String,String>(){{
                    put("f12","code");
                    put("f14","name");
                    put("f13","src");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_CONCEPT_DETAIL,new HashMap<String,String>(){{
                    put("f12","symbol");

                    put("f14","name");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_CONCEPT_DAILY,new LinkedHashMap<String,String>(){{
                    put("tradeDate","");
                    put("open","");
                    put("close","");
                    put("high","");
                    put("low","");
                    put("vol","");
                    put("amount","");
                   /* put("f4","change");
                    put("f3","pctChg");
                    put("f5","vol");
                    put("f6","amount");*/
                }}
        );
        CODE_VALUE_MAP.put(DFCF_CONCEPT_MONEY_FLOW,new LinkedHashMap<String,String>(){{
                    put("tradeDate","");
                    put("null","");
                    put("buySmAmount","");
                    put("buyMdAmount","");
                    put("buyLgAmount","");
                    put("buyElgAmount","");

                }}
        );
        CODE_VALUE_MAP.put(DFCF_DAILY,new HashMap<String,String>(){{
                    put("f12","ts_code");
                    put("f14","name");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_STOCK_QUOTE,new HashMap<String,String>(){{
                    put("f57","code");
                    put("f58","name");
                    put("f43","price");
                    put("f44","high");
                    put("f45","low");
                    put("f46","open");
                    put("f47","vol");
                    put("f48","amount");
                    put("f49","outerVol");
                    put("f50","volRatio");
                    put("f51","limitUp");
                    put("f52","limitDown");
                    put("f60","preClose");
                    put("f71","avgPrice");
                    put("f84","totalShare");
                    put("f85","floatShare");
                    put("f86","quoteTime");
                    put("f116","totalMarketCap");
                    put("f117","floatMarketCap");
                    put("f161","innerVol");
                    put("f168","turnoverRate");
                    put("f169","change");
                    put("f170","pctChg");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_STOCK_DAILY,new LinkedHashMap<String,String>(){{
                    put("tradeDate","");
                    put("open","");
                    put("close","");
                    put("high","");
                    put("low","");
                    put("vol","");
                    put("amount","");
                    put("amplitude","");
                    put("pctChg","");
                    put("change","");
                    put("turnoverRate","");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_STOCK_FUND_FLOW_TODAY,new LinkedHashMap<String,String>(){{
                    put("f12","code");
                    put("f14","name");
                    put("f13","market");
                    put("f2","price");
                    put("f3","pctChg");
                    put("f62","netAmount");
                    put("f184","netRatio");
                    put("f66","superLargeNet");
                    put("f69","superLargeRatio");
                    put("f72","largeNet");
                    put("f75","largeRatio");
                    put("f78","mediumNet");
                    put("f81","mediumRatio");
                    put("f84","smallNet");
                    put("f87","smallRatio");
                    put("f124","quoteTime");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_STOCK_FUND_FLOW_3D,new LinkedHashMap<String,String>(){{
                    put("f12","code");
                    put("f14","name");
                    put("f13","market");
                    put("f2","price");
                    put("f127","pctChg");
                    put("f267","netAmount");
                    put("f268","netRatio");
                    put("f269","superLargeNet");
                    put("f270","superLargeRatio");
                    put("f271","largeNet");
                    put("f272","largeRatio");
                    put("f273","mediumNet");
                    put("f274","mediumRatio");
                    put("f275","smallNet");
                    put("f276","smallRatio");
                    put("f124","quoteTime");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_STOCK_FUND_FLOW_5D,new LinkedHashMap<String,String>(){{
                    put("f12","code");
                    put("f14","name");
                    put("f13","market");
                    put("f2","price");
                    put("f109","pctChg");
                    put("f164","netAmount");
                    put("f165","netRatio");
                    put("f166","superLargeNet");
                    put("f167","superLargeRatio");
                    put("f168","largeNet");
                    put("f169","largeRatio");
                    put("f170","mediumNet");
                    put("f171","mediumRatio");
                    put("f172","smallNet");
                    put("f173","smallRatio");
                    put("f124","quoteTime");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_STOCK_FUND_FLOW_10D,new LinkedHashMap<String,String>(){{
                    put("f12","code");
                    put("f14","name");
                    put("f13","market");
                    put("f2","price");
                    put("f160","pctChg");
                    put("f174","netAmount");
                    put("f175","netRatio");
                    put("f176","superLargeNet");
                    put("f177","superLargeRatio");
                    put("f178","largeNet");
                    put("f179","largeRatio");
                    put("f180","mediumNet");
                    put("f181","mediumRatio");
                    put("f182","smallNet");
                    put("f183","smallRatio");
                    put("f124","quoteTime");
                }}
        );
        CODE_VALUE_MAP.put(DFCF_STOCK_FUND_FLOW_HISTORY,new LinkedHashMap<String,String>(){{
                    put("tradeDate","");
                    put("mainNet","");
                    put("smallNet","");
                    put("mediumNet","");
                    put("largeNet","");
                    put("superLargeNet","");
                    put("mainRatio","");
                    put("smallRatio","");
                    put("mediumRatio","");
                    put("largeRatio","");
                    put("superLargeRatio","");
                    put("closePrice","");
                    put("pctChg","");
                    put("null","");
                    put("null","");
                }}
        );

    }

}
