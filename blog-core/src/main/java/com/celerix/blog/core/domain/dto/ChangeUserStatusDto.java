package com.celerix.blog.core.domain.dto;

import lombok.Data;

@Data
public class ChangeUserStatusDto {
    private Long id;

    private String status;
}
