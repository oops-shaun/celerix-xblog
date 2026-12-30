package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChangeRoleStatusDto {
    @NotNull(message = "角色id不能为空")
    private Long id;

    private String status;
}
