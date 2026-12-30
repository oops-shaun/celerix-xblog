package com.celerix.blog.core.convert;

import com.celerix.blog.core.domain.dto.ChangeLinkStatusDto;
import com.celerix.blog.core.domain.dto.LinkDto;
import com.celerix.blog.core.domain.dto.SubmitLinkDto;
import com.celerix.blog.core.domain.entity.Link;
import com.celerix.blog.core.domain.vo.LinkListVo;
import com.celerix.blog.core.domain.vo.LinkVo;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface LinkConverter {

    List<LinkListVo> linkListToListVo(List<Link> links);

    Link submitLinkToLink(SubmitLinkDto submitLinkDto);

    LinkVo toLinkVo(Link link);

    Link toLink(LinkDto linkDto);
    Link toLink(ChangeLinkStatusDto linkDto);

}
