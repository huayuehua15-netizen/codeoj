<template>
  <div class="leaderboard-page">
    <header class="honor-head">
      <div>
        <h1 class="page-title">排行榜</h1>
        <p class="page-sub">按解题数排序，同数者先达成者在前。榜单只记录结果，不记录资历。</p>
      </div>
      <dl class="honor-meta" aria-label="全站统计">
        <div class="hm-item">
          <dt>解题者</dt>
          <dd>{{ summary.solverCount }}<small>人</small></dd>
        </div>
        <div class="hm-item">
          <dt>最高解题数</dt>
          <dd>{{ summary.maxAcCount }}</dd>
        </div>
        <div class="hm-item">
          <dt>累计提交</dt>
          <dd>{{ summary.totalSubmit.toLocaleString() }}</dd>
        </div>
        <div class="hm-item">
          <dt>整体通过率</dt>
          <dd>{{ summary.overallAcceptRate }}<small>%</small></dd>
        </div>
      </dl>
    </header>

    <!-- 前三名：三张荣誉卡，金/银/铜徽章做点缀 -->
    <section v-if="podium.length" class="top-three" aria-label="前三名">
      <article
        v-for="entry in podium"
        :key="entry.userId"
        class="top-item"
        :class="`top-${entry.rank}`"
      >
        <div class="top-head">
          <span class="medal" :class="`medal-${entry.rank}`" aria-label="第 {{ entry.rank }} 名">{{ entry.rank }}</span>
          <span class="top-label">{{ entry.rank === 1 ? '榜首' : entry.rank === 2 ? '亚军' : '季军' }}</span>
          <span class="top-rate">通过率 {{ entry.acceptRate ?? 0 }}%</span>
        </div>
        <div class="top-body">
          <span class="top-avatar" :style="{ background: avatarColor(entry.rank) }">
            <img v-if="entry.avatar" class="avatar-img" :src="entry.avatar" alt="" />
            <template v-else>{{ (entry.username || '?').slice(0, 1).toUpperCase() }}</template>
          </span>
          <div class="top-id">
            <p class="top-name">{{ entry.username || `用户 ${entry.userId}` }}</p>
            <p class="top-sub">解题 {{ entry.acCount }} 题</p>
          </div>
          <span class="top-ac">{{ entry.acCount }}<small>AC</small></span>
        </div>
        <div class="top-bar" aria-hidden="true">
          <i :style="{ width: `${maxAc ? Math.round((entry.acCount / maxAc) * 100) : 0}%` }" />
        </div>
      </article>
    </section>

    <section class="roster-card">
      <div class="roster-head">
        <div class="roster-title">
          <h2>完整榜单</h2>
          <p class="roster-sub">共 {{ total }} 位解题者 · 按 AC 数降序</p>
        </div>
        <el-select v-model="size" style="width: 120px" aria-label="每页条数" @change="reload">
          <el-option :value="10" label="每页 10 条" />
          <el-option :value="20" label="每页 20 条" />
          <el-option :value="50" label="每页 50 条" />
        </el-select>
      </div>

      <el-table
        :data="items"
        v-loading="loading"
        :row-class-name="rankRowClass"
        row-key="userId"
        :empty-text="loadFailed ? '排行榜暂时读取失败，请稍后重试' : '还没有人上榜，快去成为第一个'"
        class="roster-table"
      >
        <el-table-column prop="rank" label="名次" width="86">
          <template #default="{ row }">
            <span v-if="row.rank <= 3" class="rank-mark" :class="`mark-${row.rank}`">{{ row.rank }}</span>
            <span v-else class="rank-plain tabular">{{ String(row.rank).padStart(2, '0') }}</span>
          </template>
        </el-table-column>

        <el-table-column label="解题者" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="avatar" :style="{ background: avatarColor(row.rank) }" aria-hidden="true">
                <img v-if="row.avatar" class="avatar-img" :src="row.avatar" alt="" />
                <template v-else>{{ (row.username || '?').slice(0, 1).toUpperCase() }}</template>
              </span>
              <span class="uname">{{ row.username || `用户 ${row.userId}` }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="解题数" width="210">
          <template #default="{ row }">
            <div class="ac-cell">
              <span class="ac-num tabular">{{ row.acCount }}</span>
              <span class="ac-track" aria-hidden="true">
                <span
                  class="ac-fill"
                  :style="{ width: `${maxAc ? Math.round((row.acCount / maxAc) * 100) : 0}%` }"
                />
              </span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="通过率" width="150" align="right">
          <template #default="{ row }">
            <div class="rate-cell">
              <span class="rate-num tabular" :class="rateClass(row.acceptRate)">{{ row.acceptRate ?? 0 }}%</span>
              <span class="rate-sub tabular">{{ row.acceptedSubmit ?? 0 }}/{{ row.totalSubmit ?? 0 }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="最后活跃" width="130" align="right">
          <template #default="{ row }">
            <span class="last-active">{{ relativeTime(row.lastSubmitAt) }}</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > size" class="table-foot">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          :pager-count="7"
          layout="prev, pager, next, jumper"
          @current-change="load"
        />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getLeaderboard, type LeaderboardItem } from '@/api/leaderboard'
import { relativeTime } from '@/utils/datetime'

const items = ref<LeaderboardItem[]>([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const loadFailed = ref(false)
const summary = ref({
  solverCount: 0,
  maxAcCount: 0,
  totalSubmit: 0,
  overallAcceptRate: 0,
})

/** 进度条基准：全站最高解题数（而非当前页第一，避免翻页时比例跳变） */
const maxAc = computed(() => summary.value.maxAcCount || 1)

/** 领奖台只取第一页的前三名，且必须真的存在 */
const podium = computed(() => (page.value === 1 ? items.value.filter((i) => i.rank <= 3) : []))

async function load() {
  loading.value = true
  loadFailed.value = false
  try {
    const data = await getLeaderboard({ page: page.value, size: size.value })
    items.value = data.items || []
    total.value = data.total
    if (data.summary) summary.value = data.summary
  } catch {
    // 拦截器已提示具体错误；标记失败，避免把「读取失败」误显示成「还没有人上榜」
    items.value = []
    total.value = 0
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

function reload() {
  page.value = 1
  load()
}

/** 通过率分级配色：>=60 绿、>=30 橙、否则红 */
function rateClass(rate?: number) {
  const r = rate ?? 0
  if (r >= 60) return 'good'
  if (r >= 30) return 'mid'
  return 'low'
}

/** 前三名用金/银/铜柔和色阶，其余统一石墨灰，保持榜单克制 */
function avatarColor(rank: number) {
  if (rank === 1) return '#c08a2d'
  if (rank === 2) return '#7c8798'
  if (rank === 3) return '#ad6740'
  return 'var(--oj-gray-500)'
}

function rankRowClass({ row }: { row: LeaderboardItem }) {
  return row.rank <= 3 ? `top-row top-row-${row.rank}` : ''
}

onMounted(load)
</script>

<style scoped>
.leaderboard-page {
  max-width: 1180px;
  margin: 0 auto;
  padding: 36px 32px 72px;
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

.honor-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}
.honor-meta {
  display: flex;
  margin: 0;
  padding: 11px 6px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 12px;
  box-shadow: var(--oj-shadow-sm);
}
.hm-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 0 16px;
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
  margin-left: 2px;
  color: var(--oj-text-sub);
}

/* ---------- 前三名荣誉卡 ---------- */
.top-three {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
  margin-bottom: 22px;
}
.top-item {
  padding: 20px 22px 18px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  transition: box-shadow var(--oj-duration) var(--oj-ease), transform var(--oj-duration) var(--oj-ease);
}
.top-item:hover {
  box-shadow: var(--oj-shadow);
  transform: translateY(-2px);
}
.top-1 {
  border-color: #ecd8b0;
  background: linear-gradient(155deg, #fffcf5 0%, #ffffff 65%);
}
.top-head {
  display: flex;
  align-items: center;
  gap: 9px;
}
.medal {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 700;
  color: #fff;
}
.medal-1 { background: linear-gradient(145deg, #e0aa4e, #b9821f); box-shadow: 0 4px 10px -4px rgba(192, 138, 45, 0.6); }
.medal-2 { background: linear-gradient(145deg, #96a1b3, #687487); }
.medal-3 { background: linear-gradient(145deg, #c67f58, #9c5b37); }
.top-label {
  font-size: 12.5px;
  font-weight: 650;
  color: var(--oj-gray-700);
}
.top-rate {
  margin-left: auto;
  font-size: 11.5px;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
}
.top-body {
  display: flex;
  align-items: center;
  gap: 13px;
  margin-top: 18px;
}
.top-avatar {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 19px;
  font-weight: 700;
  overflow: hidden;
  flex-shrink: 0;
}
.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.top-id {
  min-width: 0;
}
.top-name {
  margin: 0;
  font-size: 16.5px;
  font-weight: 700;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.top-sub {
  margin: 3px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.top-ac {
  margin-left: auto;
  font-family: var(--oj-font-mono);
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.04em;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.top-ac small {
  margin-left: 4px;
  font-family: var(--oj-font-sans);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--oj-text-weak);
}
.top-bar {
  height: 5px;
  margin-top: 16px;
  border-radius: 99px;
  background: var(--oj-gray-100);
  overflow: hidden;
}
.top-bar i {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: var(--oj-gray-400);
}
.top-1 .top-bar i { background: linear-gradient(90deg, #d49a35, #e8bd67); }
.top-2 .top-bar i { background: #96a1b3; }
.top-3 .top-bar i { background: #c67f58; }

.good { color: var(--oj-success); }
.mid { color: var(--oj-warning); }
.low { color: var(--oj-danger); }

/* ---------- 完整榜单 ---------- */
.roster-card {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.roster-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 18px 22px 15px;
}
.roster-title h2 {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.roster-sub {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
}

.roster-table {
  width: 100%;
}
.roster-table :deep(.el-table__inner-wrapper::before) {
  display: none;
}
.roster-table :deep(.el-table__row td) {
  border-bottom: 1px solid var(--oj-border);
  padding: 13px 0;
}
.roster-table :deep(.top-row td) {
  background: #fcfdff;
}
.roster-table :deep(.el-table__row:last-child td) {
  border-bottom: 0;
}
.rank-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 700;
  color: #fff;
}
.mark-1 { background: #c08a2d; }
.mark-2 { background: #7c8798; }
.mark-3 { background: #ad6740; }
.rank-plain {
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: var(--oj-text-weak);
  padding-left: 6px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 11px;
}
.avatar {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 12.5px;
  font-weight: 700;
  flex-shrink: 0;
  overflow: hidden;
}
.uname {
  font-size: 14px;
  font-weight: 600;
  color: var(--oj-gray-800);
}

.ac-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}
.ac-num {
  font-family: var(--oj-font-mono);
  font-weight: 650;
  font-size: 14px;
  min-width: 24px;
}
.ac-track {
  flex: 1;
  max-width: 120px;
  height: 6px;
  border-radius: 99px;
  background: var(--oj-gray-100);
  overflow: hidden;
}
.ac-fill {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: var(--oj-primary);
  opacity: 0.85;
  transition: width 0.3s var(--oj-ease);
}

.rate-cell {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 8px;
}
.rate-num {
  font-family: var(--oj-font-mono);
  font-size: 13px;
  font-weight: 650;
}
.rate-sub {
  font-size: 11px;
  color: var(--oj-text-weak);
}
.last-active {
  color: var(--oj-text-sub);
  font-size: 12.5px;
}

.table-foot {
  display: flex;
  justify-content: flex-end;
  padding: 14px 22px;
  border-top: 1px solid var(--oj-border);
}

@media (max-width: 960px) {
  .top-three {
    grid-template-columns: 1fr;
    gap: 12px;
  }
  .honor-head {
    flex-direction: column;
    align-items: stretch;
  }
  .honor-meta {
    justify-content: space-between;
  }
  .hm-item {
    flex: 1;
    padding: 0 10px;
  }
  .hm-item:first-child {
    padding-left: 4px;
  }
}
@media (max-width: 640px) {
  .leaderboard-page {
    padding: 24px 16px 52px;
  }
  .page-title {
    font-size: 26px;
  }
  .hm-item dd {
    font-size: 16px;
  }
  .roster-head {
    padding: 14px 16px 10px;
  }
  .table-foot {
    justify-content: center;
    padding: 12px 10px;
  }
}
</style>
