package com.kk.api.quantization;

import com.kk.business.quantization.dao.entity.CollectionTask;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.utils.SerialNoUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.kk.business.quantization.constant.ServiceSystemKey;
import com.kk.common.constant.SystemKey;
import jakarta.annotation.Resource;

@SpringBootTest
class QuantizationApiApplicationTests {

    @Test
    void contextLoads() {

       System.out.println(SerialNoUtil.getSingleNextId("TK",8));
    }

    @Resource(name = "StrongPoolTaskExecutor")
    public ITaskExecutor strongPoolTaskExecutor;

    @Test
    public  void testExecutor()
    {
        CollectionTask task = new CollectionTask();
        task.setInvokeParams("{\"tradeDate\":\"20230821\"}");
        strongPoolTaskExecutor.executeTask(task);
    }

}
