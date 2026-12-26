<template>
  <div class="problem-page">
    <header class="problem-head">
      <div class="head-copy">
        <h1 class="problem-title">题库</h1>
        <p class="problem-sub">按难度、标签检索；点开即读题面与样例，登录后可直接提交。</p>
      </div>
      <dl class="head-meta" aria-label="平台概览">
        <div class="hm-item">
          <dt>题目</dt>
          <dd>{{ overview.totalProblems }}</dd>
        </div>
        <div class="hm-item">
          <dt>解题者</dt>
          <dd>{{ overview.solvers }}</dd>
        </div>
        <div class="hm-item">
          <dt>累计提交</dt>
          <dd>{{ overview.submits.toLocaleString() }}</dd>
        </div>
        <div class="hm-item">
          <dt>通过率</dt>
          <dd>{{ overview.acceptRate }}<small>%</small></dd>
        </div>
      </dl>
    </header>

    <router-link v-if="announcements.length" class="notice-line" to="/announcements">
      <span class="notice-label">公告</span>
      <span class="notice-title">{{ announcements[0].title }}</span>
      <span class="notice-body">{{ plainText(announcements[0].content) }}</span>
      <span class="notice-arrow" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
      </span>
    </router-link>

    <section class="index-panel" aria-label="题目列表">
      <div class="filter-top">
        <div class="search-wrap">
          <el-input
            id="problem-search"
            v-model="keyword"
            placeholder="搜索题目名称，回车检索"
            class="search-input"
            clearable
            @keyup.enter="search"
            @clear="search"
          >
            <template #prefix>
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
                <circle cx="11" cy="11" r="7" /><path d="M20 20 L16.5 16.5" />
              </svg>
            </template>
          </el-input>
        </div>

        <el-select
          v-model="tag"
          placeholder="全部标签"
          class="tag-select"
          clearable
          filterable
          @change="search"
        >
          <el-option v-for="t in tagOptions" :key="t" :label="t" :value="t" />
        </el-select>

        <button type="button" class="search-btn" @click="search">检索</button>
      </div>

      <div class="filter-facets">
        <div class="facet-group">
          <span class="facet-label">难度</span>
          <div class="seg" role="group" aria-label="按难度筛选">
            <button
              v-for="opt in difficultyOptions"
              :key="String(opt.value)"
              type="button"
              class="seg-item"
              :class="{ active: difficulty === opt.value }"
              :aria-pressed="difficulty === opt.value"
              @click="pickDifficulty(opt.value)"
            >
              {{ opt.label }}
            </button>
          </div>
        </div>

        <div v-if="userStore.isLoggedIn" class="facet-group">
          <span class="facet-label">进度</span>
          <div class="seg seg-primary" role="group" aria-label="按我的进度筛选">
            <button
              v-for="opt in progressOptions"
              :key="opt.value"
              type="button"
              class="seg-item"
              :class="{ active: progress === opt.value }"
              :aria-pressed="progress === opt.value"
              @click="pickProgress(opt.value)"
            >
              {{ opt.label }}
            </button>
          </div>
        </div>

        <button v-if="hasFilter" type="button" class="clear-link" @click="resetFilter">重置筛选</button>
      </div>

      <main class="list-card" v-loading="loading">
        <div class="list-head">
          <p class="list-count">
            共 <b>{{ total }}</b> 道题
            <span v-if="hasFilter" class="filtered-badge">已筛选</span>
          </p>
          <span class="list-hint">按题号排列</span>
        </div>

        <div class="table-head" aria-hidden="true">
          <span>题号</span>
          <span>题目</span>
          <span>难度</span>
          <span>通过率</span>
        </div>

        <ul v-if="problems.length" class="entry-list">
          <li v-for="row in problems" :key="row.id">
            <router-link :to="`/problems/${row.id}`" class="entry">
              <span class="entry-id">{{ String(row.id).padStart(3, '0') }}</span>
              <span class="entry-main">
                <span class="entry-title">
                  <span v-if="rowStatus(row.id) === 'ac'" class="my-mark mark-ac" title="已通过" aria-label="已通过">
                    <svg viewBox="0 0 24 24" width="10" height="10" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 13l4 4L19 7" /></svg>
                  </span>
                  <span v-else-if="rowStatus(row.id) === 'attempted'" class="my-mark mark-attempted" title="尝试过" aria-label="尝试过" />
                  {{ row.title }}
                </span>
                <span v-if="row.tags && row.tags.length" class="entry-tags">
                  <span v-for="t in row.tags" :key="t" class="mini-tag">{{ t }}</span>
                </span>
              </span>
              <span class="oj-diff entry-diff" :class="`diff-${row.difficulty}`">
                <i class="diff-pip" aria-hidden="true" />{{ DIFFICULTY_MAP[row.difficulty]?.label || '未知' }}
              </span>
              <span class="entry-rate">
                <span class="rate-bar" aria-hidden="true">
                  <span class="rate-fill" :style="{ width: `${passRate(row)}%`, background: rateColorVar(passRate(row)) }" />
                </span>
                <span class="rate-value tabular" :class="rateClass(passRate(row))">{{ passRate(row) }}%</span>
                <span class="rate-frac">{{ row.acceptedCount }}/{{ row.submitCount }}</span>
              </span>
            </router-link>
          </li>
        </ul>
        <el-empty v-else-if="!loading" description="没有符合条件的题目，换个筛选条件试试" :image-size="64" />

        <div v-if="total > size" class="pager-wrap">
          <el-pagination
            v-model:current-page="page"
            :page-size="size"
            :total="total"
            :pager-count="7"
            layout="prev, pager, next, jumper"
            @current-change="load"
          />
        </div>
      </main>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getProblemOverview, pageProblems, type Problem, type ProblemProgress } from '@/api/problem'
import { getLeaderboard } from '@/api/leaderboard'
import { getMyStatusMap } from '@/api/submission'
import { listAnnouncements, type AnnouncementItem } from '@/api/announcement'
import { useUserStore } from '@/stores/user'
import { DIFFICULTY_MAP } from '@/utils/status'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const problems = ref<Problem[]>([])
const keyword = ref('')
const tag = ref('')
const tagOptions = ref<string[]>([])
const difficulty = ref<number | undefined>()
const progress = ref<ProblemProgress | undefined>()
const page = ref(1)
const size = ref(10)
const total = ref(0)
const loading = ref(false)

/** 从 URL query 恢复筛选状态（分享链接/刷新不丢筛选）；非法值静默回落 */
function readQuery() {
  const kw = route.query.keyword
  const tg = route.query.tag
  const diff = Number(route.query.difficulty)
  const pg = route.query.progress
  const p = Number(route.query.page)
  keyword.value = typeof kw === 'string' ? kw : ''
  tag.value = typeof tg === 'string' ? tg : ''
  difficulty.value = diff === 1 || diff === 2 || diff === 3 ? diff : undefined
  progress.value = pg === 'ac' || pg === 'attempted' || pg === 'todo' ? pg : undefined
  page.value = Number.isInteger(p) && p >= 1 ? Math.min(p, 1000) : 1
}

// ---------- 题库行内"我的状态"（API.md v1.11 §4.4d） ----------
const myStatus = ref<Map<number, 'ac' | 'attempted'>>(new Map())

function rowStatus(id: number): 'ac' | 'attempted' | undefined {
  return myStatus.value.get(id)
}

/** 一次请求拿全量做过题的 AC 标记；未登录清空。失败不渲染标记（不影响列表） */
async function loadMyStatus() {
  if (!userStore.isLoggedIn) {
    myStatus.value = new Map()
    return
  }
  try {
    const m = await getMyStatusMap()
    const map = new Map<number, 'ac' | 'attempted'>()
    for (const id of m.acProblemIds || []) map.set(id, 'ac')
    for (const id of m.attemptedProblemIds || []) if (!map.has(id)) map.set(id, 'attempted')
    myStatus.value = map
  } catch {
    // 拦截器已提示；标记是增强信息，缺省不渲染
  }
}

/** 概览数据集中管理：一次渲染、一处兜底 */
const overview = ref({ totalProblems: 0, solvers: 0, submits: 0, acceptRate: 0 })

const difficultyOptions: { label: string; value: number | undefined }[] = [
  { label: '全部', value: undefined },
  { label: '简单', value: 1 },
  { label: '中等', value: 2 },
  { label: '困难', value: 3 },
]

/** 我的进度筛选项：与后端 progress 参数一一对应（API.md v1.12） */
const progressOptions: { label: string; value: ProblemProgress | undefined }[] = [
  { label: '全部', value: undefined },
  { label: '已通过', value: 'ac' },
  { label: '待攻克', value: 'attempted' },
  { label: '未开始', value: 'todo' },
]

const hasFilter = computed(() =>
  !!keyword.value || !!tag.value || difficulty.value !== undefined || progress.value !== undefined)

/** 公告正文是 Markdown，列表摘要里去掉标题/强调符号，只留纯文字 */
function plainText(md: string) {
  return md.replace(/[#>*_`-]+/g, ' ').replace(/\s+/g, ' ').trim()
}

function passRate(row: Problem) {
  if (!row.submitCount) return 0
  return Math.round((row.acceptedCount / row.submitCount) * 100)
}

/** 通过率三级：与列表里的文字配色同一套阈值（60/30） */
function rateClass(rate: number) {
  if (rate >= 60) return 'rate-good'
  if (rate >= 30) return 'rate-mid'
  return 'rate-low'
}

function rateColorVar(rate: number) {
  if (rate >= 60) return 'var(--oj-success)'
  if (rate >= 30) return 'var(--oj-warning)'
  return 'var(--oj-danger)'
}

const announcements = ref<AnnouncementItem[]>([])
let loadVersion = 0

function pickDifficulty(value: number | undefined) {
  if (difficulty.value === value) return
  difficulty.value = value
  search()
}

function pickProgress(value: ProblemProgress | undefined) {
  if (progress.value === value) return
  progress.value = value
  search()
}

function resetFilter() {
  keyword.value = ''
  tag.value = ''
  difficulty.value = undefined
  progress.value = undefined
  search()
}

function search() {
  page.value = 1
  load()
}

async function load() {
  const version = ++loadVersion
  loading.value = true
  try {
    const data = await pageProblems({
      keyword: keyword.value || undefined,
      difficulty: difficulty.value,
      tag: tag.value || undefined,
      progress: progress.value,
      page: page.value,
      size: size.value,
    })
    if (version !== loadVersion) return
    problems.value = data.records || []
    total.value = data.total
  } finally {
    if (version === loadVersion) loading.value = false
  }
}

/**
 * 概览条的数据源：
 * - totalProblems / tags 走 /api/problems/overview（全站维度，不随分页变化）
 * - 解题者 / 累计提交 / 整体通过率 走排行榜 summary（后端是整表聚合）
 */
onMounted(() => {
  readQuery()
  load()
  loadMyStatus()

  getLeaderboard({ page: 1, size: 1 })
    .then((lb) => {
      overview.value.solvers = lb.summary?.solverCount ?? 0
      overview.value.submits = lb.summary?.totalSubmit ?? 0
      overview.value.acceptRate = lb.summary?.overallAcceptRate ?? 0
    })
    .catch(() => { /* 概览失败不影响列表 */ })

  getProblemOverview()
    .then((data) => {
      overview.value.totalProblems = data.totalProblems
      tagOptions.value = data.tags
    })
    .catch(() => { /* 概览失败不影响列表 */ })

  listAnnouncements()
    .then((list) => { announcements.value = list.slice(0, 5) })
    .catch(() => { /* 公告失败不影响列表 */ })
})

/** 把当前筛选序列化为 URL query（空值不占参数） */
function querySnapshot() {
  return {
    keyword: keyword.value || undefined,
    tag: tag.value || undefined,
    difficulty: difficulty.value ?? undefined,
    progress: progress.value ?? undefined,
    page: page.value > 1 ? page.value : undefined,
  }
}

/**
 * 筛选/页码 → URL（replace 不进历史栈）：
 * 刷新不丢筛选，「中等 + 动态规划 第 3 页」可以直接发给别人打开还原。
 */
watch([keyword, tag, difficulty, progress, page], () => {
  if (sameAsQuery(querySnapshot())) return
  router.replace({ query: querySnapshot() })
})

/** 当前筛选状态是否与 URL query 一致（用于识别自己 replace 的回声，防止同步环） */
function sameAsQuery(next: ReturnType<typeof querySnapshot>) {
  const current = route.query
  return (
    String(current.keyword ?? '') === (next.keyword ?? '') &&
    String(current.tag ?? '') === (next.tag ?? '') &&
    String(current.difficulty ?? '') === String(next.difficulty ?? '') &&
    String(current.progress ?? '') === (next.progress ?? '') &&
    Number(current.page ?? 1) === (next.page ?? 1)
  )
}

// 浏览器前进/后退：URL 变了 → 把筛选拨回对应状态（组件复用，setup 不会重跑）。
// 先比对：若是本组件 router.replace 造成的回声（筛选其实没变），只刷新标记不重复 load——
// 否则 keyword 的 v-model 会逐键触发"URL→load"链路，打一个词发 N 个请求。
watch(
  () => route.query,
  () => {
    if (route.name !== 'problems') return
    if (sameAsQuery(querySnapshot())) {
      loadMyStatus()
      return
    }
    readQuery()
    load()
    // 从题目页返回时刷新"我的状态"标记（可能刚 AC 了一题）
    loadMyStatus()
  },
)

// 登录/登出切换：标记随之加载或清空
watch(() => userStore.isLoggedIn, loadMyStatus)
</script>

<style scoped>
.problem-page {
  max-width: 1140px;
  margin: 0 auto;
  padding: 36px 32px 72px;
}

/* ---------- 页头 ---------- */
.problem-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
  flex-wrap: wrap;
  padding-bottom: 22px;
}
.head-copy {
  min-width: 0;
}
.problem-title {
  margin: 0;
  font-family: var(--oj-font-display);
  font-size: 30px;
  font-weight: 730;
  line-height: 1.15;
  letter-spacing: -0.035em;
  color: var(--oj-text);
}
.problem-sub {
  margin: 8px 0 0;
  max-width: 52ch;
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}
.head-meta {
  display: flex;
  margin: 0;
  padding: 12px 6px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 12px;
  box-shadow: var(--oj-shadow-sm);
}
.hm-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 0 18px;
  border-right: 1px solid var(--oj-border);
}
.hm-item:last-child {
  border-right: 0;
}
.hm-item dt {
  font-size: 11px;
  color: var(--oj-text-weak);
  order: 2;
}
.hm-item dd {
  margin: 0;
  order: 1;
  font-family: var(--oj-font-mono);
  font-size: 19px;
  font-weight: 650;
  letter-spacing: -0.03em;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
  line-height: 1.25;
}
.hm-item dd small {
  font-size: 11px;
  font-weight: 500;
  margin-left: 1px;
  color: var(--oj-text-sub);
}

/* 公告条 */
.notice-line {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
  padding: 10px 16px;
  border: 1px solid var(--oj-border);
  border-radius: 11px;
  background: var(--oj-card);
  font-size: 12.5px;
  color: var(--oj-text-sub);
  transition: border-color var(--oj-duration) var(--oj-ease);
}
.notice-line:hover {
  border-color: var(--oj-primary);
}
.notice-line:hover .notice-title {
  color: var(--oj-primary);
}
.notice-label {
  flex-shrink: 0;
  padding: 1px 8px;
  border-radius: 5px;
  background: var(--oj-primary-soft);
  font-size: 11px;
  font-weight: 600;
  color: var(--oj-primary);
}
.notice-title {
  flex-shrink: 0;
  font-weight: 600;
  color: var(--oj-text);
  transition: color var(--oj-duration) var(--oj-ease);
}
.notice-body {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: var(--oj-text-weak);
}
.notice-arrow {
  flex-shrink: 0;
  margin-left: auto;
  display: inline-flex;
  color: var(--oj-text-weak);
}

/* ---------- 索引面板：筛选与列表收进同一张圆角卡 ---------- */
.index-panel {
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  background: var(--oj-card);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}

.filter-top {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 20px 12px;
}
.search-wrap {
  flex: 1;
  min-width: 0;
  max-width: 460px;
}
.search-input,
.tag-select {
  width: 100%;
}
.tag-select {
  width: 200px;
  flex-shrink: 0;
}
:deep(.search-input .el-input__wrapper),
:deep(.tag-select .el-select__wrapper) {
  min-height: 38px;
  padding: 0 12px;
  border-radius: 9px;
  background: var(--oj-gray-50);
  box-shadow: 0 0 0 1px var(--oj-border) inset;
}
:deep(.search-input .el-input__wrapper:hover),
:deep(.tag-select .el-select__wrapper:hover) {
  box-shadow: 0 0 0 1px var(--oj-border-strong) inset;
}
:deep(.search-input .el-input__wrapper.is-focus),
:deep(.tag-select .el-select__wrapper.is-focused) {
  background: var(--oj-card);
  box-shadow: 0 0 0 1px var(--oj-primary) inset, var(--oj-ring-primary);
}
:deep(.search-input .el-input__prefix) {
  color: var(--oj-text-weak);
}
.search-btn {
  flex-shrink: 0;
  height: 38px;
  padding: 0 22px;
  margin-left: auto;
  border: 0;
  border-radius: 9px;
  background: var(--oj-ink);
  color: #fff;
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.04em;
  cursor: pointer;
  box-shadow: 0 1px 2px rgba(10, 17, 34, 0.25);
  transition: background var(--oj-duration) var(--oj-ease);
}
.search-btn:hover {
  background: var(--oj-primary);
}

/* 维度筛选行：难度 + 进度 */
.filter-facets {
  display: flex;
  align-items: center;
  gap: 14px 26px;
  flex-wrap: wrap;
  padding: 0 20px 15px;
  border-bottom: 1px solid var(--oj-border);
}
.facet-group {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}
.facet-label {
  font-size: 12.5px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.seg {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 3px;
  border-radius: 9px;
  background: var(--oj-gray-100);
}
.seg-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 28px;
  padding: 0 12px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--oj-text-sub);
  white-space: nowrap;
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease),
    box-shadow var(--oj-duration) var(--oj-ease);
}
.seg-item:hover {
  color: var(--oj-text);
}
.seg-item.active {
  background: var(--oj-card);
  color: var(--oj-text);
  font-weight: 620;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.1);
}
.seg-primary .seg-item.active {
  color: var(--oj-primary);
}
.clear-link {
  margin-left: auto;
  border: 0;
  background: none;
  font-family: inherit;
  font-size: 12px;
  color: var(--oj-text-sub);
  cursor: pointer;
  padding: 4px 2px;
}
.clear-link:hover {
  color: var(--oj-primary);
}

.list-card {
  min-width: 0;
  min-height: 320px;
  background: var(--oj-card);
}
.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 48px;
  padding: 0 20px;
}
.list-count {
  font-size: 13px;
  color: var(--oj-text-sub);
}
.list-count b {
  margin: 0 3px;
  font-family: var(--oj-font-mono);
  font-size: 14px;
  color: var(--oj-text);
}
.filtered-badge {
  margin-left: 8px;
  padding: 1px 7px;
  border-radius: 5px;
  background: var(--oj-primary-soft);
  font-size: 11px;
  color: var(--oj-primary);
}
.list-hint {
  font-size: 11.5px;
  color: var(--oj-text-weak);
}

.table-head,
.entry {
  display: grid;
  grid-template-columns: 58px minmax(0, 1fr) 96px 210px;
  gap: 14px;
  align-items: center;
  padding: 0 20px;
}
.table-head {
  height: 36px;
  background: #f8fafc;
  border-top: 1px solid var(--oj-border);
  border-bottom: 1px solid var(--oj-border);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-600);
}

.entry-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.entry {
  min-height: 64px;
  border-bottom: 1px solid var(--oj-border);
  transition: background var(--oj-duration) var(--oj-ease);
}
.entry-list li:last-child .entry {
  border-bottom: 0;
}
.entry:hover {
  background: #f7f9fd;
}
.entry-id {
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: var(--oj-text-weak);
  font-variant-numeric: tabular-nums;
}
.entry-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.entry-title {
  display: flex;
  align-items: center;
  font-size: 14.5px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color var(--oj-duration) var(--oj-ease);
}
.entry:hover .entry-title {
  color: var(--oj-primary);
}
.my-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  margin-right: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.mark-ac {
  background: var(--oj-success);
  color: #fff;
}
.mark-attempted {
  border: 1.5px solid var(--oj-warning);
}
.mark-attempted::after {
  content: '';
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--oj-warning);
}
.entry-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}
.mini-tag {
  padding: 0 6px;
  border-radius: 4px;
  background: var(--oj-gray-100);
  font-size: 11px;
  line-height: 1.6;
  color: var(--oj-text-sub);
}
.entry-diff {
  font-size: 12.5px;
  font-weight: 600;
}
.diff-pip {
  width: 5px;
  height: 5px;
  margin-right: 6px;
  border-radius: 50%;
  background: currentColor;
}
.entry-rate {
  display: grid;
  grid-template-columns: minmax(36px, 1fr) 38px 54px;
  align-items: center;
  gap: 8px;
}
.rate-bar {
  height: 4px;
  border-radius: 99px;
  background: var(--oj-gray-100);
  overflow: hidden;
}
.rate-fill {
  display: block;
  height: 100%;
  border-radius: 99px;
  transition: width 0.3s var(--oj-ease);
}
.rate-value {
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 650;
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.rate-frac {
  font-family: var(--oj-font-mono);
  font-size: 11px;
  color: var(--oj-text-weak);
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--oj-border);
}

:deep(.el-empty) {
  padding: 48px 0;
}
:deep(.el-empty__description p) {
  font-size: 13px;
  color: var(--oj-text-sub);
}

@media (max-width: 860px) {
  .problem-page {
    padding: 26px 20px 56px;
  }
  .problem-head {
    flex-direction: column;
    align-items: stretch;
    gap: 18px;
  }
  .head-meta {
    justify-content: space-between;
  }
  .hm-item {
    flex: 1;
    padding: 0 12px;
  }
  .hm-item:first-child {
    padding-left: 4px;
  }
  .table-head,
  .entry {
    grid-template-columns: 44px minmax(0, 1fr) 84px 168px;
    gap: 10px;
    padding: 0 16px;
  }
  .entry-rate {
    grid-template-columns: 1fr 34px;
  }
  .rate-frac {
    display: none;
  }
}

@media (max-width: 700px) {
  .problem-page {
    padding: 20px 16px 48px;
  }
  .problem-title {
    font-size: 26px;
  }
  .problem-sub {
    font-size: 12.5px;
  }
  .head-meta {
    padding: 10px 4px;
  }
  .hm-item {
    padding: 0 8px;
  }
  .hm-item dd {
    font-size: 16px;
  }
  .notice-body,
  .notice-arrow {
    display: none;
  }
  .filter-top {
    flex-wrap: wrap;
    padding: 14px 14px 10px;
  }
  .search-wrap {
    flex: 1 0 100%;
    max-width: none;
  }
  .tag-select {
    flex: 1;
    width: auto;
    min-width: 0;
  }
  .search-btn {
    padding: 0 20px;
  }
  .filter-facets {
    padding: 0 14px 13px;
    gap: 10px 14px;
  }
  .facet-group {
    gap: 8px;
  }
  .seg-item {
    padding: 0 9px;
    font-size: 12px;
  }
  .list-head {
    height: 44px;
    padding: 0 14px;
  }
  .list-hint {
    display: none;
  }
  .table-head {
    display: none;
  }
  .entry {
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 6px 12px;
    padding: 12px 14px;
    min-height: 0;
  }
  .entry-id {
    display: none;
  }
  .entry-diff {
    grid-column: 2;
    grid-row: 1;
    align-self: center;
    font-size: 12px;
  }
  .entry-main {
    grid-column: 1;
    grid-row: 1;
  }
  .entry-rate {
    grid-column: 1 / -1;
    grid-row: 2;
    grid-template-columns: 1fr auto;
    margin-top: 4px;
  }
  .rate-frac {
    display: inline;
  }
  .entry-title {
    font-size: 14px;
  }
  .pager-wrap {
    justify-content: center;
    padding: 12px 10px;
  }
}
</style>
