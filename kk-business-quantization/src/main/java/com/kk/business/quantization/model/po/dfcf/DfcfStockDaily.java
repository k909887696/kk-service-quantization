package com.kk.business.quantization.model.po.dfcf;

import lombok.Data;

/**
 * @Author: kk
 * 东方财富个股K线（push2his kline/get）
 */
@Data
public class DfcfStockDaily {

    /**
     * 股票代码
     */
    private String tsCode;

    /**
     * 交易日期 f51
     */
    private String tradeDate;

    /**
     * 开盘价 f52
     */
    private Double open;

    /**
     * 收盘价 f53
     */
    private Double close;

    /**
     * 最高价 f54
     */
    private Double high;

    /**
     * 最低价 f55
     */
    private Double low;

    /**
     * 成交量（手）f56
     */
    private Double vol;

    /**
     * 成交额（元）f57
     */
    private Double amount;

    /**
     * 振幅（%）f58
     */
    private Double amplitude;

    /**
     * 涨跌幅（%）f59
     */
    private Double pctChg;

    /**
     * 涨跌额 f60
     */
    private Double change;

    /**
     * 换手率（%）f61
     */
    private Double turnoverRate;

    /**
     * 前收盘价，取接口 preKPrice；无该值时取上一根K线收盘价
     */
    private Double preClose;
}
