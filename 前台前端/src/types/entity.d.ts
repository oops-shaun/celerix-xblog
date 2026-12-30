// src/types/entity.d.ts
// --- 基础通用实体 ---
export interface LoginDto {
    userName?: string;
    passWord?: string;
}

export interface UserInfo {
    id?: number;
    nickName?: string;
    avatar?: string;
    email?: string;
    sex?: string;
    phonenumber: string;
}

// 🌟 新增更新用户信息的 DTO
export interface UpdateUserInfoDto {
    nickName: string;
    avatar: string;
    sex: string;
    email: string;
    phonenumber: string;
}

// 🌟 新增修改密码的 DTO
export interface UpdatePwdDto {
    oldPassword: string;
    newPassword: string;
}

export interface LoginVo {
    token: string;
    userInfo: UserInfo;
}

// --- 业务实体定义 (带分页结构 PageVo)
export interface PageVo<T> {
    rows: T[];
    total: number;
}

export interface Article {
    id: number;
    title: string;
    summary: string;
    thumbnail: string;
    categoryId: number;
    categoryName: string;
    viewCount: number;
    isTop: string;
    createTime: string;
    tags?: Tag[]; // [新增] 补充文章标签类型
}

// 继承自 Article 的详情类型 (对应后端 ArticleDetailVo)
export interface ArticleDetail extends Article {
    content: string;
    isComment: string;
}

// 热门文章简略结构 (对应后端 HotArticleVo)
export interface HotArticle {
    id: number;
    title: string;
    viewCount: number;
}

export interface Category {
    id: number;
    name: string;
    description: string;
    articleCount: number;
}

export interface Tag {
    id: number;
    name: string;
}

export interface LinkVo {
    id: number;
    name: string;
    logo: string;
    description: string;
    address: string; // 严格匹配后端字段
}

export interface SubmitLinkDto {
    name: string;
    logo: string;
    description: string;
    address: string;
}

export interface AddCommentDto {
    id?: number;
    articleId: number | string | null;
    rootId: number;       // 根评论ID，如果是根评论则为 -1
    toCommentId: number;  // 回复目标的评论ID，如果是根评论则为 -1
    toCommentUserId?: number;
    content: string;
    type: string;         // 评论类型：0文章评论，1友链评论
}

// src/types/entity.d.ts (只修改 SiteInfoVo 部分)
export interface SiteInfoVo {
    imageDomain: string
    imageBaseUrl?: string
    siteName: string;
    siteLogo?: string;
    siteFavicon?: string;
    siteDescription?: string;
    siteKeywords?: string;
    authorName?: string;
    authorIntro?: string;
    icpNumber?: string;
    footerText?: string;
    githubUrl?: string;
    articleCount?: number;
    tagCount?: number;
    categoryCount?: number;
    totalViews?: number;
    runningDays?: number;
    lastUpdateTime?: string;
}