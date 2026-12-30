package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.ChangeLinkStatusDto;
import com.celerix.blog.core.domain.dto.LinkDto;
import com.celerix.blog.core.domain.dto.SubmitLinkDto;
import com.celerix.blog.core.domain.entity.Link;
import com.celerix.blog.core.domain.vo.LinkVo;
import com.celerix.blog.core.domain.vo.PageVo;

import java.util.List;


/**
 * 友链表(Link)表服务接口
 *
 * @author celerix
 * @since 2025-12-22 22:53:39
 */
public interface LinkService extends IService<Link> {

    PageVo list(Integer pageNum, Integer pageSize);

    PageVo linkList(Integer pageNum, Integer pageSize, String name, String status);

    boolean submitLink(SubmitLinkDto submitLinkDto);

    LinkVo linkDetail(Integer linkId);

    boolean addLink(LinkDto linkDto);

    boolean updateLink(LinkDto linkDto);

    boolean deleteLink(List<Integer> linkIds);

    boolean changeLinkStatus(ChangeLinkStatusDto changeLinkStatusDto);
}

