// src/api/link.ts
import request from './request';
import type { Result } from '@/types/api';
import type { LinkVo, PageVo, SubmitLinkDto } from '@/types/entity';

// 严格对齐后端 @GetMapping("/linkList") 接口
export const getLinkListApi = (pageNum: number, pageSize: number) => {
    return request.get<any, Result<PageVo<LinkVo>>>('/link/linkList', {
        params: { pageNum, pageSize }
    });
};
export const submitLinkApi = (data: SubmitLinkDto) => {
    return request.post<any, Result<any>>('/link/submit', data);
};

