package com.kk.business.quantization.service.dag;

import com.kk.business.quantization.constant.DagTradeDateEnum;
import com.kk.business.quantization.dao.entity.SyDagMain;
import com.kk.business.quantization.dao.entity.SyDagNode;
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.service.ISyDagNodeService;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.common.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * DAG执行参数运算类
 * 负责通过nodeCode反射获取ITaskExecutor实现类，运算执行实例全局参数
 */
@Slf4j
@Component
public class DagRunParamCalculator {

    @Resource
    private ISyDagNodeService syDagNodeService;
    @Resource
    private ApplicationContext applicationContext;

    /**
     * 计算执行实例全局参数
     * 通过nodeCode反射获取ITaskExecutor实现类，调用参数构建方法
     * @param dagMain DAG主表实体
     * @return 运算后的执行参数JSON
     */
    public String calculateRunParams(SyDagMain dagMain) {
        if (dagMain == null || StringUtils.isBlank(dagMain.getRunParams())) {
            return null;
        }

        // 解析基础参数
        DagRunParams params = (DagRunParams) JsonUtil.parseObject(dagMain.getRunParams(), DagRunParams.class);
        if (params == null) {
            return dagMain.getRunParams();
        }

        // 处理通用枚举值（如tradeDate = Today）
        processCommonEnums(params);

        // 通过nodeCode获取节点信息
        String nodeCode = dagMain.getNodeCode();
        if (StringUtils.isBlank(nodeCode)) {
            return JsonUtil.getJSONString(params);
        }

        SyDagNode dagNode = syDagNodeService.selectDagNodeByNodeCode(nodeCode);
        if (dagNode == null || StringUtils.isBlank(dagNode.getBeanId())) {
            return JsonUtil.getJSONString(params);
        }

        // 通过beanId反射获取ITaskExecutor实现类
        try {
            ITaskExecutor executor = (ITaskExecutor) applicationContext.getBean(dagNode.getBeanId());
            DagRunParams resultParams = executor.buildRunParams(params);
            return JsonUtil.getJSONString(resultParams);
        } catch (Exception e) {
            log.warn("获取任务执行器异常, beanId={}, nodeCode={}", dagNode.getBeanId(), nodeCode, e);
            return JsonUtil.getJSONString(params);
        }
    }

    /**
     * 处理通用枚举值
     * @param params DAG执行参数
     */
    private void processCommonEnums(DagRunParams params) {
        if (params == null) {
            return;
        }
        if (DagTradeDateEnum.TODAY.getCode().equals(params.getTradeDate())) {
            params.setTradeDate(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        }
    }
}
