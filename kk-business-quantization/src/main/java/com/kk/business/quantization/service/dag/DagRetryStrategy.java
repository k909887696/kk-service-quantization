package com.kk.business.quantization.service.dag;

import org.springframework.stereotype.Component;

/**
 * DAG节点重试策略
 * 参考微信支付成功回调的指数退避重试机制
 */
@Component
public class DagRetryStrategy {

    /**
     * 最大重试次数
     */
    public static final int MAX_RETRY_COUNT = 10;

    /**
     * 最大重试间隔（30分钟，单位：毫秒）
     */
    public static final long MAX_RETRY_DELAY_MS = 30 * 60 * 1000L;

    /**
     * 计算下次重试时间间隔
     * 使用指数退避算法：delay = min(2^retryCount * 1000, MAX_RETRY_DELAY_MS)
     * 
     * 重试间隔序列：2s, 4s, 8s, 16s, 32s, 64s, 128s, 256s, 512s, 1024s...
     * 
     * @param retryCount 当前重试次数
     * @return 下次重试的时间间隔（毫秒）
     */
    public long calculateRetryDelay(int retryCount) {
        if (retryCount < 0) {
            retryCount = 0;
        }
        long delay = (long) (Math.pow(2, retryCount) * 1000);
        return Math.min(delay, MAX_RETRY_DELAY_MS);
    }

    /**
     * 判断是否还可以继续重试
     * 
     * @param retryCount 当前重试次数
     * @return 是否还可以重试
     */
    public boolean canRetry(int retryCount) {
        return retryCount < MAX_RETRY_COUNT;
    }

    /**
     * 计算下次重试时间
     * 
     * @param retryCount 当前重试次数
     * @param baseTime   基准时间（毫秒时间戳）
     * @return 下次重试的时间戳（毫秒）
     */
    public long calculateNextRetryTime(int retryCount, long baseTime) {
        return baseTime + calculateRetryDelay(retryCount);
    }
}
