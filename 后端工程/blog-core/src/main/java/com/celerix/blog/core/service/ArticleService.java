package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.AddArticleDto;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.vo.ArticleDetailVo;
import com.celerix.blog.core.domain.vo.HotArticleVo;
import com.celerix.blog.core.domain.vo.PageVo;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Set;


/**
 * 文章表(Article)表服务接口
 *
 * @author celerix
 * @since 2025-11-21 22:15:29
 */
public interface ArticleService extends IService<Article> {

    /**
     * 全量同步所有正常文章到 ES
     */
    void syncAllArticleToEs();

    PageVo listAll(Integer pageNum, Integer pageSize, String title, String summary);

    PageVo articleList(Integer pageNum, Integer pageSize);

    ArticleDetailVo getArticleDetail(Long id, Long tagId, Long categoryId);

    ArticleDetailVo getArticleDetailForAdmin(Long id);

    List<HotArticleVo> getHotArticleList();

    PageVo articleListByTagId(Long tagId, Integer pageNum, Integer pageSize);

    PageVo articleListByCategoryId(Long categoryId, Integer pageNum, Integer pageSize);

    boolean add(AddArticleDto article);

    boolean update(AddArticleDto articleDto);

    boolean delete(Set<Integer> articleIds);
}

