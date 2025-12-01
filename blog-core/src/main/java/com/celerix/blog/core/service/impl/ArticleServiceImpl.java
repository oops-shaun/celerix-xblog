package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.ArticleConverter;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.ArticleDetailVo;
import com.celerix.blog.core.domain.vo.ArticleListVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文章表(Article)表服务实现类
 *
 * @author celerix
 * @since 2025-11-21 22:15:29
 */
@Service("articleService")
@RequiredArgsConstructor
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements ArticleService {

    private final ArticleConverter articleConverter;
    private final CategoryMapper categoryMapper;

    @Override
    public PageVo articleList(Integer pageNum, Integer pageSize) {
        // 1. 创建查询条件
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        // 仅查询正式发布的文章
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        // 2. 创建分页对象
        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        // 3. 执行分页查询
        page(articlePage, queryWrapper);
        // 4. 获取结果
        List<Article> articles = articlePage.getRecords();
        long total = articlePage.getTotal();
        // 5. 封装并返回 (PageVo 是您定义的通用分页返回对象)
        // 使用MapStruct来进行BeanCopy
        List<ArticleListVo> articleListVos = articleConverter.toListVos(articles);
        //List<ArticleListVo> articleListVos = BeanCopyUtils.copyBeanList(articles, ArticleListVo.class);
        return new PageVo(articleListVos, total);
    }

    @Override
    public ArticleDetailVo getArticleDetail(Long id) {
        // 1. 查询文章信息
        Article article = getById(id);

        // 2。 查询文章分类
        Category category = categoryMapper.selectById(article.getCategoryId());






        return null;
    }
}
