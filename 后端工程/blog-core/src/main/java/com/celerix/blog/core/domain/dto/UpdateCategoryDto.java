package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateCategoryDto {
    @NotNull(message = "分类ID不能为空")
    private Long id;

    @NotBlank(message = "分类名称不能为空")
    private String name;

    /** 描述可为空，不需要校验 */
    private String description;

    /** 状态（0正常 1禁用） */
    @Pattern(regexp = "0|1", message = "状态必须为 0（正常） 或 1（禁用）")
    private String status;
}
