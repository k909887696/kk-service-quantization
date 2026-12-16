package com.kk.business.quantization.model.po.dfcf;

import com.kk.common.base.model.BasePage;

/**
 * @Author: kk
 * 获取东方财富个股K线请求参数
 */
public class DfcfStockKlineVo extends BasePage {

    /**
     * 证券ID，格式 {市场}.{代码}，如 0.002371（深市）、1.603399（沪市）
     */
    private String secid;

    /**
     * 6位股票代码；secid 为空时按该代码自动推断市场
     */
    private String code;

    /**
     * 开始日期（YYYYMMDD）
     */
    private String startDate;

    /**
     * 结束日期（YYYYMMDD）
     */
    private String endDate;

    /**
     * 获取数据量，默认5000
     */
    private int limit;

    /**
     * K线周期：101日线、102周线、103月线、1/5/15/30/60分钟，默认101
     */
    private int klt;

    /**
     * 复权方式：0不复权、1前复权、2后复权，默认0
     */
    private int fqt;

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

    public int getKlt() {
        if (klt <= 0) {
            klt = 101;
        }
        return klt;
    }

    public void setKlt(int klt) {
        this.klt = klt;
    }

    public int getFqt() {
        if (fqt < 0) {
            fqt = 0;
        }
        return fqt;
    }

    public void setFqt(int fqt) {
        this.fqt = fqt;
    }
}
