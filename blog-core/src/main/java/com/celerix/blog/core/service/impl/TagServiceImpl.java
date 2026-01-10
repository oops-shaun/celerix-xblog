package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.domain.dto.ArticleTagDto;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.domain.vo.TagVo;
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.service.TagService;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 标签表(Tag)表服务实现类
 *
 * @author celerix
 * @since 2026-01-10 11:28:26
 */
@Service("tagService")
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    // 根据文章IDs获取Tags
    @Override
    public Map<Long, List<TagVo>> getTagsMapByArticleIds(List<Long> articleIds) {
        if (CollectionUtils.isEmpty(articleIds)) {
            return Collections.emptyMap();
        }
        // 1. 调用 Mapper 获取扁平的 DTO 列表
        List<ArticleTagDto> tagDtos = baseMapper.selectTagsByArticleIds(articleIds);

        // 2. 内存分组：将 DTO 转换为 Map<文章ID, List<标签VO>>
        // 这是典型的 O(N) 复杂度处理方案，避免了循环查库
        return tagDtos.stream().collect(Collectors.groupingBy(
                ArticleTagDto::getArticleId,
                Collectors.mapping(dto -> {
                    TagVo vo = new TagVo();
                    vo.setId(dto.getTagId());
                    vo.setName(dto.getTagName());
                    return vo;
                }, Collectors.toList())
        ));
    }
}
