package com.celerix.blog.core.domain.dto;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(description = "修改友链状态dto")
public class ChangeLinkStatusDto {

    private Long id;

    private String status;

}
