package com.celerix.blog.core.convert;

import com.celerix.blog.core.domain.dto.AddArticleDto;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.vo.*;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;


import java.util.List;

// 使用componentModel = "spring"就可以像使用spring那样使用autowired注入使用
// 但具体使用直接用类名 ArticleConverter.INSTANCE 使用即可
@Mapper(componentModel = "spring")
public interface ArticleConverter {
    ArticleConverter INSTANCE = Mappers.getMapper(ArticleConverter.class);

    // Article -> VO
    ArticleListVo toListVo(Article article);

    // List<Article> -> List<VO>
    List<ArticleListVo> toListVos(List<Article> articles);

    // Article -> ArticleDetailVo
    ArticleDetailVo toDetailVo(Article article);

    List<HotArticleVo> toHotArticleVoList(List<Article> articles);

    Article toArticle(AddArticleDto addArticleDto);
}
