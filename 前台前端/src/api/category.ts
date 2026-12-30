import request from './request';
import type { Result } from '@/types/api';
import type { PageVo, Category } from '@/types/entity';

// 分页查询分类列表
export const getCategoryListApi = (pageNum: number, pageSize: number) => {
    return request.get<any, Result<PageVo<Category>>>('/category/categoryList', {
        params: { pageNum, pageSize }
    });
};

// 查询所有分类名
export const getAllCategoryNamesApi = () => {
    return request.get<any, Result<Category[]>>('/category/allCategoryNames');
};