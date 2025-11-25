package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.vo.ArticleListVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.utils.BeanCopyUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文章表(Article)表服务实现类
 *
 * @author celerix
 * @since 2025-11-21 22:15:29
 */
@Service("articleService")
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements ArticleService {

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
        // 注意：这里通常需要将 Entity 转换为 VO
        List<ArticleListVo> articleListVos = BeanCopyUtils.copyBeanList(articles, ArticleListVo.class);
        PageVo pageVo = new PageVo(articleListVos, total);
        return pageVo;
    }
}
