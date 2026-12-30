package com.celerix.blog.core.domain.dto;


import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor

public class AddCommentDto {

    // 评论类型（0文章评论，1友链评论）
    private String type;

    // 文章id
    private Long articleId;

    // 根评论id (如果是根评论则为-1)
    private Long rootId;

    // 回复目标评论id
    private Long toCommentId;

    // 回复目标用户id
    private Long toCommentUserId;

    @NotBlank(message = "评论内容不能为空")
    private String content;
}
