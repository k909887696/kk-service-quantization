package com.kk.business.quantization.constant;

/**
 * 钉钉群机器人配置编号枚举（对应dingding_setting表setting_id），便于各处统一引用，避免硬编码编号字符串
 */
public enum DingdingSettingEnum {

    /**
     * DAG执行器通知
     */
    DAG_EXCUTOR("DAGExcutor", "DAG执行器通知");

    /**
     * 配置编号（dingding_setting.setting_id）
     */
    private final String settingId;

    /**
     * 机器人名称说明
     */
    private final String name;

    DingdingSettingEnum(String settingId, String name) {
        this.settingId = settingId;
        this.name = name;
    }

    public String getSettingId() {
        return settingId;
    }

    public String getName() {
        return name;
    }
}