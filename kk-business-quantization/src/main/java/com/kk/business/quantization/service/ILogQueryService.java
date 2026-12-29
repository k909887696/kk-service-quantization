package com.kk.business.quantization.service;

import com.kk.business.quantization.model.vobase.req.LogDetailReqVo;
import com.kk.business.quantization.model.vobase.req.LogQueryReqVo;
import com.kk.business.quantization.model.vobase.res.LogOptionsResVo;
import com.kk.business.quantization.model.vobase.res.LogResVo;
import com.kk.common.base.model.PageResult;

/**
 * <p>
 * 工具-日志查询 服务类（Elasticsearch 日志集群）
 * </p>
 *
 * @author kk
 * @since 2026-12-29
 */
public interface ILogQueryService {

    /**
     * 分页获取日志结果集
     *
     * @param vo 请求参数
     * @return 结果集
     */
    PageResult<LogResVo> selectLogPageList(LogQueryReqVo vo);

    /**
     * 单条获取日志详情（含异常堆栈）
     *
     * @param vo 请求参数
     * @return 结果集
     */
    LogResVo selectLogDetail(LogDetailReqVo vo);

    /**
     * 获取指定环境下的日志筛选项（系统、日志等级）
     *
     * @param env 环境（dev/test）
     * @return 结果集
     */
    LogOptionsResVo selectLogFilterOptions(String env);
}
