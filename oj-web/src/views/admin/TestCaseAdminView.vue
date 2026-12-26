<template>
  <AdminShell
    :title="`测试用例 · 题目 #${problemId}`"
    description="批量粘贴导入判题用例，并维护样例与分值。"
  >
    <template #actions>
      <el-button @click="router.push('/admin/problems')">返回题目列表</el-button>
    </template>

    <!-- 题目概要条 -->
    <section class="summary-bar">
      <div class="summary-main">
        <span class="id-capsule mono">#{{ problemId }}</span>
        <div class="summary-copy">
          <h3 class="summary-title">测试点列表</h3>
          <p class="summary-sub">维护判题输入、预期输出与题面展示样例；判题按全部用例逐组评测</p>
        </div>
      </div>
      <div class="summary-stats">
        <div class="stat-item">
          <span class="stat-num mono">{{ cases.length }}</span>
          <span class="stat-label">全部用例</span>
        </div>
        <div class="stat-item">
          <span class="stat-num mono">{{ cases.filter((c) => c.isSample).length }}</span>
          <span class="stat-label">题面样例</span>
        </div>
      </div>
    </section>

    <!-- 已有用例表 -->
    <section class="cases-section">
      <div class="admin-table-shell">
        <div class="card-head">
          <div class="card-head-left">
            <span class="head-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <path d="M8 6h13M8 12h13M8 18h13M3.5 6h.01M3.5 12h.01M3.5 18h.01" />
              </svg>
            </span>
            <h2 class="card-title">已有用例</h2>
            <span class="count-pill mono">{{ cases.length }}</span>
          </div>
          <span class="card-hint">浅色块为评测机实际读取的原始文本</span>
        </div>
        <el-table :data="cases" v-loading="loading" empty-text="还没有测试用例，在下方粘贴后点「导入」">
          <el-table-column prop="id" label="ID" width="76">
            <template #default="{ row }">
              <span class="mono id-cell">#{{ row.id }}</span>
            </template>
          </el-table-column>
          <el-table-column label="输入" min-width="210">
            <template #default="{ row }">
              <pre class="code-block">{{ row.input }}</pre>
            </template>
          </el-table-column>
          <el-table-column label="期望输出" min-width="210">
            <template #default="{ row }">
              <pre class="code-block">{{ row.expectedOutput }}</pre>
            </template>
          </el-table-column>
          <el-table-column label="示例" width="96" align="center">
            <template #default="{ row }">
              <span v-if="row.isSample" class="sample-badge">样例</span>
              <span v-else class="hidden-text">隐藏</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="88" fixed="right" align="right">
            <template #default="{ row }">
              <el-button link type="danger" size="small" class="delete-link" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <!-- 批量导入（论文 5.7：管理端文本粘贴解析） -->
    <section class="import-area">
      <div class="import-head">
        <div class="import-head-left">
          <span class="head-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 3v12M7 10l5 5 5-5M4 19h16" />
            </svg>
          </span>
          <div>
            <h2 class="import-title">批量粘贴导入</h2>
            <p class="import-sub">使用 <code>===INPUT===</code> 与 <code>===OUTPUT===</code> 标记分隔，组与组之间空一行</p>
          </div>
        </div>
        <el-button type="primary" :loading="importing" :disabled="parsed.length === 0" @click="importCases">
          导入 {{ parsed.length }} 组
        </el-button>
      </div>

      <div class="import-options">
        <div class="opt-group">
          <span class="opt-label">样例组数（前 N 组在题面展示）</span>
          <el-input-number v-model="sampleCount" :min="0" :max="20" size="small" />
        </div>
        <div class="opt-group">
          <span class="opt-label">每组分值</span>
          <el-input-number v-model="score" :min="0" :max="100" size="small" />
        </div>
        <span v-if="parseError" class="parse-error" role="alert">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
            <circle cx="12" cy="12" r="9" /><path d="M12 7v6M12 17h.01" />
          </svg>
          {{ parseError }}
        </span>
      </div>

      <el-input
        v-model="pasteText"
        type="textarea"
        :rows="8"
        class="paste-input"
        placeholder="粘贴批量用例，格式如下（组之间用空行分隔）：&#10;&#10;===INPUT===&#10;1 2&#10;===OUTPUT===&#10;3&#10;&#10;===INPUT===&#10;10 20&#10;===OUTPUT===&#10;30"
        @input="parse"
      />

      <template v-if="parsed.length">
        <div class="preview-head">
          <span>解析预览</span>
          <span class="preview-count">共 <b class="mono">{{ parsed.length }}</b> 组待导入，其中前 {{ Math.min(sampleCount, parsed.length) }} 组将作为样例</span>
        </div>
        <div class="preview-shell">
          <el-table :data="parsed" size="small" max-height="240">
            <el-table-column label="序号" width="68">
              <template #default="{ $index }">
                <span class="mono id-cell">{{ String($index + 1).padStart(2, '0') }}</span>
              </template>
            </el-table-column>
            <el-table-column label="输入" min-width="180">
              <template #default="{ row }">
                <pre class="code-block compact">{{ row.input }}</pre>
              </template>
            </el-table-column>
            <el-table-column label="期望输出" min-width="180">
              <template #default="{ row }">
                <pre class="code-block compact">{{ row.expectedOutput }}</pre>
              </template>
            </el-table-column>
            <el-table-column label="示例" width="88" align="center">
              <template #default="{ $index }">
                <span v-if="$index < sampleCount" class="sample-badge">样例</span>
                <span v-else class="hidden-text">隐藏</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </template>
    </section>
  </AdminShell>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { importTestCases, listTestCases, deleteTestCase } from '@/api/problem'
import AdminShell from '@/components/AdminShell.vue'

const route = useRoute()
const router = useRouter()

/**
 * 路由参数是字符串，直接拼进 URL 会把非法值送到后端（如 /admin/problems/abc/testcases）。
 * 这里先做一次数字校验：不合法就提示并退回列表，完全不发请求。
 */
const problemId = ref(String(route.params.id ?? ''))

const cases = ref<{ id: number; input: string; expectedOutput: string; isSample: boolean }[]>([])
const pasteText = ref('')
const sampleCount = ref(0)
const score = ref(1)
const loading = ref(false)
const importing = ref(false)

interface ParsedCase {
  input: string
  expectedOutput: string
}

const parsed = ref<ParsedCase[]>([])
const parseError = ref('')

/**
 * 文本粘贴解析（论文 5.7）：
 * 以 ===INPUT=== / ===OUTPUT=== 标记分组，组间空行分隔；
 * 标记行须独立成行，内容保留原始换行与前后空白（仅去首尾空行）。
 */
function parse() {
  parseError.value = ''
  parsed.value = []
  const text = pasteText.value
  if (!text.trim()) return

  // 全局匹配每一组：===INPUT=== 内容 ===OUTPUT=== 内容（到下一组标记或结尾）
  const pattern = /===INPUT===\s*\n?([\s\S]*?)\s*===OUTPUT===\s*\n?([\s\S]*?)(?=(?:\n\s*\n)?===INPUT===|$)/g
  const results: ParsedCase[] = []
  let match: RegExpExecArray | null
  while ((match = pattern.exec(text)) !== null) {
    const input = match[1].replace(/^\n+|\n+$/g, '')
    const expectedOutput = match[2].replace(/^\n+|\n+$/g, '')
    if (!input && !expectedOutput) continue
    results.push({ input, expectedOutput })
  }

  // 没有标记时降级：单组整体作为输入，输出留空并提示
  if (results.length === 0 && text.includes('===INPUT===')) {
    parseError.value = '检测到 ===INPUT=== 标记但未解析出有效用例，请检查 ===OUTPUT=== 标记'
    return
  }
  if (results.length === 0) {
    parseError.value = '未检测到用例标记，请使用 ===INPUT=== 与 ===OUTPUT=== 分隔'
    return
  }
  parsed.value = results
}

async function load() {
  if (!isValidProblemId()) return
  loading.value = true
  try {
    cases.value = await listTestCases(problemId.value)
  } finally {
    loading.value = false
  }
}

async function importCases() {
  if (!isValidProblemId()) return
  importing.value = true
  try {
    const payload = parsed.value.map((c, i) => ({
      input: c.input,
      expectedOutput: c.expectedOutput,
      score: score.value,
      isSample: i < sampleCount.value,
    }))
    const count = await importTestCases(problemId.value, payload)
    ElMessage.success(`成功导入 ${count} 组用例`)
    pasteText.value = ''
    parsed.value = []
    load()
  } finally {
    importing.value = false
  }
}

async function remove(row: { id: number }) {
  // 取消按钮会让 confirm reject，吞掉它避免 unhandled rejection；确认后的删除逻辑不变
  try {
    await ElMessageBox.confirm('确认删除该用例？', '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteTestCase(problemId.value, row.id)
  ElMessage.success('已删除')
  load()
}

function isValidProblemId() {
  const n = Number(problemId.value)
  if (!Number.isFinite(n) || n <= 0) {
    ElMessage.error('题目编号不合法')
    router.push('/admin/problems')
    return false
  }
  return true
}

/**
 * 路由是 /admin/problems/:id/testcases，从题目 A 的用例页跳到题目 B 时组件会被复用、
 * setup 不会重跑；没有这个 watch 就会继续显示 A 的用例。
 */
watch(
  () => route.params.id,
  () => {
    // 离开本页（跳到无 :id 参数的路由）时 params.id 变 undefined——
    // 此时组件即将卸载，绝不能触发校验兜底把用户"劫持"回题目列表
    if (!route.params.id) return
    problemId.value = String(route.params.id ?? '')
    cases.value = []
    pasteText.value = ''
    parsed.value = []
    parseError.value = ''
    load()
  },
)

onMounted(load)
</script>

<style scoped>

/* 概要条 */
.summary-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
  padding: 18px 22px;
  margin-bottom: 18px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.summary-main {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}
.id-capsule {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 38px;
  padding: 0 14px;
  border-radius: 10px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-size: 15px;
  font-weight: 700;
  flex-shrink: 0;
}
.summary-title {
  margin: 0;
  font-size: 16px;
  font-weight: 680;
  letter-spacing: -0.01em;
  color: var(--oj-text);
}
.summary-sub {
  margin: 4px 0 0;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.summary-stats {
  display: flex;
  align-items: center;
  gap: 22px;
}
.stat-item {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
}
.stat-item + .stat-item {
  padding-left: 22px;
  border-left: 1px solid var(--oj-border);
}
.stat-num {
  font-size: 20px;
  font-weight: 650;
  line-height: 1.2;
  color: var(--oj-text);
}
.stat-label {
  font-size: 12px;
  color: var(--oj-text-weak);
}

/* 已有用例 */
.cases-section {
  margin-bottom: 20px;
}
.admin-table-shell {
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
  flex-wrap: wrap;
  gap: 10px;
  padding: 14px 18px;
  background: #fbfcfe;
  border-bottom: 1px solid var(--oj-border);
}
.card-head-left {
  display: flex;
  align-items: center;
  gap: 9px;
}
.head-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  flex-shrink: 0;
}
.card-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 680;
  color: var(--oj-text);
}
.count-pill {
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--oj-gray-100);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
}
.card-hint {
  font-size: 12px;
  color: var(--oj-text-weak);
}

.code-block {
  margin: 4px 0;
  background: #f8fafc;
  border: 1px solid var(--oj-border);
  border-radius: 6px;
  padding: 6px 10px;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  line-height: 1.6;
  max-height: 80px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
  color: var(--oj-gray-800);
}
.code-block.compact {
  max-height: 64px;
}
.sample-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 23px;
  padding: 0 9px;
  border-radius: 6px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-size: 12px;
  font-weight: 600;
}
.hidden-text {
  font-size: 12.5px;
  color: var(--oj-text-weak);
}
.id-cell {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.delete-link {
  font-size: 12.5px !important;
}

/* 批量导入 */
.import-area {
  padding: 20px 22px 22px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.import-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--oj-border);
}
.import-head-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.import-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 680;
  color: var(--oj-text);
}
.import-sub {
  margin: 3px 0 0;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.import-sub code {
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  background: var(--oj-gray-100);
  padding: 1px 5px;
  border-radius: 4px;
  color: var(--oj-gray-700);
}
.import-options {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px 22px;
  margin: 14px 0 12px;
}
.opt-group {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}
.opt-label {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--oj-text-sub);
}
.parse-error {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 10px;
  border-radius: 7px;
  background: var(--oj-danger-soft);
  color: var(--oj-danger);
  font-size: 12px;
  font-weight: 550;
  line-height: 1.5;
}
.paste-input :deep(textarea) {
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
  line-height: 1.7;
  background: #fbfcfe;
  padding: 12px 14px;
}
.preview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 650;
  color: var(--oj-text);
}
.preview-count {
  font-size: 12px;
  font-weight: 400;
  color: var(--oj-text-sub);
}
.preview-count b {
  color: var(--oj-text);
}
.preview-shell {
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  overflow: hidden;
}

@media (max-width: 700px) {
  .summary-bar {
    padding: 14px 16px;
  }
  .summary-stats {
    width: 100%;
    justify-content: flex-start;
    padding-top: 10px;
    border-top: 1px solid var(--oj-border);
  }
  .stat-item {
    align-items: flex-start;
  }
  .stat-item + .stat-item {
    padding-left: 0;
    border-left: 0;
    margin-left: 18px;
  }
  .import-area {
    padding: 16px;
  }
  .card-hint {
    display: none;
  }
}
</style>
