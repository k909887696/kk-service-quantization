package com.kk.api.quantization.controller.inn;


import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.annotation.Resource;
import com.kk.business.quantization.serviceapi.SyDagProcessFlowServiceApi;
import com.kk.common.base.model.PageResult;
import com.kk.common.web.model.ApiResult;
import com.kk.business.quantization.constant.ServiceSystemKey;
import com.kk.common.constant.SystemKey;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowAddReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowEditReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowDeleteReqVo;
/**
 * <p>
 * DAG执行实例流程表 内部接口
 * </p>
 *
 * @author kk
 * @since 2026-10-28
 */
@Tag(name = "/"+ ServiceSystemKey.ServiceName+"/"+SystemKey.ApiPrefixInn + "/v1/InnSyDagProcessFlow",description = "DAG执行实例流程表(内部接口)")
@RestController
@RequestMapping("/"+ ServiceSystemKey.ServiceName+"/"+SystemKey.ApiPrefixInn + "/v1/InnSyDagProcessFlow")
public class InnSyDagProcessFlowController {

    @Resource
    public SyDagProcessFlowServiceApi syDagProcessFlowServiceApi;

    @Operation(summary = "获取DAG执行实例流程表分页结果集", description = "获取DAG执行实例流程表分页结果集")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/getSyDagProcessFlowPageList")
    //@SaCheckPermission(value = {"v_menu_select_SyDagProcessFlow"})
    public ApiResult<PageResult<SyDagProcessFlowListResVo>> getSyDagProcessFlowPageList(
            @RequestBody SyDagProcessFlowListReqVo vo)   {
        return new ApiResult<>(syDagProcessFlowServiceApi.selectSyDagProcessFlowPageList(vo));
    }
    @Operation(summary = "删除DAG执行实例流程表", description = "删除DAG执行实例流程表")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/deleteSyDagProcessFlowById")
    //@SaCheckPermission(value={"v_btn_delete_SyDagProcessFlow"})
    public ApiResult<?> deleteSyDagProcessFlowById(
            @RequestBody SyDagProcessFlowDeleteReqVo vo)   {
        syDagProcessFlowServiceApi.deleteSyDagProcessFlowById(vo);
        return new ApiResult<>();
    }

    @Operation(summary = "插入DAG执行实例流程表", description = "插入DAG执行实例流程表")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/insertSyDagProcessFlow")
    //@SaCheckPermission(value={"v_btn_modify_SyDagProcessFlow"})
    public ApiResult<?> insertSyDagProcessFlow(
            @RequestBody SyDagProcessFlowAddReqVo vo)   {
        syDagProcessFlowServiceApi.insertSyDagProcessFlow(vo);
        return new ApiResult<>();
    }

    @Operation(summary = "更新DAG执行实例流程表", description = "更新DAG执行实例流程表")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/updateSyDagProcessFlow")
    //@SaCheckPermission(value={"v_btn_modify_SyDagProcessFlow"})
    public ApiResult<?> updateSyDagProcessFlow(
            @RequestBody SyDagProcessFlowEditReqVo vo)   {
        syDagProcessFlowServiceApi.updateSyDagProcessFlow(vo);
        return new ApiResult<>();
    }

    @Operation(summary = "查询DAG执行实例流程表详情", description = "查询DAG执行实例流程表详情")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/getSyDagProcessFlowDetails")
    //@SaCheckPermission(value={"inc_menu_select_SyDagProcessFlow"})
    public ApiResult< SyDagProcessFlowResVo > getSyDagProcessFlowDetails(
            @RequestBody SyDagProcessFlowDetailsReqVo vo)   {
        return new  ApiResult<>(syDagProcessFlowServiceApi.selectSyDagProcessFlowById(vo));
    }



}
