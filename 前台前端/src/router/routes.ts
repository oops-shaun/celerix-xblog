// src/router/routes.ts
import type {RouteRecordRaw} from "vue-router";

const routes: Array<RouteRecordRaw> = [
    {
        // ====== 博客前台主布局 ======
        path: '/',
        component: () => import('@/layout/index.vue'), // 包含 Header/Footer 以及三栏网格的 Layout
        redirect: '/home', // 默认重定向到首页
        children: [
            {
                path: 'home',
                name: 'Home',
                component: () => import('@/views/Home/index.vue'),
                meta: {
                    title: '首页',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'TagCloud', 'WebInfo']
                }
            },
            {
                path: 'archives',
                name: 'Archive',
                component: () => import('@/views/Archive/index.vue'),
                meta: {
                    title: '归档',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['TagCloud', 'HotArticles', 'WebInfo']
                }
            },
            {
                path: 'Article/:id',
                name: 'ArticleDetail',
                component: () => import('@/views/Article/index.vue'),
                meta: {
                    title: '文章详情',
                    // 文章详情需要用到 TableOfContents，不显示左侧公告栏
                    leftSidebar: ['TableOfContents'],
                    // 右侧显示作者和热门文章
                    rightSidebar: ['AuthorCard', 'HotArticles']
                }
            },
            {
                path: 'categories',
                name: 'Categories',
                component: () => import('@/views/Category/index.vue'),
                meta: {
                    title: '全部分类',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['TagCloud', 'HotArticles', 'WebInfo']
                }
            },
            {
                path: 'category/:id',
                name: 'CategoryList',
                component: () => import('@/views/Category/ArticleList.vue'),
                meta: {
                    title: '分类文章',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: 'tags',
                name: 'Tags',
                component: () => import('@/views/Tag/index.vue'),
                meta: {
                    title: '全部标签',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: 'tag/:id',
                name: 'TagList',
                component: () => import('@/views/Tag/ArticleList.vue'),
                meta: {
                    title: '标签文章',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: 'talks',
                name: 'Talks',
                component: () => import('@/views/Placeholder/index.vue'),
                meta: {
                    title: '说说',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: 'message-board',
                name: 'MessageBoard',
                component: () => import('@/views/Placeholder/index.vue'),
                meta: {
                    title: '留言板',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: 'albums',
                name: 'Album',
                component: () => import('@/views/Placeholder/index.vue'),
                meta: {
                    title: '相册',
                    icon: 'image-outline',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: 'link',
                name: 'Link',
                component: () => import('@/views/Link/index.vue'),
                meta: {
                    title: '友链',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: 'projects',
                name: 'Projects',
                component: () => import('@/views/Placeholder/index.vue'),
                meta: {
                    title: '项目',
                    icon: 'code-slash-outline',
                    leftSidebar: ['AuthorCard', 'Announcement'],
                    rightSidebar: ['HotArticles', 'WebInfo']
                }
            },
            {
                path: ':pathMatch(.*)*',
                name: 'NotFound',
                component: () => import('@/views/Error/404.vue'),
                meta: {
                    title: '404 找不到北了',
                    // 404 页面通常不显示侧边栏，设为空数组
                    leftSidebar: [],
                    rightSidebar: []
                }
            }
        ]
    }
];

export default routes;