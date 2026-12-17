<template>
  <AdminShell
    title="数据对账"
    description="核对题目表里的冗余统计（提交数 / 通过数）与提交明细是否一致；判题重投会让自增计数多算，这里可一键校正。"
  >
    <template #actions>
      <el-button :loading="checking" @click="runCheck">重新检查</el-button>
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
      <div class="audit-cells">
        <div class="cell" :class="driftClass">
          <span class="cell-label">DRIFT / 漂移题目</span>
          <span class="cell-num">{{ result ? result.driftCount : '—' }}</span>
          <span class="cell-state">{{ driftState }}</span>
        </div>
        <div class="cell">
          <span class="cell-label">SCOPE / 核对范围</span>
          <span class="cell-num">{{ result ? result.totalProblems : '—' }}</span>
          <span class="cell-state neutral">全部题目</span>
        </div>
        <div class="cell">
          <span class="cell-label">LAST / 本次结果</span>
          <span class="cell-num small">{{ lastAction }}</span>
          <span class="cell-state" :class="result?.applied ? 'ok' : 'neutral'">
            {{ result?.applied ? '已写库' : '只读核对' }}
          </span>
        </div>
      </div>

      <p v-if="result && result.driftCount === 0" class="audit-clean">
        冗余计数与提交明细一致，无需修正。
      </p>

      <el-table
        v-if="result && result.rows.length"
        :data="result.rows"
        row-key="problemId"
        class="audit-table"
        empty-text="没有漂移"
      >
        <el-table-column label="题目" min-width="240">
          <template #default="{ row }">
            <router-link :to="`/problems/${row.problemId}`" class="row-link">
              <span class="mono row-no">#{{ row.problemId }}</span>
              <span class="row-title">{{ row.title }}</span>
            </router-link>
          </template>
        </el-table-column>
        <el-table-column label="提交数（存 / 实）" width="180">
          <template #default="{ row }">
            <span class="mono tabular">{{ row.storedSubmit }}</span>
            <span class="arrow">→</span>
            <span class="mono tabular fixed">{{ row.actualSubmit }}</span>
            <span class="delta" :class="deltaClass(row.submitDelta)">{{ signed(row.submitDelta) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="通过数（存 / 实）" width="180">
          <template #default="{ row }">
            <span class="mono tabular">{{ row.storedAccepted }}</span>
            <span class="arrow">→</span>
            <span class="mono tabular fixed">{{ row.actualAccepted }}</span>
            <span class="delta" :class="deltaClass(row.acceptedDelta)">{{ signed(row.acceptedDelta) }}</span>
          </template>
        </el-table-column>
      </el-table>

      <footer class="audit-foot">
        <p class="foot-note">
          冗余字段由判题侧写入（每判完一题自增一次）。判题消息重投、租约超时后重判都会让同一条提交被执行两次，
          自增只加不减，因此需要定期对账。修正以提交明细为准，可重复执行。
        </p>
        <div v-if="checkedAt" class="audit-meta">
          <span>检查于 <b class="mono">{{ checkedAt }}</b></span>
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
  gap: 16px;
}
.audit-cells {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}
.cell {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 20px 22px 18px;
  min-height: 168px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  box-shadow: var(--oj-shadow-sm);
}
.cell.is-ok {
  border-top-color: var(--oj-success);
}
.cell.is-warn {
  border-top-color: var(--oj-warning);
}
.cell-label {
  font-family: var(--oj-font-mono);
  font-size: 8.5px;
  letter-spacing: 0.06em;
  color: var(--oj-text-weak);
}
.cell-num {
  font-family: var(--oj-font-mono);
  font-size: 48px;
  font-weight: 600;
  line-height: 1;
  letter-spacing: -0.05em;
  color: var(--oj-text);
}
.cell-num.small {
  font-size: 17px;
  letter-spacing: 0;
  line-height: 1.4;
  word-break: break-word;
}
.cell.is-ok .cell-num {
  color: var(--oj-success);
}
.cell.is-warn .cell-num {
  color: var(--oj-warning);
}
.cell-state {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--oj-warning);
}
.cell-state.neutral {
  color: var(--oj-text-sub);
}
.cell-state.ok {
  color: var(--oj-success);
}
.audit-clean {
  margin: 0;
  padding: 14px 16px;
  font-size: 12px;
  line-height: 1.8;
  color: var(--oj-success);
  background: var(--oj-success-soft, #f0f7f2);
  border: 1px solid var(--oj-border);
  border-radius: 8px;
}
.audit-table {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 10px;
}
.row-link {
  display: inline-flex;
  align-items: baseline;
  gap: 8px;
  color: inherit;
  text-decoration: none;
}
.row-link:hover .row-title {
  color: var(--oj-primary);
}
.row-no {
  font-size: 11px;
  color: var(--oj-text-weak);
}
.row-title {
  font-size: 12.5px;
  color: var(--oj-text);
  transition: color 0.15s;
}
.arrow {
  margin: 0 6px;
  color: var(--oj-text-weak);
  font-size: 10px;
}
.fixed {
  color: var(--oj-success);
}
.delta {
  margin-left: 8px;
  font-family: var(--oj-font-mono);
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 3px;
  color: var(--oj-text-weak);
}
.delta.is-over {
  color: var(--oj-warning);
  background: var(--oj-warning-soft, #fdf6e8);
}
.delta.is-under {
  color: var(--oj-danger);
  background: var(--oj-danger-soft, #fbf0ee);
}
.audit-foot {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  padding-top: 12px;
  border-top: 1px solid var(--oj-border);
}
.foot-note {
  margin: 0;
  max-width: 62em;
  font-size: 10.5px;
  line-height: 1.8;
  color: var(--oj-text-weak);
}
.audit-meta {
  font-family: var(--oj-font-mono);
  font-size: 9px;
  color: var(--oj-text-weak);
  white-space: nowrap;
}
.audit-meta b {
  color: var(--oj-text-sub);
  font-weight: 500;
}

@media (max-width: 860px) {
  .audit-cells {
    grid-template-columns: 1fr;
  }
  .cell {
    min-height: 0;
    padding: 16px 18px;
  }
  .cell-num {
    font-size: 40px;
  }
  .audit-foot {
    flex-direction: column;
    gap: 8px;
  }
}
</style>
