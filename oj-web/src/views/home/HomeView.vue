<template>
  <div class="home">
    <!-- 首屏：墨色舞台。整页唯一的大块深色，承载主张与判题回执 -->
    <section class="hero" aria-label="平台首页">
      <div class="hero-copy">
        <p class="hero-kicker">
          <span class="kicker-dot" aria-hidden="true" />
          在线代码评测 · 五语言沙箱
        </p>
        <h1>提交。编译。<span class="blue">判定。</span></h1>
        <p class="lede">
          测试点级结果、<b>耗时与内存</b>逐条返回，判题状态实时推送。<br />
          从按下提交到看见判定，只差几秒。
        </p>
        <div class="hero-actions">
          <router-link class="btn-primary" to="/problems">
            浏览题库
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M5 12h14M13 6l6 6-6 6" />
            </svg>
          </router-link>
          <router-link class="btn-secondary" to="/leaderboard">查看排行榜</router-link>
        </div>
        <p class="hero-footnote">C / C++ / Java / Python3 / JavaScript · 判题结果实时推送</p>
      </div>

      <!-- 判题回执：真实结果页的信息结构，作为产品本体的展示 -->
      <aside class="verdict-card" aria-label="判题结果示例">
        <header class="vc-head">
          <span class="vc-lang">C++ 17</span>
          <span class="vc-id">#1847</span>
          <span class="vc-status">已通过</span>
        </header>
        <div class="vc-body">
          <div class="vc-title-row">
            <span class="vc-verdict">Accepted</span>
            <span class="vc-title">A+B Problem</span>
          </div>
          <dl class="vc-metrics">
            <div><dt>耗时</dt><dd>12 <small>ms</small></dd></div>
            <div><dt>内存</dt><dd>3.2 <small>MB</small></dd></div>
            <div><dt>用例</dt><dd>5/5</dd></div>
          </dl>
          <ul class="vc-cases">
            <li v-for="c in HERO_CASES" :key="c.no">
              <span class="vc-case-no">{{ c.no }}</span>
              <span class="vc-case-bar"><i :style="{ width: `${c.pct}%` }" /></span>
              <span class="vc-case-time">{{ c.ms }} ms</span>
            </li>
          </ul>
        </div>
        <footer class="vc-foot">
          <span class="vc-foot-dot" aria-hidden="true" />
          结果经 WebSocket 实时推送，无需刷新
        </footer>
      </aside>
    </section>

    <!-- 平台读数：从舞台下沿浮出，形成层次 -->
    <dl class="ledger" aria-label="平台数据">
      <div class="ledger-row">
        <dt>题库</dt>
        <dd>{{ stats.totalProblems ?? '—' }}<small>题</small></dd>
      </div>
      <div class="ledger-row">
        <dt>解题者</dt>
        <dd>{{ stats.solvers ?? '—' }}<small>人</small></dd>
      </div>
      <div class="ledger-row">
        <dt>累计提交</dt>
        <dd>{{ formatCount(stats.totalSubmit) }}<small>次</small></dd>
      </div>
      <div class="ledger-row">
        <dt>单题最高 AC</dt>
        <dd>{{ stats.maxAcCount ?? '—' }}<small>题</small></dd>
      </div>
    </dl>

    <!-- 最新公告：一条就够，不占首屏 -->
    <router-link v-if="announcements[0]" class="notice" to="/announcements">
      <span class="notice-label">公告</span>
      <span class="notice-title">{{ announcements[0].title }}</span>
      <span class="notice-date">{{ formatDateTime(announcements[0].createdAt).slice(0, 10) }}</span>
    </router-link>

    <div class="section-head">
      <div>
        <h2 class="section-title">开始做题</h2>
        <p class="section-sub">按难度和标签筛选，读题、写码、提交都在一个页面完成。</p>
      </div>
      <router-link class="section-link" to="/problems">
        全部题目
        <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M5 12h14M13 6l6 6-6 6" />
        </svg>
      </router-link>
    </div>

    <section class="lower">
      <div class="card problems-card">
        <div class="card-head">
          <span class="card-title">题目列表</span>
          <span class="card-meta">按题号</span>
        </div>
        <template v-if="problems.length">
          <div class="prob-head" aria-hidden="true">
            <span>ID</span><span>题目</span><span>难度</span><span>通过率</span>
          </div>
          <router-link v-for="row in problems" :key="row.id" class="prob-row" :to="`/problems/${row.id}`">
            <span class="prob-id">#{{ row.id }}</span>
            <span class="prob-main">
              <span class="prob-title">{{ row.title }}</span>
              <span v-if="row.tags && row.tags.length" class="prob-tags">
                <span v-for="t in row.tags.slice(0, 2)" :key="t" class="tag">{{ t }}</span>
              </span>
            </span>
            <span class="diff" :class="`diff-${row.difficulty}`">{{ DIFFICULTY_MAP[row.difficulty]?.label || '未知' }}</span>
            <span class="acc">{{ passRate(row) }}%</span>
          </router-link>
        </template>
        <el-empty v-else description="暂无题目" :image-size="64" />
      </div>

      <div class="card rank-card">
        <div class="card-head">
          <span class="card-title">全站榜单</span>
          <span class="card-meta">总榜前五</span>
        </div>
        <template v-if="topFive.length">
          <ul class="rank-list">
            <li v-for="row in topFive" :key="row.rank" class="rank-row" :class="{ top: row.rank === 1 }">
              <span class="rank-no" :class="{ first: row.rank === 1 }">{{ String(row.rank).padStart(2, '0') }}</span>
              <span class="rank-avatar">
                <img v-if="row.avatar" :src="row.avatar" alt="" />
                <span v-else aria-hidden="true">{{ (row.username || '?').slice(0, 1).toUpperCase() }}</span>
              </span>
              <span class="rank-main">
                <span class="rank-name">{{ row.username || `用户 ${row.userId}` }}</span>
              </span>
              <span class="rank-ac">{{ row.acCount }}<small>AC</small></span>
            </li>
          </ul>
        </template>
        <el-empty v-else description="榜单暂无数据" :image-size="64" />
      </div>
    </section>

    <!-- 全站活跃度：热力几何，与个人中心同源（utils/heatmap.ts） -->
    <section v-if="siteGrid" class="card pulse" aria-label="全站活跃度">
      <div class="pulse-head">
        <div>
          <h2 class="pulse-title">全站活跃度</h2>
          <p class="pulse-sub">
            近半年共 <b class="tabular">{{ siteGrid.totalInRange }}</b> 次提交，
            <b class="tabular">{{ siteGrid.activeDays }}</b> 天有人做题。
          </p>
        </div>
        <p class="pulse-legend" aria-hidden="true">
          <span>少</span>
          <span class="lv lv-0" /><span class="lv lv-1" /><span class="lv lv-2" /><span class="lv lv-3" /><span class="lv lv-4" />
          <span>多</span>
        </p>
      </div>

      <div class="pulse-scroll">
        <div class="pulse-map" role="img" aria-label="近 26 周全站提交热力图">
          <div class="pulse-months" :style="siteGridStyle">
            <span
              v-for="(m, i) in siteGrid.monthLabels"
              :key="i"
              class="pulse-month"
              :style="{ gridColumnStart: m.column + 1 }"
            >{{ m.label }}</span>
          </div>
          <div class="pulse-grid" :style="siteGridStyle">
            <div v-for="(col, ci) in siteGrid.columns" :key="ci" class="pulse-col">
              <span
                v-for="cell in col"
                :key="cell.date"
                class="pulse-cell"
                :class="`lv-${cell.level}`"
                :title="`${cell.date} · ${cell.count} 次提交`"
              />
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="features" aria-label="平台能力">
      <article v-for="f in FEATURES" :key="f.title" class="feature">
        <span class="feature-icon" aria-hidden="true" v-html="f.icon" />
        <div>
          <h3 class="feature-title">{{ f.title }}</h3>
          <p class="feature-desc">{{ f.desc }}</p>
        </div>
      </article>
    </section>
  </div>
</template>

<script setup lang="ts">
// 平台首页（落地页）：公开数据并行拉取，失败降级为空态。
import { computed, onMounted, reactive, ref } from 'vue'
import { getProblemOverview, pageProblems, type Problem } from '@/api/problem'
import { getLeaderboard, getSiteActivity } from '@/api/leaderboard'
import { listAnnouncements, type AnnouncementItem } from '@/api/announcement'
import { formatDateTime } from '@/utils/datetime'
import { DIFFICULTY_MAP } from '@/utils/status'
import { buildHeatmapGrid, quantileThresholds, type HeatmapGrid } from '@/utils/heatmap'

const stats = reactive<{
  totalProblems?: number
  solvers?: number
  totalSubmit?: number
  maxAcCount?: number
}>({})

const announcements = ref<AnnouncementItem[]>([])
const problems = ref<Problem[]>([])
const topFive = ref<{ rank: number; userId: number; username?: string; avatar?: string | null; acCount: number }[]>([])

/** 首屏判题回执的用例条：静态示意，数值与真实结果页同构 */
const HERO_CASES = [
  { no: '01', ms: 8, pct: 22 },
  { no: '02', ms: 11, pct: 34 },
  { no: '03', ms: 12, pct: 42 },
  { no: '04', ms: 9, pct: 26 },
  { no: '05', ms: 12, pct: 38 },
]

/** 全站活跃度热力图；拉取失败就整块不渲染，不让空网格占位 */
const siteGrid = ref<HeatmapGrid>()
const siteGridStyle = computed(() => ({
  gridTemplateColumns: `repeat(${siteGrid.value?.columns.length ?? 0}, var(--pulse-cell))`,
  columnGap: 'var(--pulse-gap)',
}))

/** 能力卡：内联 SVG 图标（stroke 继承 currentColor） */
const FEATURES = [
  {
    title: '五语言沙箱',
    desc: 'C / C++ / Java / Python / JavaScript，独立镜像编译执行。',
    icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><polyline points="8 6 3 12 8 18"/><polyline points="16 6 21 12 16 18"/><line x1="13.5" y1="4.5" x2="10.5" y2="19.5"/></svg>',
  },
  {
    title: '用例级判定',
    desc: '每个测试点的状态、耗时、内存逐条呈现，错在哪个用例一眼可见。',
    icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>',
  },
  {
    title: '实时推送',
    desc: '排队、编译、判题、出结果，状态自动推进，不用刷新页面。',
    icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2 4 14h7l-1 8 9-12h-7l1-8z"/></svg>',
  },
  {
    title: '竞赛与复盘',
    desc: 'ACM 赛制实时排名，错题本与热力图把每次练习沉淀下来。',
    icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M8 21h8M12 17v4"/><path d="M7 4h10v5a5 5 0 0 1-10 0V4z"/><path d="M17 5h3v2a4 4 0 0 1-4 4M7 5H4v2a4 4 0 0 0 4 4"/></svg>',
  },
]

function passRate(row: Problem) {
  if (!row.submitCount) return 0
  return Math.round((row.acceptedCount / row.submitCount) * 100)
}

/** 大数字用等宽字体，超过一万时给 k 缩写，避免撑破读数卡 */
function formatCount(n?: number) {
  if (n == null) return '—'
  return n >= 10000 ? `${(n / 1000).toFixed(1)}k` : String(n)
}

onMounted(async () => {
  const [overview, board, anns, list, pulse] = await Promise.allSettled([
    getProblemOverview(),
    getLeaderboard({ page: 1, size: 5 }),
    listAnnouncements(),
    pageProblems({ page: 1, size: 4 }),
    getSiteActivity(182),
  ])
  if (overview.status === 'fulfilled') {
    stats.totalProblems = overview.value.totalProblems
  }
  if (board.status === 'fulfilled') {
    stats.solvers = board.value.summary?.solverCount
    stats.totalSubmit = board.value.summary?.totalSubmit
    stats.maxAcCount = board.value.summary?.maxAcCount
    topFive.value = (board.value.items || []).slice(0, 5)
  }
  if (anns.status === 'fulfilled') announcements.value = (anns.value || []).slice(0, 3)
  if (list.status === 'fulfilled') problems.value = (list.value.records || []).slice(0, 4)
  // 活跃度为 0 时不渲染：空白的半年网格比没有更让人怀疑平台是不是废了
  if (pulse.status === 'fulfilled' && (pulse.value || []).length) {
    // 全站量级远大于个人（一天几十次提交是常态），色阶按当期分布自适应，
    // 否则所有格子都会落到最高档，图变成一坨纯色看不出起伏
    const levels = quantileThresholds(pulse.value.map((d) => d.total))
    const grid = buildHeatmapGrid(new Date(), pulse.value, 26, levels)
    if (grid.totalInRange > 0) siteGrid.value = grid
  }
})
</script>

<style scoped>
.home {
  max-width: 1160px;
  margin: 0 auto;
  padding: 28px 32px 72px;
}

/* ---------- 首屏：墨色舞台 ---------- */
.hero {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.18fr) minmax(320px, 0.82fr);
  gap: 48px;
  align-items: center;
  padding: 52px 48px 62px;
  border-radius: 22px;
  background: var(--oj-ink);
  color: #eef2f9;
  overflow: hidden;
  box-shadow: 0 2px 4px rgba(10, 17, 34, 0.08), 0 32px 64px -32px rgba(10, 17, 34, 0.5);
}
/* 网格 + 双色光晕：舞台的“空间感”全在这里 */
.hero::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    radial-gradient(680px 420px at 92% 4%, rgba(40, 85, 255, 0.42), transparent 64%),
    radial-gradient(560px 400px at -4% 96%, rgba(79, 110, 255, 0.2), transparent 62%),
    linear-gradient(rgba(255, 255, 255, 0.032) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.032) 1px, transparent 1px);
  background-size: auto, auto, 48px 48px, 48px 48px;
  mask-image: radial-gradient(120% 100% at 60% 0%, #000 30%, transparent 92%);
}
.hero > * {
  position: relative;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  margin: 0 0 20px;
  padding: 5px 13px 5px 10px;
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.05);
  font-size: 12px;
  letter-spacing: 0.03em;
  color: #a9b6cf;
}
.kicker-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #57d9a3;
  box-shadow: 0 0 0 3px rgba(87, 217, 163, 0.16);
}

.hero h1 {
  margin: 0;
  font-size: clamp(42px, 4.6vw, 58px);
  line-height: 1.08;
  letter-spacing: -0.05em;
  font-weight: 740;
  color: #f7f9fd;
}
.hero h1 .blue {
  color: #8fb0ff;
}
.lede {
  margin: 20px 0 0;
  max-width: 30em;
  font-size: 14.5px;
  line-height: 1.85;
  color: #9aa7c0;
}
.lede b {
  color: #dfe7f5;
  font-weight: 600;
}
.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 30px;
  flex-wrap: wrap;
}
.btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 44px;
  padding: 0 22px;
  border-radius: 11px;
  background: var(--oj-primary);
  color: #fff;
  font-size: 14px;
  font-weight: 650;
  box-shadow: 0 8px 24px -8px rgba(40, 85, 255, 0.75), inset 0 1px 0 rgba(255, 255, 255, 0.2);
  transition: background var(--oj-duration) var(--oj-ease), transform var(--oj-duration) var(--oj-ease),
    box-shadow var(--oj-duration) var(--oj-ease);
}
.btn-primary:hover {
  background: #3a63ff;
  transform: translateY(-1px);
  box-shadow: 0 12px 30px -8px rgba(40, 85, 255, 0.8), inset 0 1px 0 rgba(255, 255, 255, 0.2);
}
.btn-secondary {
  display: inline-flex;
  align-items: center;
  height: 44px;
  padding: 0 20px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.04);
  color: #dbe3f2;
  font-size: 14px;
  font-weight: 600;
  transition: background var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease);
}
.btn-secondary:hover {
  background: rgba(255, 255, 255, 0.09);
  border-color: rgba(255, 255, 255, 0.26);
}
.hero-footnote {
  margin: 18px 0 0;
  font-size: 11.5px;
  letter-spacing: 0.02em;
  color: #6f7c96;
}

/* 判题回执卡：深色舞台上的浅色内嵌卡，信息结构对齐真实结果页 */
.verdict-card {
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.11);
  backdrop-filter: blur(6px);
  overflow: hidden;
  box-shadow: 0 24px 48px -24px rgba(0, 0, 0, 0.5);
}
.vc-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  font-family: var(--oj-font-mono);
  font-size: 10.5px;
  color: #8492ac;
}
.vc-lang {
  padding: 2px 8px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.07);
  color: #c6d2e6;
}
.vc-status {
  margin-left: auto;
  padding: 2px 9px;
  border-radius: 99px;
  background: rgba(87, 217, 163, 0.12);
  color: #57d9a3;
  font-family: var(--oj-font-sans);
  font-size: 11px;
  font-weight: 600;
}
.vc-body {
  padding: 18px 18px 16px;
}
.vc-title-row {
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}
.vc-verdict {
  font-size: 22px;
  font-weight: 720;
  letter-spacing: -0.03em;
  color: #6ee7b7;
  line-height: 1.2;
}
.vc-title {
  font-size: 12.5px;
  color: #8b98b1;
}
.vc-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin: 16px 0 0;
  padding: 12px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
}
.vc-metrics div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.vc-metrics dt {
  font-size: 10.5px;
  color: #77849d;
}
.vc-metrics dd {
  margin: 0;
  font-family: var(--oj-font-mono);
  font-size: 17px;
  font-weight: 600;
  letter-spacing: -0.02em;
  color: #e9eef8;
  font-variant-numeric: tabular-nums;
}
.vc-metrics dd small {
  margin-left: 2px;
  font-size: 9.5px;
  font-weight: 500;
  color: #77849d;
}
.vc-cases {
  list-style: none;
  margin: 14px 0 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 7px;
}
.vc-cases li {
  display: grid;
  grid-template-columns: 22px minmax(0, 1fr) 52px;
  align-items: center;
  gap: 10px;
}
.vc-case-no {
  font-family: var(--oj-font-mono);
  font-size: 10px;
  color: #77849d;
}
.vc-case-bar {
  height: 4px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.07);
  overflow: hidden;
}
.vc-case-bar i {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #2fbf8f, #57d9a3);
}
.vc-case-time {
  font-family: var(--oj-font-mono);
  font-size: 10px;
  text-align: right;
  color: #8492ac;
  font-variant-numeric: tabular-nums;
}
.vc-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
  background: rgba(0, 0, 0, 0.18);
  font-size: 10.5px;
  color: #77849d;
}
.vc-foot-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #57d9a3;
  flex-shrink: 0;
}

/* ---------- 读数条：压住舞台下沿 ---------- */
.ledger {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin: -30px 26px 0;
  padding: 0;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 16px;
  box-shadow: 0 2px 4px rgba(15, 23, 42, 0.04), 0 20px 44px -22px rgba(15, 23, 42, 0.28);
  overflow: hidden;
}
.ledger-row {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 18px 24px 16px;
  border-right: 1px solid var(--oj-border);
}
.ledger-row:last-child {
  border-right: 0;
}
.ledger-row dt {
  font-size: 12px;
  color: var(--oj-text-sub);
  order: 2;
}
.ledger-row dd {
  margin: 0;
  order: 1;
  font-family: var(--oj-font-mono);
  font-size: 26px;
  line-height: 1.1;
  font-weight: 620;
  letter-spacing: -0.04em;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
}
.ledger-row dd small {
  margin-left: 4px;
  font-family: var(--oj-font-sans);
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0;
  color: var(--oj-text-weak);
}

/* ---------- 公告 ---------- */
.notice {
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding: 12px 16px;
  margin-top: 22px;
  border: 1px solid var(--oj-border);
  border-radius: 11px;
  background: var(--oj-card);
  color: var(--oj-text-sub);
  transition: border-color var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.notice:hover {
  border-color: var(--oj-primary);
  box-shadow: 0 0 0 3px rgba(40, 85, 255, 0.07);
}
.notice:hover .notice-title {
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
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 550;
  color: var(--oj-text);
  transition: color var(--oj-duration) var(--oj-ease);
}
.notice-date {
  flex-shrink: 0;
  font-family: var(--oj-font-mono);
  font-size: 11px;
  color: var(--oj-text-weak);
}

/* ---------- section ---------- */
.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin: 40px 0 16px;
}
.section-title {
  margin: 0;
  font-size: 22px;
  font-weight: 720;
  letter-spacing: -0.03em;
}
.section-sub {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.section-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12.5px;
  font-weight: 620;
  color: var(--oj-primary);
  white-space: nowrap;
}
.section-link:hover {
  color: var(--oj-primary-hover);
}

/* ---------- 题目/榜单 ---------- */
.lower {
  display: grid;
  grid-template-columns: minmax(0, 1.42fr) minmax(0, 1fr);
  gap: 22px;
}
.problems-card,
.rank-card {
  padding: 0;
  overflow: hidden;
  border-radius: var(--oj-radius);
}
.card-head {
  height: 50px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  border-bottom: 1px solid var(--oj-border);
}
.card-title {
  font-size: 14.5px;
  font-weight: 680;
  letter-spacing: -0.01em;
}
.card-meta {
  font-size: 11.5px;
  color: var(--oj-text-weak);
}
.prob-head,
.prob-row {
  display: grid;
  grid-template-columns: 48px minmax(0, 1fr) 72px 104px;
  gap: 12px;
  align-items: center;
  padding: 0 20px;
}
.prob-head {
  height: 34px;
  background: var(--oj-gray-50);
  border-bottom: 1px solid var(--oj-border);
  font-size: 11.5px;
  font-weight: 550;
  color: var(--oj-text-weak);
}
.prob-head span:last-child {
  text-align: right;
}
.prob-row {
  min-height: 62px;
  border-bottom: 1px solid var(--oj-border);
  transition: background var(--oj-duration) var(--oj-ease);
}
.prob-row:last-child {
  border-bottom: 0;
}
.prob-row:hover {
  background: #f7f9fd;
}
.prob-row:hover .prob-title {
  color: var(--oj-primary);
}
.prob-id {
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  color: var(--oj-text-weak);
}
.prob-main {
  min-width: 0;
}
.prob-title {
  display: block;
  font-size: 14px;
  font-weight: 580;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--oj-text);
  transition: color var(--oj-duration) var(--oj-ease);
}
.prob-tags {
  display: flex;
  gap: 4px;
  margin-top: 4px;
}
.tag {
  font-size: 10.5px;
  line-height: 1.5;
  color: var(--oj-text-weak);
}
.tag + .tag::before {
  content: '·';
  margin-right: 6px;
  color: var(--oj-gray-300);
}
.diff {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  font-weight: 600;
}
.diff-1 { color: var(--oj-success); }
.diff-2 { color: var(--oj-warning); }
.diff-3 { color: var(--oj-danger); }
.acc {
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  text-align: right;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
}

.rank-list {
  list-style: none;
  margin: 0;
  padding: 5px 0;
}
.rank-row {
  display: grid;
  grid-template-columns: 26px 30px minmax(0, 1fr) 54px;
  gap: 11px;
  align-items: center;
  padding: 11px 20px;
  border-bottom: 1px solid var(--oj-border);
  transition: background var(--oj-duration) var(--oj-ease);
}
.rank-row:last-child {
  border-bottom: 0;
}
.rank-row:hover {
  background: #f7f9fd;
}
.rank-no {
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  color: var(--oj-text-weak);
  font-variant-numeric: tabular-nums;
}
.rank-no.first {
  color: var(--oj-primary);
  font-weight: 700;
}
.rank-avatar {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--oj-gray-100);
  color: var(--oj-gray-600);
  font-size: 11.5px;
  font-weight: 700;
  overflow: hidden;
}
.rank-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.rank-row.top .rank-avatar {
  background: linear-gradient(160deg, #eef2ff, #dbe4ff);
  color: var(--oj-primary);
}
.rank-main {
  min-width: 0;
}
.rank-name {
  display: block;
  font-size: 13px;
  font-weight: 580;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--oj-text);
}
.rank-ac {
  text-align: right;
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-gray-700);
  font-variant-numeric: tabular-nums;
}
.rank-ac small {
  margin-left: 3px;
  font-size: 9px;
  font-weight: 500;
  color: var(--oj-text-weak);
}

/* ---------- 全站活跃度 ---------- */
.pulse {
  margin-top: 22px;
  padding: 22px 24px 20px;
}
.pulse-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}
.pulse-title {
  margin: 0;
  font-size: 14.5px;
  font-weight: 680;
  letter-spacing: -0.01em;
}
.pulse-sub {
  margin: 5px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.pulse-sub b {
  color: var(--oj-text);
  font-weight: 650;
}
.pulse-legend {
  display: flex;
  align-items: center;
  gap: 3px;
  margin: 0;
  font-size: 10.5px;
  color: var(--oj-text-weak);
}
.pulse-legend .lv {
  width: 10px;
  height: 10px;
  border-radius: 3px;
}
.pulse-legend .lv:first-of-type {
  margin-left: 4px;
}
.pulse-scroll {
  overflow-x: auto;
  padding-bottom: 2px;
}
.pulse-map {
  min-width: 620px;
  --pulse-cell: 12px;
  --pulse-gap: 3px;
}
.pulse-months {
  display: grid;
  height: 15px;
  font-size: 10.5px;
  color: var(--oj-text-weak);
  white-space: nowrap;
}
.pulse-grid {
  display: grid;
}
.pulse-col {
  display: grid;
  grid-template-rows: repeat(7, var(--pulse-cell));
  row-gap: var(--pulse-gap);
  width: var(--pulse-cell);
}
.pulse-cell {
  width: var(--pulse-cell);
  height: var(--pulse-cell);
  border-radius: 3px;
  transition: transform 0.12s var(--oj-ease);
}
.pulse-cell:hover {
  transform: scale(1.18);
}
.pulse-cell.lv-0,
.pulse-legend .lv-0 { background: var(--oj-heat-0); }
.pulse-cell.lv-1,
.pulse-legend .lv-1 { background: var(--oj-heat-1); }
.pulse-cell.lv-2,
.pulse-legend .lv-2 { background: var(--oj-heat-2); }
.pulse-cell.lv-3,
.pulse-legend .lv-3 { background: var(--oj-heat-3); }
.pulse-cell.lv-4,
.pulse-legend .lv-4 { background: var(--oj-heat-4); }

/* ---------- 能力 ---------- */
.features {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-top: 30px;
}
.feature {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 18px 18px 17px;
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  background: var(--oj-card);
  transition: border-color var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease),
    transform var(--oj-duration) var(--oj-ease);
}
.feature:hover {
  border-color: var(--oj-border-strong);
  box-shadow: var(--oj-shadow);
  transform: translateY(-2px);
}
.feature-icon {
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
.feature-title {
  margin: 0 0 5px;
  font-size: 13.5px;
  font-weight: 680;
  letter-spacing: -0.01em;
}
.feature-desc {
  font-size: 12px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}

@media (max-width: 1040px) {
  .hero {
    grid-template-columns: 1fr;
    gap: 36px;
    padding: 44px 36px 56px;
  }
  .verdict-card {
    max-width: 440px;
  }
  .ledger {
    grid-template-columns: repeat(2, 1fr);
  }
  .ledger-row:nth-child(2) {
    border-right: 0;
  }
  .ledger-row:nth-child(n + 3) {
    border-top: 1px solid var(--oj-border);
  }
  .features {
    grid-template-columns: repeat(2, 1fr);
  }
  .lower {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 680px) {
  .home {
    padding: 18px 16px 52px;
  }
  .hero {
    padding: 32px 22px 44px;
    border-radius: 18px;
  }
  .hero h1 {
    font-size: 31px;
    letter-spacing: -0.045em;
    white-space: nowrap;
  }
  .lede {
    font-size: 13.5px;
  }
  .ledger {
    margin: -26px 12px 0;
  }
  .ledger-row {
    padding: 14px 16px 13px;
  }
  .ledger-row dd {
    font-size: 22px;
  }
  .notice-date {
    display: none;
  }
  .prob-head {
    display: none;
  }
  .prob-row {
    grid-template-columns: 42px minmax(0, 1fr);
    gap: 10px;
    padding: 12px 16px;
  }
  .diff,
  .acc {
    display: none;
  }
  .features {
    grid-template-columns: 1fr;
  }
  .pulse {
    padding: 18px 16px 16px;
  }
}
</style>
