package com.kk.business.quantization.model.po.dfcf;

import lombok.Data;

/**
 * @Author: kk
 * 东方财富个股历史逐日资金流（fflow/daykline/get）
 */
@Data
public class DfcfStockFundFlowHistory {

    /**
     * 股票代码
     */
    private String tsCode;

    /**
     * 交易日期 yyyy-MM-dd f51
     */
    private String tradeDate;

    /**
     * 主力净流入净额（元）f52
     */
    private Double mainNet;

    /**
     * 小单净流入净额（元）f53
     */
    private Double smallNet;

    /**
     * 中单净流入净额（元）f54
     */
    private Double mediumNet;

    /**
     * 大单净流入净额（元）f55
     */
    private Double largeNet;

    /**
     * 超大单净流入净额（元）f56
     */
    private Double superLargeNet;

    /**
     * 主力净占比（%）f57
     */
    private Double mainRatio;

    /**
     * 小单净占比（%）f58
     */
    private Double smallRatio;

    /**
     * 中单净占比（%）f59
     */
    private Double mediumRatio;

    /**
     * 大单净占比（%）f60
     */
    private Double largeRatio;

    /**
     * 超大单净占比（%）f61
     */
    private Double superLargeRatio;

    /**
     * 收盘价（元）f62
     */
    private Double closePrice;

    /**
     * 涨跌幅（%）f63
     */
    private Double pctChg;
}
