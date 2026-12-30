package com.celerix.blog.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.celerix.blog.core.domain.dto.ArticleTagDto;
import com.celerix.blog.core.domain.entity.Tag;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 标签表(Tag)表数据库访问层
 *
 * @author celerix
 * @since 2026-01-10 11:28:26
 */
public interface TagMapper extends BaseMapper<Tag> {
    /**
     * 根据文章ID集合批量查询文章对应的标签信息
     * @param articleIds 文章ID集合
     * @return 包含文章ID和标签信息的DTO列表
     */
    List<ArticleTagDto> selectTagsByArticleIds(@Param("articleIds") List<Long> articleIds);
}
