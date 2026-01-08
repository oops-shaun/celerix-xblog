package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.SubmitLinkDto;
import com.celerix.blog.core.domain.entity.Link;
import com.celerix.blog.core.domain.vo.PageVo;


/**
 * 友链表(Link)表服务接口
 *
 * @author celerix
 * @since 2025-12-22 22:53:39
 */
public interface LinkService extends IService<Link> {

    PageVo linkList(Integer pageNum, Integer pageSize);

    boolean submitLink(SubmitLinkDto submitLinkDto);
}

