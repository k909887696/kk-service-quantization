package com.kk.business.quantization.service.dag;

/**
 * 携带失败流程编码，在执行事务回滚后由上层处理失败记录。
 * @deprecated 已废弃，失败处理改由调度器在catch中直接记录，不再使用本类传递流程上下文。
 */
@Deprecated
public class DagProcessFlowExecutionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String processFlowId;

    public DagProcessFlowExecutionException(String processFlowId, Exception cause) {
        super(cause.getMessage(), cause);
        this.processFlowId = processFlowId;
    }

    public String getProcessFlowId() {
        return processFlowId;
    }

    public Exception getExecutionException() {
        return (Exception) getCause();
    }
}
