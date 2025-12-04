package com.celerix.blog.core.domain.dto;

import lombok.Data;

@Data
public class CommentListDto {
    private String commentType;
    private Long articleId;
    private Integer pageNum;
    private Integer pageSize;
}
