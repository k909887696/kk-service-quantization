package com.kk.business.quantization.model.po.dfcf;

/**
 * @Author: kk
 * 获取东方财富个股历史资金流请求参数
 */
public class DfcfFundFlowHistoryVo {

    /**
     * 证券ID，格式 {市场}.{代码}，如 0.002371（深市）、1.603399（沪市）
     */
    private String secid;

    /**
     * 6位股票代码；secid 为空时按该代码自动推断市场
     */
    private String code;

    /**
     * 指定交易日期（YYYYMMDD），为空表示不按单日过滤
     */
    private String tradeDate;

    /**
     * 起始日期（YYYYMMDD）
     */
    private String startDate;

    /**
     * 结束日期（YYYYMMDD）
     */
    private String endDate;

    /**
     * 获取数据量，默认5000；接口约返回最近120个交易日
     */
    private int limit;

    public String getSecid() {
        if (secid != null && secid.trim().length() > 0) {
            return secid;
        }
        if (code == null || code.trim().length() == 0) {
            return null;
        }
        String stockCode = code.trim();
        if (stockCode.startsWith("6") || stockCode.startsWith("9")) {
            return "1." + stockCode;
        }
        return "0." + stockCode;
    }

    public void setSecid(String secid) {
        this.secid = secid;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTradeDate() {
        return tradeDate;
    }

    public void setTradeDate(String tradeDate) {
        this.tradeDate = tradeDate;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public int getLimit() {
        if (limit <= 0) {
            limit = 5000;
        }
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }
}
