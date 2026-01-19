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
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.domain.vo.CategoryVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.domain.vo.TagVo;
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 标签表(Tag)表服务实现类
 *
 * @author celerix
 * @since 2026-01-10 11:28:26
 */
@Service("tagService")
@RequiredArgsConstructor
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    private final TagConverter tagConverter;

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

    // 分类页面：查询所有分类名
    @Override
    public List<TagVo> getAllTags() {
        // TODO：之后可优化为树形结构查询
        LambdaQueryWrapper<Tag> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Tag::getDelFlag, SystemConstants.NOT_DELETED);

        List<Tag> tagList = list(queryWrapper);
        List<TagVo> tagVoList = tagConverter.toTagVoList(tagList);
        return tagVoList;

    }
    @Override
    public PageVo pageTagList(Integer pageNum, Integer pageSize, TagListDto tagListDto) {
        LambdaQueryWrapper<Tag> queryWrapper = new LambdaQueryWrapper<>();
        // 模糊查询
        queryWrapper
                .like(StringUtils.hasText(tagListDto.getName()),Tag::getName, tagListDto.getName())
                .like(StringUtils.hasText(tagListDto.getRemark()),Tag::getRemark, tagListDto.getRemark());

        // 分页查询
        Page<Tag> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);

        // 封装数据
        PageVo pageVo = new PageVo(page.getRecords(), page.getTotal());
        return pageVo;
    }

    @Override
    public boolean addTag(AddTagDto addTagDto) {
        Tag tag = tagConverter.toTag(addTagDto);
        return save(tag);
    }

    @Override
    public boolean deleteTagByIds(Set<Integer> tagIds){
        return removeByIds(tagIds);
    }

    @Override
    public TagVo getTagById(Long tagId) {
        Tag tag = getById(tagId);
        TagVo tagVo = tagConverter.toTagVo(tag);
        return tagVo;
    }

    @Override
    public boolean updateTag(UpdateTagDto updateTagDto) {
        Tag tag = tagConverter.toTag(updateTagDto);
        return updateById(tag);
    }
}
