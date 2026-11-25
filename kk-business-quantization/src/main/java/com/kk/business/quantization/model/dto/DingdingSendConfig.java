package com.kk.business.quantization.model.dto;

import lombok.Data;
import java.util.List;

/**
 * 钉钉机器人发送配置统一结构类
 * 对应 dingding_setting.send_config 的 JSON 结构，键名与DingTalkUtil入参一致，后续新增配置项直接扩展字段
 */
@Data
public class DingdingSendConfig {

    /**
     * @的手机号列表
     */
    private List<String> atMobiles;

    /**
     * @的userId列表
     */
    private List<String> atUserIds;

    /**
     * 是否@所有人
     */
    private Boolean isAtAll;
}