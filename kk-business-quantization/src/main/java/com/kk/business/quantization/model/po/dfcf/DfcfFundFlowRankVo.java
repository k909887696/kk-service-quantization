package com.kk.business.quantization.model.po.dfcf;

import com.kk.common.base.model.BasePage;

/**
 * @Author: kk
 * 获取东方财富个股资金流榜单请求参数
 */
public class DfcfFundFlowRankVo extends BasePage {

    /**
     * 今日榜
     */
    public static final int PERIOD_TODAY = 1;
    /**
     * 3日榜
     */
    public static final int PERIOD_3_DAYS = 3;
    /**
     * 5日榜
     */
    public static final int PERIOD_5_DAYS = 5;
    /**
     * 10日榜
     */
    public static final int PERIOD_10_DAYS = 10;

    /**
     * 排名周期：1今日、3三日、5五日、10十日，默认1
     */
    private int period;

    /**
     * 是否升序，默认降序
     */
    private boolean sortAsc;

    /**
     * 市场过滤串，为空时使用沪深全部A股
     */
    private String fs;

    public int getPeriod() {
        if (period <= 0) {
            period = PERIOD_TODAY;
        }
        return period;
    }

    public void setPeriod(int period) {
        this.period = period;
    }

    public boolean isSortAsc() {
        return sortAsc;
    }

    public void setSortAsc(boolean sortAsc) {
        this.sortAsc = sortAsc;
    }

    public String getFs() {
        return fs;
    }

    public void setFs(String fs) {
        this.fs = fs;
    }

    @Override
    public int getPageSize() {
        if (super.getPageSize() <= 0) {
            super.setPageSize(100);
        }
        return super.getPageSize();
    }
}
