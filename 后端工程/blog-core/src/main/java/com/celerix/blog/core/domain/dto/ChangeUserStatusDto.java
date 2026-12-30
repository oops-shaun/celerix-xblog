package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChangeUserStatusDto {
    @NotNull(message = "用户id不能为空")
    private Long userId;

    private String status;
}
