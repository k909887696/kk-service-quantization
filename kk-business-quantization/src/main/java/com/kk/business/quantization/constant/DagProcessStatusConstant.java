package com.kk.business.quantization.constant;

/**
 * DAG执行实例状态常量
 * 适用于：sy_dag_process_main、sy_dag_process_task、sy_dag_process_flow
 */
public class DagProcessStatusConstant {

    /**
     * 状态：待执行
     */
    public static final String STATUS_PENDING = "0";

    /**
     * 状态：执行中
     */
    public static final String STATUS_RUNNING = "1";

    /**
     * 状态：成功
     */
    public static final String STATUS_SUCCESS = "2";

    /**
     * 状态：失败
     */
    public static final String STATUS_FAILED = "3";

    /**
     * 状态：已挂起
     */
    public static final String STATUS_SUSPENDED = "4";

}
