package com.kk.business.quantization.model.po.dfcf;

/**
 * @Author: kk
 * 获取东方财富个股实时行情请求参数
 */
public class DfcfStockQuoteVo {

    /**
     * 证券ID，格式 {市场}.{代码}，如 0.002371（深市）、1.603399（沪市）
     */
    private String secid;

    /**
     * 6位股票代码；secid 为空时按该代码自动推断市场
     */
    private String code;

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
}
