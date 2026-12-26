<template>
  <AdminShell
    title="数据对账"
    description="核对题目表里的冗余统计（提交数 / 通过数）与提交明细是否一致；判题重投会让自增计数多算，这里可一键校正。"
  >
    <template #actions>
      <el-button :loading="checking" @click="runCheck">
        <svg class="btn-icon" :class="{ spinning: checking }" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M20 11a8 8 0 1 0-2.3 5.7" /><path d="M20 5v6h-6" />
        </svg>
        重新检查
      </el-button>
      <el-button
        type="primary"
        :loading="repairing"
        :disabled="!result || result.driftCount === 0"
        @click="runRepair"
      >
        修正 {{ result?.driftCount || 0 }} 题
      </el-button>
    </template>

    <div class="audit" v-loading="checking || repairing">
      <!-- 3 张 KPI 指标卡 -->
      <div class="audit-cells">
        <div class="cell" :class="driftClass">
          <div class="cell-top">
            <span class="metric-icon" :class="driftClass" aria-hidden="true">
              <svg v-if="result && result.driftCount === 0" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M20 6L9 17l-5-5" />
              </svg>
              <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 3l9 16H3l9-16z" /><path d="M12 10v4M12 17h.01" />
              </svg>
            </span>
            <span class="cell-state" :class="{ ok: result && result.driftCount === 0, warn: result && result.driftCount > 0 }">
              {{ driftState }}
            </span>
          </div>
          <div class="metric-body">
            <span class="cell-label">漂移题目</span>
            <span class="cell-num">{{ result ? result.driftCount : '—' }}</span>
          </div>
          <p class="cell-sub">
            {{ result ? (result.driftCount > 0 ? '存在冗余计数与提交明细不一致的题目' : '冗余计数与提交明细完全一致') : '正在核对全部题目计数…' }}
          </p>
        </div>

        <div class="cell">
          <div class="cell-top">
            <span class="metric-icon icon-blue" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <path d="M4 5h16v14H4z" /><path d="M8 9h8M8 13h5" />
              </svg>
            </span>
            <span class="cell-state neutral">全部题目</span>
          </div>
          <div class="metric-body">
            <span class="cell-label">题目总数</span>
            <span class="cell-num num-ink">{{ result ? result.totalProblems : '—' }}</span>
          </div>
          <p class="cell-sub">本次对账覆盖题目表全量记录</p>
        </div>

        <div class="cell">
          <div class="cell-top">
            <span class="metric-icon icon-slate" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 8v4l2.5 2.5" /><circle cx="12" cy="12" r="8.5" />
              </svg>
            </span>
            <span class="cell-state" :class="result?.applied ? 'ok' : 'neutral'">
              {{ result?.applied ? '已写库' : '只读核对' }}
            </span>
          </div>
          <div class="metric-body">
            <span class="cell-label">本次结果</span>
            <span class="cell-num-small">{{ lastAction }}</span>
          </div>
          <p class="cell-sub">{{ checkedAt ? `检查于 ${checkedAt}` : '等待本次检查完成' }}</p>
        </div>
      </div>

      <!-- 全部一致空态卡 -->
      <section v-if="result && result.driftCount === 0" class="clean-card">
        <span class="clean-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M20 6L9 17l-5-5" />
          </svg>
        </span>
        <div class="clean-copy">
          <h3 class="clean-title">所有题目的冗余计数与提交明细一致</h3>
          <p class="clean-desc">已核对全部 {{ result.totalProblems }} 道题的提交数与通过数，无需执行修正。修正操作可随时安全重复运行。</p>
        </div>
        <span class="clean-pill">已校验 {{ result.totalProblems }} 题</span>
      </section>

      <!-- 漂移明细表 -->
      <section v-if="result && result.rows.length" class="admin-table-shell">
        <div class="table-head">
          <div class="table-head-left">
            <span class="head-title">漂移明细</span>
            <span class="count-pill mono">{{ result.rows.length }}</span>
          </div>
          <span class="head-hint">存值（当前题表字段）→ 实际值（按提交明细重算）</span>
        </div>
        <el-table :data="result.rows" row-key="problemId" class="audit-table" empty-text="没有漂移">
          <el-table-column label="题目" min-width="220">
            <template #default="{ row }">
              <router-link :to="`/problems/${row.problemId}`" class="row-link">
                <span class="row-no mono">#{{ row.problemId }}</span>
                <span class="row-title">{{ row.title }}</span>
              </router-link>
            </template>
          </el-table-column>
          <el-table-column label="提交数（存 → 实）" min-width="215">
            <template #default="{ row }">
              <div class="compare-cell">
                <span class="mono tabular val-stored">{{ row.storedSubmit }}</span>
                <span class="arrow" aria-hidden="true">→</span>
                <span class="mono tabular val-actual">{{ row.actualSubmit }}</span>
                <span class="delta mono" :class="deltaClass(row.submitDelta)">{{ signed(row.submitDelta) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="通过数（存 → 实）" min-width="215">
            <template #default="{ row }">
              <div class="compare-cell">
                <span class="mono tabular val-stored">{{ row.storedAccepted }}</span>
                <span class="arrow" aria-hidden="true">→</span>
                <span class="mono tabular val-actual">{{ row.actualAccepted }}</span>
                <span class="delta mono" :class="deltaClass(row.acceptedDelta)">{{ signed(row.acceptedDelta) }}</span>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div class="table-foot">
          <span>差值 = 存值 − 实际值；正数（+N）表示题表冗余字段多算，执行修正后将以提交明细重算覆盖。</span>
        </div>
      </section>

      <footer class="audit-foot">
        <div class="foot-note">
          <strong>为什么会出现漂移？</strong>冗余字段由判题侧写入（每判完一题自增一次）。判题消息重投、租约超时后重判都会让同一条提交被执行两次，自增只加不减，因此需要定期对账。修正以提交明细为准，可重复执行。
        </div>
      </footer>
    </div>
  </AdminShell>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { checkCounters, repairCounters, type CounterAuditResult } from '@/api/admin'
import AdminShell from '@/components/AdminShell.vue'
import { formatDateTime } from '@/utils/datetime'

const result = ref<CounterAuditResult>()
const checking = ref(false)
const repairing = ref(false)
const checkedAt = ref('')
const lastAction = ref('尚未检查')

const driftClass = computed(() => {
  if (!result.value) return ''
  return result.value.driftCount > 0 ? 'is-warn' : 'is-ok'
})

const driftState = computed(() => {
  if (!result.value) return '读取中'
  return result.value.driftCount > 0 ? '需修正' : '一致'
})

function deltaClass(delta: number) {
  if (delta > 0) return 'is-over'
  if (delta < 0) return 'is-under'
  return ''
}

/** 偏差带符号显示，0 不显示正号，避免"通过数 0"看成异常 */
function signed(delta: number) {
  return delta > 0 ? `+${delta}` : String(delta)
}

async function runCheck() {
  checking.value = true
  try {
    result.value = await checkCounters()
    checkedAt.value = formatDateTime(new Date().toISOString())
    lastAction.value = result.value.driftCount > 0 ? `发现 ${result.value.driftCount} 题漂移` : '全部一致'
  } catch {
    // 拦截器已提示；保留上一轮结果，避免把旧数据伪装成"刚刚检查通过"
    result.value = undefined
    lastAction.value = '检查失败'
  } finally {
    checking.value = false
  }
}

async function runRepair() {
  repairing.value = true
  try {
    const driftBefore = result.value?.driftCount ?? 0
    result.value = await repairCounters()
    checkedAt.value = formatDateTime(new Date().toISOString())
    lastAction.value = `已修正 ${driftBefore} 题`
    ElMessage.success(`已按提交明细重算 ${driftBefore} 道题的冗余计数`)
  } catch {
    lastAction.value = '修正失败'
  } finally {
    repairing.value = false
  }
}

onMounted(runCheck)
</script>

<style scoped>
.audit {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-height: 300px;
}
.btn-icon {
  margin-right: 5px;
}
.btn-icon.spinning {
  animation: spin 1s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}

/* ---------- KPI 卡 ---------- */
.audit-cells {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}
.cell {
  display: flex;
  flex-direction: column;
  padding: 20px 22px 18px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  position: relative;
  overflow: hidden;
}
.cell::before {
  content: '';
  position: absolute;
  left: 22px;
  right: 22px;
  top: 0;
  height: 2px;
  border-radius: 0 0 4px 4px;
  background: transparent;
}
.cell.is-ok::before {
  background: var(--oj-success);
}
.cell.is-warn::before {
  background: var(--oj-danger);
}

.cell-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 16px;
}
.metric-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: var(--oj-warning-soft);
  color: var(--oj-warning);
  flex-shrink: 0;
}
.metric-icon.is-ok {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.metric-icon.is-warn {
  background: var(--oj-danger-soft);
  color: var(--oj-danger);
}
.metric-icon.icon-blue {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.metric-icon.icon-slate {
  background: var(--oj-gray-100);
  color: var(--oj-gray-600);
}

.cell-state {
  font-size: 12px;
  font-weight: 600;
}
.cell-state.neutral {
  color: var(--oj-text-sub);
}
.cell-state.ok {
  color: var(--oj-success);
}
.cell-state.warn {
  color: var(--oj-danger);
}

.metric-body {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.cell-label {
  font-size: 13px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.cell-num {
  font-family: var(--oj-font-mono);
  font-size: 36px;
  font-weight: 650;
  line-height: 1.15;
  letter-spacing: -0.03em;
  font-variant-numeric: tabular-nums;
  color: var(--oj-text);
}
.cell-num.num-ink {
  color: var(--oj-ink);
}
.cell.is-ok .cell-num {
  color: var(--oj-success);
}
.cell.is-warn .cell-num {
  color: var(--oj-danger);
}
.cell-num-small {
  font-family: inherit;
  font-size: 22px;
  font-weight: 680;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: var(--oj-text);
}
.cell-sub {
  margin: 12px 0 0;
  padding-top: 11px;
  border-top: 1px solid var(--oj-gray-100);
  font-size: 12px;
  line-height: 1.65;
  color: var(--oj-text-sub);
}

/* ---------- 全一致空态卡 ---------- */
.clean-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px 26px;
  background: var(--oj-card);
  border: 1px solid #cdeede;
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.clean-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: var(--oj-success-soft);
  color: var(--oj-success);
  flex-shrink: 0;
}
.clean-copy {
  min-width: 0;
}
.clean-title {
  margin: 0;
  font-size: 16px;
  font-weight: 680;
  color: var(--oj-text);
}
.clean-desc {
  margin: 5px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}
.clean-pill {
  margin-left: auto;
  flex-shrink: 0;
  height: 28px;
  display: inline-flex;
  align-items: center;
  padding: 0 12px;
  border-radius: 999px;
  background: var(--oj-success-soft);
  color: var(--oj-success);
  font-size: 12px;
  font-weight: 600;
}

/* ---------- 漂移明细表 ---------- */
.admin-table-shell {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.table-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  padding: 14px 18px;
  background: #fbfcfe;
  border-bottom: 1px solid var(--oj-border);
}
.table-head-left {
  display: flex;
  align-items: center;
  gap: 9px;
}
.head-title {
  font-size: 15.5px;
  font-weight: 680;
  color: var(--oj-text);
}
.count-pill {
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--oj-danger-soft);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-danger);
}
.head-hint {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.audit-table {
  background: var(--oj-card);
}
.row-link {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: inherit;
  text-decoration: none;
  min-width: 0;
}
.row-no {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 24px;
  padding: 0 7px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-size: 11.5px;
  font-weight: 600;
  color: var(--oj-text-sub);
  flex-shrink: 0;
}
.row-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--oj-text);
  transition: color 0.15s;
}
.row-link:hover .row-title {
  color: var(--oj-primary);
}
.compare-cell {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}
.val-stored {
  font-size: 13px;
  color: var(--oj-text-sub);
}
.arrow {
  color: var(--oj-text-weak);
  font-size: 12px;
}
.val-actual {
  font-size: 13.5px;
  font-weight: 650;
  color: var(--oj-text);
}
.delta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 34px;
  height: 23px;
  padding: 0 8px;
  margin-left: 6px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 650;
  background: var(--oj-gray-100);
  color: var(--oj-text-weak);
}
.delta.is-over {
  color: var(--oj-danger);
  background: var(--oj-danger-soft);
}
.delta.is-under {
  color: var(--oj-warning);
  background: var(--oj-warning-soft);
}
.table-foot {
  padding: 12px 18px;
  border-top: 1px solid var(--oj-border);
  background: #fbfcfe;
  font-size: 12px;
  color: var(--oj-text-sub);
}

.audit-foot {
  padding: 0 2px;
}
.foot-note {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.8;
  color: var(--oj-text-sub);
}
.foot-note strong {
  color: var(--oj-gray-700);
  font-weight: 600;
}

@media (max-width: 960px) {
  .audit-cells {
    grid-template-columns: 1fr;
    gap: 12px;
  }
}
@media (max-width: 640px) {
  .clean-card {
    flex-direction: column;
    align-items: flex-start;
    padding: 20px;
  }
  .clean-pill {
    margin-left: 0;
  }
  .head-hint {
    font-size: 11.5px;
  }
  .table-foot {
    font-size: 11.5px;
  }
}
</style>
