package com.celerix.blog.core.convert;
import com.celerix.blog.core.domain.dto.AddTagDto;
import com.celerix.blog.core.domain.dto.UpdateTagDto;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.domain.vo.TagVo;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TagConverter {

    List<TagVo> toTagVoList(List<Tag> tags);


    Tag toTag(AddTagDto addTagDto);
    Tag toTag(UpdateTagDto updateTagDto);
    TagVo toTagVo(Tag tag);
}
