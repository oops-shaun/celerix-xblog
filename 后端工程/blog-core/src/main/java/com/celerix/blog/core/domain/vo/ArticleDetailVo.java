package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ArticleDetailVo {
    private Long id;

    //标题
    private String title;

    //文章内容
    private String content;

    //文章摘要
    private String summary;

    //所属分类Id
    private Long categoryId;

    //所属分类名
    private String categoryName;

    // 新增标签列表
    private List<TagVo> tags;

    //缩略图
    private String thumbnail;

    //置顶
    private String isTop;
    //评论
    private String isComment;
    //访问量
    private Long viewCount;
    //状态
    private String status;
    // 新增：评论总数
    private Long commentCount;

    // 新增：上一篇文章
    private NavArticleVo prevArticle;

    // 新增：下一篇文章
    private NavArticleVo nextArticle;

    private Long createBy;

    private Date createTime;

    // 🌟 新增：更新时间
    private Date updateTime;
}

