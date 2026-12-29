package com.kk.business.quantization.model.vobase.res;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 工具-日志查询 筛选项返回实体
 * </p>
 *
 * @author kk
 * @since 2026-12-29
 */
@Data
@Schema(description = "工具-日志查询筛选项返回实体")
public class LogOptionsResVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "可选系统（storeName）")
    private List<String> storeNames;

    @Schema(description = "可选日志等级（level）")
    private List<String> levels;
}
