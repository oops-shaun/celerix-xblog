package com.celerix.blog.core.domain.dto;

import io.swagger.annotations.ApiModel;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(description = "友链dto")
public class LinkDto {

    private Long id;
    @NotBlank(message = "友链名称不能为空")
    private String name;
    @NotBlank(message = "友链logo不能为空")
    private String logo;
    @NotBlank(message = "友链描述不能为空")
    private String description;
    // 网站地址
    @NotBlank(message = "友链地址不能为空")
    private String address;

    private String status;

}
