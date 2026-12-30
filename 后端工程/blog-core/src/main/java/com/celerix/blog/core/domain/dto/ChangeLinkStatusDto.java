package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChangeLinkStatusDto {
    @NotNull(message = "友链id不能为空")
    private Long id;

    private String status;

}
