package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
//@ApiModel(description = "新增标签Dto")
public class AddTagDto {
    //标签名
    @NotBlank(message = "标签名不能为空")
    private String name;

    //备注
    private String remark;
}
