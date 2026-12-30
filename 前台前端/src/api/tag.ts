import request from './request';
import type { Result } from '@/types/api';
import type { Tag } from '@/types/entity';

// 查询所有标签名
export const getAllTagNamesApi = () => {
    return request.get<any, Result<Tag[]>>('/tag/allTagNames');
};