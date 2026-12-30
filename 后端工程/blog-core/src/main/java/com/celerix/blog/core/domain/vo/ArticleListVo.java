package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ArticleListVo {

    private Long id;


    //标题
    private String title;


    //文章摘要
    private String summary;

    // 新增字段：文章总字数
    private Integer wordCount;

    //所属分类Id
    private Long categoryId;

    //所属分类名
    private String categoryName;

    // 新增标签列表
    private List<TagVo> tags;

    //缩略图
    private String thumbnail;


    //访问量
    private Long viewCount;

    //状态
    private String status;

    //置顶
    private String isTop;

    private Date createTime;


}
