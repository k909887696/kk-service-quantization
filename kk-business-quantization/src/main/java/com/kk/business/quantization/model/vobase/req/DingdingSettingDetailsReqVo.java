package com.kk.business.quantization.model.vobase.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p>
 * 钉钉群机器人配置查询详情实体
 * </p>
 *
 * @author kk
 * @since 2026-11-20
 */
@Data
@Schema(description = "钉钉群机器人配置查询详情实体")
public class DingdingSettingDetailsReqVo implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
    * 配置编号
    */
    @Schema(description = "配置编号")
    private String settingId;


}
