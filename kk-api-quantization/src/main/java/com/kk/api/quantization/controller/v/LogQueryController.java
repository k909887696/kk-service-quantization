package com.kk.api.quantization.controller.v;


import com.kk.business.quantization.model.vobase.req.LogDetailReqVo;
import com.kk.business.quantization.model.vobase.req.LogQueryReqVo;
import com.kk.business.quantization.model.vobase.res.LogOptionsResVo;
import com.kk.business.quantization.model.vobase.res.LogResVo;
import com.kk.business.quantization.service.ILogQueryService;
import com.kk.business.quantization.constant.ServiceSystemKey;
import com.kk.common.base.model.PageResult;
import com.kk.common.constant.SystemKey;
import com.kk.common.web.model.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 *  工具-日志查询 前端控制器
 * </p>
 *
 * @author kk
 * @since 2026-12-29
 */
@Tag(name = "/"+ServiceSystemKey.ServiceName+"/"+SystemKey.ApiPrefixLogin+"/v1/log_query",description = "工具-日志查询")
@ResponseBody
@RestController
@RequestMapping("/"+ServiceSystemKey.ServiceName+"/"+SystemKey.ApiPrefixLogin+"/v1/log_query")
public class LogQueryController {

    @Resource
    public ILogQueryService service;

    @Operation(summary = "获取日志分页结果集")
    @Parameters(  {
            @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "signature", description = "签名", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "timestamp", description = "时间戳", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/get_log_page_result")
    public ApiResult<PageResult<LogResVo>> getLogPageResult(@Valid @RequestBody LogQueryReqVo vo) {

        return new ApiResult(service.selectLogPageList(vo));

    }

    @Operation(summary = "获取日志详情（含异常堆栈）")
    @Parameters(  {
            @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "signature", description = "签名", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "timestamp", description = "时间戳", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/get_log_detail")
    public ApiResult<LogResVo> getLogDetail(@Valid @RequestBody LogDetailReqVo vo) {

        return new ApiResult(service.selectLogDetail(vo));

    }

    @Operation(summary = "获取日志筛选项（系统、日志等级）")
    @Parameters(  {
            @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "signature", description = "签名", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "timestamp", description = "时间戳", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
            @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/get_log_filter_options")
    public ApiResult<LogOptionsResVo> getLogFilterOptions(@RequestBody LogQueryReqVo vo) {

        return new ApiResult(service.selectLogFilterOptions(vo.getEnv()));

    }

}
