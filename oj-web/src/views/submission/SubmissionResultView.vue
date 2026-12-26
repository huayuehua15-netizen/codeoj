<template>
  <div class="result-page" v-loading="loading">
    <template v-if="detail">
      <!-- 判定概览：状态横幅 + 提交读数 -->
      <header class="result-card" :class="verdictTone">
        <div class="result-main">
          <div class="verdict-badge">
            <span class="verdict-glyph" aria-hidden="true">{{ statusGlyph }}</span>
            <div>
              <p class="verdict-eyebrow">判题结果</p>
              <h1 class="result-label">{{ statusLabel(detail.status) }}</h1>
            </div>
          </div>

          <router-link :to="`/problems/${detail.problemId}`" class="result-problem">
            <span class="oj-badge-id">{{ detail.problemId }}</span>
            <span>{{ detail.problemTitle || `题目 ${detail.problemId}` }}</span>
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M7 17L17 7M7 7h10v10" /></svg>
          </router-link>
          <p class="result-sub">
            <span>提交于 {{ formatDateTime(detail.createdAt) }}</span>
            <span class="sep" aria-hidden="true">·</span>
            <span>{{ languageLabel(detail.language) }}</span>
          </p>

          <div class="result-cta">
            <el-button type="primary" @click="$router.push(`/problems/${detail.problemId}`)">
              {{ detail.status === 2 ? '重做本题' : '修改代码重交' }}
            </el-button>
            <router-link class="ghost-btn" to="/submissions">返回提交记录</router-link>
          </div>
        </div>

        <dl class="result-meta" aria-label="提交信息">
          <div class="meta-cell">
            <dt>运行耗时</dt>
            <dd class="mono">{{ formatTimeUsed(detail.timeUsedMs) }}</dd>
          </div>
          <div class="meta-cell">
            <dt>占用内存</dt>
            <dd class="mono">{{ formatMemory(detail.memoryUsedKb) }}</dd>
          </div>
          <div class="meta-cell">
            <dt>编程语言</dt>
            <dd>{{ languageLabel(detail.language) }}</dd>
          </div>
          <div class="meta-cell">
            <dt>提交编号</dt>
            <dd class="mono">#{{ detail.id }}</dd>
          </div>
        </dl>
      </header>

      <!-- 编译/运行错误信息 -->
      <div v-if="detail.errorInfo" class="error-banner" role="alert">
        <div class="error-head">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z" /><path d="M12 9v4M12 17h.01" />
          </svg>
          <p class="error-title">编译 / 运行输出</p>
        </div>
        <pre class="error-text">{{ detail.errorInfo }}</pre>
      </div>

      <!-- 用例级结果（论文 5.7：用例序号、状态、耗时、内存） -->
      <section v-if="caseTotal != null || executedCount > 0" class="case-card">
        <div class="card-head">
          <div>
            <h2 class="card-title">用例结果</h2>
            <p class="card-sub">
              通过 <b class="pass-num">{{ passCount }}</b>
              <template v-if="caseTotal != null"> / {{ caseTotal }}</template> 组
              <span v-if="executedCount">· 已执行 {{ executedCount }} 组</span>
              <template v-else-if="caseTotal != null">· 用例明细未记录</template>
              <template v-if="caseTotal == null">（总数未记录）</template>
              <span v-if="firstFailedCase" class="first-fail">· 首个未通过 #{{ firstFailedCase.caseIndex }} {{ firstFailedCase.statusDesc }}</span>
            </p>
          </div>
          <span class="pass-pct mono" :class="{ ok: allPassed }">{{ passPercent }}%</span>
        </div>

        <div class="case-bar" aria-hidden="true">
          <span class="case-bar-fill" :class="{ ok: allPassed }" :style="{ width: `${passPercent}%` }" />
        </div>

        <template v-if="executedCount">
          <div class="case-head" aria-hidden="true">
            <span>用例</span>
            <span>状态</span>
            <span>耗时</span>
            <span>内存</span>
          </div>
          <ul class="case-list">
            <li v-for="row in detail.cases" :key="row.caseIndex" class="case-row">
              <span class="case-no mono">#{{ String(row.caseIndex).padStart(2, '0') }}</span>
              <span class="case-status" :style="{ color: statusColor(row.status), background: statusTint(row.status) }">
                {{ row.statusDesc }}
              </span>
              <span class="mono case-num" :class="{ dim: row.timeUsedMs == null }">{{ formatTimeUsed(row.timeUsedMs) }}</span>
              <span class="mono case-num" :class="{ dim: row.memoryUsedKb == null }">{{ formatMemory(row.memoryUsedKb) }}</span>
            </li>
          </ul>
        </template>
      </section>

      <!-- 提交代码：仅本人与管理员可查 -->
      <section v-if="canViewCode" class="code-card">
        <div class="card-head code-head">
          <div>
            <h2 class="card-title">提交代码</h2>
            <p class="card-sub">{{ languageLabel(detail.language) }} · 共 {{ codeLines }} 行</p>
          </div>
          <el-button size="small" @click="copyCode">复制代码</el-button>
        </div>
        <div class="code-shell">
          <pre class="code-view"><code>{{ detail.code }}</code></pre>
        </div>
      </section>

      <!-- 他人代码不可见时给出明确说明 -->
      <section v-else class="code-hidden">
        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <rect x="4" y="11" width="16" height="10" rx="2" /><path d="M8 11V7a4 4 0 0 1 8 0v4" />
        </svg>
        <span>出于公平性考虑，提交代码仅本人与管理员可见。</span>
      </section>
    </template>

    <div v-else-if="!loading" class="card">
      <el-empty description="提交不存在或无权查看">
        <el-button type="primary" @click="$router.push('/submissions')">返回提交记录</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getSubmission, type SubmissionDetail } from '@/api/submission'
import { useUserStore } from '@/stores/user'
import {
  statusColor,
  statusTint,
  statusLabel,
  formatTimeUsed,
  formatMemory,
  LANGUAGE_OPTIONS,
} from '@/utils/status'
import { formatDateTime } from '@/utils/datetime'

const route = useRoute()
const userStore = useUserStore()

const detail = ref<SubmissionDetail>()
const loading = ref(false)

// 他人代码仅本人与管理员可查
const canViewCode = computed(
  () => !!(detail.value && (detail.value.userId === userStore.userId || userStore.isAdmin)),
)

/** 按状态同族选图标：通过 check / 错误 cross / 超限 clock / 编译错 code / 等待 wait */
const iconKind = computed(() => {
  const s = detail.value?.status
  if (s === 2) return 'check'
  if (s === 3 || s === 6 || s === 8) return 'cross'
  if (s === 4 || s === 5) return 'clock'
  if (s === 7) return 'code'
  return 'wait'
})

const statusGlyph = computed(() => {
  switch (iconKind.value) {
    case 'check': return '✓'
    case 'clock': return '!'
    case 'code': return '</>'
    case 'wait': return '…'
    default: return '✗'
  }
})

const verdictTone = computed(() => {
  const s = detail.value?.status
  if (s === 2) return 'tone-ok'
  if (s === 4 || s === 5) return 'tone-warn'
  if (s === 0 || s === 1) return 'tone-wait'
  return 'tone-bad'
})

/**
 * 通过用例数：只在真有明细行时数明细。
 * 历史数据（迁库/演示数据）有 total_cases 却没有 judge_case 行，此前这里恒为 0，
 * 于是 AC 的提交会出现"顶部通过 / 用例结果 通过 0 / 2 组"的自相矛盾。
 * AC 语义上等价于全部用例通过，无明细时回落到 totalCases，避免把"没记录"说成"没通过"。
 */
const passCount = computed(() => {
  const rows = detail.value?.cases || []
  if (rows.length) return rows.filter((c) => c.status === 2).length
  if (detail.value?.status === 2) return detail.value?.totalCases ?? 0
  return 0
})
/** 全通过判定：有明细按明细；无明细时以 AC 状态为准（否则进度条永远不亮绿） */
const allPassed = computed(() => {
  const rows = detail.value?.cases || []
  if (rows.length) return rows.every((c) => c.status === 2)
  return detail.value?.status === 2
})

/** 第一个未通过的用例：比"通过 3/10"更能直接告诉用户卡在哪 */
const firstFailedCase = computed(() => (detail.value?.cases || []).find((c) => c.status !== 2))

const executedCount = computed(() => detail.value?.cases?.length ?? 0)
const caseTotal = computed(() => detail.value?.totalCases ??
  (detail.value?.status === 2 && executedCount.value > 0 ? executedCount.value : null))
const passPercent = computed(() => {
  const total = caseTotal.value
  return total ? Math.round((passCount.value / total) * 100) : 0
})

const codeLines = computed(() => (detail.value?.code ? detail.value.code.split('\n').length : 0))

function languageLabel(lang?: string) {
  return LANGUAGE_OPTIONS.find((l) => l.value === lang)?.label || lang || '-'
}

async function copyCode() {
  try {
    await navigator.clipboard.writeText(detail.value?.code || '')
    ElMessage.success('代码已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败，请手动选择复制')
  }
}

async function load() {
  const id = route.params.id
  // 路由参数来自地址栏，可能是任意字符串；非正整数直接当作"不存在"，不发请求
  if (!/^\d+$/.test(String(id))) {
    detail.value = undefined
    return
  }
  loading.value = true
  try {
    detail.value = await getSubmission(String(id))
  } finally {
    loading.value = false
  }
}

// 同一组件在 /submissions/1 → /submissions/2 之间复用，onMounted 不会再跑
watch(() => route.params.id, load)

onMounted(load)
</script>

<style scoped>
.result-page {
  max-width: 1120px;
  margin: 0 auto;
  padding: 32px 32px 72px;
}

/* ---------- 判定概览：用整卡浅底色给结果一个明确情绪，AC 绿、超限橙、错误红 ---------- */
.result-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 372px;
  gap: 36px;
  align-items: center;
  padding: 30px 32px;
  border-radius: 18px;
  border: 1px solid var(--oj-border);
  background: var(--oj-card);
  box-shadow: var(--oj-shadow-sm);
}
.result-card.tone-ok {
  background: linear-gradient(120deg, #ecfbf4 0%, #ffffff 68%);
  border-color: #c9efde;
}
.result-card.tone-bad {
  background: linear-gradient(120deg, #fef2f2 0%, #ffffff 68%);
  border-color: #f6d5d5;
}
.result-card.tone-warn {
  background: linear-gradient(120deg, #fff8ec 0%, #ffffff 68%);
  border-color: #f3e1bf;
}
.result-card.tone-wait {
  background: linear-gradient(120deg, #eef2ff 0%, #ffffff 68%);
  border-color: #d8e1ff;
}

.verdict-badge {
  display: flex;
  align-items: center;
  gap: 16px;
}
.verdict-glyph {
  width: 58px;
  height: 58px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 26px;
  font-weight: 800;
  color: #fff;
}
.tone-ok .verdict-glyph { background: var(--oj-success); box-shadow: 0 10px 22px -10px rgba(14, 159, 110, 0.6); }
.tone-bad .verdict-glyph { background: var(--oj-danger); box-shadow: 0 10px 22px -10px rgba(229, 72, 77, 0.55); }
.tone-warn .verdict-glyph { background: var(--oj-warning); box-shadow: 0 10px 22px -10px rgba(217, 119, 6, 0.55); }
.tone-wait .verdict-glyph { background: var(--oj-primary); box-shadow: 0 10px 22px -10px rgba(40, 85, 255, 0.5); }

.verdict-eyebrow {
  margin: 0;
  font-size: 12px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.result-label {
  margin: 2px 0 0;
  font-family: var(--oj-font-display);
  font-size: 34px;
  font-weight: 760;
  line-height: 1.12;
  letter-spacing: -0.035em;
  color: var(--oj-text);
}
.tone-ok .result-label { color: #0b7d57; }
.tone-bad .result-label { color: #c93b40; }
.tone-warn .result-label { color: #b46505; }
.tone-wait .result-label { color: var(--oj-primary); }

.result-problem {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  margin-top: 20px;
  font-size: 16px;
  font-weight: 650;
  color: var(--oj-text);
  transition: color var(--oj-duration) var(--oj-ease);
}
.result-problem:hover {
  color: var(--oj-primary);
}
.result-sub {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin: 8px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.result-sub .sep {
  color: var(--oj-gray-300);
}
.result-cta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 22px;
  flex-wrap: wrap;
}
.ghost-btn {
  display: inline-flex;
  align-items: center;
  height: 34px;
  padding: 0 14px;
  border: 1px solid var(--oj-border-strong);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.8);
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-gray-700);
  transition: border-color var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.ghost-btn:hover {
  border-color: var(--oj-primary);
  color: var(--oj-primary);
}

.result-meta {
  display: grid;
  grid-template-columns: 1fr 1fr;
  margin: 0;
  overflow: hidden;
  border: 1px solid var(--oj-border);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.92);
}
.meta-cell {
  padding: 14px 16px;
  border-right: 1px solid var(--oj-border);
  border-bottom: 1px solid var(--oj-border);
}
.meta-cell:nth-child(2n) {
  border-right: 0;
}
.meta-cell:nth-child(n + 3) {
  border-bottom: 0;
}
.meta-cell dt {
  font-size: 11.5px;
  color: var(--oj-text-sub);
}
.meta-cell dd {
  margin: 5px 0 0;
  font-size: 17px;
  font-weight: 650;
  color: var(--oj-gray-900);
  letter-spacing: -0.02em;
}

/* ---------- 错误输出 ---------- */
.error-banner {
  margin-top: 18px;
  padding: 16px 20px 18px;
  border: 1px solid var(--oj-danger-border);
  border-radius: var(--oj-radius);
  background: #fffafa;
}
.error-head {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--oj-danger);
}
.error-title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 650;
  color: var(--oj-danger);
}
.error-text {
  margin: 10px 0 0;
  padding: 12px 14px;
  border-radius: 9px;
  background: var(--oj-code-bg);
  color: #f0b8b8;
  font-size: 12.5px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: var(--oj-font-mono);
}

/* ---------- 用例卡 ---------- */
.case-card {
  margin-top: 20px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 20px 24px 16px;
}
.card-title {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.card-sub {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.pass-num {
  color: var(--oj-success);
  font-family: var(--oj-font-mono);
  font-size: 14px;
}
.first-fail {
  color: var(--oj-danger);
}
.pass-pct {
  font-size: 24px;
  font-weight: 700;
  color: var(--oj-warning);
}
.pass-pct.ok {
  color: var(--oj-success);
}
.case-bar {
  height: 5px;
  background: var(--oj-gray-100);
}
.case-bar-fill {
  display: block;
  height: 100%;
  background: var(--oj-warning);
  transition: width 0.3s var(--oj-ease);
}
.case-bar-fill.ok {
  background: var(--oj-success);
}

.case-head,
.case-row {
  display: grid;
  grid-template-columns: 86px minmax(0, 1fr) 120px 120px;
  gap: 14px;
  align-items: center;
  padding: 0 24px;
}
.case-head {
  height: 38px;
  margin-top: 4px;
  background: #f8fafc;
  border-bottom: 1px solid var(--oj-border);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-600);
}
.case-head span:nth-child(3),
.case-head span:nth-child(4) {
  text-align: right;
}
.case-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.case-row {
  min-height: 50px;
  border-bottom: 1px solid var(--oj-border);
  transition: background var(--oj-duration) var(--oj-ease);
}
.case-row:hover {
  background: #f9fbff;
}
.case-list li:last-child .case-row {
  border-bottom: 0;
}
.case-no {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.case-status {
  display: inline-flex;
  align-items: center;
  justify-self: start;
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
}
.case-num {
  font-size: 12.5px;
  color: var(--oj-gray-700);
  text-align: right;
}
.case-num.dim {
  color: var(--oj-text-weak);
}

/* ---------- 代码 ---------- */
.code-card {
  margin-top: 20px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.code-head {
  border-bottom: 1px solid var(--oj-border);
}
.code-shell {
  background: var(--oj-code-bg);
}
.code-view {
  margin: 0;
  color: var(--oj-code-text);
  padding: 20px 24px;
  max-height: 520px;
  overflow: auto;
  font-family: var(--oj-font-mono);
  font-size: 13px;
  line-height: 1.75;
  white-space: pre;
  tab-size: 4;
}

/* 他人代码不可见 */
.code-hidden {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 20px;
  padding: 18px 20px;
  border: 1px dashed var(--oj-border-strong);
  border-radius: var(--oj-radius);
  background: var(--oj-gray-50);
  color: var(--oj-text-sub);
  font-size: 13px;
}

@media (max-width: 860px) {
  .result-page {
    padding: 24px 18px 56px;
  }
  .result-card {
    grid-template-columns: 1fr;
    gap: 22px;
    padding: 24px 22px;
  }
  .result-label {
    font-size: 28px;
  }
  .result-meta {
    max-width: none;
  }
  .case-head,
  .case-row {
    grid-template-columns: 56px minmax(0, 1fr) 76px 76px;
    gap: 10px;
    padding: 0 16px;
  }
  .card-head {
    padding: 18px 16px 14px;
  }
  .code-view {
    padding: 16px;
    font-size: 12px;
    white-space: pre-wrap;
    word-break: break-word;
  }
}
@media (max-width: 560px) {
  .case-head {
    display: none;
  }
  .case-row {
    grid-template-columns: 48px minmax(0, 1fr);
    grid-auto-rows: auto;
    padding: 10px 16px;
    row-gap: 6px;
  }
  .case-row .case-status {
    justify-self: end;
  }
  .case-num {
    grid-column: 2;
    text-align: left;
  }
}
</style>
