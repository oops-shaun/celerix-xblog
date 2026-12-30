<template>
  <div class="article-detail-page">
    <n-spin :show="loading" class="spin-wrapper">
      <div v-if="article" class="article-container">

        <div class="article-banner">
          <div
              class="banner-bg"
              :style="{ backgroundImage: `url('${safeThumbnailUrl}')` }"
          ></div>
          <div class="banner-overlay">
            <h1 class="banner-title">{{ article.title }}</h1>

            <div class="banner-meta">
              <span class="meta-item category-item" @click="goToCategory(article.categoryId, article.categoryName)">
                <n-icon><FolderOpenOutline/></n-icon>
                {{ article.categoryName || '默认分类' }}
              </span>
              <n-divider vertical style="background-color: rgba(255,255,255,0.3)"/>
              <span class="meta-item" title="发布时间">
                <n-icon><CalendarOutline/></n-icon>
                发布于 {{ formatTimeAgo(article.createTime) }}
              </span>
              <n-divider vertical style="background-color: rgba(255,255,255,0.3)"/>
              <span class="meta-item" title="修改时间">
                <n-icon><TimeOutline/></n-icon>
                更新于 {{ formatTimeAgo(article.updateTime || article.createTime) }}
              </span>
              <n-divider vertical style="background-color: rgba(255,255,255,0.3)"/>
              <span class="meta-item" title="总字数">
                <n-icon><DocumentTextOutline/></n-icon>
                {{ wordCount }} 字
              </span>
              <n-divider vertical style="background-color: rgba(255,255,255,0.3)"/>
              <span class="meta-item" title="浏览量">
                <n-icon><EyeOutline/></n-icon>
                {{ article.viewCount || 0 }} 浏览
              </span>
            </div>
          </div>
        </div>

        <n-card class="article-content-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false">

          <n-image-group>
            <div class="markdown-body" ref="contentRef" @click="handleContentClick">
              <template v-for="(segment, i) in contentSegments" :key="i">
                <span v-if="segment.type === 'html'" v-html="segment.value"></span>
                <n-image v-else :src="segment.value" class="content-image" />
              </template>
            </div>
          </n-image-group>

          <div class="copyright-box" :class="{ 'is-dark': themeStore.isDark }">
            <div class="cp-item">
              <n-icon class="cp-icon">
                <PersonCircleOutline/>
              </n-icon>
              <span class="cp-label">文章作者：</span>
              <span class="cp-value">{{ siteStore.siteInfo.authorName || 'CeleriX' }}</span>
            </div>
            <div class="cp-item">
              <n-icon class="cp-icon">
                <LinkOutline/>
              </n-icon>
              <span class="cp-label">文章链接：</span>
              <!-- 改为点击复制 -->
              <a href="javascript:void(0)" @click.prevent="copyArticleLink" class="cp-value link" title="点击复制">{{ currentUrl }}</a>
            </div>
            <div class="cp-item">
              <n-icon class="cp-icon">
                <InformationCircleOutline/>
              </n-icon>
              <span class="cp-label">版权声明：</span>
              <span class="cp-value">
                本博客所有文章除特别声明外，均采用
                <a href="https://creativecommons.org/licenses/by-nc-sa/4.0/" target="_blank" class="cp-value link">CC BY-NC-SA 4.0</a>
                许可协议。转载请注明来源 {{ siteStore.siteInfo?.siteName || '本站' }}
              </span>
            </div>
          </div>

          <div class="tags-and-share">
            <div class="bottom-tags">
              <n-tag
                  v-for="tag in article.tags"
                  :key="tag.id || tag.name"
                  round
                  size="medium"
                  :bordered="true"
                  class="hoverable-tag"
                  @click="goToTag(tag.id, tag.name)"
              >
                {{ tag.name || tag }}
              </n-tag>
            </div>
            <div class="bottom-share">
              <n-button circle size="medium" class="share-btn">
                <template #icon>
                  <n-icon>
                    <LogoFacebook/>
                  </n-icon>
                </template>
              </n-button>
              <n-button circle size="medium" class="share-btn">
                <template #icon>
                  <n-icon>
                    <LogoTwitter/>
                  </n-icon>
                </template>
              </n-button>
              <n-button circle size="medium" class="share-btn">
                <template #icon>
                  <n-icon>
                    <LogoWechat/>
                  </n-icon>
                </template>
              </n-button>
            </div>
          </div>

          <div class="article-nav-container" v-if="article.prevArticle || article.nextArticle"
               :class="{ 'is-dark': themeStore.isDark }">

            <div class="nav-item prev" v-if="article.prevArticle" @click="goToArticle(article.prevArticle.id)">
              <img v-if="article.prevArticle.thumbnail" :src="article.prevArticle.thumbnail" class="nav-bg" alt="" />
              <div class="nav-mask" v-if="article.prevArticle.thumbnail"></div>
              <div class="nav-content" :class="{ 'with-bg': article.prevArticle.thumbnail }">
                <div class="nav-label">
                  <n-icon>
                    <ChevronBackOutline/>
                  </n-icon>
                  上一篇
                </div>
                <div class="nav-text-box">
                  <div class="nav-title">{{ article.prevArticle.title }}</div>
                  <div class="nav-summary">{{
                      article.prevArticle.summary || '此文章暂无摘要信息，点击前往阅读...'
                    }}
                  </div>
                </div>
              </div>
            </div>

            <div class="nav-item next" v-if="article.nextArticle" @click="goToArticle(article.nextArticle.id)">
              <img v-if="article.nextArticle.thumbnail" :src="article.nextArticle.thumbnail" class="nav-bg" alt="" />
              <div class="nav-mask" v-if="article.nextArticle.thumbnail"></div>
              <div class="nav-content right-align" :class="{ 'with-bg': article.nextArticle.thumbnail }">
                <div class="nav-label">下一篇
                  <n-icon>
                    <ChevronForwardOutline/>
                  </n-icon>
                </div>
                <div class="nav-text-box">
                  <div class="nav-title">{{ article.nextArticle.title }}</div>
                  <div class="nav-summary">{{
                      article.nextArticle.summary || '此文章暂无摘要信息，点击前往阅读...'
                    }}
                  </div>
                </div>
              </div>
            </div>
          </div>

        </n-card>

        <!-- 新增打赏卡片区 -->
        <div class="sponsor-section" style="margin-top: 40px;">
          <n-card class="widget-card sponsor-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false" style="text-align: center; padding: 10px 0;">
            <h3 style="font-size: 1.1rem; color: var(--n-text-color); margin-bottom: 20px; font-weight: normal;">喜欢这篇文章？打赏一下作者吧</h3>
            <div style="display: flex; justify-content: center; gap: 20px;">
              <n-popover trigger="hover" placement="top">
                <template #trigger>
                  <n-button round color="#1aad19" ghost>
                    <template #icon><n-icon><LogoWechat/></n-icon></template>微信打赏
                  </n-button>
                </template>
                <!-- 请替换为你的微信收款二维码 -->
                <img :src="siteStore.imageUrl('note/2026/05/dbc34720ebd8de4b0602ae31286774cd.png')" alt="微信打赏" style="width: 140px; height: 140px; display: block; border-radius: 6px;" />
              </n-popover>

              <n-popover trigger="hover" placement="top">
                <template #trigger>
                  <n-button round color="#1677ff" ghost>
                    <template #icon><n-icon><WalletOutline/></n-icon></template>支付宝打赏
                  </n-button>
                </template>
                <!-- 请替换为你的支付宝收款二维码 -->
                <img :src="siteStore.imageUrl('note/2026/05/de93f98575b8d4cc97e152d70977ad56.jpg')" alt="支付宝打赏" style="width: 140px; height: 140px; display: block; border-radius: 6px;" />
              </n-popover>
            </div>
          </n-card>
        </div>

        <div class="comments-section" @click="handleContentClick">
          <h3 class="comments-title">
            <n-icon>
              <ChatbubbleEllipsesOutline/>
            </n-icon>
            评论区 <span v-if="article?.isComment === '1'">({{ article?.commentCount || rootTotal }})</span>
          </h3>

          <template v-if="article?.isComment === '1'">
            <n-card class="widget-card comment-input-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false">
              <div class="editor-wrapper">

                <n-avatar
                    v-if="userStore.isLoggedIn && userStore.userInfo?.avatar"
                    round
                    :size="44"
                    :src="userStore.userInfo.avatar"
                    class="avatar-shrink"
                />
                <n-avatar v-else round :size="44" class="avatar-shrink">
                  <n-icon size="24">
                    <PersonOutline/>
                  </n-icon>
                </n-avatar>

                <div class="editor-content">
                  <n-input
                      v-model:value="commentContent"
                      type="textarea"
                      placeholder="说点什么吧..."
                      :autosize="{ minRows: 3, maxRows: 6 }"
                      class="comment-textarea"
                  />
                  <div class="editor-actions">
                    <div class="editor-actions-left">
                      <n-popover trigger="click" placement="bottom-start" scrollable
                                 style="max-height: 220px; width: 360px;">
                        <template #trigger>
                          <n-button quaternary circle>
                            <template #icon>
                              <n-icon>
                                <HappyOutline/>
                              </n-icon>
                            </template>
                          </n-button>
                        </template>
                        <div class="emoji-grid">
                          <span v-for="emoji in emojiList" :key="emoji" class="emoji-item"
                                @click="addEmoji(emoji, 'root')">
                            {{ emoji }}
                          </span>
                        </div>
                      </n-popover>
                      <span class="editor-tip">支持 Markdown 语法，文明发言 💖</span>
                    </div>
                    <n-button type="primary" round :loading="submitLoading" @click="submitRootComment">
                      <template #icon>
                        <n-icon>
                          <PaperPlaneOutline/>
                        </n-icon>
                      </template>
                      发布评论
                    </n-button>
                  </div>
                </div>
              </div>
            </n-card>

            <n-spin :show="commentsLoading">
              <transition-group name="fade-slide" tag="div" class="comment-list">
                <!-- 增加 index 获取用于判断首评 -->
                <n-card
                    v-for="(comment, index) in rootComments"
                    :key="comment.id"
                    class="widget-card root-comment-card"
                    :class="{ 'is-dark': themeStore.isDark }"
                    :bordered="false"
                >
                  <div class="comment-main">

                    <n-avatar v-if="comment.avatar" round :size="44" :src="comment.avatar" class="avatar-shrink"/>
                    <n-avatar v-else round :size="44" class="avatar-shrink">
                      <n-icon size="24">
                        <PersonOutline/>
                      </n-icon>
                    </n-avatar>

                    <div class="comment-detail">

                      <div class="comment-header">
                        <div class="user-info">
                          <!-- 修改后 -->
                          <span class="username">{{ comment.username || '匿名用户' }}</span>
                          <!-- 博主标识：type="primary" 原生受主题色管控 -->
                          <n-tag v-if="isAuthor(comment)" size="tiny" type="primary" round class="author-tag" style="margin-left: 4px;">博主</n-tag>
                          <!-- 首评标识：基于计算判定 -->
                          <n-tag v-if="isFirstComment(index)" size="tiny" type="primary" round class="author-tag" style="margin-left: 4px;" :bordered="false">首评</n-tag>
                        </div>
                        <div class="meta-info">
                          <span class="time">{{ formatTimeAgo(comment.createTime) }}</span>
                          <span class="location" v-if="comment.address">
                            <n-icon><LocationOutline/></n-icon> {{ comment.address }}
                          </span>
                        </div>
                      </div>

                      <div class="comment-body markdown-comment" v-html="sanitizeComment(comment.content)"></div>

                      <div class="comment-actions">
                        <div class="action-btn" :class="{ liked: comment.isLiked }" @click="handleLike(comment)">
                          <n-icon class="heart-icon">
                            <Heart v-if="comment.isLiked"/>
                            <HeartOutline v-else/>
                          </n-icon>
                          <span class="action-text">{{ comment.likeCount || 0 }}</span>
                        </div>
                        <div class="action-btn" @click="toggleReply(comment.id)">
                          <n-icon>
                            <ChatbubbleEllipsesOutline/>
                          </n-icon>
                          <span class="action-text">回复</span>
                        </div>
                      </div>

                      <div class="inline-reply-wrapper" :class="{ 'is-expanded': activeReplyId === comment.id }">
                        <div class="inline-reply-inner">
                          <div class="editor-wrapper reply-editor">
                            <n-input v-model:value="replyContent" type="textarea" :autosize="{ minRows: 2, maxRows: 4 }"
                                     :placeholder="`回复 @${comment.username || '匿名用户'}：`"/>
                            <div class="editor-actions">
                              <div class="editor-actions-left">
                                <n-popover trigger="click" placement="bottom-start" scrollable
                                           style="max-height: 220px; width: 360px;">
                                  <template #trigger>
                                    <n-button quaternary circle size="small">
                                      <template #icon>
                                        <n-icon>
                                          <HappyOutline/>
                                        </n-icon>
                                      </template>
                                    </n-button>
                                  </template>
                                  <div class="emoji-grid">
                                    <span v-for="emoji in emojiList" :key="emoji" class="emoji-item"
                                          @click="addEmoji(emoji, 'reply')">
                                      {{ emoji }}
                                    </span>
                                  </div>
                                </n-popover>
                              </div>
                              <div class="editor-actions-right">
                                <n-button size="small" secondary @click="activeReplyId = null">取消</n-button>
                                <n-button size="small" type="primary" :loading="submitLoading"
                                          @click="submitReply(comment.id, comment.id, comment.createBy)">发送
                                </n-button>
                              </div>
                            </div>
                          </div>
                        </div>
                      </div>

                      <div class="child-comments-area" v-if="comment.childrenCount > 0 || comment.children?.length > 0">

                        <div class="expand-controller" @click="toggleChildComments(comment)">
                          <template v-if="!comment.isExpanded">
                            <span class="expand-text">展开 {{ comment.childrenCount }} 条回复</span>
                            <n-icon><ChevronDownOutline/></n-icon>
                          </template>
                          <template v-else>
                            <span class="expand-text">收起回复</span>
                            <n-icon><ChevronUpOutline/></n-icon>
                          </template>
                        </div>

                        <div class="child-comments-wrapper is-expanded" v-if="comment.isExpanded">
                          <div class="child-comments-inner">
                            <div class="child-comment-item" v-for="child in comment.children" :key="child.id">

                              <n-avatar v-if="child.avatar" round :size="34" :src="child.avatar" class="avatar-shrink"/>
                              <n-avatar v-else round :size="34" class="avatar-shrink">
                                <n-icon size="20">
                                  <PersonOutline/>
                                </n-icon>
                              </n-avatar>

                              <div class="child-detail">
                                <div class="child-header">
                                  <div class="user-info">
                                    <span class="username">{{ child.username || '匿名用户' }}</span>
                                    <n-tag v-if="isAuthor(child)" size="tiny" type="primary" round class="author-tag" style="margin-left: 4px;">博主</n-tag>
                                  </div>
                                  <div class="meta-info">
                                    <span class="time">{{ formatTimeAgo(child.createTime) }}</span>
                                    <span class="location" v-if="child.address">
                                      <n-icon><LocationOutline/></n-icon> {{ child.address }}
                                    </span>
                                  </div>
                                </div>

                                <div class="comment-body">
                                  <span v-if="child.toCommentUserName" class="inline-reply-target">
                                    回复 @{{ child.toCommentUserName }}：
                                  </span>
                                  <span class="markdown-comment" v-html="sanitizeComment(child.content)"></span>
                                </div>

                                <div class="comment-actions">
                                  <div class="action-btn" :class="{ liked: child.isLiked }" @click="handleLike(child)">
                                    <n-icon class="heart-icon">
                                      <Heart v-if="child.isLiked"/>
                                      <HeartOutline v-else/>
                                    </n-icon>
                                    <span class="action-text">{{ child.likeCount || 0 }}</span>
                                  </div>
                                  <div class="action-btn" @click="toggleReply(child.id)">
                                    <n-icon>
                                      <ChatbubbleEllipsesOutline/>
                                    </n-icon>
                                    <span class="action-text">回复</span>
                                  </div>
                                </div>

                                <div class="inline-reply-wrapper" :class="{ 'is-expanded': activeReplyId === child.id }">
                                  <div class="inline-reply-inner">
                                    <div class="editor-wrapper reply-editor">
                                      <n-input v-model:value="replyContent" type="textarea"
                                               :autosize="{ minRows: 2, maxRows: 4 }"
                                               :placeholder="`回复 @${child.username || '匿名用户'}：`"/>
                                      <div class="editor-actions">
                                        <div class="editor-actions-left">
                                          <n-popover trigger="click" placement="bottom-start" scrollable
                                                     style="max-height: 220px; width: 360px;">
                                            <template #trigger>
                                              <n-button quaternary circle size="small">
                                                <template #icon>
                                                  <n-icon>
                                                    <HappyOutline/>
                                                  </n-icon>
                                                </template>
                                              </n-button>
                                            </template>
                                            <div class="emoji-grid">
                                              <span v-for="emoji in emojiList" :key="emoji" class="emoji-item"
                                                    @click="addEmoji(emoji, 'reply')">
                                                {{ emoji }}
                                              </span>
                                            </div>
                                          </n-popover>
                                        </div>
                                        <div class="editor-actions-right">
                                          <n-button size="small" secondary @click="activeReplyId = null">取消</n-button>
                                          <n-button size="small" type="primary" :loading="submitLoading"
                                                    @click="submitReply(comment.id, child.id, child.createBy)">发送
                                          </n-button>
                                        </div>
                                      </div>
                                    </div>
                                  </div>
                                </div>

                              </div>
                            </div>

                            <div class="load-more-children" v-if="comment.children?.length < comment.childrenCount">
                              <n-button text type="primary" :loading="comment.childLoading"
                                        @click="fetchChildComments(comment)">
                                展开更多回复
                                <n-icon>
                                  <ChevronDownOutline/>
                                </n-icon>
                              </n-button>
                            </div>
                          </div>
                        </div>

                      </div>
                    </div>
                  </div>
                </n-card>
              </transition-group>

              <div class="comments-bottom-status" v-if="rootComments.length > 0">
                <n-button v-if="rootComments.length < rootTotal" secondary round type="primary"
                          @click="loadMoreRootComments" style="width: 200px;">
                  加载更多评论
                </n-button>
                <n-text v-else depth="3">———— 我是底线 ————</n-text>
              </div>
              <n-empty v-if="!commentsLoading && rootComments.length === 0" description="暂无评论，快来抢沙发吧！"
                       style="margin-top: 40px;"/>
            </n-spin>
          </template>

          <template v-else>
            <n-empty description="博主已设置该文章不允许评论" style="margin-top: 60px; margin-bottom: 40px;" />
          </template>
        </div>
      </div>

      <n-card v-else-if="!loading" class="empty-card" :bordered="false">
        <n-empty description="未找到该文章内容或正在加载..."/>
      </n-card>
    </n-spin>

  </div>
</template>

<script setup lang="ts">
import {ref, onMounted, onUnmounted, computed, nextTick, watch} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import {getArticleDetailApi} from '@/api/article'
import {
  getRootCommentListApi,
  getChildrenCommentListApi,
  addCommentApi,
  likeCommentApi
} from '@/api/comment'
import type {ArticleDetail} from '@/types/entity'
import {useMessage, NImageGroup, NImage} from 'naive-ui'
import {useThemeStore} from '@/stores/modules/theme'
import {useUserStore} from '@/stores/user'
import {useTocStore} from '@/stores/toc'
import {useSiteStore} from '@/stores/modules/site'
import {useSEO, articleJsonLd} from '@/composables/useSEO'
import {renderMarkdown} from '@/utils/markdown'
import DOMPurify from 'dompurify'
import {
  CalendarOutline, TimeOutline, DocumentTextOutline, EyeOutline,
  FolderOpenOutline, PersonCircleOutline, PersonOutline, LinkOutline, InformationCircleOutline,
  LogoWechat, LogoTwitter, LogoFacebook, ChevronBackOutline, ChevronForwardOutline,
  Heart, HeartOutline, ChatbubbleEllipsesOutline, LocationOutline, PaperPlaneOutline, ChevronDownOutline, ChevronUpOutline,
  HappyOutline, WalletOutline
} from '@vicons/ionicons5'

interface NavArticle {
  id: number;
  title: string;
  thumbnail: string;
  summary?: string;
}

interface ExtendedArticleDetail extends ArticleDetail {
  updateTime?: string;
  prevArticle?: NavArticle;
  nextArticle?: NavArticle;
  commentCount?: number;
  createBy?: number;
}

const route = useRoute()
const router = useRouter()
const message = useMessage()
const themeStore = useThemeStore()
const userStore = useUserStore()
const tocStore = useTocStore()
const siteStore = useSiteStore()

const article = ref<ExtendedArticleDetail | null>(null)
const loading = ref(false)
const contentRef = ref<HTMLElement | null>(null)
const currentUrl = computed(() => window.location.href)

/* ================= 评论区核心状态 ================= */
const rootComments = ref<any[]>([])
const rootTotal = ref(0)
const rootPageNum = ref(1)
const commentsLoading = ref(false)
const submitLoading = ref(false)

const commentContent = ref('')
const activeReplyId = ref<number | null>(null)
const replyContent = ref('')

const emojiList = [
  '😀', '😃', '😄', '😁', '😆', '😅', '🤣', '😂', '🙂', '🙃',
  '😉', '😊', '😇', '🥰', '😍', '🤩', '😘', '😗', '😚', '😙',
  '😋', '😛', '😜', '🤪', '😝', '🤑', '🤗', '🤭', '🤫', '🤔',
  '🤐', '🤨', '😐', '😑', '😶', '😏', '🙄', '😬', '🤥',
  '😌', '😔', '😪', '🤤', '😴', '😷', '🤒', '🤕', '🤢', '🤮',
  '🤧', '🥵', '🥶', '🥴', '😵', '🤯', '🤠', '🥳', '😎', '🤓',
  '🧐', '😕', '😟', '🙁', '☹️', '😮', '😯', '😲', '😳', '🥺',
  '😦', '😧', '😨', '😰', '😥', '😢', '😭', '😱', '😖', '😣',
  '😞', '😓', '😩', '😫', '🥱', '😤', '😡', '😠', '🤬', '😈',
  '👿', '💀', '☠️', '💩', '🤡', '👹', '👺', '👻', '👽', '👾',
  '🤖', '😺', '😸', '😹', '😻', '😼', '😽', '🙀', '😿', '😾',
  '🙈', '🙉', '🙊', '💋', '💌', '💘', '💝', '💖', '💗', '💓',
  '💞', '💕', '💟', '❣️', '💔', '❤️', '🧡', '💛', '💚', '💙',
  '💜', '🤎', '🖤', '🤍', '💯', '💢', '💥', '💫', '💦', '💨',
  '🕳️', '💣', '💬', '👁️‍🗨️', '🗨️', '🗯️', '💭', '💤'
];

const addEmoji = (emoji: string, target: 'root' | 'reply') => {
  if (target === 'root') {
    commentContent.value += emoji;
  } else {
    replyContent.value += emoji;
  }
}
/* --- 新增功能：高健壮性博主身份判定 --- */
const isAuthor = (commentItem: any) => {
  // 1. 获取评论人的 ID
  const commentUserId = commentItem?.createBy;
  // 2. 获取文章的作者 ID (兼容可能的不同命名: createBy, userId, authorId)
  const articleAuthorId = article.value?.createBy || (article.value as any)?.userId || (article.value as any)?.authorId;

  // 3. 容错拦截：如果其中一方没有值，绝对不是作者
  if (commentUserId == null || articleAuthorId == null) {
    return false;
  }

  // 4. 强制转为 String 对比，无视 Number 和 String 类型的差异
  return String(commentUserId) === String(articleAuthorId);
}
/* --- 新增功能：复制文章链接 --- */
const copyArticleLink = async () => {
  try {
    await navigator.clipboard.writeText(currentUrl.value)
    message.success('文章链接已成功复制到剪贴板！')
  } catch (err) {
    message.error('浏览器不支持或复制失败，请手动选取复制。')
  }
}

/* --- 代码块操作：一键复制 & 折叠 --- */
const handleContentClick = (event: MouseEvent) => {
  const target = event.target as HTMLElement

  // 代码块操作：一键复制 & 折叠
  const btn = target.closest('.code-block-btn') as HTMLElement | null
  if (btn) {
    const action = btn.dataset.action
    const wrapper = btn.closest('.code-block-wrapper') as HTMLElement | null
    if (!wrapper) return

    if (action === 'copy') {
      const codeEl = wrapper.querySelector('code')
      if (!codeEl) return
      const text = codeEl.textContent || ''
      navigator.clipboard.writeText(text).then(() => {
        message.success('代码已复制')
        const svg = btn.querySelector('svg')
        btn.classList.add('copied')
        if (svg) {
          svg.innerHTML = '<polyline points="20 6 9 17 4 12"/>'
        }
        setTimeout(() => {
          btn.classList.remove('copied')
          if (svg) {
            svg.innerHTML = '<rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>'
          }
        }, 2000)
      }).catch(() => {
        message.error('复制失败，请手动选取复制')
      })
    } else if (action === 'collapse') {
      wrapper.classList.toggle('collapsed')
    }
    return
  }

  // 文章内链接：从新标签页打开
  const link = target.closest('a') as HTMLAnchorElement | null
  if (link) {
    const href = link.getAttribute('href')
    if (href && !href.startsWith('#') && !href.startsWith('javascript:') && link.target !== '_self') {
      event.preventDefault()
      window.open(href, '_blank', 'noopener,noreferrer')
    }
  }
}

/* --- 新增功能：首评判定机制 --- */
// 判定逻辑：如果是降序列表，最后一条数据即为第一条发出的。如果是升序则是 index === 0。
// 此处采用时间降序判定法(总数加载完时的最后一条)，如果你的后端是升序返回，请直接改为 return index === 0 && rootPageNum.value === 1
const isFirstComment = (index: number) => {
  if (rootTotal.value === 0) return false;
  return rootComments.value.length === rootTotal.value && index === rootComments.value.length - 1;
}

// ================= 搜索高亮引擎 =================
const searchKeyword = computed(() => {
  const k = route.query.keyword
  return (Array.isArray(k) ? k[0] : k as string) || ''
})

const escapeHtml = (text: string) => {
  const div = document.createElement('div')
  div.textContent = text
  return div.innerHTML
}

const escapeRegExp = (str: string) => {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

const highlightText = (htmlStr: string, keyword: string) => {
  if (!keyword.trim()) return htmlStr

  const parser = new DOMParser()
  const doc = parser.parseFromString(htmlStr, 'text/html')

  const walker = document.createTreeWalker(doc.body, NodeFilter.SHOW_TEXT, null)
  const textNodes: Text[] = []
  let node
  while ((node = walker.nextNode())) {
    textNodes.push(node as Text)
  }

  const safeKeyword = escapeRegExp(keyword)
  const regex = new RegExp(`(${safeKeyword})`, 'gi')

  textNodes.forEach((textNode) => {
    const originalText = textNode.nodeValue || ''
    if (originalText.match(regex)) {
      const span = doc.createElement('span')
      const escapedText = escapeHtml(originalText)

      span.innerHTML = escapedText.replace(
          regex,
          '<mark class="search-highlight">$1</mark>'
      )
      textNode.parentNode?.replaceChild(span, textNode)
    }
  })

  return doc.body.innerHTML
}

/* ================= 🌟 修复点：评论区 XSS 终极过滤方法 ================= */
const sanitizeComment = (text: string) => {
  if (!text) return ''
  const html = renderMarkdown(text)
  return DOMPurify.sanitize(html, {
    FORBID_TAGS: ['script', 'style', 'iframe', 'frame', 'object', 'embed', 'applet', 'meta', 'form'],
    FORBID_ATTR: ['onerror', 'onload', 'onclick', 'onmouseover']
  })
}

/* ================= 文章处理逻辑 ================= */
const parsedContent = computed(() => {
  if (!article.value?.content) return ''
  let html = renderMarkdown(article.value.content)

  html = DOMPurify.sanitize(html, {
    FORBID_TAGS: ['script', 'style', 'iframe', 'frame', 'object', 'embed', 'applet', 'meta', 'form'],
    FORBID_ATTR: ['onerror', 'onload', 'onmouseover', 'onclick', 'style']
  })

  if (searchKeyword.value) {
    html = highlightText(html, searchKeyword.value)
  }
  return html
})

const contentSegments = computed(() => {
  const html = parsedContent.value
  if (!html) return []
  const segments: { type: 'html' | 'image', value: string }[] = []
  const imgRegex = /<img[^>]+src="([^"]+)"[^>]*\/?>/gi
  let lastIndex = 0
  let match
  while ((match = imgRegex.exec(html)) !== null) {
    if (match.index > lastIndex) {
      segments.push({ type: 'html', value: html.slice(lastIndex, match.index) })
    }
    if (match[1]) {
      segments.push({ type: 'image', value: match[1] })
    }
    lastIndex = match.index + match[0].length
  }
  if (lastIndex < html.length) {
    segments.push({ type: 'html', value: html.slice(lastIndex) })
  }
  return segments
})

const wordCount = computed(() => {
  if (!article.value?.content) return 0
  return article.value.content.replace(/<[^>]+>/g, '').replace(/\s+/g, '').length
})

const formatTimeAgo = (dateStr?: string) => {
  if (!dateStr) return '未知'
  const date = new Date(dateStr).getTime()
  const now = Date.now()
  const diff = Math.floor((now - date) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)} 分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)} 小时前`
  if (diff < 604800) return `${Math.floor(diff / 86400)} 天前`
  if (diff < 2592000) return `${Math.floor(diff / 604800)} 周前`
  if (diff < 31104000) return `${Math.floor(diff / 2592000)} 个月前`
  return `${Math.floor(diff / 31104000)} 年前`
}

const generateToc = async () => {
  await nextTick()
  if (!contentRef.value) return
  const headings = contentRef.value.querySelectorAll('h1, h2, h3, h4, h5, h6')
  const newToc: any[] = []
  headings.forEach((heading, index) => {
    const id = `heading-${index}`
    heading.id = id
    newToc.push({id, text: (heading as HTMLElement).innerText, level: parseInt(heading.tagName.charAt(1))})
  })
  tocStore.setToc(newToc)
}

const fetchArticleDetail = async (id: number) => {
  loading.value = true
  try {
    const tagId = route.query.tagId ? Number(route.query.tagId) : undefined
    const categoryId = route.query.categoryId ? Number(route.query.categoryId) : undefined
    const res = await getArticleDetailApi(id, tagId, categoryId)
    article.value = res.data as ExtendedArticleDetail

    if (article.value?.title) {
      useSEO({
        title: article.value.title,
        description: article.value.summary || article.value.title,
        keywords: article.value.tags?.map(t => t.name).join(','),
        image: article.value.thumbnail,
        type: 'article',
        jsonLd: articleJsonLd({
          title: article.value.title,
          summary: article.value.summary,
          thumbnail: article.value.thumbnail,
          createTime: article.value.createTime,
          categoryName: (article.value as any).categoryName,
          tags: article.value.tags,
        }),
      })
    }

    await generateToc()

    if (article.value.isComment === '1') {
      await loadRootComments(true)
    }

    if (searchKeyword.value) {
      await nextTick()
      const firstHighlight = document.querySelector('.search-highlight')
      if (firstHighlight) {
        firstHighlight.scrollIntoView({ behavior: 'smooth', block: 'center' })
      }
    }
  } catch (error) {
    message.error('获取文章详情失败')
  } finally {
    loading.value = false
  }
}

/* ================= 评论区核心交互 ================= */
const loadRootComments = async (isReset = false) => {
  if (!article.value?.id) return
  if (isReset) {
    rootPageNum.value = 1
    rootComments.value = []
  }
  commentsLoading.value = true
  try {
    const res = await getRootCommentListApi(article.value.id, rootPageNum.value, 10)
    const rows = (res.data.rows || []).map((c: any) => ({
      ...c,
      children: [],
      childPageNum: 1,
      childLoading: false,
      isExpanded: false
    }))
    rootComments.value.push(...rows)
    rootTotal.value = res.data.total || 0
  } catch (e) {
    message.error('加载评论失败')
  } finally {
    commentsLoading.value = false
  }
}

const loadMoreRootComments = () => {
  rootPageNum.value++
  loadRootComments()
}

const toggleChildComments = (comment: any) => {
  if (comment.isExpanded) {
    comment.isExpanded = false
    comment.children = []
    comment.childPageNum = 1
  } else {
    fetchChildComments(comment)
  }
}

const fetchChildComments = async (comment: any) => {
  if (!comment) return
  comment.childLoading = true
  try {
    const res = await getChildrenCommentListApi(comment.id, comment.childPageNum, 5)
    comment.children.push(...(res.data.rows || []))
    comment.isExpanded = true
    comment.childPageNum++
  } catch (e) {
    message.error('加载回复失败')
  } finally {
    comment.childLoading = false
  }
}

const handleLike = async (item: any) => {
  if (!userStore.isLoggedIn) {
    message.warning('点赞需要先登录哦！')
    userStore.showLoginModal = true;
    return
  }
  try {
    await likeCommentApi(item.id)
    item.isLiked = !item.isLiked
    item.likeCount += item.isLiked ? 1 : -1
  } catch (e) {
  }
}

const submitRootComment = async () => {
  if (!userStore.isLoggedIn) {
    message.warning('请先登录再发表评论')
    userStore.showLoginModal = true;
    return
  }
  if (!commentContent.value.trim()) {
    message.warning('评论内容不能为空')
    return
  }

  submitLoading.value = true
  try {
    await addCommentApi({
      articleId: article.value!.id,
      rootId: -1,
      toCommentId: -1,
      toCommentUserId: -1,
      content: commentContent.value,
      type: '0'
    })

    message.success('发布成功')
    commentContent.value = ''

    if (article.value) {
      article.value.commentCount = (article.value.commentCount || rootTotal.value) + 1
    }
    loadRootComments(true)
  } catch (e) {
  } finally {
    submitLoading.value = false
  }
}

const toggleReply = (targetId: number) => {
  activeReplyId.value = activeReplyId.value === targetId ? null : targetId
  replyContent.value = ''
}

const submitReply = async (rootId: number, toCommentId: number, toCommentUserId: number) => {
  if (!userStore.isLoggedIn) {
    message.warning('请先登录再回复')
    userStore.showLoginModal = true;
    return
  }
  if (!replyContent.value.trim()) {
    message.warning('回复内容不能为空')
    return
  }

  submitLoading.value = true
  try {
    await addCommentApi({
      articleId: article.value!.id,
      rootId: rootId,
      toCommentId: toCommentId,
      toCommentUserId: toCommentUserId,
      content: replyContent.value,
      type: '0'
    })

    message.success('回复成功')
    activeReplyId.value = null
    replyContent.value = ''

    if (article.value) {
      article.value.commentCount = (article.value.commentCount || rootTotal.value) + 1
    }

    const rootComment = rootComments.value.find(c => c.id === rootId)
    if (rootComment) {
      rootComment.children = []
      rootComment.childPageNum = 1
      rootComment.childrenCount = (rootComment.childrenCount || 0) + 1
      await fetchChildComments(rootComment)
    }
  } catch (e) {
  } finally {
    submitLoading.value = false
  }
}

const scrollToTop = () => {
  const container = document.querySelector('.main-content-layout .n-layout-scroll-container') || document.querySelector('.main-content-layout')
  if (container) {
    container.scrollTo({ top: 0, behavior: 'smooth' })
  } else {
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}
const goToCategory = (id: number, name: string) => {
  router.push({path: `/category/${id}`, state: { name: name }}).then(scrollToTop)
}
const goToTag = (id: number, name: string) => {
  router.push({path: `/tag/${id}`, state: { name: name }}).then(scrollToTop)
}
const goToArticle = (id: number) => {
  const query: Record<string, string> = {}
  if (route.query.tagId) query.tagId = String(route.query.tagId)
  if (route.query.categoryId) query.categoryId = String(route.query.categoryId)
  router.push({ path: `/Article/${id}`, query }).then(scrollToTop)
}
const safeThumbnailUrl = computed(() => {
  const defaultCover = siteStore.imageUrl('note/default-bg.jpg')
  const url = article.value?.thumbnail || defaultCover
  return encodeURI(decodeURI(url))
})

watch(() => route.params.id, (newId) => {
  if (route.name === 'ArticleDetail' && newId) fetchArticleDetail(Number(newId))
})

onMounted(() => {
  const articleId = Number(route.params.id)
  if (articleId) fetchArticleDetail(articleId)
})

onUnmounted(() => {
  tocStore.clearToc()
})
</script>

<style scoped>
/* 前台文章详情页的全局图片样式 */
.article-content img {
  max-width: 85%;
  max-height: 540px;
  height: auto;
  display: block;
  margin: 24px auto;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  cursor: zoom-in;
}

/* ================= Markdown 搜索高亮 ================= */
.markdown-body :deep(.search-highlight) {
  background-color: color-mix(in srgb, v-bind('themeStore.primaryColor') 25%, transparent);
  color: v-bind('themeStore.primaryColor');
  font-weight: bold;
  padding: 2px 4px;
  border-radius: 4px;
}

.content-image {
  display: block;
  max-width: 85%;
  max-height: 540px;
  margin: 24px auto;
  border-radius: 8px;
}
.content-image :deep(img) {
  max-width: 85%;
  max-height: 540px;
  height: auto;
  border-radius: 8px;
}

/* ================= 基础页面与横幅 ================= */
.article-detail-page {
  min-height: 80vh;
  display: flex;
  flex-direction: column;
  width: 100%;
}

.spin-wrapper {
  width: 100%;
}

.article-container {
  width: 100%;
  display: flex;
  flex-direction: column;
}

.article-banner {
  position: relative;
  width: 100%;
  height: 400px;
  border-radius: 12px 12px 0 0;
  overflow: hidden;
}

.banner-bg {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-size: cover;
  background-position: center;
  filter: brightness(0.65);
  transform: scale(1.02);
  transition: transform 0.5s ease;
}

.article-banner:hover .banner-bg {
  transform: scale(1.05);
}

.banner-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(to bottom, rgba(0, 0, 0, 0.1) 0%, rgba(0, 0, 0, 0.8) 100%);
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #fff;
  padding: 0 20px;
  text-align: center;
}

.banner-title {
  font-size: clamp(1.4rem, 4vw, 2.4rem);
  margin: 0 0 24px 0;
  font-weight: 700;
  letter-spacing: 1.5px;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.6);
}

.banner-meta {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 12px;
  font-size: clamp(0.75rem, 2vw, 0.95rem);
  opacity: 0.9;
}

@media (max-width: 768px) {
  .article-banner {
    height: 280px;
  }
}

@media (max-width: 480px) {
  .article-banner {
    height: 220px;
  }
  .banner-overlay {
    padding: 0 12px;
  }
  .banner-title {
    margin: 0 0 16px 0;
  }
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.category-item {
  cursor: pointer;
  transition: color 0.3s;
  font-weight: 600;
  color: v-bind('themeStore.primaryColor');
}

.category-item:hover {
  filter: brightness(1.2);
}

.article-content-card {
  width: 100%;
  border-radius: 0 0 12px 12px;
  padding: 50px 60px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  background-color: var(--n-color);
  box-sizing: border-box;
}

@media (max-width: 768px) {
  .article-content-card {
    padding: 20px;
  }
}

@media (max-width: 480px) {
  .article-content-card {
    padding: 12px;
  }
  .markdown-body {
    font-size: 15px;
  }
}

/* ================= Markdown 与版权 ================= */
.markdown-body {
  color: var(--n-text-color);
  line-height: 1.8;
  font-size: 16px;
  word-wrap: break-word;
}

.markdown-body :deep(h1), .markdown-body :deep(h2), .markdown-body :deep(h3), .markdown-body :deep(h4) {
  color: var(--n-text-color);
  font-weight: 600;
  margin-top: 1.8em;
  margin-bottom: 0.8em;
  line-height: 1.4;
}

.markdown-body :deep(h1) {
  font-size: 1.8em;
  border-bottom: 1px solid var(--n-border-color);
  padding-bottom: 0.3em;
}

.markdown-body :deep(h2) {
  font-size: 1.5em;
  border-bottom: 1px solid var(--n-border-color);
  padding-bottom: 0.3em;
}

.markdown-body :deep(p) {
  margin-bottom: 1.2em;
}

.markdown-body :deep(a) {
  color: v-bind('themeStore.primaryColor');
  text-decoration: none;
}

.markdown-body :deep(a:hover) {
  text-decoration: underline;
}

.markdown-body :deep(blockquote) {
  margin: 1.5em 0;
  padding: 10px 20px;
  color: var(--n-text-color-3);
  background-color: rgba(136, 136, 136, 0.08);
  border-left: 4px solid v-bind('themeStore.primaryColor');
  border-radius: 4px;
}

.markdown-body :deep(img) {
  max-width: 85%;
  max-height: 540px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  margin: 1.5em auto;
  display: block;
}

/* ================= Markdown 表格样式 ================= */
.markdown-body :deep(table) {
  border-collapse: separate;
  border-spacing: 0;
  margin: 1.5em auto;
  font-size: 0.95em;
  border: 1px solid var(--n-border-color);
  border-radius: 8px;
  overflow: hidden;
}

.markdown-body :deep(thead th) {
  background-color: v-bind('themeStore.primaryColor');
  color: #fff;
  font-weight: 600;
  padding: 12px 16px;
  text-align: left;
  border-bottom: 2px solid color-mix(in srgb, v-bind('themeStore.primaryColor') 80%, black);
}

.markdown-body :deep(thead th:first-child) {
  border-top-left-radius: 7px;
}

.markdown-body :deep(thead th:last-child) {
  border-top-right-radius: 7px;
}

.markdown-body :deep(tbody td) {
  padding: 10px 16px;
  border-bottom: 1px solid var(--n-border-color);
  color: var(--n-text-color);
}

.markdown-body :deep(tbody tr:last-child td) {
  border-bottom: none;
}

.markdown-body :deep(tbody tr:nth-child(even)) {
  background-color: rgba(136, 136, 136, 0.04);
}

.markdown-body :deep(tbody tr:hover) {
  background-color: rgba(136, 136, 136, 0.08);
}

/* 表格响应式横向滚动 */
@media (max-width: 768px) {
  .markdown-body :deep(table) {
    display: block;
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
  }
}

/* ================= 代码块包装器（复制 + 折叠） ================= */
.markdown-body :deep(.code-block-wrapper) {
  margin: 1.5em 0;
  border: 1px solid var(--n-border-color);
  border-radius: 8px;
  overflow: hidden;
  background-color: rgba(136, 136, 136, 0.04);
}

.markdown-body :deep(.code-block-header) {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 16px;
  background-color: rgba(136, 136, 136, 0.08);
  border-bottom: 1px solid var(--n-border-color);
  user-select: none;
}

.markdown-body :deep(.code-block-lang) {
  font-size: 13px;
  font-weight: 600;
  color: var(--n-text-color-3);
  font-family: Consolas, Monaco, monospace;
  text-transform: lowercase;
}

.markdown-body :deep(.code-block-actions) {
  display: flex;
  gap: 4px;
}

.markdown-body :deep(.code-block-btn) {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--n-text-color-3);
  cursor: pointer;
  transition: all 0.2s ease;
  padding: 0;
}

.markdown-body :deep(.code-block-btn:hover) {
  background-color: rgba(136, 136, 136, 0.15);
  color: var(--n-text-color);
}

.markdown-body :deep(.code-block-btn.copied) {
  color: #34a853;
}

.markdown-body :deep(.code-block-wrapper pre) {
  margin: 0;
  border: none;
  border-radius: 0;
  background-color: transparent;
}

.markdown-body :deep(.code-block-wrapper.collapsed pre) {
  display: none;
}

.markdown-body :deep(.code-block-wrapper.collapsed .code-block-collapse-btn svg) {
  transform: rotate(-90deg);
}

.markdown-body :deep(.code-block-collapse-btn svg) {
  transition: transform 0.2s ease;
}

/* 评论区代码块适配 */
.markdown-comment :deep(.code-block-wrapper) {
  margin: 0.8em 0;
}

.markdown-comment :deep(.code-block-header) {
  padding: 4px 12px;
}

.markdown-comment :deep(.code-block-btn) {
  width: 26px;
  height: 26px;
}

.markdown-comment :deep(.code-block-lang) {
  font-size: 12px;
}

.markdown-body :deep(pre), .markdown-body :deep(code) {
  background-color: rgba(136, 136, 136, 0.08);
  border-radius: 6px;
  font-family: Consolas, Monaco, monospace;
}

.markdown-body :deep(pre) {
  padding: 16px;
  overflow: auto;
  border: 1px solid var(--n-border-color);
}

.markdown-body :deep(code) {
  padding: 0.2em 0.4em;
  font-size: 0.9em;
  color: #d03050;
}

.markdown-body :deep(pre code) {
  padding: 0;
  color: inherit;
  background-color: transparent;
}

.copyright-box {
  margin: 50px 0 30px;
  padding: 20px;
  border: 1px solid var(--n-border-color);
  border-radius: 8px;
  background-color: rgba(136, 136, 136, 0.05);
  display: flex;
  flex-direction: column;
  gap: 12px;
  transition: all 0.3s;
}

.cp-item {
  display: flex;
  align-items: center;
  font-size: 15px;
  color: var(--n-text-color);
  line-height: 1.5;
}

.cp-icon {
  font-size: 20px;
  color: v-bind('themeStore.primaryColor');
  margin-right: 8px;
}

.cp-label {
  font-weight: bold;
  color: v-bind('themeStore.primaryColor');
  margin-right: 8px;
  white-space: nowrap;
}

.cp-value {
  color: var(--n-text-color-2);
  word-break: break-all;
}

.cp-value.link {
  color: v-bind('themeStore.primaryColor');
  text-decoration: none;
  border-bottom: 1px solid v-bind('themeStore.primaryColor');
  transition: opacity 0.3s;
}

.cp-value.link:hover {
  opacity: 0.7;
}

/* ================= 底部标签、分享与上下翻页 ================= */
.tags-and-share {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 40px;
  padding-bottom: 30px;
  border-bottom: 1px solid var(--n-border-color);
}

@media (max-width: 600px) {
  .tags-and-share {
    flex-direction: column;
    gap: 20px;
    align-items: flex-start;
  }
}

@media (max-width: 480px) {
  .tags-and-share {
    gap: 14px;
    margin-bottom: 28px;
    padding-bottom: 20px;
  }
}

.bottom-tags {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.hoverable-tag {
  cursor: pointer;
  background-color: transparent !important;
  color: v-bind('themeStore.primaryColor') !important;
  border-color: v-bind('themeStore.primaryColor') !important;
  transition: all 0.3s;
}

.hoverable-tag:hover {
  background-color: v-bind('themeStore.primaryColor') !important;
  color: #fff !important;
}

.bottom-share {
  display: flex;
  gap: 12px;
}

.share-btn {
  color: #94a3b8;
  border-color: #cbd5e1;
  transition: all 0.3s;
}

.share-btn:hover {
  color: v-bind('themeStore.primaryColor');
  border-color: v-bind('themeStore.primaryColor');
  transform: translateY(-2px);
}

.article-nav-container {
  display: flex;
  width: 100%;
  height: 160px;
  border-radius: 12px;
  overflow: hidden;
  margin-top: 50px;
  background-color: var(--n-card-color);
  border: 1px solid var(--n-border-color);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}

.article-nav-container.is-dark {
  box-shadow: none;
}

@media (max-width: 600px) {
  .article-nav-container {
    flex-direction: column;
    height: 260px;
  }
}

@media (max-width: 480px) {
  .article-nav-container {
    height: 200px;
    margin-top: 32px;
  }
  .nav-content {
    padding: 0 20px;
  }
  .nav-title {
    font-size: 1.1rem;
  }
  .nav-summary {
    font-size: 0.8rem;
  }
}

.nav-item {
  flex: 1;
  position: relative;
  cursor: pointer;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: center;
  transition: background-color 0.3s ease;
}

.nav-item.prev {
  border-right: 1px solid var(--n-border-color);
}

@media (max-width: 600px) {
  .nav-item.prev {
    border-right: none;
    border-bottom: 1px solid var(--n-border-color);
  }
}

.nav-item:hover {
  background-color: rgba(136, 136, 136, 0.08);
}

.nav-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
  transition: transform 0.6s cubic-bezier(0.25, 0.8, 0.25, 1), filter 0.6s ease;
  filter: brightness(0.6);
  z-index: 1;
}

.nav-mask {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.3);
  transition: background 0.4s;
  z-index: 2;
}

.nav-content {
  position: relative;
  z-index: 3;
  padding: 0 40px;
  color: var(--n-text-color);
  transition: color 0.3s;
}

.nav-content.right-align {
  text-align: right;
}

.nav-content.with-bg {
  color: #ffffff;
}

.nav-label {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 0.85rem;
  margin-bottom: 8px;
  text-transform: uppercase;
  letter-spacing: 1px;
  opacity: 0.8;
}

.nav-content.right-align .nav-label {
  justify-content: flex-end;
}

.nav-text-box {
  position: relative;
  height: 1.6em;
}

.nav-title {
  font-size: 1.35rem;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: all 0.4s ease;
  transform: translateY(0);
  opacity: 1;
}

.nav-item:hover .nav-content:not(.with-bg) .nav-title {
  color: v-bind('themeStore.primaryColor');
}

.nav-summary {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  font-size: 0.95rem;
  line-height: 1.5;
  color: var(--n-text-color-3);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  opacity: 0;
  transform: translateY(15px);
  transition: all 0.4s ease;
}

.nav-content.with-bg .nav-summary {
  color: rgba(255, 255, 255, 0.85);
}

.nav-item:hover .nav-bg {
  transform: scale(1.1);
  filter: brightness(0.3);
}

.nav-item:hover .nav-mask {
  background: rgba(0, 0, 0, 0.6);
}

.nav-item:hover .nav-title {
  opacity: 0;
  transform: translateY(-15px);
}

.nav-item:hover .nav-summary {
  opacity: 1;
  transform: translateY(0);
}

/* ================= 评论区 (新重构架构) ================= */
.comments-section {
  margin-top: 40px;
  width: 100%;
}

.comments-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 1.4rem;
  font-weight: 600;
  margin-bottom: 20px;
  color: var(--n-text-color);
}

.comments-title .n-icon {
  color: v-bind('themeStore.primaryColor');
}

/* 卡片规范基类 */
.widget-card {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}

.widget-card.is-dark {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
  background-color: var(--n-color);
}

.avatar-shrink {
  flex-shrink: 0;
}

/* 顶端输入卡片 */
.comment-input-card {
  padding: 24px;
  margin-bottom: 24px;
}

.editor-wrapper {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.editor-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.comment-textarea {
  border-radius: 8px;
  transition: all 0.3s;
}

.comment-textarea:hover, .comment-textarea:focus-within {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
}

.is-dark .comment-textarea:hover, .is-dark .comment-textarea:focus-within {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}

.editor-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.editor-actions-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.editor-actions-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.editor-actions.right-align {
  justify-content: flex-end;
  gap: 12px;
}

.editor-tip {
  font-size: 13px;
  color: var(--n-text-color-3);
}

/* 列表容器 */
.comment-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 根评论卡片 */
.root-comment-card {
  padding: 24px;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.root-comment-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.06);
}

.is-dark.root-comment-card:hover {
  box-shadow: none;
  border-color: v-bind('themeStore.primaryColor');
}

.comment-main {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.comment-detail {
  flex: 1;
  min-width: 0; /* flex 防止撑破 */
}

/* 评论头部：身份与元数据 */
.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.username {
  font-weight: 600;
  font-size: 15px;
  color: var(--n-text-color);
}

.author-tag {
  font-weight: bold;
}

.meta-info {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
}

.meta-info .time,
.meta-info .location {
  color: v-bind('themeStore.primaryColor');
  transition: color 0.3s ease;
}

.location {
  display: flex;
  align-items: center;
  gap: 2px;
}

/* 正文 */
.comment-body {
  font-size: 15px;
  line-height: 1.6;
  color: var(--n-text-color-2);
  margin-bottom: 12px;
  white-space: pre-wrap; /* 保持换行 */
  word-break: break-word;
}

/* 🌟 新增防破版样式：移除 Markdown 解析后自带的 p 标签边距和换行 */
.markdown-comment :deep(p) {
  margin: 0;
  display: inline;
}

/* 动作区 */
.comment-actions {
  display: flex;
  gap: 20px;
  align-items: center;
  margin-bottom: 8px;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--n-text-color-3);
  cursor: pointer;
  transition: color 0.3s;
  user-select: none;
}

.action-btn:hover {
  color: v-bind('themeStore.primaryColor');
}

.action-btn.liked {
  color: #d03050;
}

/* 独立红色高亮，不跟随主题色更符合爱心惯例 */

/* 点赞弹跳物理动效 */
.heart-icon {
  transition: transform 0.1s;
}

.action-btn:active .heart-icon {
  transform: scale(0.7);
}

.action-btn.liked .heart-icon {
  animation: heartBounce 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes heartBounce {
  0% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.4);
  }
  100% {
    transform: scale(1);
  }
}

/* Emoji */
.emoji-grid {
  display: grid;
  grid-template-columns: repeat(8, 32px);
  justify-content: center;
  gap: 12px 8px;
  padding: 8px;
}

.emoji-item {
  font-size: 22px;
  cursor: pointer;
  text-align: center;
  display: flex;
  justify-content: center;
  align-items: center;
  transition: transform 0.2s;
  user-select: none;
}

.emoji-item:hover {
  transform: scale(1.2);
}

/* ================= 魔法 Grid 展开折叠引擎 (针对内联回复框和子评论区) ================= */
.inline-reply-wrapper, .child-comments-wrapper {
  display: grid;
  grid-template-rows: 0fr;
  transition: grid-template-rows 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.inline-reply-wrapper.is-expanded, .child-comments-wrapper.is-expanded {
  grid-template-rows: 1fr;
}

.inline-reply-inner, .child-comments-inner {
  overflow: hidden;
}

/* 回复框特定样式 */
.reply-editor {
  margin-top: 12px;
  padding: 16px;
  background-color: rgba(136, 136, 136, 0.05);
  border-radius: 8px;
  border: 1px solid var(--n-border-color);
}

/* 子评论区 */
.child-comments-area {
  margin-top: 12px;
}

.expand-controller {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: v-bind('themeStore.primaryColor');
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.expand-controller:hover {
  background-color: rgba(136, 136, 136, 0.1);
}

.child-comments-inner {
  padding-left: 16px;
  margin-top: 12px;
  border-left: 2px solid rgba(136, 136, 136, 0.1);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.child-comment-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.child-detail {
  flex: 1;
  min-width: 0;
}

.child-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

/* 🌟 新增的样式：修饰正文里的 @xxx */
.inline-reply-target {
  color: v-bind('themeStore.primaryColor');
  font-weight: 600;
  margin-right: 6px;
}

.reply-badge {
  font-size: 13px;
  color: var(--n-text-color-3);
  margin-left: 6px;
}

.reply-target {
  color: v-bind('themeStore.primaryColor');
  font-weight: 500;
}

.load-more-children {
  margin-top: 8px;
  padding-left: 46px; /* 约等于头像+间距 */
}

/* 根评论分页与无数据状态 */
.comments-bottom-status {
  text-align: center;
  padding: 40px 0;
}

.no-more {
  color: var(--n-text-color-3);
  font-size: 14px;
}

/* Fade Slide 动画 */
.fade-slide-enter-active {
  animation: popIn 0.5s cubic-bezier(0.34, 1.56, 0.64, 1) both;
}

.fade-slide-leave-active {
  transition: all 0.3s ease;
}

.fade-slide-leave-to {
  opacity: 0;
  transform: scale(0.95);
}

@keyframes popIn {
  0% {
    opacity: 0;
    transform: translateY(20px) scale(0.95);
  }
  100% {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@media (max-width: 600px) {
  .root-comment-card {
    padding: 16px;
  }

  .comment-header, .child-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }

  .meta-info {
    font-size: 11px;
  }

  .child-comments-inner {
    padding-left: 10px;
  }
}

@media (max-width: 480px) {
  .root-comment-card {
    padding: 12px;
  }
  .root-comment-card .avatar-shrink {
    width: 36px !important;
    height: 36px !important;
  }
  .child-comment-item .avatar-shrink {
    width: 28px !important;
    height: 28px !important;
  }
  .username {
    font-size: 13px;
  }
  .comment-body {
    font-size: 14px;
  }
  .child-comments-inner {
    padding-left: 6px;
  }
}

/* ================= Admonition 块样式 ================= */
.markdown-body :deep(.md-admonition) {
  margin: 1.5em 0;
  padding: 16px 20px;
  border-radius: 8px;
  border-left: 4px solid;
}
.markdown-body :deep(.md-admonition-title) {
  font-weight: 600;
  margin-bottom: 8px;
  font-size: 0.95em;
}
.markdown-body :deep(.md-admonition-note) {
  background-color: rgba(66, 133, 244, 0.08);
  border-color: #4285f4;
}
.markdown-body :deep(.md-admonition-note) .md-admonition-title {
  color: #4285f4;
}
.markdown-body :deep(.md-admonition-tip) {
  background-color: rgba(52, 168, 83, 0.08);
  border-color: #34a853;
}
.markdown-body :deep(.md-admonition-tip) .md-admonition-title {
  color: #34a853;
}
.markdown-body :deep(.md-admonition-warning) {
  background-color: rgba(251, 188, 4, 0.08);
  border-color: #fbbc04;
}
.markdown-body :deep(.md-admonition-warning) .md-admonition-title {
  color: #e6a700;
}
.markdown-body :deep(.md-admonition-danger) {
  background-color: rgba(234, 67, 53, 0.08);
  border-color: #ea4335;
}
.markdown-body :deep(.md-admonition-danger) .md-admonition-title {
  color: #ea4335;
}
.markdown-body :deep(.md-admonition-info) {
  background-color: rgba(3, 169, 244, 0.08);
  border-color: #03a9f4;
}
.markdown-body :deep(.md-admonition-info) .md-admonition-title {
  color: #03a9f4;
}
</style>

<style>
@import 'highlight.js/styles/atom-one-light.css';

html.dark .hljs {
  color: #abb2bf;
  background: #282c34;
}
html.dark .hljs-comment,
html.dark .hljs-quote { color: #5c6370; font-style: italic; }
html.dark .hljs-doctag,
html.dark .hljs-keyword,
html.dark .hljs-formula { color: #c678dd; }
html.dark .hljs-section,
html.dark .hljs-name,
html.dark .hljs-selector-tag,
html.dark .hljs-deletion,
html.dark .hljs-subst { color: #e06c75; }
html.dark .hljs-literal { color: #56b6c2; }
html.dark .hljs-string,
html.dark .hljs-regexp,
html.dark .hljs-addition,
html.dark .hljs-attribute,
html.dark .hljs-meta .hljs-string { color: #98c379; }
html.dark .hljs-attr,
html.dark .hljs-variable,
html.dark .hljs-template-variable,
html.dark .hljs-type,
html.dark .hljs-selector-class,
html.dark .hljs-selector-attr,
html.dark .hljs-selector-pseudo,
html.dark .hljs-number { color: #d19a66; }
html.dark .hljs-symbol,
html.dark .hljs-bullet,
html.dark .hljs-link,
html.dark .hljs-meta,
html.dark .hljs-selector-id,
html.dark .hljs-title { color: #61aeee; }
html.dark .hljs-built_in,
html.dark .hljs-title.class_,
html.dark .hljs-class .hljs-title { color: #e6c07b; }
html.dark .hljs-emphasis { font-style: italic; }
html.dark .hljs-strong { font-weight: bold; }
html.dark .hljs-link { text-decoration: underline; }
</style>