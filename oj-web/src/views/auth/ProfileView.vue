<template>
  <div class="dossier">
    <!-- 个人概览：墨色身份横幅 + 悬浮读数条 -->
    <header class="dossier-head">
      <div class="hero-main">
        <div class="dossier-id">
          <button
            class="avatar-box"
            type="button"
            :disabled="uploadingAvatar"
            aria-label="更换头像"
            @click="avatarInput?.click()"
          >
            <img v-if="avatarUrl" class="avatar avatar-img" :src="avatarUrl" alt="我的头像" />
            <span v-else class="avatar">{{ initial }}</span>
            <span class="avatar-mask" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M14.5 4h-5L7.8 6.5H4.5A2.5 2.5 0 0 0 2 9v8a2.5 2.5 0 0 0 2.5 2.5h15A2.5 2.5 0 0 0 22 17V9a2.5 2.5 0 0 0-2.5-2.5h-3.3L14.5 4z" />
                <circle cx="12" cy="12.5" r="3.5" />
              </svg>
              <span>{{ uploadingAvatar ? '上传中…' : '更换头像' }}</span>
            </span>
          </button>
          <input
            ref="avatarInput"
            type="file"
            accept="image/png,image/jpeg,image/webp"
            class="sr-only"
            tabindex="-1"
            @change="onAvatarFile"
          />

          <div class="id-main">
            <div class="name-row">
              <h1 class="name">{{ userStore.username }}</h1>
              <span class="role-text">{{ userStore.isAdmin ? '教师' : '学生' }}</span>
            </div>

            <div v-if="!sigEditing" class="sig-row">
              <p class="sig-text" :class="{ empty: !signature }">
                {{ signature || '添加一句简介' }}
              </p>
            </div>
            <div v-else class="sig-editor">
              <el-input
                v-model="sigDraft"
                type="textarea"
                :rows="2"
                maxlength="200"
                show-word-limit
                placeholder="一句话介绍自己（1-200 字）"
              />
              <div class="sig-actions">
                <el-button size="small" @click="sigEditing = false">取消</el-button>
                <el-button type="primary" size="small" :loading="savingSig" @click="saveSig">保存签名</el-button>
              </div>
            </div>

            <div class="meta">
              <span class="meta-item meta-id">
                <span class="mono">ID #{{ info?.userId ?? userStore.userId }}</span>
              </span>
              <span class="meta-item">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <rect x="3" y="5" width="18" height="16" rx="2.5" /><path d="M16 3v4M8 3v4M3 11h18" />
                </svg>
                <span><span class="mono">{{ formatDateTime(info?.createdAt) || '—' }}</span> 注册</span>
              </span>
              <span class="meta-item">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <rect x="3" y="5" width="18" height="14" rx="2.5" /><path d="m3 7 9 6 9-6" />
                </svg>
                <span>{{ info?.email || '邮箱未设置' }}</span>
              </span>
            </div>
          </div>
        </div>

        <div class="hero-actions">
          <router-link class="ghost-btn" to="/settings">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="3" />
              <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z" />
            </svg>
            账号设置
          </router-link>
          <button v-if="!sigEditing" type="button" class="ghost-btn" @click="openSigEdit">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 20h9" /><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z" />
            </svg>
            编辑签名
          </button>
        </div>
      </div>

      <dl class="dossier-summary" aria-label="个人数据摘要">
        <div class="summary-cell">
          <dt>解题数</dt>
          <dd>{{ statistics?.solvedCount ?? '—' }}<small v-if="statistics">题</small></dd>
        </div>
        <div class="summary-cell">
          <dt>提交数</dt>
          <dd>{{ statistics?.totalSubmit ?? '—' }}<small v-if="statistics">次</small></dd>
        </div>
        <div class="summary-cell">
          <dt>通过率</dt>
          <dd>{{ statistics ? `${statistics.acceptRate}` : '—' }}<small v-if="statistics">%</small></dd>
        </div>
        <div class="summary-cell">
          <dt>连续刷题天数</dt>
          <dd>{{ grid?.streak ?? '—' }}<small v-if="grid">天</small></dd>
        </div>
      </dl>
    </header>

    <div class="dossier-body">
      <main class="main-col">
        <!-- 热力图 -->
        <section class="panel">
          <div class="panel-head">
            <div class="panel-head-main">
              <span class="panel-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="4" width="18" height="17" rx="3" /><path d="M8 2v4M16 2v4M3 9h18" />
                </svg>
              </span>
              <div>
                <h2 class="panel-title">刷题热力图</h2>
                <p class="panel-meta">
                  近 26 周共 <b class="tabular">{{ grid?.totalInRange ?? 0 }}</b> 次提交 · 活跃 <b class="tabular">{{ grid?.activeDays ?? 0 }}</b> 天
                </p>
              </div>
            </div>
            <div class="legend" aria-hidden="true">
              <span>少</span>
              <span class="lv lv-0" /><span class="lv lv-1" /><span class="lv lv-2" /><span class="lv lv-3" /><span class="lv lv-4" />
              <span>多</span>
            </div>
          </div>

          <div class="heatmap-scroll" v-loading="heatmapLoading">
            <div v-if="grid" class="heatmap" role="img" aria-label="近 26 周提交热力图">
              <div class="month-row" :style="gridTemplateStyle">
                <span
                  v-for="(m, i) in grid.monthLabels"
                  :key="i"
                  class="month"
                  :style="{ gridColumnStart: m.column + 1 }"
                >
                  {{ m.label }}
                </span>
              </div>
              <div class="heat-body">
                <div class="weekday-col" aria-hidden="true">
                  <span>日</span><span class="wk-blank" /><span>二</span><span class="wk-blank" /><span>四</span><span class="wk-blank" /><span>六</span>
                </div>
                <div class="heat-grid" :style="gridTemplateStyle">
                  <div v-for="(col, ci) in grid.columns" :key="ci" class="heat-col">
                    <span
                      v-for="cell in col"
                      :key="cell.date"
                      class="cell"
                      :class="`lv-${cell.level}`"
                      :title="`${cell.date}：${cell.count} 次提交`"
                    />
                  </div>
                </div>
              </div>
            </div>
            <el-empty v-else-if="!heatmapLoading" description="暂无活动数据" :image-size="64" />
          </div>
        </section>

        <!-- 最近动态 -->
        <section class="panel">
          <div class="panel-head">
            <div class="panel-head-main">
              <span class="panel-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <circle cx="12" cy="12" r="9" /><path d="M12 7v5l3.5 2" />
                </svg>
              </span>
              <div>
                <h2 class="panel-title">最近动态</h2>
                <p class="panel-meta">最近的提交记录与判题结果</p>
              </div>
            </div>
            <router-link class="panel-link" to="/submissions">
              全部记录
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M5 12h14M13 6l6 6-6 6" />
              </svg>
            </router-link>
          </div>
          <ul v-if="recent.length" class="activity-list">
            <li v-for="item in recent" :key="item.id" class="activity-row">
              <div class="activity-main">
                <router-link class="act-problem" :to="`/submissions/${item.id}`">
                  {{ item.problemTitle || `#${item.problemId}` }}
                </router-link>
                <span class="act-meta">
                  {{ langLabel(item.language) }}<template v-if="item.timeUsedMs != null"> · <span class="mono">{{ formatTimeUsed(item.timeUsedMs) }}</span></template>
                </span>
              </div>
              <span class="act-status" :style="{ color: statusColor(item.status), background: statusTint(item.status) }">{{ statusLabel(item.status) }}</span>
              <span class="act-time mono" :title="formatDateTime(item.createdAt)">{{ relativeTime(item.createdAt) }}</span>
            </li>
          </ul>
          <el-empty v-else description="还没有提交，去题库写第一题吧" :image-size="64" />
        </section>
      </main>

      <aside class="side-col">
        <!-- 解题进度 -->
        <section class="panel panel-compact">
          <div class="panel-head">
            <div class="panel-head-main">
              <span class="panel-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M4 20V10M10 20V4M16 20v-7M22 20H2" />
                </svg>
              </span>
              <div>
                <h2 class="panel-title">解题进度</h2>
                <p class="panel-meta">按难度统计已通过题目</p>
              </div>
            </div>
            <router-link class="panel-link" to="/statistics">统计</router-link>
          </div>
          <div class="diff-list">
            <div v-for="d in difficultyRows" :key="d.difficulty" class="diff-row" :class="`diff-${d.difficulty}`">
              <div class="diff-top">
                <span class="diff-label">
                  <i class="diff-dot" aria-hidden="true" />
                  {{ d.label }}
                </span>
                <span class="diff-count mono tabular">
                  {{ d.solved }}<span class="of">/{{ d.total }}</span>
                </span>
              </div>
              <span class="diff-track" aria-hidden="true">
                <span class="diff-bar" :class="`bar-${d.difficulty}`" :style="{ width: `${d.percent}%` }" />
              </span>
            </div>
          </div>
        </section>

        <!-- 语言分布 -->
        <section class="panel panel-compact">
          <div class="panel-head">
            <div class="panel-head-main">
              <span class="panel-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <polyline points="16 18 22 12 16 6" /><polyline points="8 6 2 12 8 18" /><line x1="14.5" y1="4" x2="9.5" y2="20" />
                </svg>
              </span>
              <div>
                <h2 class="panel-title">语言分布</h2>
                <p class="panel-meta">各语言提交与通过次数</p>
              </div>
            </div>
          </div>
          <div v-if="langDist.length" class="lang-list">
            <div v-for="row in langDist" :key="row.language" class="lang-row">
              <div class="lang-top">
                <span class="lang-name">{{ langLabel(row.language) }}</span>
                <span class="lang-count mono tabular">{{ row.total }} 次 · AC {{ row.accepted }}</span>
              </div>
              <span class="lang-track" aria-hidden="true">
                <span class="lang-bar" :style="{ width: `${langPercent(row.total)}%` }" />
              </span>
            </div>
          </div>
          <el-empty v-else description="还没有提交记录" :image-size="56" />
        </section>

        <!-- 账号设置入口 -->
        <section class="panel panel-compact settings-entry">
          <div class="entry-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" /><path d="m9 12 2 2 4-4" />
            </svg>
          </div>
          <div class="entry-body">
            <h2 class="panel-title">账号设置</h2>
            <p class="settings-copy">
              邮箱、密码、头像与编辑器偏好集中管理。修改密码后当前登录状态会失效。
            </p>
            <router-link class="settings-link" to="/settings">
              打开账号设置
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M5 12h14M13 6l6 6-6 6" />
              </svg>
            </router-link>
          </div>
        </section>
      </aside>
    </div>

    <!-- 收藏 -->
    <section class="panel fav-panel">
      <div class="panel-head">
        <div class="panel-head-main">
          <span class="panel-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="m12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2L12 17.2l-5.6 3 1.1-6.2L3 9.6l6.2-.9L12 3z" />
            </svg>
          </span>
          <div>
            <h2 class="panel-title">我的收藏</h2>
            <p class="panel-meta">标记为稍后练习的题目</p>
          </div>
        </div>
        <router-link class="panel-link" to="/problems">
          去题库看看
          <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M5 12h14M13 6l6 6-6 6" />
          </svg>
        </router-link>
      </div>
      <div v-loading="favLoading" class="fav-list-wrap">
        <div v-if="favorites.length" class="fav-list">
          <div class="fav-head" aria-hidden="true">
            <span>题目</span>
            <span>难度</span>
            <span class="fav-col-time">收藏时间</span>
            <span class="fav-col-action">操作</span>
          </div>
          <div v-for="row in favorites" :key="row.problemId" class="fav-row">
            <div class="fav-cell">
              <span class="fav-id mono tabular">#{{ row.problemId }}</span>
              <router-link class="fav-link" :to="`/problems/${row.problemId}`">{{ row.title }}</router-link>
            </div>
            <div class="fav-diff">
              <span class="diff-pill" :class="`diff-${row.difficulty}`">
                {{ ({ 1: '简单', 2: '中等', 3: '困难' } as Record<number, string>)[row.difficulty] || '?' }}
              </span>
            </div>
            <div class="fav-col-time">
              <span class="mono fav-time tabular">{{ formatDateTime(row.favoritedAt) }}</span>
            </div>
            <div class="fav-col-action">
              <button
                type="button"
                class="unfav-btn"
                :disabled="unfavingId === row.problemId"
                @click="removeFav(row.problemId)"
              >
                取消收藏
              </button>
            </div>
          </div>
        </div>
        <el-empty v-else-if="!favLoading" description="还没有收藏的题目，去题库逛逛吧" :image-size="64" />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
// 个人主页：布局参照 LeetCode 个人页（头部 → 难度进度 → 热力图 → 最近提交）。
// 数据源全部来自真实接口：auth/info + statistics + trend(182 天) + languages + pageMy + favorites。
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getUserInfo,
  updateAvatar,
  updateSignature,
  type LoginVO,
} from '@/api/auth'
import { pageSubmissions, getStatistics, getTrend, getLanguageDist, type SubmissionDetail, type Statistics } from '@/api/submission'
import { myFavorites, toggleFavorite } from '@/api/favorite'
import { useUserStore } from '@/stores/user'
import { formatDateTime, relativeTime } from '@/utils/datetime'
import { buildHeatmapGrid, type HeatmapGrid } from '@/utils/heatmap'
import { cropToSquareDataUrl } from '@/utils/avatar'
import { statusColor, statusLabel, statusTint, formatTimeUsed, LANGUAGE_OPTIONS } from '@/utils/status'

const userStore = useUserStore()

const info = ref<LoginVO>()
const statistics = ref<Statistics>()
const grid = ref<HeatmapGrid>()
const heatmapLoading = ref(false)
const langDist = ref<{ language: string; total: number; accepted: number }[]>([])
const recent = ref<SubmissionDetail[]>([])
const favorites = ref<{ problemId: number; title: string; difficulty: number; favoritedAt: string }[]>([])
const favLoading = ref(false)
const avatarInput = ref<HTMLInputElement>()
const uploadingAvatar = ref(false)
const sigEditing = ref(false)
const sigDraft = ref('')
const savingSig = ref(false)

const initial = computed(() => (userStore.username || '?').slice(0, 1).toUpperCase())
const avatarUrl = computed(() => userStore.avatar || info.value?.avatar || '')
const signature = computed(() => info.value?.signature || '')

/** 热力图网格：格子定宽 + 固定间距，与月份标签行共用同一栅格模板 */
const gridTemplateStyle = computed(() => ({
  display: 'grid',
  gridTemplateColumns: `repeat(${grid.value?.columns.length ?? 0}, var(--heat-cell))`,
  columnGap: 'var(--heat-gap)',
}))

/** 难度解题进度：solvedCount / totalCount（题库口径），三条固定 */
const difficultyRows = computed(() => {
  const byD = statistics.value?.byDifficulty ?? []
  const LABELS: Record<number, string> = { 1: '简单', 2: '中等', 3: '困难' }
  return [1, 2, 3].map((difficulty) => {
    const row = byD.find((x) => x.difficulty === difficulty)
    const solved = row?.solvedCount ?? 0
    const total = row?.totalCount ?? 0
    return {
      difficulty,
      label: LABELS[difficulty],
      solved,
      total,
      percent: total > 0 ? Math.round((solved / total) * 100) : 0,
    }
  })
})

function langLabel(code: string) {
  // 统一走 status.ts 的语言表（python3 → Python3），与提交记录页同一口径
  return LANGUAGE_OPTIONS.find((l) => l.value === code)?.label ?? code
}
function langPercent(total: number) {
  const max = langDist.value[0]?.total || 1
  return Math.max(6, Math.round((total / max) * 100))
}

onMounted(async () => {
  // 资料接口失败（非 40100 的网络抖动/500）不能拖垮整页：
  // 拦截器已弹出原因，这里继续发出数据请求，让各区块按各自失败态呈现
  try {
    info.value = await userStore.refreshUserInfo()
  } catch {
    // 40100 由响应拦截器统一登出跳转；其余错误吞掉，下方数据块照常加载
  }
  heatmapLoading.value = true
  favLoading.value = true
  try {
    const [stat, trend, langs, recentPage, favs] = await Promise.allSettled([
      getStatistics(),
      getTrend(182),
      getLanguageDist(),
      pageSubmissions({ page: 1, size: 8 }),
      myFavorites(),
    ])
    if (stat.status === 'fulfilled') statistics.value = stat.value
    if (trend.status === 'fulfilled') grid.value = buildHeatmapGrid(new Date(), trend.value, 26)
    if (langs.status === 'fulfilled') langDist.value = langs.value
    if (recentPage.status === 'fulfilled') recent.value = recentPage.value.records || []
    if (favs.status === 'fulfilled') favorites.value = favs.value
  } finally {
    heatmapLoading.value = false
    favLoading.value = false
  }
})

function openSigEdit() {
  sigDraft.value = signature.value
  sigEditing.value = true
}

async function saveSig() {
  const text = sigDraft.value.trim()
  if (!text) {
    ElMessage.warning('签名不能为空')
    return
  }
  savingSig.value = true
  try {
    await updateSignature(text)
    info.value = await getUserInfo()
    ElMessage.success('签名已更新')
    sigEditing.value = false
  } finally {
    savingSig.value = false
  }
}

async function onAvatarFile(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/^image\/(png|jpeg|webp)$/.test(file.type)) {
    ElMessage.warning('仅支持 PNG / JPG / WebP 图片')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('原图请控制在 5MB 以内')
    return
  }
  uploadingAvatar.value = true
  try {
    let dataUrl: string
    try {
      dataUrl = await cropToSquareDataUrl(file)
    } catch {
      ElMessage.error('图片处理失败，请换一张图片重试')
      return
    }
    await updateAvatar(dataUrl)
    await userStore.refreshUserInfo()
    info.value = await getUserInfo()
    ElMessage.success('头像已更新')
  } finally {
    uploadingAvatar.value = false
  }
}

const unfavingId = ref<number | null>(null)
async function removeFav(problemId: number) {
  if (unfavingId.value != null) return
  unfavingId.value = problemId
  try {
    await toggleFavorite(problemId)
    favorites.value = favorites.value.filter((x) => x.problemId !== problemId)
  } finally {
    unfavingId.value = null
  }
}
</script>

<style scoped>
.dossier {
  max-width: 1180px;
  margin: 0 auto;
  padding: 28px 32px 72px;
}

/* ---------- 顶部墨色身份横幅 ---------- */
.dossier-head {
  position: relative;
}

.hero-main {
  position: relative;
  overflow: hidden;
  padding: 32px 34px 58px;
  border-radius: 20px;
  background: var(--oj-ink);
  color: #f5f7fc;
  box-shadow: 0 2px 4px rgba(10, 17, 34, 0.08), 0 28px 56px -28px rgba(10, 17, 34, 0.48);
}

.hero-main::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    radial-gradient(640px 360px at 94% 0%, rgba(40, 85, 255, 0.45), transparent 64%),
    radial-gradient(520px 320px at 0% 100%, rgba(79, 110, 255, 0.18), transparent 62%),
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: auto, auto, 44px 44px, 44px 44px;
  mask-image: radial-gradient(120% 110% at 68% 0%, #000 30%, transparent 94%);
}

.hero-main > * {
  position: relative;
}

.dossier-id {
  display: flex;
  align-items: flex-start;
  gap: 22px;
  min-width: 0;
  flex: 1;
}

.avatar-box {
  position: relative;
  width: 84px;
  height: 84px;
  padding: 0;
  border: 3px solid rgba(255, 255, 255, 0.9);
  border-radius: 50%;
  background: linear-gradient(135deg, #ffffff, #dbe6ff);
  box-shadow: 0 0 0 5px rgba(255, 255, 255, 0.08), 0 12px 28px -10px rgba(0, 0, 0, 0.5);
  cursor: pointer;
  line-height: 1;
  flex-shrink: 0;
  overflow: hidden;
}

.avatar-box:disabled {
  cursor: wait;
}

.avatar {
  width: 100%;
  height: 100%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #ffffff 0%, #dbe6ff 100%);
  color: var(--oj-primary);
  font-family: var(--oj-font-sans);
  font-size: 32px;
  font-weight: 720;
  line-height: 1;
}

.avatar-img {
  object-fit: cover;
}

.avatar-mask {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  background: rgba(10, 17, 34, 0.72);
  color: #fff;
  font-size: 11px;
  font-weight: 500;
  font-family: var(--oj-font-sans);
  opacity: 0;
  transition: opacity var(--oj-duration) var(--oj-ease);
}

.avatar-box:hover .avatar-mask,
.avatar-box:focus-visible .avatar-mask {
  opacity: 1;
}

.id-main {
  min-width: 0;
  flex: 1;
}

.name-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.name {
  margin: 0;
  font-family: var(--oj-font-sans);
  font-size: 28px;
  font-weight: 720;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: #ffffff;
}

.role-text {
  display: inline-flex;
  align-items: center;
  padding: 3px 11px;
  border-radius: 999px;
  background: rgba(143, 176, 255, 0.16);
  border: 1px solid rgba(143, 176, 255, 0.3);
  color: #8fb0ff;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.4;
}

.sig-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 9px;
  max-width: 640px;
}

.sig-text {
  margin: 0;
  min-width: 0;
  font-size: 14px;
  line-height: 1.65;
  color: #a9b6cf;
}

.sig-text.empty {
  color: #7d8aa6;
}

.sig-editor {
  margin-top: 12px;
  max-width: 520px;
  padding: 12px;
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.14);
}

.sig-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 20px;
  margin-top: 13px;
  font-family: var(--oj-font-sans);
  font-size: 12px;
  color: #8a99b8;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.meta-item svg {
  flex-shrink: 0;
  color: #6e7f9f;
}

.meta-item .mono {
  font-family: var(--oj-font-mono);
  color: #a5b3cf;
}

.meta-item b.mono {
  font-weight: 600;
  color: #c6d2ea;
}

/* 右上角幽灵按钮 */
.hero-actions {
  position: absolute;
  top: 32px;
  right: 34px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.ghost-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 13px;
  border-radius: 9px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  background: rgba(255, 255, 255, 0.08);
  color: #eef3fc;
  font-family: var(--oj-font-sans);
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease);
}

.ghost-btn:hover {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.36);
  color: #ffffff;
}

/* ---------- 4 格悬浮读数条 ---------- */
.dossier-summary {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin: -32px 26px 0;
  padding: 0;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 16px;
  box-shadow: 0 2px 4px rgba(15, 23, 42, 0.04), 0 20px 44px -22px rgba(15, 23, 42, 0.26);
  overflow: hidden;
}

.summary-cell {
  display: flex;
  flex-direction: column;
  padding: 19px 24px 17px;
  border-right: 1px solid var(--oj-border);
}

.summary-cell:last-child {
  border-right: 0;
}

.summary-cell dt {
  order: 2;
  margin-top: 5px;
  font-size: 12px;
  color: var(--oj-text-sub);
}

.summary-cell dd {
  order: 1;
  margin: 0;
  font-family: var(--oj-font-mono);
  font-size: 28px;
  font-weight: 620;
  line-height: 1.1;
  letter-spacing: -0.04em;
  font-variant-numeric: tabular-nums;
  color: var(--oj-text);
}

.summary-cell dd small {
  margin-left: 4px;
  font-family: var(--oj-font-sans);
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0;
  color: var(--oj-text-weak);
}

/* ---------- 两栏 ---------- */
.dossier-body {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr);
  gap: 22px;
  margin-top: 24px;
  align-items: start;
}

.main-col,
.side-col {
  min-width: 0;
}

.main-col > .panel + .panel,
.side-col > .panel + .panel {
  margin-top: 20px;
}

.panel {
  min-width: 0;
  padding: 22px 24px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px 16px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.panel-head-main {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.panel-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  flex-shrink: 0;
}

.panel-title {
  margin: 0;
  font-family: var(--oj-font-sans);
  font-size: 16px;
  font-weight: 680;
  letter-spacing: -0.01em;
  line-height: 1.35;
  color: var(--oj-text);
}

.panel-meta {
  margin-top: 3px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--oj-text-sub);
}

.panel-meta b {
  color: var(--oj-gray-700);
  font-family: var(--oj-font-mono);
  font-weight: 600;
}

.panel-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-primary);
  white-space: nowrap;
  transition: color var(--oj-duration) var(--oj-ease);
}

.panel-link:hover {
  color: var(--oj-primary-hover);
}

/* ---------- 热力图 ---------- */
.legend {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--oj-text-sub);
  flex-shrink: 0;
}

.legend span:first-child {
  margin-right: 2px;
}

.legend span:last-child {
  margin-left: 2px;
}

.lv {
  width: 11px;
  height: 11px;
  display: inline-block;
  border-radius: 3px;
}

.heatmap-scroll {
  overflow-x: auto;
  max-width: 100%;
  min-height: 138px;
  padding-bottom: 4px;
}

.heatmap {
  width: max-content;
  min-width: 100%;
  --heat-cell: 20px;
  --heat-gap: 4px;
}

.month-row {
  margin-left: 30px;
  height: 18px;
  margin-bottom: 6px;
  align-items: center;
  font-family: var(--oj-font-sans);
  font-size: 11px;
  color: var(--oj-text-sub);
  white-space: nowrap;
}

.heat-body {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.weekday-col {
  display: grid;
  grid-template-rows: repeat(7, var(--heat-cell));
  row-gap: var(--heat-gap);
  font-family: var(--oj-font-sans);
  font-size: 11px;
  color: var(--oj-text-sub);
  width: 22px;
  flex-shrink: 0;
  text-align: right;
  line-height: var(--heat-cell);
}

.wk-blank {
  visibility: hidden;
}

.heat-col {
  display: grid;
  grid-template-rows: repeat(7, var(--heat-cell));
  row-gap: var(--heat-gap);
  width: var(--heat-cell);
}

.cell {
  width: var(--heat-cell);
  height: var(--heat-cell);
  border-radius: 4px;
  transition: transform 0.12s var(--oj-ease);
}

.cell:hover {
  transform: scale(1.15);
}

.cell.lv-0,
.legend .lv-0 { background: var(--oj-heat-0); }
.cell.lv-1,
.legend .lv-1 { background: var(--oj-heat-1); }
.cell.lv-2,
.legend .lv-2 { background: var(--oj-heat-2); }
.cell.lv-3,
.legend .lv-3 { background: var(--oj-heat-3); }
.cell.lv-4,
.legend .lv-4 { background: var(--oj-heat-4); }

/* ---------- 最近动态 ---------- */
.activity-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.activity-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 0;
  border-bottom: 1px solid var(--oj-gray-100);
}

.activity-row:first-child {
  padding-top: 4px;
}

.activity-list li:last-child .activity-row {
  border-bottom: 0;
  padding-bottom: 2px;
}

.activity-main {
  flex: 1;
  min-width: 0;
}

.act-problem {
  display: block;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color var(--oj-duration) var(--oj-ease);
}

.act-problem:hover {
  color: var(--oj-primary);
}

.act-meta {
  display: block;
  margin-top: 3px;
  font-size: 12px;
  color: var(--oj-text-sub);
}

.act-meta .mono {
  font-family: var(--oj-font-mono);
}

.act-status {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.45;
  white-space: nowrap;
  flex-shrink: 0;
}

.act-time {
  width: 76px;
  text-align: right;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: var(--oj-text-sub);
  flex-shrink: 0;
}

/* ---------- 进度 ---------- */
.diff-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.diff-top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.diff-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--oj-gray-700);
}

.diff-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.diff-1 .diff-dot { background: var(--oj-success); }
.diff-2 .diff-dot { background: var(--oj-warning); }
.diff-3 .diff-dot { background: var(--oj-danger); }

.diff-track {
  display: block;
  width: 100%;
  height: 6px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  overflow: hidden;
}

.diff-bar {
  display: block;
  height: 100%;
  border-radius: 6px;
  transition: width 0.3s var(--oj-ease);
}

.bar-1 { background: var(--oj-success); }
.bar-2 { background: var(--oj-warning); }
.bar-3 { background: var(--oj-danger); }

.diff-count {
  font-size: 18px;
  font-weight: 680;
  color: var(--oj-text);
}

.diff-count .of {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--oj-text-weak);
}

/* ---------- 语言 ---------- */
.lang-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.lang-top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 7px;
}

.lang-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--oj-gray-800);
}

.lang-count {
  font-size: 12px;
  color: var(--oj-text-sub);
  white-space: nowrap;
}

.lang-track {
  height: 6px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  display: block;
  overflow: hidden;
}

.lang-bar {
  display: block;
  height: 100%;
  border-radius: 6px;
  background: linear-gradient(90deg, #4d78ff, var(--oj-primary));
  transition: width 0.3s var(--oj-ease);
}

/* ---------- 账号设置入口 ---------- */
.settings-entry {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  background: linear-gradient(160deg, #f6f8ff 0%, #ffffff 65%);
  border-color: #dde5ff;
}

.entry-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: var(--oj-primary);
  color: #fff;
  flex-shrink: 0;
  box-shadow: 0 6px 16px -6px rgba(40, 85, 255, 0.55);
}

.entry-body {
  min-width: 0;
}

.settings-entry .settings-copy {
  margin: 8px 0 12px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}

.settings-entry .settings-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--oj-primary);
  font-size: 13px;
  font-weight: 650;
  text-decoration: none;
}

.settings-entry .settings-link:hover {
  color: var(--oj-primary-hover);
  text-decoration: underline;
}

/* ---------- 收藏 ---------- */
.fav-panel {
  margin-top: 22px;
}

.fav-list-wrap {
  min-height: 80px;
}

.fav-head,
.fav-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 100px 180px 96px;
  align-items: center;
  gap: 16px;
}

.fav-head {
  padding: 0 12px 10px;
  border-bottom: 1px solid var(--oj-border);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
}

.fav-row {
  padding: 13px 12px;
  border-bottom: 1px solid var(--oj-gray-100);
  border-radius: 8px;
  transition: background var(--oj-duration) var(--oj-ease);
}

.fav-row:last-child {
  border-bottom: 0;
}

.fav-row:hover {
  background: var(--oj-gray-50);
}

.fav-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.fav-id {
  display: inline-flex;
  align-items: center;
  padding: 2px 7px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-size: 12px;
  font-weight: 500;
  color: var(--oj-text-sub);
  flex-shrink: 0;
}

.fav-link {
  font-size: 14px;
  font-weight: 600;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.fav-link:hover {
  color: var(--oj-primary);
}

.diff-pill {
  display: inline-flex;
  align-items: center;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
}

.diff-pill.diff-1 { color: var(--oj-success); background: var(--oj-success-soft); }
.diff-pill.diff-2 { color: var(--oj-warning); background: var(--oj-warning-soft); }
.diff-pill.diff-3 { color: var(--oj-danger); background: var(--oj-danger-soft); }

.fav-time {
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
  color: var(--oj-text-sub);
}

.fav-col-action {
  text-align: right;
}

.unfav-btn {
  padding: 5px 10px;
  border: 1px solid transparent;
  border-radius: 7px;
  background: transparent;
  color: var(--oj-text-sub);
  font-family: var(--oj-font-sans);
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
  transition: color var(--oj-duration) var(--oj-ease), background var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease);
}

.unfav-btn:hover {
  color: var(--oj-danger);
  background: var(--oj-danger-soft);
  border-color: var(--oj-danger-border);
}

.unfav-btn:disabled {
  opacity: 0.5;
  cursor: wait;
}

@media (max-width: 1180px) {
  .heatmap {
    --heat-cell: 16px;
    --heat-gap: 4px;
    min-width: 520px;
  }
}

@media (max-width: 1020px) {
  .dossier-body {
    grid-template-columns: 1fr;
  }

  .side-col {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 20px;
  }

  .side-col > .panel {
    margin-top: 0;
  }

  .side-col .settings-entry {
    grid-column: 1 / -1;
  }
}

@media (max-width: 860px) {
  .hero-main {
    padding: 26px 24px 54px;
  }

  .hero-actions {
    position: static;
    margin-top: 20px;
  }
}

@media (max-width: 760px) {
  .dossier {
    padding: 20px 16px 56px;
  }

  .hero-main {
    padding: 22px 18px 50px;
    border-radius: 18px;
  }

  .dossier-id {
    gap: 14px;
  }

  .avatar-box {
    width: 64px;
    height: 64px;
    border-width: 2px;
  }

  .avatar {
    font-size: 25px;
  }

  .name {
    font-size: 25px;
  }

  .sig-text {
    font-size: 13px;
  }

  .meta {
    gap: 6px 14px;
    font-size: 12px;
  }

  .dossier-summary {
    grid-template-columns: repeat(2, 1fr);
    margin: -30px 12px 0;
    border-radius: 14px;
  }

  .summary-cell {
    padding: 15px 18px 14px;
  }

  .summary-cell:nth-child(2n) {
    border-right: 0;
  }

  .summary-cell:nth-child(n + 3) {
    border-top: 1px solid var(--oj-border);
  }

  .summary-cell dd {
    font-size: 25px;
  }

  .dossier-body {
    margin-top: 18px;
    gap: 16px;
  }

  .main-col > .panel + .panel {
    margin-top: 16px;
  }

  .side-col {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .panel {
    padding: 18px 16px;
  }

  .panel-head {
    margin-bottom: 14px;
  }

  .panel-icon {
    width: 30px;
    height: 30px;
  }

  .act-time {
    width: auto;
    min-width: 54px;
  }

  .activity-row {
    gap: 8px;
    padding: 12px 0;
  }

  .act-status {
    padding: 2px 8px;
    font-size: 11.5px;
  }

  .heatmap {
    --heat-cell: 12px;
    --heat-gap: 3px;
    min-width: 0;
  }

  .month-row {
    margin-left: 28px;
    font-size: 11px;
  }

  .heat-body {
    gap: 6px;
  }

  .weekday-col {
    width: 22px;
    font-size: 11px;
  }

  .cell {
    border-radius: 3px;
  }

  .fav-panel {
    margin-top: 16px;
  }

  .fav-head {
    display: none;
  }

  .fav-row {
    grid-template-columns: minmax(0, 1fr) auto;
    grid-template-areas:
      'title action'
      'meta meta';
    gap: 8px 10px;
    padding: 13px 0;
  }

  .fav-row:hover {
    background: transparent;
  }

  .fav-cell {
    grid-area: title;
  }

  .fav-diff {
    grid-area: meta;
    justify-self: start;
  }

  .fav-col-time {
    display: none;
  }

  .fav-col-action {
    grid-area: action;
  }

  .unfav-btn {
    padding: 4px 10px;
    border-color: var(--oj-border);
    background: var(--oj-card);
    color: var(--oj-gray-600);
  }
}
</style>
