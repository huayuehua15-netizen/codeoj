<template>
  <div class="report">
    <header class="report-head">
      <div class="report-title-block">
        <h1 class="page-title">学习统计</h1>
        <p class="page-sub">难度覆盖、判题状态与提交趋势。数据按全部历史提交统计。</p>
      </div>
    </header>

    <!-- 4 张核心指标卡 -->
    <div class="kpi-grid" aria-label="数据摘要">
      <div class="kpi-card">
        <span class="kpi-icon tone-blue" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>
        </span>
        <div>
          <p class="kpi-label">总通过率</p>
          <p class="kpi-value">{{ stat.acceptRate }}<small>%</small></p>
          <p class="kpi-foot">通过 {{ stat.totalAccepted }} / {{ stat.totalSubmit }} 次提交</p>
        </div>
      </div>

      <div class="kpi-card">
        <span class="kpi-icon tone-green" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l2.6 5.3 5.9.9-4.2 4.1 1 5.8L12 16.4 6.7 19.1l1-5.8L3.5 9.2l5.9-.9L12 3z"/></svg>
        </span>
        <div>
          <p class="kpi-label">已解题目</p>
          <p class="kpi-value">{{ stat.solvedCount }}<small>题</small></p>
          <p class="kpi-foot">累计尝试过 {{ stat.attemptedCount }} 题</p>
        </div>
      </div>

      <div class="kpi-card">
        <span class="kpi-icon tone-indigo" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="4" rx="1"/><path d="M3 12h18M3 20h18"/><path d="M7 12v8"/></svg>
        </span>
        <div>
          <p class="kpi-label">题库覆盖率</p>
          <p class="kpi-value">{{ coverageRate }}<small>%</small></p>
          <p class="kpi-foot">在架已解 {{ stat.availableSolvedCount }} / {{ totalProblems }} 题</p>
        </div>
      </div>

      <div class="kpi-card">
        <span class="kpi-icon tone-orange" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z"/></svg>
        </span>
        <div>
          <p class="kpi-label">单题提交效率</p>
          <p class="kpi-value">{{ submitPerSolved }}<small>次/题</small></p>
          <p class="kpi-foot">平均每解一题所需提交次数</p>
        </div>
      </div>
    </div>

    <!-- 第一行图：趋势宽图 + 状态分布 -->
    <div class="chart-row row-main">
      <section class="block trend-block">
        <div class="block-head">
          <div>
            <h2 class="block-title">提交趋势</h2>
            <p class="block-hint">柱状为提交数，折线为通过数。空档日期按 0 补齐。</p>
          </div>
          <div class="range-switch" role="group" aria-label="趋势区间">
            <button
              v-for="opt in RANGE_OPTIONS"
              :key="opt.days"
              type="button"
              class="range-btn"
              :class="{ 'is-active': rangeDays === opt.days }"
              :aria-pressed="rangeDays === opt.days"
              @click="pickRange(opt.days)"
            >
              {{ opt.label }}
            </button>
          </div>
        </div>
        <div ref="trendChart" class="chart"></div>
      </section>

      <section class="block">
        <div class="block-head">
          <div>
            <h2 class="block-title">判题状态分布</h2>
            <p class="block-hint">WA 多说明逻辑有问题，TLE 多说明复杂度不够。</p>
          </div>
        </div>
        <div v-show="stat.byStatus.length" ref="statusChart" class="chart"></div>
        <el-empty
          v-if="!loading && !stat.byStatus.length"
          description="还没有判题结果，提交一次代码后这里会显示分布"
        />
      </section>
    </div>

    <!-- 第二行：难度覆盖 + 能力雷达 -->
    <div class="chart-row row-sub">
      <section class="block">
        <div class="block-head">
          <div>
            <h2 class="block-title">难度覆盖</h2>
            <p class="block-hint">进度条表示该难度下已通过的题占该难度在架题总数的比例。</p>
          </div>
        </div>

        <div class="diff-list">
          <div v-for="d in stat.byDifficulty" :key="d.difficulty" class="diff-row">
            <div class="diff-top">
              <span class="oj-diff" :class="`diff-${d.difficulty}`">{{ d.difficultyLabel }}</span>
              <span class="diff-figure serif-num">
                {{ d.availableSolvedCount }}<i>/</i><small>{{ d.totalCount }}</small>
              </span>
            </div>
            <span class="diff-track" aria-hidden="true">
              <span
                class="diff-fill"
                :class="`fill-${d.difficulty}`"
                :style="{ width: `${d.totalCount ? Math.round((d.availableSolvedCount / d.totalCount) * 100) : 0}%` }"
              />
            </span>
            <span class="diff-stats">
              <span>提交 <b class="tabular">{{ d.submit }}</b></span>
              <span>通过 <b class="tabular">{{ d.accepted }}</b></span>
              <span>通过率 <b :class="rateClass(d.acceptRate)" class="tabular">{{ d.acceptRate }}%</b></span>
            </span>
          </div>
          <el-empty v-if="!stat.byDifficulty.length && !loading" description="暂无难度数据" />
        </div>
      </section>

      <section class="block">
        <div class="block-head">
          <div>
            <h2 class="block-title">能力雷达</h2>
            <p class="block-hint">各难度解题率与总体通过率，面积越满说明覆盖越均衡。</p>
          </div>
        </div>
        <div ref="radarChart" class="chart"></div>
      </section>
    </div>

    <!-- 明细表 -->
    <section class="block table-block">
      <div class="block-head">
        <div>
          <h2 class="block-title">难度明细</h2>
          <p class="block-hint">按难度统计的提交与通过明细。</p>
        </div>
      </div>
      <el-table :data="stat.byDifficulty" v-loading="loading" row-key="difficulty" empty-text="暂无难度数据">
        <el-table-column prop="difficultyLabel" label="难度" width="110">
          <template #default="{ row }">
            <span class="oj-diff" :class="`diff-${row.difficulty}`">{{ row.difficultyLabel }}</span>
          </template>
        </el-table-column>
        <el-table-column label="在架已解 / 总题" width="160">
          <template #default="{ row }">
            <span class="tabular">{{ row.availableSolvedCount }} / {{ row.totalCount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="submit" label="提交次数" width="120" />
        <el-table-column prop="accepted" label="通过次数" width="120" />
        <el-table-column label="通过率" min-width="200">
          <template #default="{ row }">
            <div class="tbl-rate">
              <span class="rate-track" aria-hidden="true">
                <span class="rate-fill" :style="{ width: `${row.acceptRate}%`, background: rateColor(row.acceptRate) }" />
              </span>
              <span :class="rateClass(row.acceptRate)" class="tabular">{{ row.acceptRate }}%</span>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
// echarts 按需引入：这一页只用到 饼图/柱状/折线/雷达 四种图 + 四个组件，
// 整包引入会把地图、树图、3D 等全部塞进 vendor-echarts（1.1 MB gzip 378 kB），
// 而首页/题目页根本不需要它。按需后只剩这四种图与 Canvas 渲染器。
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart, RadarChart } from 'echarts/charts'
import {
  GridComponent,
  LegendComponent,
  RadarComponent,
  TooltipComponent,
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import type { EChartsType } from 'echarts/core'
import { getStatistics, getTrend, type Statistics } from '@/api/submission'
import { cssVar, statusColor } from '@/utils/status'

echarts.use([
  BarChart,
  LineChart,
  PieChart,
  RadarChart,
  GridComponent,
  LegendComponent,
  RadarComponent,
  TooltipComponent,
  CanvasRenderer,
])

const emptyStat = (): Statistics => ({
  byDifficulty: [],
  byStatus: [],
  totalSubmit: 0,
  totalAccepted: 0,
  acceptRate: 0,
  solvedCount: 0,
  availableSolvedCount: 0,
  attemptedCount: 0,
})

const stat = ref<Statistics>(emptyStat())
const loading = ref(false)
const statusChart = ref<HTMLElement>()
const trendChart = ref<HTMLElement>()
const radarChart = ref<HTMLElement>()

/** 趋势图可选区间：7 天看近期节奏，30 天看月度习惯，90 天看学期投入 */
const RANGE_OPTIONS = [
  { days: 7, label: '7 天' },
  { days: 30, label: '30 天' },
  { days: 90, label: '90 天' },
] as const
const rangeDays = ref<number>(7)
const trendData = ref<{ date: string; total: number; accepted: number }[]>([])
const trendLoading = ref(false)

let statusInstance: EChartsType | null = null
let trendInstance: EChartsType | null = null
let radarInstance: EChartsType | null = null

/** 全站可用题目总数（各难度 totalCount 之和） */
const totalProblems = computed(() =>
  stat.value.byDifficulty.reduce((sum, d) => sum + (d.totalCount || 0), 0))

/** 题目覆盖率：已解决 / 全站题数（保留一位小数） */
const coverageRate = computed(() =>
  totalProblems.value ? Math.round((stat.value.availableSolvedCount / totalProblems.value) * 1000) / 10 : 0)

/** 平均每解一题需要多少次提交（衡量效率，越低越好） */
const submitPerSolved = computed(() =>
  stat.value.solvedCount ? Math.round((stat.value.totalSubmit / stat.value.solvedCount) * 10) / 10 : 0)

/** 通过率三级配色类（与全局 .rate-good/.rate-mid/.rate-low 对应） */
function rateClass(rate: number) {
  if (rate >= 60) return 'rate-good'
  if (rate >= 30) return 'rate-mid'
  return 'rate-low'
}

/** 通过率三级配色值：图表需要真实色值，从设计 token 读，避免在 JS 里再写一份色板 */
function rateColor(rate: number) {
  if (rate >= 60) return cssVar('--oj-success', '#2c6b4b')
  if (rate >= 30) return cssVar('--oj-warning', '#9a681e')
  return cssVar('--oj-danger', '#a33326')
}

/** 各判题状态的配色：直接复用 utils/status.ts 的 statusColor，图表与全站同族同色不再漂移 */
function statusChartColor(status: number): string {
  return statusColor(status)
}

/** 状态分布：环形图（比柱状更省空间，且适合看占比） */
function renderStatusChart() {
  if (!statusChart.value || !stat.value.byStatus.length) return
  const labelColor = cssVar('--oj-text-sub', '#667085')
  const cardBg = cssVar('--oj-card', '#ffffff')
  statusInstance = echarts.getInstanceByDom(statusChart.value) ?? echarts.init(statusChart.value)
  statusInstance.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} 次 ({d}%)' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 14,
      textStyle: { fontSize: 11, color: labelColor },
    },
    series: [
      {
        type: 'pie',
        radius: ['52%', '74%'],
        center: ['50%', '42%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 6, borderColor: cardBg, borderWidth: 3 },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 13, fontWeight: 'bold' } },
        data: stat.value.byStatus.map((s) => ({
          name: s.statusDesc,
          value: s.count,
          itemStyle: { color: statusChartColor(s.status) },
        })),
      },
    ],
  })
}

/** 首屏一次性画三张图（统计数据与趋势都已就位后调用） */
function renderCharts() {
  renderStatusChart()
  renderTrendChart()
  renderRadarChart()
}

/** 只重绘趋势图：切换 7/30/90 天时不重新拉 statistics，也不影响另外两张图 */
function renderTrendChart() {
  if (!trendChart.value) return
  const axisLine = cssVar('--oj-border', '#e4e8ee')
  const labelColor = cssVar('--oj-text-sub', '#667085')
  trendInstance = echarts.getInstanceByDom(trendChart.value) ?? echarts.init(trendChart.value)
  const rows = trendData.value
  // 90 天时标签会挤成一团，改成隔几天显示一次
  const labelInterval = rows.length > 45 ? Math.ceil(rows.length / 12) - 1 : 0
  trendInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: {
      data: ['提交', '通过'],
      top: 0,
      icon: 'rect',
      itemWidth: 10,
      itemHeight: 6,
      textStyle: { color: labelColor, fontSize: 11 },
    },
    grid: { left: 40, right: 16, top: 36, bottom: 24 },
    xAxis: {
      type: 'category',
      data: rows.map((t) => t.date.slice(5)),
      axisTick: { show: false },
      axisLine: { lineStyle: { color: axisLine } },
      axisLabel: { color: labelColor, fontSize: 11, interval: labelInterval },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: labelColor, fontSize: 11 },
      splitLine: { lineStyle: { color: axisLine, type: 'dotted' } },
    },
    series: [
      {
        name: '提交',
        type: 'bar',
        data: rows.map((t) => t.total),
        barWidth: rows.length > 45 ? '60%' : '40%',
        itemStyle: { color: cssVar('--oj-primary'), borderRadius: [4, 4, 0, 0] },
      },
      {
        name: '通过',
        type: 'line',
        data: rows.map((t) => t.accepted),
        smooth: true,
        symbol: rows.length > 45 ? 'none' : 'circle',
        symbolSize: 5,
        itemStyle: { color: cssVar('--oj-success') },
        lineStyle: { width: 2.5 },
      },
    ],
  }, true)
}

/** 切换趋势区间：只重拉 trend，失败时保留上一次的数据不闪空 */
async function pickRange(days: number) {
  if (rangeDays.value === days || trendLoading.value) return
  rangeDays.value = days
  trendLoading.value = true
  try {
    trendData.value = (await getTrend(days)) ?? []
    renderTrendChart()
  } catch {
    // 40100/网络异常交给拦截器提示，这里保持原图
  } finally {
    trendLoading.value = false
  }
}

/** 能力雷达：三难度解题率 + 总体通过率（复用 statistics 既有数据，无新请求） */
function renderRadarChart() {
  if (!radarChart.value) return
  const axisLine = cssVar('--oj-border', '#e4e8ee')
  const labelColor = cssVar('--oj-text-sub', '#667085')
  radarInstance = echarts.getInstanceByDom(radarChart.value) ?? echarts.init(radarChart.value)
  const solveRate = (n: number) => {
    const d = stat.value.byDifficulty.find((x) => x.difficulty === n)
    return d && d.totalCount ? Math.round((d.availableSolvedCount / d.totalCount) * 100) : 0
  }
  radarInstance.setOption({
    tooltip: {},
    radar: {
      indicator: [
        { name: '简单解题率', max: 100 },
        { name: '中等解题率', max: 100 },
        { name: '困难解题率', max: 100 },
        { name: '总体通过率', max: 100 },
      ],
      radius: '62%',
      center: ['50%', '48%'],
      axisName: { color: labelColor, fontSize: 12 },
      splitLine: { lineStyle: { color: axisLine } },
      splitArea: { show: false },
      axisLine: { lineStyle: { color: axisLine } },
    },
    series: [
      {
        type: 'radar',
        data: [
          {
            value: [solveRate(1), solveRate(2), solveRate(3), stat.value.acceptRate],
            name: '能力覆盖',
            areaStyle: { color: cssVar('--oj-primary-soft'), opacity: 0.9 },
            lineStyle: { color: cssVar('--oj-primary'), width: 2 },
            itemStyle: { color: cssVar('--oj-primary') },
            symbolSize: 4,
          },
        ],
      },
    ],
  })
}

function handleResize() {
  statusInstance?.resize()
  radarInstance?.resize()
  trendInstance?.resize()
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  loading.value = true
  try {
    const [s, trend] = await Promise.all([getStatistics(), getTrend(rangeDays.value)])
    stat.value = s ?? emptyStat()
    trendData.value = trend ?? []
    await nextTick()
    renderCharts()
  } catch {
    // 未登录(40100)或接口异常：保持空态，由拦截器提示
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  statusInstance?.dispose()
  trendInstance?.dispose()
  radarInstance?.dispose()
  statusInstance = null
  trendInstance = null
  radarInstance = null
})
</script>

<style scoped>
.report {
  max-width: 1180px;
  margin: 0 auto;
  padding: 36px 32px 72px;
}

.report-head {
  margin-bottom: 22px;
}
.page-title {
  margin: 0;
  font-size: 30px;
  font-weight: 730;
  line-height: 1.15;
  letter-spacing: -0.035em;
  color: var(--oj-text);
}
.page-sub {
  margin: 8px 0 0;
  font-size: 13.5px;
  color: var(--oj-text-sub);
}

/* ---------- KPI 卡 ---------- */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.kpi-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 20px 22px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  transition: box-shadow var(--oj-duration) var(--oj-ease), transform var(--oj-duration) var(--oj-ease);
}
.kpi-card:hover {
  box-shadow: var(--oj-shadow);
  transform: translateY(-1px);
}
.kpi-icon {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 2px;
}
.tone-blue { background: var(--oj-primary-soft); color: var(--oj-primary); }
.tone-green { background: var(--oj-success-soft); color: var(--oj-success); }
.tone-indigo { background: #f1efff; color: #6366f1; }
.tone-orange { background: var(--oj-warning-soft); color: var(--oj-warning); }

.kpi-label {
  margin: 0;
  font-size: 12.5px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.kpi-value {
  margin: 4px 0 0;
  font-family: var(--oj-font-mono);
  font-size: 30px;
  font-weight: 700;
  line-height: 1.15;
  letter-spacing: -0.04em;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
}
.kpi-value small {
  margin-left: 4px;
  font-family: var(--oj-font-sans);
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0;
  color: var(--oj-text-sub);
}
.kpi-foot {
  margin: 6px 0 0;
  font-size: 11.5px;
  color: var(--oj-text-weak);
}

/* ---------- 图表与卡片 ---------- */
.chart-row {
  display: grid;
  gap: 18px;
  margin-top: 18px;
}
.row-main {
  grid-template-columns: minmax(0, 1.9fr) minmax(0, 1fr);
}
.row-sub {
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
}

.block {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  padding: 22px 24px 18px;
  min-width: 0;
}
.block-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}
.block-title {
  margin: 0;
  font-size: 16.5px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.block-hint {
  margin: 5px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--oj-text-sub);
}

.range-switch {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 3px;
  border-radius: 9px;
  background: var(--oj-gray-100);
}
.range-btn {
  padding: 5px 11px;
  font-family: inherit;
  font-size: 12px;
  font-weight: 500;
  color: var(--oj-text-sub);
  background: transparent;
  border: 0;
  border-radius: 7px;
  cursor: pointer;
  transition: color var(--oj-duration) var(--oj-ease), background var(--oj-duration) var(--oj-ease);
}
.range-btn:hover {
  color: var(--oj-text);
}
.range-btn.is-active {
  color: var(--oj-primary);
  background: var(--oj-card);
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.1);
}

.chart {
  width: 100%;
  height: 290px;
}

/* 难度覆盖条状读数 */
.diff-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding-top: 6px;
}
.diff-row {
  padding: 14px 16px;
  border-radius: 11px;
  background: #f8fafc;
  border: 1px solid var(--oj-border);
}
.diff-top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 10px;
}
.diff-figure {
  font-size: 22px;
  line-height: 1;
  color: var(--oj-text);
}
.diff-figure i {
  font-style: normal;
  color: var(--oj-text-weak);
  margin: 0 5px;
  font-size: 15px;
  font-weight: 400;
}
.diff-figure small {
  font-size: 13px;
  color: var(--oj-text-sub);
}
.diff-track {
  height: 7px;
  border-radius: 99px;
  background: var(--oj-gray-200);
  display: block;
  overflow: hidden;
}
.diff-fill {
  display: block;
  height: 100%;
  border-radius: 99px;
  transition: width 0.3s var(--oj-ease);
}
.fill-1 { background: var(--oj-success); }
.fill-2 { background: var(--oj-warning); }
.fill-3 { background: var(--oj-danger); }
.diff-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  margin-top: 10px;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.diff-stats b {
  font-weight: 600;
  color: var(--oj-text);
}

/* 明细表 */
.table-block {
  margin-top: 18px;
  padding: 22px 24px 14px;
}
.table-block .block-head {
  margin-bottom: 8px;
}
.tbl-rate {
  display: flex;
  align-items: center;
  gap: 12px;
}
.rate-track {
  flex: 1;
  max-width: 160px;
  height: 6px;
  border-radius: 99px;
  background: var(--oj-gray-100);
  overflow: hidden;
}
.rate-fill {
  display: block;
  height: 100%;
  border-radius: 99px;
}

@media (max-width: 1080px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .row-main,
  .row-sub {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 700px) {
  .report {
    padding: 24px 16px 52px;
  }
  .page-title {
    font-size: 26px;
  }
  .kpi-grid {
    gap: 10px;
  }
  .kpi-card {
    flex-direction: column;
    gap: 10px;
    padding: 14px;
  }
  .kpi-value {
    font-size: 24px;
  }
  .kpi-foot {
    font-size: 11px;
  }
  .block {
    padding: 18px 16px 14px;
  }
  .chart {
    height: 250px;
  }
  .table-block {
    overflow-x: auto;
  }
}
</style>
