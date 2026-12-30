package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddTagDto;
import com.celerix.blog.core.domain.dto.TagListDto;
import com.celerix.blog.core.domain.dto.UpdateTagDto;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.domain.vo.TagVo;

import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * 标签表(Tag)表服务接口
 *
 * @author celerix
 * @since 2026-01-10 11:28:26
 */
public interface TagService extends IService<Tag> {

    Map<Long, List<TagVo>> getTagsMapByArticleIds(List<Long> articleIds);
    // 查询所有tag名
    List<TagVo> getAllTags();

    PageVo pageTagList(Integer pageNum, Integer pageSize, TagListDto tagListDto);

    boolean addTag(AddTagDto addTagDto);

    boolean deleteTagByIds(Set<Integer> tagIds);

    TagVo getTagById(Long tagId);

    boolean updateTag(UpdateTagDto updateTagDto);
}

