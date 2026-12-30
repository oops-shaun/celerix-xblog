package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.TagConverter;
import com.celerix.blog.core.domain.dto.AddTagDto;
import com.celerix.blog.core.domain.dto.ArticleTagDto;
import com.celerix.blog.core.domain.dto.TagListDto;
import com.celerix.blog.core.domain.dto.UpdateTagDto;
import com.celerix.blog.core.domain.entity.ArticleTag;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.domain.vo.TagVo;
import com.celerix.blog.core.mapper.ArticleTagMapper;
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.service.TagService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 标签表(Tag)表服务实现类
 */
@Service("tagService")
@RequiredArgsConstructor
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    private final TagConverter tagConverter;
    private final RedisCache redisCache;
    private final ArticleTagMapper articleTagMapper;

    @Override
    public Map<Long, List<TagVo>> getTagsMapByArticleIds(List<Long> articleIds) {
        if (CollectionUtils.isEmpty(articleIds)) {
            return Collections.emptyMap();
        }
        List<ArticleTagDto> tagDtos = baseMapper.selectTagsByArticleIds(articleIds);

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

    @Override
    public List<TagVo> getAllTags() {
        // 🌟 使用统一缓存常量
        List<TagVo> cachedList = redisCache.getCacheList(SystemConstants.REDIS_TAG_LIST_KEY);
        if (cachedList != null && !cachedList.isEmpty()) {
            return cachedList;
        }

        LambdaQueryWrapper<Tag> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Tag::getDelFlag, SystemConstants.NOT_DELETED);

        List<Tag> tagList = list(queryWrapper);
        List<TagVo> tagVoList = tagConverter.toTagVoList(tagList);

        if (!tagVoList.isEmpty()) {
            redisCache.setCacheList(SystemConstants.REDIS_TAG_LIST_KEY, tagVoList);
            redisCache.expire(SystemConstants.REDIS_TAG_LIST_KEY, 24, TimeUnit.HOURS);
        }

        return tagVoList;
    }

    @Override
    public PageVo pageTagList(Integer pageNum, Integer pageSize, TagListDto tagListDto) {
        LambdaQueryWrapper<Tag> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .like(StringUtils.hasText(tagListDto.getName()),Tag::getName, tagListDto.getName())
                .like(StringUtils.hasText(tagListDto.getRemark()),Tag::getRemark, tagListDto.getRemark());

        Page<Tag> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);

        return new PageVo(page.getRecords(), page.getTotal());
    }

    @Override
    public boolean addTag(AddTagDto addTagDto) {
        Tag tag = tagConverter.toTag(addTagDto);
        boolean result = save(tag);
        if (result) {
            // 🌟 联动作废
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_TAG_LIST_KEY);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 🌟 修复：必须增加事务
    public boolean deleteTagByIds(Set<Integer> tagIds){
        if (CollectionUtils.isEmpty(tagIds)) {
            return false;
        }

        // 🌟 核心修复：同步清理 blog_article_tag 关联表中的冗余数据
        LambdaQueryWrapper<ArticleTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ArticleTag::getTagId, tagIds);
        articleTagMapper.delete(wrapper);

        // 删除主表
        boolean result = removeByIds(tagIds);
        if (result) {
            // 联动作废
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_TAG_LIST_KEY);
        }
        return result;
    }

    @Override
    public TagVo getTagById(Long tagId) {
        Tag tag = getById(tagId);
        return tagConverter.toTagVo(tag);
    }

    @Override
    public boolean updateTag(UpdateTagDto updateTagDto) {
        Tag tag = tagConverter.toTag(updateTagDto);
        boolean result = updateById(tag);
        if (result) {
            // 🌟 作废缓存
            redisCache.deleteObject(SystemConstants.REDIS_TAG_LIST_KEY);
        }
        return result;
    }
}