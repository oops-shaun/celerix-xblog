import request from './request';
import type { Result } from '@/types/api';
import type { PageVo } from '@/types/entity';

// 分页查询文章根评论
export const getRootCommentListApi = (articleId: number | string, pageNum: number, pageSize: number) => {
    return request.get<any, Result<PageVo<any>>>('/comment/rootArticleCommentList', {
        params: { articleId, pageNum, pageSize }
    });
};

// 分页查询子评论（回复）
export const getChildrenCommentListApi = (rootId: number, pageNum: number, pageSize: number) => {
    return request.get<any, Result<PageVo<any>>>('/comment/childrenCommentList', {
        params: { rootId, pageNum, pageSize }
    });
};

// 发表评论
export const addCommentApi = (data: any) => {
    return request.post<any, Result<any>>('/comment', data);
};

// 点赞评论
export const likeCommentApi = (commentId: number) => {
    return request.post<any, Result<any>>(`/comment/like`, null, {
        params: { commentId }
    });
};