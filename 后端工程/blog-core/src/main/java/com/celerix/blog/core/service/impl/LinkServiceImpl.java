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
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service("linkService")
@RequiredArgsConstructor
public class LinkServiceImpl extends ServiceImpl<LinkMapper, Link> implements LinkService {

    private final LinkConverter linkConverter;
    private final RedisCache redisCache; // 🌟 引入 Redis

    @Override
    public PageVo list(Integer pageNum, Integer pageSize) {
        // 🌟 针对前台的友链请求，直接走 Redis 缓存 (友链通常只展示第一页的大全，所以这里把整个正常列表缓存起来)
        // 考虑到分页，我们把完整的 VO 列表缓存起来，在内存中分页，对数据库零压力
        List<LinkListVo> cachedLinks = redisCache.getCacheList(SystemConstants.REDIS_LINK_LIST_KEY);

        if (cachedLinks == null || cachedLinks.isEmpty()) {
            LambdaQueryWrapper<Link> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Link::getStatus, SystemConstants.LINK_STATUS_NORMAL)
                    .orderByDesc(Link::getCreateTime);

            List<Link> links = list(queryWrapper);
            cachedLinks = linkConverter.linkListToListVo(links);

            if (!cachedLinks.isEmpty()) {
                redisCache.setCacheList(SystemConstants.REDIS_LINK_LIST_KEY, cachedLinks);
                redisCache.expire(SystemConstants.REDIS_LINK_LIST_KEY, 24, TimeUnit.HOURS);
            }
        }

        // 在内存中执行分页
        int total = cachedLinks.size();
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        List<LinkListVo> pageList = fromIndex < total ? cachedLinks.subList(fromIndex, toIndex) : Collections.emptyList();

        return new PageVo(pageList, (long) total);
    }

    @Override
    public PageVo linkList(Integer pageNum, Integer pageSize, String name, String status) {
        // 后台的分页查询，不走缓存，直接查库
        LambdaQueryWrapper<Link> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(name), Link::getName, name)
                .like(StringUtils.hasText(status), Link::getStatus, status)
                .orderByDesc(Link::getCreateTime);

        Page<Link> linkPage = new Page<>(pageNum, pageSize);
        page(linkPage, queryWrapper);

        List<LinkListVo> linkListVos = linkConverter.linkListToListVo(linkPage.getRecords());
        return new PageVo(linkListVos, linkPage.getTotal());
    }

    @Override
    public boolean submitLink(SubmitLinkDto submitLinkDto) {
        Link link = linkConverter.submitLinkToLink(submitLinkDto);
        link.setStatus(SystemConstants.LINK_STATUS_WAIT);
        // 提交友链状态为待审核，不影响前台正常列表，无需清空缓存
        return save(link);
    }

    @Override
    public LinkVo linkDetail(Integer linkId) {
        Link link = getById(linkId);
        return linkConverter.toLinkVo(link);
    }

    @Override
    public boolean addLink(LinkDto linkDto) {
        Link link = linkConverter.toLink(linkDto);
        boolean result = save(link);
        if (result && SystemConstants.LINK_STATUS_NORMAL.equals(link.getStatus())) {
            redisCache.deleteObject(SystemConstants.REDIS_LINK_LIST_KEY); // 🌟 清理缓存
        }
        return result;
    }

    @Override
    public boolean updateLink(LinkDto linkDto) {
        Link link = linkConverter.toLink(linkDto);
        boolean result = updateById(link);
        if (result) {
            redisCache.deleteObject(SystemConstants.REDIS_LINK_LIST_KEY); // 🌟 清理缓存
        }
        return result;
    }

    @Override
    public boolean deleteLink(List<Integer> linkIds) {
        boolean result = removeByIds(linkIds);
        if (result) {
            redisCache.deleteObject(SystemConstants.REDIS_LINK_LIST_KEY); // 🌟 清理缓存
        }
        return result;
    }

    @Override
    public boolean changeLinkStatus(ChangeLinkStatusDto changeLinkStatusDto) {
        Link link = linkConverter.toLink(changeLinkStatusDto);
        boolean result = updateById(link);
        if (result) {
            redisCache.deleteObject(SystemConstants.REDIS_LINK_LIST_KEY); // 🌟 状态改变(通过审核/驳回)，清理缓存
        }
        return result;
    }
}