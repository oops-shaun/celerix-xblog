package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddArticleDto {

    private Long id;

    //标题
    @NotBlank(message = "文章标题不能为空，为本次人生体验命个名吧~")
    @Size(max = 200, message = "文章标题过长")
    private String title;


    //文章内容
    @NotBlank(message = "既然到这儿了，写点什么再发布吧~")
    private String content;


    //文章摘要
    @Size(max = 500, message = "文章摘要过长")
    private String summary;


    //所属分类id
    @NotNull(message = "请选择文章分类，记得给本文章找个好去处~")
    private Long categoryId;


    //标签
    private List<Long> tags;


    //缩略图
    private String thumbnail;


    //是否置顶（0否，1是）
    private String isTop;


    //状态（0已发布，1草稿）
    private String status;


    //是否允许评论 1是，0否
    private String isComment;


}
