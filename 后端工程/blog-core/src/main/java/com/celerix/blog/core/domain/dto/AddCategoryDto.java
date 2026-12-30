package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddCategoryDto {
    @NotBlank(message = "分类名称不能为空")
    private String name;
    private String description;
    private String status;
}
