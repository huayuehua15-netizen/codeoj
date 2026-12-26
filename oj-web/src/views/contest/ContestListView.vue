<template>
  <div v-loading="loading" class="contest-page">
    <header class="page-head contest-head">
      <div>
        <h1 class="page-head-title">竞赛</h1>
        <p class="page-head-sub">限时竞赛 · ACM 赛制 · 解题数优先，同数按总罚时排序。</p>
      </div>
      <dl class="season" aria-label="赛季统计">
        <div class="season-item">
          <dt><span class="season-dot dot-live" aria-hidden="true" />进行中</dt>
          <dd>{{ runningCount }}</dd>
        </div>
        <div class="season-item">
          <dt><span class="season-dot dot-upcoming" aria-hidden="true" />未开始</dt>
          <dd>{{ upcomingCount }}</dd>
        </div>
        <div class="season-item">
          <dt><span class="season-dot dot-ended" aria-hidden="true" />已结束</dt>
          <dd>{{ endedCount }}</dd>
        </div>
      </dl>
    </header>

    <!-- 进行中：墨色实时计时横幅 -->
    <section v-if="liveContests.length" class="live-section" aria-label="进行中的竞赛">
      <div class="section-bar">
        <div class="section-bar-title">
          <span class="live-pulse" aria-hidden="true" />
          <h2>正在进行的比赛</h2>
          <span class="section-count">{{ liveContests.length }}</span>
        </div>
        <span class="section-bar-hint">点击横幅进入赛场 · 计时实时刷新</span>
      </div>

      <router-link v-for="c in liveContests" :key="c.id" :to="`/contests/${c.id}`" class="live-poster">
        <div class="poster-left">
          <div class="poster-status">
            <span class="poster-live"><span class="live-dot" aria-hidden="true" />进行中</span>
            <span class="poster-mode">ACM 赛制</span>
            <span class="poster-no">#{{ String(c.id).padStart(3, '0') }}</span>
          </div>
          <h3 class="poster-title">{{ c.title }}</h3>
          <p class="poster-desc">{{ c.description || '暂无说明' }}</p>
          <div class="poster-meta">
            <span class="meta-chip">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M16 3v4M8 3v4M3 11h18" /></svg>
              {{ formatDateTime(c.startTime) }} 开始
            </span>
            <span class="meta-chip">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
              时长 {{ durationOf(c) }}
            </span>
            <span class="meta-chip">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M8 6l-5 6 5 6M16 6l5 6-5 6M14 4l-4 16" /></svg>
              {{ c.problemCount }} 道题
            </span>
          </div>
          <span class="poster-cta">
            进入竞赛
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6" /></svg>
          </span>
        </div>
        <div class="poster-right">
          <span class="countdown-label">距比赛结束</span>
          <span class="countdown-value">{{ countdownOf(c) }}</span>
          <div class="countdown-end">截止 {{ formatDateTime(c.endTime) }}</div>
          <div class="countdown-note">
            <span class="note-dot" aria-hidden="true" />
            秒级刷新 · 罚时按提交时间计算
          </div>
        </div>
      </router-link>
    </section>

    <!-- 其余竞赛：赛程面板 -->
    <section v-if="otherContests.length || liveContests.length" class="schedule-card">
      <div class="schedule-head">
        <div class="schedule-title">
          <h2>全部赛程</h2>
          <span class="schedule-total">共 {{ otherContests.length }} 场赛程</span>
        </div>
        <div class="filters" role="group" aria-label="竞赛状态筛选">
          <button
            v-for="f in FILTERS"
            :key="String(f.value)"
            class="filter-btn"
            :class="{ active: filter === f.value }"
            :aria-pressed="filter === f.value"
            type="button"
            @click="filter = f.value"
          >
            {{ f.label }}
          </button>
        </div>
      </div>

      <div class="schedule-cols" aria-hidden="true">
        <span>开赛日期</span>
        <span>状态</span>
        <span>竞赛名称</span>
        <span>题量</span>
        <span>时间信息</span>
      </div>

      <router-link v-for="c in filteredOthers" :key="c.id" :to="`/contests/${c.id}`" class="schedule-row">
        <div class="date-block">
          <span class="date-day">{{ formatDateTime(c.startTime).slice(8, 10) }}</span>
          <span class="date-month">{{ formatDateTime(c.startTime).slice(5, 7) }}月</span>
        </div>
        <div class="status-cell">
          <span class="row-status" :class="`st-${c.status}`">
            <span class="status-dot" aria-hidden="true" />
            {{ STATUS[c.status]?.label ?? '—' }}
          </span>
        </div>
        <div class="row-main">
          <p class="row-title">{{ c.title }}</p>
          <p class="row-desc">{{ formatDateTime(c.startTime) }} ~ {{ formatDateTime(c.endTime).slice(11, 16) }} · 时长 {{ durationOf(c) }}</p>
        </div>
        <span class="row-count"><b>{{ c.problemCount }}</b> 题</span>
        <div class="row-extra">
          <template v-if="c.status === 0">
            <span class="extra-countdown">{{ countdownOf(c) }}</span>
            <span class="extra-caption">后开始</span>
          </template>
          <span v-else class="extra-ended">已于 {{ formatDateTime(c.endTime).slice(5, 16) }} 结束</span>
        </div>
      </router-link>

      <el-empty v-if="!filteredOthers.length" description="该分类下暂无竞赛" :image-size="72" />
    </section>

    <div v-if="!loading && !contests.length" class="contest-empty">
      <div class="empty-icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M8 21h8M12 17v4M7 4h10v6a5 5 0 0 1-10 0V4Z" /><path d="M7 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3" /></svg>
      </div>
      <h3>暂无竞赛安排</h3>
      <p>还没有竞赛，管理员创建后就会出现在这里。</p>
    </div>
  </div>
</template>

<script setup lang="ts">
// 竞赛列表（论文 7.2 展望落地：竞赛模式）
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { listContests, type ContestVO } from '@/api/contest'
import { formatDateTime, parseServerTime } from '@/utils/datetime'
import { CONTEST_STATUS_MAP } from '@/utils/status'

const contests = ref<ContestVO[]>([])
const loading = ref(true)
const filter = ref<number | null>(null)
let timer: number | undefined

// 行内状态文案统一走 status.ts 的竞赛状态映射
const STATUS = CONTEST_STATUS_MAP

const FILTERS = [
  { label: '全部', value: null as number | null },
  { label: '未开始', value: 0 },
  { label: '已结束', value: 2 },
]

const liveContests = computed(() => contests.value.filter((c) => c.status === 1))
const otherContests = computed(() => contests.value.filter((c) => c.status !== 1))
const filteredOthers = computed(() =>
  filter.value === null ? otherContests.value : otherContests.value.filter((c) => c.status === filter.value),
)
const runningCount = computed(() => liveContests.value.length)
const upcomingCount = computed(() => contests.value.filter((c) => c.status === 0).length)
const endedCount = computed(() => contests.value.filter((c) => c.status === 2).length)

// 秒级刷新倒计时（ref 才会触发重渲染）
const now = ref(Date.now())
function refreshCountdown() {
  now.value = Date.now()
}

/** 竞赛时长展示文本（纯展示，由起止时间计算） */
function durationOf(c: ContestVO) {
  const start = parseServerTime(c.startTime)
  const end = parseServerTime(c.endTime)
  if (!start || !end || end.getTime() <= start.getTime()) return '—'
  const mins = Math.round((end.getTime() - start.getTime()) / 60000)
  const d = Math.floor(mins / 1440)
  const h = Math.floor((mins % 1440) / 60)
  const m = mins % 60
  if (d > 0) return h > 0 ? `${d} 天 ${h} 小时` : `${d} 天`
  if (h > 0) return m > 0 ? `${h} 小时 ${m} 分` : `${h} 小时`
  return `${m} 分钟`
}

/** 倒计时：进行中显示距结束、未开始显示距开始 */
function countdownOf(c: ContestVO) {
  void now.value
  const d0 = parseServerTime(c.status === 1 ? c.endTime : c.startTime)
  if (!d0) return '—'
  const diff = d0.getTime() - now.value
  if (diff <= 0) return '00:00:00'
  const d = Math.floor(diff / 86400000)
  const h = Math.floor((diff % 86400000) / 3600000)
  const m = Math.floor((diff % 3600000) / 60000)
  const s = Math.floor((diff % 60000) / 1000)
  const pad = (n: number) => String(n).padStart(2, '0')
  return d > 0 ? `${d}天 ${pad(h)}:${pad(m)}:${pad(s)}` : `${pad(h)}:${pad(m)}:${pad(s)}`
}

async function load() {
  loading.value = true
  try {
    contests.value = await listContests()
  } catch {
    // 拦截器已提示具体错误，这里退化为空列表并停止骨架遮罩
    contests.value = []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  timer = window.setInterval(refreshCountdown, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.contest-page {
  max-width: 1140px;
  margin: 0 auto;
  padding: 36px 32px 72px;
}

.contest-head {
  border-bottom: 0;
  padding-bottom: 0;
  margin-bottom: 22px;
}
.season {
  display: flex;
  align-items: stretch;
  margin: 0;
  padding: 10px 6px;
  flex-shrink: 0;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.season-item {
  min-width: 104px;
  padding: 2px 20px;
  text-align: left;
}
.season-item + .season-item {
  border-left: 1px solid var(--oj-border);
}
.season-item dt {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.season-item dd {
  margin: 6px 0 0;
  font-family: var(--oj-font-mono);
  font-size: 24px;
  font-weight: 650;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
  color: var(--oj-text);
}
.season-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.dot-live { background: var(--oj-success); }
.dot-upcoming { background: var(--oj-primary); }
.dot-ended { background: var(--oj-gray-300); }

/* ---------- 进行中：墨色实时计时横幅 ---------- */
.live-section {
  margin-bottom: 24px;
}
.section-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}
.section-bar-title {
  display: flex;
  align-items: center;
  gap: 10px;
}
.section-bar-title h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 680;
  letter-spacing: -0.01em;
  color: var(--oj-text);
}
.section-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 22px;
  height: 22px;
  padding: 0 7px;
  border-radius: var(--oj-radius-pill);
  background: var(--oj-success-soft);
  color: var(--oj-success);
  font-size: 12px;
  font-weight: 650;
  font-family: var(--oj-font-mono);
}
.section-bar-hint {
  font-size: 12px;
  color: var(--oj-text-weak);
}
.live-pulse {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--oj-success);
  box-shadow: 0 0 0 4px rgba(14, 159, 110, 0.14);
}

.live-poster {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 312px;
  background: var(--oj-ink);
  color: #fff;
  border: 1px solid rgba(10, 17, 34, 0.9);
  border-radius: var(--oj-radius);
  margin-bottom: 14px;
  overflow: hidden;
  box-shadow: 0 2px 4px rgba(10, 17, 34, 0.06), 0 22px 44px -26px rgba(10, 17, 34, 0.45);
  transition: transform var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.live-poster:last-child {
  margin-bottom: 0;
}
.live-poster::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(620px 360px at 94% 10%, rgba(40, 85, 255, 0.36), transparent 65%),
    radial-gradient(480px 320px at 8% 100%, rgba(87, 217, 163, 0.12), transparent 64%),
    linear-gradient(rgba(255, 255, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.03) 1px, transparent 1px);
  background-size: auto, auto, 40px 40px, 40px 40px;
  mask-image: radial-gradient(130% 120% at 70% 20%, #000 35%, transparent 95%);
}
.live-poster:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 8px rgba(10, 17, 34, 0.08), 0 28px 54px -26px rgba(10, 17, 34, 0.55);
}
.poster-left {
  position: relative;
  padding: 28px 32px 26px;
  min-width: 0;
}
.poster-status {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 12px;
  color: #a9b6cf;
}
.poster-live {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 3px 11px;
  border-radius: var(--oj-radius-pill);
  background: rgba(87, 217, 163, 0.15);
  border: 1px solid rgba(87, 217, 163, 0.3);
  color: #57d9a3;
  font-weight: 600;
  font-size: 12px;
  line-height: 1.5;
}
.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #57d9a3;
  box-shadow: 0 0 0 3px rgba(87, 217, 163, 0.18);
}
.poster-mode {
  padding: 3px 10px;
  border-radius: var(--oj-radius-pill);
  background: rgba(127, 163, 255, 0.14);
  color: #a8c2ff;
  font-size: 11.5px;
  font-weight: 550;
}
.poster-no {
  margin-left: auto;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: #7f8ba6;
  font-variant-numeric: tabular-nums;
}
.poster-title {
  margin: 16px 0 0;
  font-size: clamp(22px, 2.3vw, 28px);
  font-weight: 720;
  line-height: 1.3;
  letter-spacing: -0.03em;
  color: #ffffff;
}
.poster-desc {
  margin: 10px 0 0;
  max-width: 46em;
  font-size: 13.5px;
  line-height: 1.75;
  color: #a9b6cf;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.poster-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  margin-top: 16px;
  font-size: 12.5px;
  color: #c4cfe3;
}
.meta-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-variant-numeric: tabular-nums;
}
.meta-chip svg {
  color: #7fa3ff;
  flex-shrink: 0;
}
.poster-cta {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-top: 22px;
  height: 36px;
  padding: 0 16px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-primary);
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  box-shadow: 0 6px 20px -8px rgba(40, 85, 255, 0.7);
  transition: background var(--oj-duration) var(--oj-ease), gap var(--oj-duration) var(--oj-ease);
}
.live-poster:hover .poster-cta {
  background: #3a66ff;
  gap: 10px;
}

.poster-right {
  position: relative;
  border-left: 1px solid rgba(255, 255, 255, 0.09);
  padding: 28px 28px 26px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: rgba(255, 255, 255, 0.035);
}
.countdown-label {
  font-size: 12.5px;
  font-weight: 600;
  color: #a9b6cf;
}
.countdown-value {
  margin-top: 10px;
  font-family: var(--oj-font-mono);
  font-size: 32px;
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: -0.02em;
  color: #ffffff;
  font-variant-numeric: tabular-nums;
  word-break: keep-all;
}
.countdown-end {
  margin-top: 8px;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: #7fa3ff;
  font-variant-numeric: tabular-nums;
}
.countdown-note {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
  font-size: 11.5px;
  color: #8b96a8;
}
.note-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #57d9a3;
  flex-shrink: 0;
}

/* ---------- 赛程面板 ---------- */
.contest-empty {
  margin-top: 18px;
  padding: 44px 24px;
  text-align: center;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.empty-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 16px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.contest-empty h3 {
  margin: 16px 0 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--oj-text);
}
.contest-empty p {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--oj-text-sub);
}
.schedule-card {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  overflow: hidden;
  box-shadow: var(--oj-shadow-sm);
}
.schedule-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px;
  padding: 18px 22px;
}
.schedule-title {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex-wrap: wrap;
}
.schedule-title h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 680;
  letter-spacing: -0.01em;
  color: var(--oj-text);
}
.schedule-total {
  font-size: 12px;
  color: var(--oj-text-weak);
}
.filters {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 3px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-gray-100);
}
.filter-btn {
  padding: 5px 14px;
  border: 0;
  border-radius: var(--oj-radius-sm);
  background: transparent;
  color: var(--oj-text-sub);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 550;
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease),
    box-shadow var(--oj-duration) var(--oj-ease);
}
.filter-btn:hover {
  color: var(--oj-text);
}
.filter-btn.active {
  background: var(--oj-card);
  color: var(--oj-primary);
  font-weight: 620;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.1);
}

.schedule-cols {
  display: grid;
  grid-template-columns: 88px 104px minmax(0, 1fr) 76px 176px;
  gap: 16px;
  align-items: center;
  padding: 10px 22px;
  border-top: 1px solid var(--oj-border);
  border-bottom: 1px solid var(--oj-border);
  background: #f8fafc;
  font-size: 12px;
  font-weight: 600;
  font-family: var(--oj-font-sans);
  color: var(--oj-text-sub);
}
.schedule-cols span:last-child {
  text-align: right;
}
.schedule-row {
  display: grid;
  grid-template-columns: 88px 104px minmax(0, 1fr) 76px 176px;
  gap: 16px;
  align-items: center;
  padding: 16px 22px;
  border-bottom: 1px solid var(--oj-gray-100);
  transition: background var(--oj-duration) var(--oj-ease);
}
.schedule-row:last-of-type {
  border-bottom: 0;
}
.schedule-row:hover {
  background: var(--oj-primary-softer);
}
.date-block {
  display: flex;
  align-items: baseline;
  gap: 5px;
}
.date-day {
  font-family: var(--oj-font-mono);
  font-size: 22px;
  font-weight: 650;
  line-height: 1;
  font-variant-numeric: tabular-nums;
  color: var(--oj-text);
}
.date-month {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.status-cell {
  display: flex;
  align-items: center;
}
.row-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  width: max-content;
  padding: 3px 10px;
  border-radius: var(--oj-radius-pill);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
  white-space: nowrap;
}
.status-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.st-0 { background: var(--oj-primary-soft); color: var(--oj-primary); }
.st-1 { background: var(--oj-success-soft); color: var(--oj-success); }
.st-2 { background: var(--oj-gray-100); color: var(--oj-text-sub); }
.row-main {
  min-width: 0;
}
.row-title {
  margin: 0;
  font-size: 14.5px;
  font-weight: 650;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color var(--oj-duration) var(--oj-ease);
}
.schedule-row:hover .row-title {
  color: var(--oj-primary);
}
.row-desc {
  margin: 5px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.row-count {
  font-size: 12.5px;
  color: var(--oj-text-sub);
  white-space: nowrap;
}
.row-count b {
  font-family: var(--oj-font-mono);
  font-size: 14px;
  font-weight: 650;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
}
.row-extra {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 3px;
  min-width: 0;
}
.extra-countdown {
  font-family: var(--oj-font-mono);
  font-size: 13.5px;
  font-weight: 600;
  color: var(--oj-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.extra-ended {
  font-size: 12px;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.extra-caption {
  font-size: 11px;
  color: var(--oj-text-weak);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

:deep(.el-empty__description p) {
  font-size: 13px;
  color: var(--oj-text-sub);
}

@media (max-width: 980px) {
  .contest-head {
    flex-direction: column;
    align-items: stretch;
  }
  .season {
    width: 100%;
  }
  .season-item {
    flex: 1;
    min-width: 0;
    padding: 2px 16px;
  }
  .season-item:first-child {
    padding-left: 16px;
  }
  .live-poster {
    grid-template-columns: 1fr;
  }
  .poster-right {
    border-left: 0;
    border-top: 1px solid rgba(255, 255, 255, 0.09);
    padding: 20px 32px;
  }
  .countdown-note {
    margin-top: 12px;
    padding-top: 10px;
  }
  .schedule-cols {
    display: none;
  }
  .schedule-row {
    grid-template-columns: 68px 88px minmax(0, 1fr) 136px;
    gap: 12px;
  }
  .row-count {
    display: none;
  }
}
@media (max-width: 720px) {
  .contest-page {
    padding: 24px 16px 48px;
  }
  .page-head-title {
    font-size: 26px;
  }
  .section-bar-hint {
    display: none;
  }
  .poster-left {
    padding: 22px 20px 20px;
  }
  .poster-no {
    display: none;
  }
  .poster-title {
    font-size: 21px;
  }
  .poster-desc {
    font-size: 13px;
  }
  .poster-meta {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
    font-size: 12px;
  }
  .poster-right {
    padding: 18px 20px;
  }
  .countdown-value {
    font-size: 26px;
  }
  .countdown-end {
    font-size: 11.5px;
  }
  .schedule-head {
    flex-direction: column;
    align-items: stretch;
    padding: 16px;
  }
  .schedule-title {
    justify-content: space-between;
  }
  .filters {
    align-self: flex-start;
  }
  .schedule-row {
    grid-template-columns: 52px minmax(0, 1fr);
    grid-template-rows: auto auto;
    gap: 8px 12px;
    padding: 14px 16px;
  }
  .date-block {
    grid-column: 1;
    grid-row: 1;
    flex-direction: column;
    gap: 3px;
    align-items: flex-start;
  }
  .status-cell {
    grid-column: 1;
    grid-row: 2;
  }
  .row-status {
    padding: 2px 7px;
    font-size: 11px;
    gap: 4px;
  }
  .row-main {
    grid-column: 2;
    grid-row: 1;
  }
  .row-extra {
    grid-column: 2;
    grid-row: 2;
    flex-direction: row;
    align-items: baseline;
    justify-content: flex-end;
    gap: 6px;
  }
}
</style>
