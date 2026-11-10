package com.kk.business.quantization.service.dag;

import com.kk.business.quantization.dao.entity.SyDagNode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.lang.reflect.Method;

/**
 * DAG节点反射执行器
 * 根据节点编码反射获取Spring Bean并执行对应方法
 */
@Slf4j
@Component
public class DagNodeExecutor {

    @Resource
    private ApplicationContext applicationContext;

    /**
     * 默认执行方法名
     */
    private static final String DEFAULT_METHOD_NAME = "dagRun";

    /**
     * 执行节点任务
     *
     * @param node   节点信息
     * @param params 执行参数（JSON字符串）
     * @return 执行结果
     * @throws Exception 执行异常
     */
    public Object execute(SyDagNode node, String params) throws Exception {
        if (node == null) {
            throw new IllegalArgumentException("节点信息不能为空");
        }

        String beanId = node.getBeanId();
        String methodName = node.getMethodName();
        if (methodName == null || methodName.isEmpty()) {
            methodName = DEFAULT_METHOD_NAME;
        }

        log.info("DAG节点执行开始: nodeCode={}, beanId={}, methodName={}",
                node.getNodeCode(), beanId, methodName);

        // 从Spring容器获取Bean
        Object bean = getBean(beanId);

        // 反射获取方法
        Method method = getMethod(bean, methodName);

        // 执行方法
        Object result;
        if (params == null || params.isEmpty()) {
            result = method.invoke(bean);
        } else {
            result = method.invoke(bean, params);
        }

        log.info("DAG节点执行完成: nodeCode={}", node.getNodeCode());
        return result;
    }

    /**
     * 执行节点任务（带参数类型匹配）
     *
     * @param node       节点信息
     * @param params     执行参数
     * @param paramClass 参数类型
     * @param <T>        参数类型泛型
     * @param <R>        返回类型泛型
     * @return 执行结果
     * @throws Exception 执行异常
     */
    public <T, R> R execute(SyDagNode node, T params, Class<T> paramClass) throws Exception {
        if (node == null) {
            throw new IllegalArgumentException("节点信息不能为空");
        }

        String beanId = node.getBeanId();
        String methodName = node.getMethodName();
        if (methodName == null || methodName.isEmpty()) {
            methodName = DEFAULT_METHOD_NAME;
        }

        log.info("DAG节点执行开始: nodeCode={}, beanId={}, methodName={}",
                node.getNodeCode(), beanId, methodName);

        // 从Spring容器获取Bean
        Object bean = getBean(beanId);

        // 反射获取方法
        Method method = bean.getClass().getMethod(methodName, paramClass);

        // 执行方法
        @SuppressWarnings("unchecked")
        R result = (R) method.invoke(bean, params);

        log.info("DAG节点执行完成: nodeCode={}", node.getNodeCode());
        return result;
    }

    /**
     * 从Spring容器中获取Bean
     */
    private Object getBean(String beanId) {
        try {
            return applicationContext.getBean(beanId);
        } catch (Exception e) {
            log.error("获取Spring Bean失败: beanId={}", beanId);
            throw new RuntimeException("任务执行器不存在: " + beanId + ", 请检查配置!");
        }
    }

    /**
     * 反射获取方法
     */
    private Method getMethod(Object bean, String methodName) throws NoSuchMethodException {
        try {
            // 先尝试获取带String参数的方法
            return bean.getClass().getMethod(methodName, String.class);
        } catch (NoSuchMethodException e) {
            // 再尝试获取无参方法
            try {
                return bean.getClass().getMethod(methodName);
            } catch (NoSuchMethodException e2) {
                log.error("找不到方法: class={}, methodName={}", bean.getClass().getName(), methodName);
                throw new NoSuchMethodException("找不到方法: " + bean.getClass().getName() + "." + methodName);
            }
        }
    }
}
