package com.kk.business.quantization.model.po.dfcf;

import lombok.Data;

/**
 * @Author: kk
 * 东方财富个股实时行情（push2 stock/get）
 */
@Data
public class DfcfStockQuote {

    /**
     * 股票代码 f57
     */
    private String code;

    /**
     * 股票名称 f58
     */
    private String name;

    /**
     * 最新价 f43
     */
    private Double price;

    /**
     * 最高价 f44
     */
    private Double high;

    /**
     * 最低价 f45
     */
    private Double low;

    /**
     * 今开价 f46
     */
    private Double open;

    /**
     * 成交量（手）f47
     */
    private Double vol;

    /**
     * 成交额（元）f48
     */
    private Double amount;

    /**
     * 外盘（手）f49
     */
    private Double outerVol;

    /**
     * 量比 f50
     */
    private Double volRatio;

    /**
     * 涨停价 f51
     */
    private Double limitUp;

    /**
     * 跌停价 f52
     */
    private Double limitDown;

    /**
     * 昨收价 f60
     */
    private Double preClose;

    /**
     * 均价 f71
     */
    private Double avgPrice;

    /**
     * 总股本 f84
     */
    private Double totalShare;

    /**
     * 流通股本 f85
     */
    private Double floatShare;

    /**
     * 行情时间戳（秒）f86
     */
    private Long quoteTime;

    /**
     * 总市值 f116
     */
    private Double totalMarketCap;

    /**
     * 流通市值 f117
     */
    private Double floatMarketCap;

    /**
     * 内盘（手）f161
     */
    private Double innerVol;

    /**
     * 换手率（%）f168
     */
    private Double turnoverRate;

    /**
     * 涨跌额 f169
     */
    private Double change;

    /**
     * 涨跌幅（%）f170
     */
    private Double pctChg;
}
