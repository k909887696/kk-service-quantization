package com.kk.business.quantization.config;

/**
 * 系统配置类，统一保存系统级固定参数，便于各处统一引用
 */
public class SystemConfig {

    /**
     * DAG主表重试间隔（单位：秒），异常重试及成功无cron时的兜底间隔共用
     */
    public static final int DAG_RETRY_DELAY_SECONDS = 10;

    /**
     * 执行失败次数上限（通用），失败累计达到该值时挂起并发送钉钉消息通知
     */
    public static final int MAX_RUN_COUNT = 20;

    /**
     * DAG执行实例失败次数上限，累计错误次数达到该值时挂起并发送钉钉消息通知
     */
    public static final int MAX_PROCESS_RUN_COUNT = 20;

    /**
     * DAG执行参数Today枚举的取数 cutoff（小时）：当天该时刻前当日日线尚未收盘，Today取前一天日期
     */
    public static final int DAG_TODAY_CUTOFF_HOUR = 17;

    /**
     * 调度任务默认调度渠道：入参渠道与invoke_type配置渠道都为空时使用
     */
    public static final String DEFAULT_TASK_CHANNEL = "0";
}