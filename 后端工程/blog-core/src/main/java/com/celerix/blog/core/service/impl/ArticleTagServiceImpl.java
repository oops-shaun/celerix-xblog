package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.domain.dto.ArticleTagDto;
import com.celerix.blog.core.domain.entity.ArticleTag;
import com.celerix.blog.core.domain.vo.TagVo;
import com.celerix.blog.core.mapper.ArticleTagMapper;
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.service.ArticleTagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文章标签关联表(ArticleTag)表服务实现类
 *
 * @author celerix
 * @since 2026-01-10 11:52:35
 */
@Service("articleTagService")
@RequiredArgsConstructor
public class ArticleTagServiceImpl extends ServiceImpl<ArticleTagMapper, ArticleTag> implements ArticleTagService {
}
