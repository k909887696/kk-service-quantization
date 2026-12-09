package com.kk.business.quantization.constant;

/**
 * 任务执行器编码枚举（对应invoke_type.invoke_code与执行器Bean名称），
 * 统一维护代码中会主动生成调度任务的执行器编码，避免各处硬编码字符串
 */
public enum TaskExecutorCodeEnum {

    /**
     * DAG执行实例流程推进（拆分节点子任务、节点与实例流转）
     */
    DAG_PROCESS_MAIN("SyDagProcessMainTaskExecutor", "DAG执行实例流程推进"),

    /**
     * DAG执行实例子任务（按分页执行节点数据）
     */
    DAG_PROCESS_TASK("SyDagProcessTaskExecutor", "DAG执行实例子任务");

    /**
     * 执行器编码（invoke_type.invoke_code）
     */
    private final String code;

    /**
     * 执行器名称说明
     */
    private final String name;

    TaskExecutorCodeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }
}
