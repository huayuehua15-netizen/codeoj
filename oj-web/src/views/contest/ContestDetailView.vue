<template>
  <!-- 加载为空态：竞赛不存在/路由 id 非法时不留白屏 -->
  <div v-if="!contest" class="page-container">
    <div class="card empty-sheet">
      <el-empty :description="loadError ? '竞赛不存在或尚未开放' : '加载中…'">
        <el-button v-if="loadError" type="primary" @click="$router.push('/contests')">返回竞赛列表</el-button>
      </el-empty>
    </div>
  </div>

  <div v-else class="race">
    <router-link to="/contests" class="back-link">
      <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 18l-6-6 6-6" /></svg>
      返回竞赛列表
    </router-link>

    <!-- 竞赛概览：墨色横幅 -->
    <header class="race-hero">
      <div class="race-main">
        <div class="race-status-row">
          <span class="race-status" :class="`race-${contest.status}`">
            <span class="status-dot" aria-hidden="true" />
            {{ statusInfo(contest.status).label }}
          </span>
          <span class="race-mode">ACM 赛制</span>
          <span class="race-no">竞赛 #{{ String(contest.id).padStart(3, '0') }}</span>
        </div>
        <h1 class="race-title">{{ contest.title }}</h1>
        <p class="race-desc">{{ contest.description || '暂无说明' }}</p>

        <div class="race-time-grid">
          <div class="rt-item">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M16 3v4M8 3v4M3 11h18" /></svg>
            <div>
              <span class="rt-label">开始时间</span>
              <span class="rt-value">{{ formatDateTime(contest.startTime) }}</span>
            </div>
          </div>
          <div class="rt-item">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
            <div>
              <span class="rt-label">结束时间</span>
              <span class="rt-value">{{ formatDateTime(contest.endTime) }}</span>
            </div>
          </div>
          <div class="rt-item rt-rule">
            <span class="rt-rule-tag">解题数优先 · 同数按罚时</span>
            <span class="rt-count">{{ contest.problems.length }} 道赛题</span>
          </div>
        </div>
      </div>

      <aside v-if="contest.status !== 2" class="race-clock">
        <div class="clock-head">
          <span class="clock-label">{{ contest.status === 1 ? '距离比赛结束' : '距离比赛开始' }}</span>
          <span class="clock-live" :class="{ upcoming: contest.status === 0 }">
            <span class="clock-live-dot" aria-hidden="true" />{{ contest.status === 1 ? '实时计时' : '倒计时' }}
          </span>
        </div>
        <div class="clock-blocks" :aria-label="countdown">
          <div class="clock-unit">
            <span class="clock-num">{{ clockParts[0] }}</span>
            <span class="clock-unit-label">时</span>
          </div>
          <span class="clock-colon" aria-hidden="true">:</span>
          <div class="clock-unit">
            <span class="clock-num">{{ clockParts[1] }}</span>
            <span class="clock-unit-label">分</span>
          </div>
          <span class="clock-colon" aria-hidden="true">:</span>
          <div class="clock-unit">
            <span class="clock-num">{{ clockParts[2] }}</span>
            <span class="clock-unit-label">秒</span>
          </div>
        </div>
        <p class="clock-note">以服务器时间为准 · 每秒刷新</p>
      </aside>

      <aside v-else class="race-clock race-ended-box">
        <span class="ended-badge">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 13l4 4L19 7" /></svg>
          比赛已结束
        </span>
        <p class="ended-title">最终排名已锁定</p>
        <p class="ended-note">共 {{ contest.problems.length }} 道赛题 · 可在下方查看最终榜单与题目</p>
      </aside>
    </header>

    <section class="race-body">
      <div class="race-nav" role="tablist">
        <el-tabs v-model="activeTab" class="race-tabs">
          <el-tab-pane name="problems">
            <template #label>
              <span class="tab-label">竞赛题目 <span class="tab-pill">{{ contest.problems.length }}</span></span>
            </template>
            <div class="tab-head">
              <h2>题目清单</h2>
              <span class="tab-hint">点击任意题目进入详情页作答</span>
            </div>

            <div class="problem-head" aria-hidden="true">
              <span>题号</span>
              <span>题目名称</span>
              <span>难度</span>
              <span class="ph-go">操作</span>
            </div>
            <div v-if="contest.problems.length" class="problem-list">
              <router-link
                v-for="row in contest.problems"
                :key="row.problemId"
                :to="`/problems/${row.problemId}`"
                class="problem-row"
              >
                <span class="label-badge">{{ row.label }}</span>
                <span class="problem-title">{{ row.title }}</span>
                <span class="oj-diff" :class="`diff-${row.difficulty}`">
                  <i class="diff-pip" aria-hidden="true" />{{ DIFFICULTY_MAP[row.difficulty]?.label ?? '未知' }}
                </span>
                <span class="row-go">
                  去做题
                  <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg>
                </span>
              </router-link>
            </div>
            <el-empty v-else description="本竞赛还没有配置题目" :image-size="72" />

            <el-alert
              v-if="contest.status === 1"
              title="比赛进行中：在题目页提交的代码会自动计入本赛排名"
              type="info"
              :closable="false"
              show-icon
              class="live-alert"
            />
          </el-tab-pane>

          <el-tab-pane name="ranking">
            <template #label>
              <span class="tab-label">
                实时排名
                <span v-if="contest.status === 1" class="tab-live-dot" aria-label="自动刷新中" />
              </span>
            </template>
            <div class="tab-head">
              <h2>实时排名</h2>
              <span class="mode-tag">ACM 赛制</span>
              <span v-if="contest.status === 1" class="live-note">
                <span class="live-note-dot" aria-hidden="true" />每 15 秒自动刷新
              </span>
            </div>

            <p v-if="contest.status === 0" class="rank-hint">
              竞赛开始后这里会显示实时排名：解题数优先，同解题数按总罚时升序。
            </p>

            <el-table
              :data="ranking"
              v-loading="rankLoading"
              row-key="userId"
              empty-text="还没有提交记录"
              class="rank-table"
            >
              <el-table-column label="名次" width="88">
                <template #default="{ row }">
                  <span class="rank-cell" :class="`rank-${row.rank}`">{{ row.rank }}</span>
                </template>
              </el-table-column>
              <el-table-column label="参赛者" min-width="140">
                <template #default="{ row }">
                  <span class="user-cell">{{ row.username || `用户 ${row.userId}` }}</span>
                </template>
              </el-table-column>
              <el-table-column label="解题数" width="96" align="right">
                <template #default="{ row }">
                  <span class="solved-cell">{{ row.solved }}</span>
                </template>
              </el-table-column>
              <el-table-column label="总罚时（分钟）" width="140" align="right">
                <template #default="{ row }">
                  <span class="penalty-cell">{{ row.penalty }}</span>
                </template>
              </el-table-column>
              <el-table-column label="判题明细" min-width="280">
                <template #default="{ row }">
                  <span class="mono detail-cell">{{ row.detail || '—' }}</span>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getContest, getContestRanking, type ContestDetail, type ContestRankItem } from '@/api/contest'
import { formatDateTime, parseServerTime } from '@/utils/datetime'
import { contestStatus, DIFFICULTY_MAP } from '@/utils/status'

const route = useRoute()

const contest = ref<ContestDetail>()
const loadError = ref(false)
const ranking = ref<ContestRankItem[]>([])
const rankLoading = ref(false)
const activeTab = ref('problems')
const nowTick = ref(0)

const countdown = computed(() => {
  void nowTick.value // 依赖 tick 触发重算
  if (!contest.value) return ''
  const target = parseServerTime(contest.value.status === 1 ? contest.value.endTime : contest.value.startTime)
  if (!target) return '—'
  const diff = target.getTime() - Date.now()
  if (diff <= 0) return '已到时'
  const h = Math.floor(diff / 3600000)
  const m = Math.floor((diff % 3600000) / 60000)
  const s = Math.floor((diff % 60000) / 1000)
  return `${h}小时 ${String(m).padStart(2, '0')}分 ${String(s).padStart(2, '0')}秒`
})

/** 纯展示用的 HH:MM:SS 三段计时块 */
const clockParts = computed<[string, string, string]>(() => {
  void nowTick.value
  if (!contest.value) return ['00', '00', '00']
  const target = parseServerTime(contest.value.status === 1 ? contest.value.endTime : contest.value.startTime)
  if (!target) return ['--', '--', '--']
  const diff = Math.max(0, target.getTime() - Date.now())
  const pad = (n: number) => String(n).padStart(2, '0')
  const h = Math.floor(diff / 3600000)
  const m = Math.floor((diff % 3600000) / 60000)
  const s = Math.floor((diff % 60000) / 1000)
  return [pad(h), pad(m), pad(s)]
})

function statusInfo(status: number) {
  return contestStatus(status)
}

let timer: number | undefined
let rankTimer: number | undefined
let rankRefreshing = false

/** 拉取排名。silent 用于 15s 自动刷新：失败不弹提示，也不打断已展示的榜单。 */
async function refreshRanking(silent = false) {
  if (!contest.value || rankRefreshing) return
  rankRefreshing = true
  if (!silent) rankLoading.value = true
  try {
    ranking.value = await getContestRanking(String(route.params.id))
  } catch {
    // 静默刷新失败时保留上一版榜单；手动/首屏失败保留空态，由拦截器提示
    if (!silent) ranking.value = []
  } finally {
    rankRefreshing = false
    if (!silent) rankLoading.value = false
  }
}

async function load() {
  const id = route.params.id
  // P2-9：id 来自地址栏，非正整数直接落到空态，不发请求
  if (!/^\d+$/.test(String(id))) {
    contest.value = undefined
    loadError.value = true
    return
  }
  loadError.value = false
  contest.value = undefined
  ranking.value = []
  window.clearInterval(rankTimer)
  try {
    contest.value = await getContest(String(id))
  } catch {
    loadError.value = true
    return
  }
  // 进行中/已结束的竞赛加载排名
  if (contest.value.status !== 0) {
    rankLoading.value = true
    try {
      ranking.value = await getContestRanking(String(id))
    } catch {
      // 排名加载失败不影响题面浏览，由拦截器提示
      ranking.value = []
    } finally {
      rankLoading.value = false
    }
  }
  // 秒表按最新状态决定启停：已结束不跑（省掉每秒一次的无谓重渲染）；
  // 放在 load() 里而不是 onMounted——组件复用切到另一场竞赛时也能正确启停
  window.clearInterval(timer)
  if (contest.value.status !== 2) {
    timer = window.setInterval(() => { nowTick.value++ }, 1000)
  }
  // "实时排名"在比赛进行中每 15s 刷新；只在排名标签页可见时请求，避免用户
  // 停留在题面时也持续打接口。比赛结束后停止。
  if (contest.value.status === 1) {
    rankTimer = window.setInterval(() => {
      if (activeTab.value === 'ranking') void refreshRanking(true)
    }, 15_000)
  }
}

// 切换到排名页时立即补一次（离开期间榜单可能已经变化）
watch(activeTab, (tab) => {
  if (tab === 'ranking' && contest.value?.status === 1) void refreshRanking(true)
})

// P2-4：/contests/1 → /contests/2 复用同一组件时重新加载
watch(() => route.params.id, load)

onMounted(async () => {
  // 秒表的启停决策在 load() 末尾按竞赛最新状态执行（含组件复用切赛的场景）
  await load()
})

onUnmounted(() => {
  window.clearInterval(timer)
  window.clearInterval(rankTimer)
})
</script>

<style scoped>
.empty-sheet {
  border-radius: var(--oj-radius);
}

.race {
  max-width: 1140px;
  margin: 0 auto;
  padding: 28px 32px 72px;
}
.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 14px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--oj-text-sub);
  transition: color var(--oj-duration) var(--oj-ease);
}
.back-link:hover {
  color: var(--oj-primary);
}

/* ---------- 竞赛概览：墨色横幅 ---------- */
.race-hero {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 36px;
  align-items: center;
  padding: 34px 36px;
  border-radius: var(--oj-radius);
  background: var(--oj-ink);
  color: #fff;
  overflow: hidden;
  box-shadow: 0 2px 4px rgba(10, 17, 34, 0.06), 0 24px 48px -28px rgba(10, 17, 34, 0.5);
}
.race-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(640px 380px at 96% 0%, rgba(40, 85, 255, 0.4), transparent 66%),
    radial-gradient(480px 360px at 0% 100%, rgba(87, 217, 163, 0.12), transparent 64%),
    linear-gradient(rgba(255, 255, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.03) 1px, transparent 1px);
  background-size: auto, auto, 44px 44px, 44px 44px;
  mask-image: radial-gradient(130% 120% at 70% 10%, #000 35%, transparent 95%);
}
.race-hero > * {
  position: relative;
}
.race-main {
  min-width: 0;
}
.race-status-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.race-status {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 3px 11px;
  border-radius: var(--oj-radius-pill);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
}
.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.race-1 {
  background: rgba(87, 217, 163, 0.15);
  border: 1px solid rgba(87, 217, 163, 0.32);
  color: #57d9a3;
}
.race-1 .status-dot {
  box-shadow: 0 0 0 3px rgba(87, 217, 163, 0.18);
}
.race-0 {
  background: rgba(127, 163, 255, 0.18);
  border: 1px solid rgba(127, 163, 255, 0.34);
  color: #a8c2ff;
}
.race-2 {
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.16);
  color: #b6c2d9;
}
.race-mode {
  padding: 3px 10px;
  border-radius: var(--oj-radius-pill);
  background: rgba(255, 255, 255, 0.07);
  color: #c4cfe3;
  font-size: 11.5px;
  font-weight: 550;
}
.race-no {
  margin-left: auto;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: #8b96a8;
  font-variant-numeric: tabular-nums;
}
.race-title {
  margin: 16px 0 0;
  font-size: clamp(26px, 2.8vw, 32px);
  font-weight: 720;
  line-height: 1.25;
  letter-spacing: -0.03em;
  color: #ffffff;
}
.race-desc {
  margin: 10px 0 0;
  max-width: 46em;
  font-size: 13.5px;
  line-height: 1.75;
  color: #a9b6cf;
}
.race-time-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 18px 28px;
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}
.rt-item {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #7fa3ff;
}
.rt-item > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.rt-label {
  font-size: 11.5px;
  color: #8b96a8;
}
.rt-value {
  font-family: var(--oj-font-mono);
  font-size: 13px;
  font-weight: 550;
  color: #eef2f9;
  font-variant-numeric: tabular-nums;
}
.rt-rule {
  margin-left: auto;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
}
.rt-rule-tag {
  padding: 3px 10px;
  border-radius: var(--oj-radius-pill);
  background: rgba(127, 163, 255, 0.14);
  color: #a8c2ff;
  font-size: 11.5px;
  font-weight: 550;
}
.rt-count {
  font-size: 12px;
  color: #a9b6cf;
}

/* 右侧计时面板 */
.race-clock {
  padding: 24px 24px 20px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(4px);
}
.clock-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.clock-label {
  font-size: 13px;
  font-weight: 600;
  color: #e6edf7;
}
.clock-live {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: #57d9a3;
}
.clock-live-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #57d9a3;
}
.clock-live.upcoming {
  color: #a8c2ff;
}
.clock-live.upcoming .clock-live-dot {
  background: #a8c2ff;
}
.clock-blocks {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 6px;
  margin-top: 18px;
}
.clock-unit {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}
.clock-num {
  display: block;
  width: 100%;
  padding: 10px 0;
  border-radius: var(--oj-radius-md);
  background: rgba(10, 17, 34, 0.55);
  border: 1px solid rgba(255, 255, 255, 0.1);
  font-family: var(--oj-font-mono);
  font-size: 30px;
  font-weight: 650;
  line-height: 1.1;
  text-align: center;
  color: #ffffff;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.02em;
}
.clock-unit-label {
  font-size: 11.5px;
  color: #8b96a8;
}
.clock-colon {
  margin-top: 8px;
  font-family: var(--oj-font-mono);
  font-size: 24px;
  font-weight: 600;
  color: #5c6b8a;
}
.clock-note {
  margin: 16px 0 0;
  font-size: 11.5px;
  text-align: center;
  color: #8b96a8;
}
.race-ended-box {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.ended-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 11px;
  border-radius: var(--oj-radius-pill);
  background: rgba(255, 255, 255, 0.1);
  color: #e6edf7;
  font-size: 12px;
  font-weight: 600;
}
.ended-title {
  margin: 16px 0 0;
  font-size: 22px;
  font-weight: 700;
  color: #ffffff;
}
.ended-note {
  margin: 8px 0 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: #a9b6cf;
}

/* ---------- 题目 / 排名 ---------- */
.race-body {
  margin-top: 22px;
}
.race-tabs {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.race-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 22px;
  background: var(--oj-card);
}
.race-tabs :deep(.el-tabs__item) {
  font-size: 14px;
  font-weight: 550;
  padding: 0 18px;
  height: 52px;
  line-height: 52px;
}
.race-tabs :deep(.el-tabs__item:first-child) {
  padding-left: 0;
}
.race-tabs :deep(.el-tabs__item.is-active) {
  font-weight: 650;
}
.race-tabs :deep(.el-tabs__nav-wrap::after) {
  background: var(--oj-border);
}
.race-tabs :deep(.el-tabs__active-bar) {
  height: 3px;
  border-radius: 3px 3px 0 0;
}
.race-tabs :deep(.el-tabs__content) {
  padding: 20px 22px 22px;
}
.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}
.tab-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: var(--oj-radius-pill);
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  font-weight: 600;
}
.race-tabs :deep(.el-tabs__item.is-active) .tab-pill {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.tab-live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--oj-success);
  box-shadow: 0 0 0 3px rgba(14, 159, 110, 0.15);
}

.tab-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}
.tab-head h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 680;
  letter-spacing: -0.01em;
  color: var(--oj-text);
}
.tab-hint {
  font-size: 12px;
  color: var(--oj-text-weak);
}
.mode-tag {
  padding: 2px 9px;
  border-radius: var(--oj-radius-pill);
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-size: 11.5px;
  font-weight: 600;
}
.live-note {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border-radius: var(--oj-radius-pill);
  background: var(--oj-success-soft);
  font-size: 12px;
  font-weight: 550;
  color: var(--oj-success);
}
.live-note-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--oj-success);
}

.problem-head {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) 104px 84px;
  gap: 16px;
  align-items: center;
  padding: 10px 16px;
  border-top: 1px solid var(--oj-border);
  border-bottom: 1px solid var(--oj-border);
  background: #f8fafc;
  font-size: 12px;
  font-weight: 600;
  font-family: var(--oj-font-sans);
  color: var(--oj-text-sub);
  border-radius: var(--oj-radius-sm) var(--oj-radius-sm) 0 0;
}
.problem-list {
  border-bottom: 1px solid var(--oj-border);
}
.problem-row {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) 104px 84px;
  gap: 16px;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid var(--oj-gray-100);
  transition: background var(--oj-duration) var(--oj-ease);
}
.problem-row:last-child {
  border-bottom: 0;
}
.problem-row:hover {
  background: var(--oj-primary-softer);
}
.label-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-family: var(--oj-font-mono);
  font-size: 15px;
  font-weight: 700;
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.problem-row:hover .label-badge {
  background: var(--oj-primary);
  color: #fff;
}
.problem-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--oj-text);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.problem-row:hover .problem-title {
  color: var(--oj-primary);
}
.diff-pip {
  width: 6px;
  height: 6px;
  margin-right: 6px;
  border-radius: 50%;
  background: currentColor;
}
.ph-go {
  text-align: right;
}
.row-go {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  gap: 2px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-primary);
  opacity: 0.75;
  transition: opacity var(--oj-duration) var(--oj-ease);
}
.problem-row:hover .row-go {
  opacity: 1;
}

.live-alert {
  margin-top: 16px;
  background: var(--oj-primary-soft);
  border: 1px solid var(--oj-info-border);
  border-radius: var(--oj-radius-md);
}
.live-alert :deep(.el-alert__title) {
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--oj-primary-deep);
}
.live-alert :deep(.el-alert__content) {
  align-self: center;
}

.rank-hint {
  margin: 0 0 14px;
  padding: 12px 14px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-gray-50);
  border: 1px solid var(--oj-border);
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.rank-table {
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius-md);
  overflow: hidden;
}
.rank-table :deep(th.el-table__cell) {
  background: #f8fafc !important;
  font-family: var(--oj-font-sans) !important;
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
  padding: 11px 0;
}
.rank-table :deep(td.el-table__cell) {
  padding: 13px 0;
  border-bottom-color: var(--oj-gray-100);
}
.rank-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 28px;
  padding: 0 6px;
  border-radius: var(--oj-radius-sm);
  font-family: var(--oj-font-mono);
  font-size: 13.5px;
  font-weight: 650;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
}
.rank-cell.rank-1 {
  background: #fef6e4;
  color: var(--oj-gold);
}
.rank-cell.rank-2 {
  background: var(--oj-gray-100);
  color: var(--oj-silver);
}
.rank-cell.rank-3 {
  background: var(--oj-bronze-light);
  color: var(--oj-bronze);
}
.user-cell {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--oj-text);
}
.solved-cell {
  font-family: var(--oj-font-mono);
  font-size: 14px;
  font-weight: 650;
  color: var(--oj-primary);
  font-variant-numeric: tabular-nums;
}
.penalty-cell {
  font-family: var(--oj-font-mono);
  font-size: 13px;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
}
.detail-cell {
  display: inline-block;
  font-size: 12px;
  color: var(--oj-gray-700);
  letter-spacing: 0.01em;
  white-space: normal;
  word-break: break-word;
  line-height: 1.7;
}

@media (max-width: 960px) {
  .race-hero {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  .rt-rule {
    margin-left: 0;
    align-items: flex-start;
  }
  .clock-blocks {
    max-width: 360px;
  }
}
@media (max-width: 720px) {
  .race {
    padding: 20px 16px 48px;
  }
  .race-hero {
    padding: 24px 20px;
    gap: 20px;
  }
  .race-no {
    display: none;
  }
  .race-title {
    font-size: 23px;
  }
  .race-desc {
    font-size: 13px;
  }
  .race-time-grid {
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
    margin-top: 18px;
    padding-top: 16px;
  }
  .clock-num {
    font-size: 25px;
    padding: 9px 0;
  }
  .race-tabs :deep(.el-tabs__header) {
    padding: 0 16px;
  }
  .race-tabs :deep(.el-tabs__item) {
    font-size: 13.5px;
    padding: 0 12px;
  }
  .race-tabs :deep(.el-tabs__content) {
    padding: 16px 14px 18px;
  }
  .problem-head {
    grid-template-columns: 40px minmax(0, 1fr) 64px;
    gap: 10px;
    padding: 9px 10px;
  }
  .problem-head .ph-go {
    display: none;
  }
  .problem-row {
    grid-template-columns: 40px minmax(0, 1fr) 64px;
    gap: 10px;
    padding: 12px 10px;
  }
  .label-badge {
    width: 32px;
    height: 32px;
    font-size: 14px;
  }
  .problem-title {
    font-size: 13.5px;
  }
  .problem-row :deep(.oj-diff) {
    font-size: 12px;
  }
  .row-go {
    display: none;
  }
  .live-note {
    margin-left: 0;
  }
  /* 窄屏排名表：覆盖 el-table 内联像素宽度，只保留前 4 列并按百分比铺满容器 */
  .rank-table :deep(.el-table__header),
  .rank-table :deep(.el-table__body) {
    width: 100% !important;
    table-layout: fixed;
  }
  .rank-table :deep(colgroup col:nth-child(1)) { width: 17% !important; }
  .rank-table :deep(colgroup col:nth-child(2)) { width: 35% !important; }
  .rank-table :deep(colgroup col:nth-child(3)) { width: 20% !important; }
  .rank-table :deep(colgroup col:nth-child(4)) { width: 28% !important; }
  .rank-table :deep(colgroup col:nth-child(5)) { width: 0 !important; }
  .rank-table :deep(th.el-table__cell:nth-child(5)),
  .rank-table :deep(td.el-table__cell:nth-child(5)) {
    display: none;
  }
  .rank-table :deep(th.el-table__cell),
  .rank-table :deep(td.el-table__cell) {
    padding: 10px 0 !important;
  }
  .rank-table :deep(th.el-table__cell:nth-child(3) .cell),
  .rank-table :deep(th.el-table__cell:nth-child(4) .cell) {
    text-align: center;
  }
  .rank-table :deep(.cell) {
    padding: 0 4px !important;
    line-height: 1.45;
    white-space: normal;
    word-break: keep-all;
  }
  .rank-cell {
    min-width: 26px;
    height: 26px;
    font-size: 12.5px;
  }
  .solved-cell {
    font-size: 13.5px;
  }
  .penalty-cell {
    font-size: 12.5px;
  }
}
</style>
