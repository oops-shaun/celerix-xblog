package com.celerix.blog.core.convert;

import com.celerix.blog.core.domain.dto.AddCommentDto;
import com.celerix.blog.core.domain.entity.Comment;
import com.celerix.blog.core.domain.vo.CommentVo;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CommentConverter {

    // DTO -> Entity (发表评论)
    Comment toComment(AddCommentDto addCommentDto);

    // Entity -> VO (单条转换)
    CommentVo toCommentVo(Comment comment);

    // List<Entity> -> List<VO> (列表查询)
    List<CommentVo> toCommentVoList(List<Comment> list);
}
