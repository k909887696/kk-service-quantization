package com.kk.business.quantization.constant;

/**
 * DAG执行参数tradeDate枚举
 */
public enum DagTradeDateEnum {

    /**
     * 当天
     */
    TODAY("Today");

    private final String code;

    DagTradeDateEnum(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
