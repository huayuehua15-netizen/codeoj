<template>
  <div class="bulletin">
    <header class="bulletin-head">
      <div class="head-copy">
        <h1 class="bulletin-title">公告中心</h1>
        <p class="bulletin-sub">课程通知、竞赛安排与平台功能更新，重要事项集中在这里查看。</p>
      </div>
      <div v-if="announcements.length" class="head-stat" aria-label="公告数量">
        <span class="stat-num">{{ announcements.length }}</span>
        <span class="stat-label">条公告</span>
      </div>
    </header>

    <div v-loading="loading" class="bulletin-layout">
      <aside v-if="announcements.length" class="bulletin-list-card" aria-label="公告列表">
        <div class="list-card-head">
          <span>全部公告</span>
          <span class="list-card-count tabular">{{ announcements.length }}</span>
        </div>
        <ul class="bulletin-list">
          <li v-for="(a, idx) in announcements" :key="a.id">
            <button
              type="button"
              class="bulletin-item"
              :class="{ active: a.id === selectedId }"
              :aria-pressed="a.id === selectedId"
              @click="selectedId = a.id"
            >
              <span class="item-top">
                <time class="item-date">{{ formatDateTime(a.createdAt).slice(0, 10) }}</time>
                <span v-if="idx === 0" class="latest-badge">最新</span>
              </span>
              <span class="item-title">{{ a.title }}</span>
              <span class="item-summary">{{ plainSummary(a.content) }}</span>
            </button>
          </li>
        </ul>
      </aside>

      <section v-if="selectedAnnouncement" class="notice-detail" aria-label="公告详情">
        <div class="detail-card">
          <div class="detail-topline">
            <span class="channel-pill">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M3 11l18-5v12L3 14v-3z" /><path d="M11.6 16.8a3 3 0 1 1-5.8-1.6" />
              </svg>
              平台公告
            </span>
            <span v-if="isLatest" class="latest-badge detail-latest">最新发布</span>
          </div>

          <h2 class="notice-title">{{ selectedAnnouncement.title }}</h2>

          <div class="notice-meta">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" />
            </svg>
            <span>发布时间</span>
            <time class="meta-time">{{ formatDateTime(selectedAnnouncement.createdAt) }}</time>
          </div>

          <div class="notice-divider" role="separator" />

          <MarkdownPreview :content="selectedAnnouncement.content" class="notice-markdown" />

          <footer class="detail-foot">
            <span>CodeOJ 教务与平台运维团队</span>
            <span v-if="announcements.length > 1" class="detail-switch-hint">从左侧切换其他公告</span>
          </footer>
        </div>
      </section>

      <div v-if="!loading && !announcements.length" class="notice-empty-card">
        <template v-if="loadFailed">
          <span class="empty-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="9" /><path d="M12 8v4M12 16h.01" />
            </svg>
          </span>
          <p class="empty-title">公告暂时读取失败</p>
          <p class="empty-desc">网络开小差了，请稍后刷新重试。</p>
          <el-button type="primary" @click="fetchAnnouncements">重新加载</el-button>
        </template>
        <template v-else>
          <span class="empty-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
              <path d="M3 11l18-5v12L3 14v-3z" /><path d="M11.6 16.8a3 3 0 1 1-5.8-1.6" />
            </svg>
          </span>
          <p class="empty-title">还没有公告</p>
          <p class="empty-desc">新的课程通知与竞赛安排会第一时间发布在这里。</p>
          <router-link to="/problems" class="empty-link">先去题库看看 →</router-link>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { listAnnouncements, type AnnouncementItem } from '@/api/announcement'
import { formatDateTime } from '@/utils/datetime'
import MarkdownPreview from '@/components/MarkdownPreview.vue'

const announcements = ref<AnnouncementItem[]>([])
const loading = ref(false)
const loadFailed = ref(false)
const selectedId = ref<number | null>(null)

const selectedAnnouncement = computed(
  () => announcements.value.find((a) => a.id === selectedId.value) ?? announcements.value[0] ?? null,
)
const isLatest = computed(
  () => selectedAnnouncement.value != null && announcements.value[0]?.id === selectedAnnouncement.value.id,
)

/** 公告正文是 Markdown，列表摘要去掉标记符号只留纯文字 */
function plainSummary(md: string) {
  const text = md.replace(/```[\s\S]*?```/g, ' ').replace(/[#>*_`~\[\]()-]+/g, ' ').replace(/\s+/g, ' ').trim()
  return text.length > 64 ? `${text.slice(0, 64)}…` : text
}

async function fetchAnnouncements() {
  loading.value = true
  loadFailed.value = false
  try {
    announcements.value = await listAnnouncements()
    if (!announcements.value.some((a) => a.id === selectedId.value)) {
      selectedId.value = announcements.value[0]?.id ?? null
    }
  } catch {
    // 拦截器已提示具体错误；标记失败，避免把「读取失败」误显示成「还没有公告」
    announcements.value = []
    selectedId.value = null
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(fetchAnnouncements)
</script>

<style scoped>
.bulletin {
  max-width: 1200px;
  margin: 0 auto;
  padding: 36px 32px 72px;
}

.bulletin-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}
.head-copy {
  min-width: 0;
}
.bulletin-title {
  margin: 0;
  font-family: var(--oj-font-sans);
  font-size: 29px;
  font-weight: 720;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: var(--oj-text);
}
.bulletin-sub {
  margin: 8px 0 0;
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--oj-text-sub);
}
.head-stat {
  display: flex;
  align-items: baseline;
  gap: 7px;
  padding: 9px 16px;
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius-md);
  background: var(--oj-card);
  box-shadow: var(--oj-shadow-sm);
  flex-shrink: 0;
}
.stat-num {
  font-family: var(--oj-font-mono);
  font-size: 20px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--oj-primary);
}
.stat-label {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-text-sub);
}

/* ---------- 主从布局：左列表 + 右详情 ---------- */
.bulletin-layout {
  display: grid;
  grid-template-columns: 330px minmax(0, 1fr);
  gap: 22px;
  align-items: start;
  min-height: 280px;
}

.bulletin-list-card {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.list-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 15px 18px 13px;
  border-bottom: 1px solid var(--oj-border);
  font-size: 13.5px;
  font-weight: 680;
  color: var(--oj-text);
}
.list-card-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 22px;
  padding: 0 7px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
}

.bulletin-list {
  list-style: none;
  margin: 0;
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-height: 640px;
  overflow-y: auto;
}

.bulletin-item {
  position: relative;
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 6px;
  padding: 12px 14px 12px 16px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease);
}
.bulletin-item::before {
  content: '';
  position: absolute;
  left: 0;
  top: 14px;
  bottom: 14px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: transparent;
  transition: background var(--oj-duration) var(--oj-ease);
}
.bulletin-item:hover {
  background: var(--oj-gray-50);
}
.bulletin-item.active {
  background: var(--oj-primary-softer);
}
.bulletin-item.active::before {
  background: var(--oj-primary);
}

.item-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.item-date {
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: var(--oj-text-sub);
}
.latest-badge {
  display: inline-flex;
  align-items: center;
  padding: 1px 7px;
  border-radius: 999px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-size: 11px;
  font-weight: 600;
  line-height: 1.6;
  white-space: nowrap;
}
.item-title {
  font-size: 14.5px;
  font-weight: 640;
  line-height: 1.5;
  color: var(--oj-text);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.bulletin-item.active .item-title {
  color: var(--oj-primary);
}
.item-summary {
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--oj-text-sub);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* ---------- 右侧详情 ---------- */
.notice-detail {
  min-width: 0;
}
.detail-card {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  padding: 30px 34px 24px;
  box-shadow: var(--oj-shadow-sm);
}
.detail-topline {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.channel-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border-radius: 7px;
  background: var(--oj-gray-100);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-700);
}
.detail-latest {
  padding: 3px 9px;
  font-size: 11.5px;
}
.notice-title {
  margin: 0;
  font-family: var(--oj-font-sans);
  font-size: 24px;
  font-weight: 720;
  line-height: 1.35;
  letter-spacing: -0.025em;
  color: var(--oj-text);
  word-break: break-word;
}
.notice-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.meta-time {
  margin-left: 2px;
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.notice-divider {
  height: 1px;
  background: var(--oj-border);
  margin: 22px 0 8px;
}
.notice-markdown {
  min-height: 160px;
}

.detail-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 28px;
  padding-top: 16px;
  border-top: 1px dashed var(--oj-border);
  font-size: 12px;
  color: var(--oj-text-weak);
}
.detail-switch-hint {
  color: var(--oj-text-sub);
}

/* ---------- 空态 ---------- */
.notice-empty-card {
  grid-column: 1 / -1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 64px 24px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.empty-icon {
  width: 56px;
  height: 56px;
  border-radius: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  margin-bottom: 16px;
}
.empty-title {
  font-size: 16px;
  font-weight: 680;
  color: var(--oj-text);
}
.empty-desc {
  margin: 6px 0 18px;
  font-size: 13.5px;
  color: var(--oj-text-sub);
}
.empty-link {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--oj-primary);
}

@media (max-width: 960px) {
  .bulletin-layout {
    grid-template-columns: 280px minmax(0, 1fr);
    gap: 18px;
  }
  .detail-card {
    padding: 24px 24px 20px;
  }
}

@media (max-width: 760px) {
  .bulletin {
    padding: 24px 16px 52px;
  }
  .bulletin-title {
    font-size: 26px;
  }
  .bulletin-sub {
    font-size: 13px;
  }
  .bulletin-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
    margin-bottom: 18px;
  }
  .head-stat {
    padding: 6px 12px;
  }
  .stat-num {
    font-size: 18px;
  }
  .bulletin-layout {
    grid-template-columns: minmax(0, 1fr);
  }
  .bulletin-list {
    max-height: none;
    overflow: visible;
  }
  .detail-card {
    padding: 22px 18px 18px;
  }
  .notice-title {
    font-size: 20px;
  }
}
</style>
