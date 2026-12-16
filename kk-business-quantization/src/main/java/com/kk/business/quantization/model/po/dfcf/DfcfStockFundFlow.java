package com.kk.business.quantization.model.po.dfcf;

import lombok.Data;

/**
 * @Author: kk
 * 东方财富个股资金流榜单行（clist/get）
 */
@Data
public class DfcfStockFundFlow {

    /**
     * 股票代码 f12
     */
    private String code;

    /**
     * 股票名称 f14
     */
    private String name;

    /**
     * 市场 f13：0深、1沪
     */
    private String market;

    /**
     * 最新价 f2
     */
    private Double price;

    /**
     * 区间涨跌幅：今日f3、3日f127、5日f109、10日f160
     */
    private Double pctChg;

    /**
     * 主力净流入净额（元）
     */
    private Double netAmount;

    /**
     * 主力净流入净占比（%）
     */
    private Double netRatio;

    /**
     * 超大单净额（元）
     */
    private Double superLargeNet;

    /**
     * 超大单净占比（%）
     */
    private Double superLargeRatio;

    /**
     * 大单净额（元）
     */
    private Double largeNet;

    /**
     * 大单净占比（%）
     */
    private Double largeRatio;

    /**
     * 中单净额（元）
     */
    private Double mediumNet;

    /**
     * 中单净占比（%）
     */
    private Double mediumRatio;

    /**
     * 小单净额（元）
     */
    private Double smallNet;

    /**
     * 小单净占比（%）
     */
    private Double smallRatio;

    /**
     * 数据时间戳（秒）f124
     */
    private Long quoteTime;

    /**
     * 排名周期：1今日、3三日、5五日、10十日
     */
    private Integer period;
}
