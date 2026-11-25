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
import com.kk.business.quantization.serviceapi.DingdingSettingServiceApi;
import com.kk.common.base.model.PageResult;
import com.kk.common.web.model.ApiResult;
import com.kk.business.quantization.constant.ServiceSystemKey;
import com.kk.common.constant.SystemKey;
import com.kk.business.quantization.model.vobase.req.DingdingSettingListReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingListResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingAddReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingEditReqVo;
import com.kk.business.quantization.model.vobase.res.DingdingSettingResVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDetailsReqVo;
import com.kk.business.quantization.model.vobase.req.DingdingSettingDeleteReqVo;
/**
 * <p>
 * 钉钉群机器人配置 内部接口
 * </p>
 *
 * @author kk
 * @since 2026-11-20
 */
@Tag(name = "/"+ ServiceSystemKey.ServiceName+"/"+SystemKey.ApiPrefixInn + "/v1/InnDingdingSetting",description = "钉钉群机器人配置(内部接口)")
@RestController
@RequestMapping("/"+ ServiceSystemKey.ServiceName+"/"+SystemKey.ApiPrefixInn + "/v1/InnDingdingSetting")
public class InnDingdingSettingController {

    @Resource
    public DingdingSettingServiceApi dingdingSettingServiceApi;

    @Operation(summary = "获取钉钉群机器人配置分页结果集", description = "获取钉钉群机器人配置分页结果集")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/getDingdingSettingPageList")
    //@SaCheckPermission(value = {"v_menu_select_DingdingSetting"})
    public ApiResult<PageResult<DingdingSettingListResVo>> getDingdingSettingPageList(
            @RequestBody DingdingSettingListReqVo vo)   {
        return new ApiResult<>(dingdingSettingServiceApi.selectDingdingSettingPageList(vo));
    }
    @Operation(summary = "删除钉钉群机器人配置", description = "删除钉钉群机器人配置")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/deleteDingdingSettingById")
    //@SaCheckPermission(value={"v_btn_delete_DingdingSetting"})
    public ApiResult<?> deleteDingdingSettingById(
            @RequestBody DingdingSettingDeleteReqVo vo)   {
        dingdingSettingServiceApi.deleteDingdingSettingById(vo);
        return new ApiResult<>();
    }

    @Operation(summary = "插入钉钉群机器人配置", description = "插入钉钉群机器人配置")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/insertDingdingSetting")
    //@SaCheckPermission(value={"v_btn_modify_DingdingSetting"})
    public ApiResult<?> insertDingdingSetting(
            @RequestBody DingdingSettingAddReqVo vo)   {
        dingdingSettingServiceApi.insertDingdingSetting(vo);
        return new ApiResult<>();
    }

    @Operation(summary = "更新钉钉群机器人配置", description = "更新钉钉群机器人配置")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/updateDingdingSetting")
    //@SaCheckPermission(value={"v_btn_modify_DingdingSetting"})
    public ApiResult<?> updateDingdingSetting(
            @RequestBody DingdingSettingEditReqVo vo)   {
        dingdingSettingServiceApi.updateDingdingSetting(vo);
        return new ApiResult<>();
    }

    @Operation(summary = "查询钉钉群机器人配置详情", description = "查询钉钉群机器人配置详情")
    @Parameters(  {
        @Parameter(name = "token", description = "身份令牌", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "source", description = "来源（app/web/minotor）", in = ParameterIn.HEADER, required = false),
        @Parameter(name = "version", description = "版本号（1.0.0）", in = ParameterIn.HEADER, required = false)
    })
    @PostMapping("/getDingdingSettingDetails")
    //@SaCheckPermission(value={"inc_menu_select_DingdingSetting"})
    public ApiResult< DingdingSettingResVo > getDingdingSettingDetails(
            @RequestBody DingdingSettingDetailsReqVo vo)   {
        return new  ApiResult<>(dingdingSettingServiceApi.selectDingdingSettingById(vo));
    }



}
