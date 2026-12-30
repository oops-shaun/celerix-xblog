import request from './request';
import type { Result } from '@/types/api';
import type { PageVo, Article, ArticleDetail, HotArticle } from '@/types/entity';

// 分页查询文章列表
export const getArticleListApi = (pageNum: number, pageSize: number) => {
    return request.get<any, Result<PageVo<Article>>>('/article/articleList', {
        params: { pageNum, pageSize }
    });
};

// 根据分类名分页查询文章列表
export const getArticleListByCategoryIdApi = (categoryId: number, pageNum: number, pageSize: number) => {
    return request.get<any, Result<PageVo<Article>>>('/article/categoryId', {
        params: { categoryId, pageNum, pageSize }
    });
};

// 根据标签名分页查询文章列表
export const getArticleListByTagIdApi = (tagId: number, pageNum: number, pageSize: number) => {
    return request.get<any, Result<PageVo<Article>>>('/article/tagId', {
        params: { tagId, pageNum, pageSize }
    });
};

// 查询热门文章
export const getHotArticleListApi = () => {
    return request.get<any, Result<HotArticle[]>>('/article/hotArticleList');
};

// 浏览文章详情（可传入 tagId/categoryId 以在对应范围内计算上一篇/下一篇）
export const getArticleDetailApi = (id: number, tagId?: number, categoryId?: number) => {
    return request.get<any, Result<ArticleDetail>>('/article/detail', {
        params: { id, tagId, categoryId }
    });
};