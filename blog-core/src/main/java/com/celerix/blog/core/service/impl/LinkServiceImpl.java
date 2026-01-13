package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.LinkConverter;
import com.celerix.blog.core.domain.dto.ChangeLinkStatusDto;
import com.celerix.blog.core.domain.dto.LinkDto;
import com.celerix.blog.core.domain.dto.SubmitLinkDto;
import com.celerix.blog.core.domain.entity.Link;
import com.celerix.blog.core.domain.vo.LinkListVo;
import com.celerix.blog.core.domain.vo.LinkVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.mapper.LinkMapper;
import com.celerix.blog.core.service.LinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 友链表(Link)表服务实现类
 *
 * @author celerix
 * @since 2025-12-22 22:53:39
 */
@Service("linkService")
@RequiredArgsConstructor
public class LinkServiceImpl extends ServiceImpl<LinkMapper, Link> implements LinkService {

    private final LinkConverter linkConverter;

    @Override
    public PageVo list(Integer pageNum, Integer pageSize) {
        // 分页查询友链列表
        LambdaQueryWrapper<Link> queryWrapper = new LambdaQueryWrapper<Link>();
        // 审核通过且通过创建时间降序排列
        queryWrapper
                .eq(Link::getStatus, SystemConstants.LINK_STATUS_NORMAL)
                .orderByDesc(Link::getCreateTime);
        // 创建分页对象
        Page<Link> linkPage = new Page<>(pageNum, pageSize);
        // 执行分页查询
        page(linkPage, queryWrapper);
        long total = linkPage.getTotal();
        List<Link> links = linkPage.getRecords();
        // 封装为vo
        List<LinkListVo> linkListVos = linkConverter.linkListToListVo(links);
        PageVo pageVo = new PageVo(linkListVos,total);

        return pageVo;
    }

    @Override
    public PageVo linkList(Integer pageNum, Integer pageSize, String name, String status) {
        // 分页查询友链列表
        LambdaQueryWrapper<Link> queryWrapper = new LambdaQueryWrapper<Link>();
        // 审核通过且通过创建时间降序排列
        queryWrapper
                .like(StringUtils.hasText(name), Link::getName, name)
                .like(StringUtils.hasText(status), Link::getStatus, status)
                .orderByDesc(Link::getCreateTime);
        // 创建分页对象
        Page<Link> linkPage = new Page<>(pageNum, pageSize);
        // 执行分页查询
        page(linkPage, queryWrapper);
        long total = linkPage.getTotal();
        List<Link> links = linkPage.getRecords();
        // 封装为vo
        List<LinkListVo> linkListVos = linkConverter.linkListToListVo(links);
        PageVo pageVo = new PageVo(linkListVos,total);

        return pageVo;
    }

    // 提交友链供审核
    @Override
    public boolean submitLink(SubmitLinkDto submitLinkDto) {
        Link link = linkConverter.submitLinkToLink(submitLinkDto);
        link.setStatus(SystemConstants.LINK_STATUS_WAIT);
        return save(link);
    }

    @Override
    public LinkVo linkDetail(Integer linkId) {
        Link link = getById(linkId);
        LinkVo linkVo = linkConverter.toLinkVo(link);
        return linkVo;
    }

    @Override
    public boolean addLink(LinkDto linkDto) {
        Link link = linkConverter.toLink(linkDto);
        return save(link);
    }

    @Override
    public boolean updateLink(LinkDto linkDto) {
        Link link = linkConverter.toLink(linkDto);
        return updateById(link);
    }

    @Override
    public boolean deleteLink(List<Integer> linkIds) {
        return removeByIds(linkIds);
    }

    @Override
    public boolean changeLinkStatus(ChangeLinkStatusDto changeLinkStatusDto) {
        Link link = linkConverter.toLink(changeLinkStatusDto);
        return updateById(link);
    }
}
