package com.celerix.blog.core.domain.vo;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
//@Accessors(chain = true)
public class CommentVo {
    private Long id;

    // 文章ID
    private Long articleId;

    // 根评论ID
    private Long rootId;

    // 评论内容
    private String content;

    // 评论人ID
    private Long createBy;

    // 评论人昵称
    private String username;

    // 评论人头像
    private String avatar;

    // 点赞数
    private Long likeCount;

    // 【新增】当前用户是否已点赞 (true:已赞, false:未赞)
    private Boolean isLiked;

    // IP属地
    private String address;

    // 回复目标评论ID
    private Long toCommentId;

    // 回复目标用户ID
    private Long toCommentUserId;

    // 回复目标用户昵称
    private String toCommentUserName;

    private Date createTime;

    // 【新增】子评论总数 (用于前端判断是否显示 "查看更多/下一页")
    private Long childrenCount;
}
