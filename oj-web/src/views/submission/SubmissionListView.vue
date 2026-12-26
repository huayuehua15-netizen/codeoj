<template>
  <div class="submission-page">
    <header class="log-head">
      <div>
        <h1 class="page-title">提交记录</h1>
        <p class="page-sub">每一次提交都有完整判题明细。按题目、状态或时间筛选，点开查看用例级结果。</p>
      </div>
      <dl class="log-meta" aria-label="个人提交概览">
        <div class="lm-item">
          <dt>累计提交</dt>
          <dd>{{ summary.totalSubmit }}</dd>
        </div>
        <div class="lm-item">
          <dt>通过次数</dt>
          <dd class="ok">{{ summary.totalAccepted }}</dd>
        </div>
        <div class="lm-item">
          <dt>通过率</dt>
          <dd>{{ summary.acceptRate }}<small>%</small></dd>
        </div>
        <div class="lm-item">
          <dt>已解题</dt>
          <dd>{{ summary.solvedCount }}</dd>
        </div>
      </dl>
    </header>

    <section class="log-panel" aria-label="提交记录列表">
      <!-- 筛选：收进卡内顶栏 -->
      <div class="query-bar" aria-label="筛选提交记录">
        <div class="query-field query-pid">
          <label class="query-label" for="pid">题目编号</label>
          <el-input
            id="pid"
            v-model="problemId"
            placeholder="如 1001"
            clearable
            @keyup.enter="search"
            @clear="search"
          />
        </div>
        <div class="query-field query-status">
          <label class="query-label">判题状态</label>
          <el-select v-model="status" placeholder="全部状态" clearable @change="search">
            <el-option v-for="(v, k) in STATUS_MAP" :key="k" :label="v.label" :value="Number(k)" />
          </el-select>
        </div>
        <div class="query-field query-range">
          <label class="query-label">时间范围</label>
          <el-date-picker
            v-model="timeRange"
            type="datetimerange"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DDTHH:mm:ss"
            @change="onRangeChange"
          />
        </div>
        <div class="query-side">
          <div class="query-presets" role="group" aria-label="快捷时间范围">
            <button
              v-for="p in QUICK_RANGES"
              :key="p.key"
              class="quick-btn"
              :class="{ active: activePreset === p.key }"
              :aria-pressed="activePreset === p.key"
              type="button"
              @click="applyPreset(p.key)"
            >
              {{ p.label }}
            </button>
          </div>
          <div class="query-actions">
            <el-button type="primary" @click="search">筛选</el-button>
            <button v-if="hasFilter" type="button" class="reset-link" @click="reset">清除</button>
          </div>
        </div>
      </div>

      <div class="list-head">
        <h2 class="list-title">全部记录</h2>
        <p class="list-meta">按提交时间倒序 · 共 {{ total }} 条</p>
      </div>

      <el-table :data="records" v-loading="loading" row-key="id" class="log-table" empty-text="没有符合条件的提交记录">
        <el-table-column label="编号" width="100">
          <template #default="{ row }">
            <span class="id-cell mono">#{{ row.id }}</span>
          </template>
        </el-table-column>

        <el-table-column label="题目" min-width="230">
          <template #default="{ row }">
            <div class="problem-cell">
              <span class="oj-badge-id">{{ row.problemId }}</span>
              <router-link :to="`/problems/${row.problemId}`" class="title-link">
                {{ row.problemTitle || `题目 ${row.problemId}` }}
              </router-link>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="语言" width="122">
          <template #default="{ row }">
            <span class="lang-chip">{{ languageLabel(row.language) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="124">
          <template #default="{ row }">
            <span class="status-pill" :style="{ color: statusColor(row.status), background: statusTint(row.status) }">
              {{ statusLabel(row.status) }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="耗时" width="96" align="right">
          <template #default="{ row }">
            <span class="mono num" :class="{ dim: row.timeUsedMs == null }">{{ formatTimeUsed(row.timeUsedMs) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="内存" width="100" align="right">
          <template #default="{ row }">
            <span class="mono num" :class="{ dim: row.memoryUsedKb == null }">{{ formatMemory(row.memoryUsedKb) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="提交时间" width="126" align="right">
          <template #default="{ row }">
            <span class="submit-time" :title="formatDateTime(row.createdAt)">{{ relativeTime(row.createdAt) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="" width="64" align="right">
          <template #default="{ row }">
            <router-link class="row-go" :to="`/submissions/${row.id}`" :aria-label="`查看提交 ${row.id} 详情`">
              明细
            </router-link>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > 0" class="table-foot">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, prev, pager, next, sizes"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getStatistics, pageSubmissions, type SubmissionDetail } from '@/api/submission'
import {
  STATUS_MAP,
  statusColor,
  statusTint,
  statusLabel,
  formatTimeUsed,
  formatMemory,
  LANGUAGE_OPTIONS,
} from '@/utils/status'
import { formatDateTime, relativeTime, toQueryDateTime } from '@/utils/datetime'

const records = ref<SubmissionDetail[]>([])
const problemId = ref('')
const status = ref<number | undefined>()
const timeRange = ref<[string, string] | null>(null)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const loading = ref(false)

const summary = ref({ totalSubmit: 0, totalAccepted: 0, acceptRate: 0, solvedCount: 0 })

const hasFilter = computed(() => !!problemId.value || status.value !== undefined || !!timeRange.value)

/** 时间快捷范围：与日期选择器联动，选中自定义区间后自动取消高亮 */
const QUICK_RANGES = [
  { key: 'today', label: '今天' },
  { key: '7d', label: '近 7 天' },
  { key: '30d', label: '近 30 天' },
] as const
type PresetKey = (typeof QUICK_RANGES)[number]['key']
const activePreset = ref<PresetKey | ''>('')

const pad = (n: number) => String(n).padStart(2, '0')
function fmtPicker(d: Date) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function applyPreset(key: PresetKey) {
  const now = new Date()
  const start = new Date(now)
  start.setHours(0, 0, 0, 0)
  if (key === '7d') start.setDate(now.getDate() - 6)
  if (key === '30d') start.setDate(now.getDate() - 29)
  timeRange.value = [fmtPicker(start), fmtPicker(now)]
  activePreset.value = key
  search()
}

function languageLabel(lang?: string) {
  return LANGUAGE_OPTIONS.find((l) => l.value === lang)?.label || lang || '-'
}

async function load() {
  loading.value = true
  try {
    // 输入框允许任意字符，Number('abc') 是 NaN，直接传给后端会得到 40000。
    // 只有解析出正整数才作为筛选条件，否则视为"未筛选"。
    const pid = Number(problemId.value)
    const data = await pageSubmissions({
      problemId: Number.isInteger(pid) && pid > 0 ? pid : undefined,
      status: status.value,
      // Query 参数走 @DateTimeFormat(ISO.DATE_TIME)，必须是 T 分隔
      begin: toQueryDateTime(timeRange.value?.[0]),
      end: toQueryDateTime(timeRange.value?.[1]),
      page: page.value,
      size: size.value,
    })
    records.value = data.records || []
    total.value = data.total
  } finally {
    loading.value = false
  }
}

/** 筛选条件变化后回到第一页再查 */
function search() {
  page.value = 1
  load()
}

/** 时间范围改动即查（与状态选择器同口径），并清掉快捷区间高亮，避免"改完以为生效了" */
function onRangeChange() {
  activePreset.value = ''
  search()
}

function reset() {
  problemId.value = ''
  status.value = undefined
  timeRange.value = null
  activePreset.value = ''
  search()
}

async function loadSummary() {
  try {
    const s = await getStatistics()
    summary.value = {
      totalSubmit: s.totalSubmit,
      totalAccepted: s.totalAccepted,
      acceptRate: s.acceptRate,
      solvedCount: s.solvedCount,
    }
  } catch {
    // 概览失败不影响列表主功能
  }
}

onMounted(() => {
  load()
  loadSummary()
})
</script>

<style scoped>
.submission-page {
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

.log-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}
.log-meta {
  display: flex;
  margin: 0;
  padding: 11px 6px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 12px;
  box-shadow: var(--oj-shadow-sm);
}
.lm-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 0 16px;
  border-right: 1px solid var(--oj-border);
}
.lm-item:last-child {
  border-right: 0;
}
.lm-item dt {
  font-size: 11px;
  color: var(--oj-text-weak);
  order: 2;
}
.lm-item dd {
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
.lm-item dd.ok {
  color: var(--oj-success);
}
.lm-item dd small {
  font-size: 11px;
  font-weight: 500;
  margin-left: 1px;
  color: var(--oj-text-sub);
}

/* 面板与筛选 */
.log-panel {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.query-bar {
  display: flex;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 14px 16px;
  padding: 16px 20px 16px;
  background: #fbfcfe;
  border-bottom: 1px solid var(--oj-border);
}
.query-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.query-label {
  font-size: 12px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.query-pid {
  width: 132px;
}
.query-status {
  width: 146px;
}
.query-range {
  width: 340px;
}
.query-range :deep(.el-date-editor) {
  width: 100%;
}
.query-side {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-left: auto;
  padding-bottom: 2px;
  flex-wrap: wrap;
}
.query-presets {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 3px;
  background: var(--oj-gray-100);
  border-radius: 9px;
}
.quick-btn {
  height: 28px;
  padding: 0 11px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: var(--oj-text-sub);
  font-family: inherit;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.quick-btn:hover {
  color: var(--oj-text);
}
.quick-btn.active {
  background: var(--oj-card);
  color: var(--oj-primary);
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.1);
}
.query-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}
.reset-link {
  border: 0;
  background: none;
  padding: 4px 2px;
  font-family: inherit;
  font-size: 12.5px;
  color: var(--oj-text-sub);
  cursor: pointer;
}
.reset-link:hover {
  color: var(--oj-primary);
}

.list-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px 12px;
}
.list-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.list-meta {
  margin: 0;
  font-size: 12px;
  color: var(--oj-text-weak);
}

.log-table {
  width: 100%;
}
.log-table :deep(.el-table__inner-wrapper::before) {
  display: none;
}
.id-cell {
  font-size: 12px;
  color: var(--oj-text-weak);
}
.problem-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.title-link {
  font-size: 13.5px;
  color: var(--oj-gray-800);
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color var(--oj-duration) var(--oj-ease);
}
.title-link:hover {
  color: var(--oj-primary);
}
.lang-chip {
  display: inline-flex;
  padding: 2px 7px;
  white-space: nowrap;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  color: var(--oj-gray-700);
}
.status-pill {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}
.num {
  font-size: 12.5px;
  color: var(--oj-gray-700);
}
.num.dim,
.dim {
  color: var(--oj-text-weak);
}
.submit-time {
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.row-go {
  display: inline-flex;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-primary);
}
.row-go:hover {
  text-decoration: underline;
  text-underline-offset: 3px;
}
.table-foot {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--oj-border);
}

@media (max-width: 980px) {
  .query-side {
    margin-left: 0;
    width: 100%;
    justify-content: space-between;
  }
}
@media (max-width: 860px) {
  .submission-page {
    padding: 24px 18px 52px;
  }
  .log-head {
    align-items: stretch;
    flex-direction: column;
    gap: 18px;
  }
  .lm-item {
    flex: 1;
    padding: 0 10px;
  }
  .lm-item:first-child {
    padding-left: 4px;
  }
  .query-bar {
    padding: 14px;
  }
  .query-pid,
  .query-status {
    flex: 1 1 140px;
    width: auto;
  }
  .query-range {
    width: 100%;
  }
  .query-presets {
    flex-wrap: wrap;
  }
  .list-head {
    padding: 14px 14px 10px;
  }
  .list-meta {
    display: none;
  }
  .table-foot {
    justify-content: center;
    padding: 12px 10px;
    overflow-x: auto;
  }
}
</style>
