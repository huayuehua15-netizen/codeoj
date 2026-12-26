<template>
  <AdminShell
    title="题目管理"
    description="新增、编辑、上下架题目，并维护测试用例与公告。"
  >
    <template #actions>
      <el-button @click="noticeVisible = true; loadNotices()">
        <svg class="btn-icon" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M3 10v4a1 1 0 0 0 1 1h3l5 4V5L7 9H4a1 1 0 0 0-1 1z" /><path d="M16 9a4 4 0 0 1 0 6M19 6a8 8 0 0 1 0 12" />
        </svg>
        公告管理
      </el-button>
      <el-button type="primary" @click="openCreate">
        <svg class="btn-icon" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" aria-hidden="true">
          <path d="M12 5v14M5 12h14" />
        </svg>
        新建题目
      </el-button>
    </template>

    <div class="admin-table-shell">
      <div class="table-toolbar">
        <div class="toolbar-left">
          <el-input
            v-model="keyword"
            placeholder="按标题搜索题目"
            class="search-input"
            clearable
            @keyup.enter="search"
            @clear="search"
          >
            <template #prefix>
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" aria-hidden="true">
                <circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5" />
              </svg>
            </template>
          </el-input>
          <el-button @click="search">查询</el-button>
          <el-button link class="reset-btn" @click="keyword = ''; search()">重置</el-button>
        </div>
        <div class="toolbar-right">
          <span class="total-text">共 <b class="mono">{{ total }}</b> 道题</span>
        </div>
      </div>

      <el-table :data="problems" v-loading="loading" empty-text="还没有题目，点右上角「新建题目」开始">
        <el-table-column prop="id" label="ID" width="68">
          <template #default="{ row }">
            <span class="mono id-cell">#{{ row.id }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="题目" min-width="260">
          <template #default="{ row }">
            <div class="problem-cell">
              <span class="problem-title">{{ row.title }}</span>
              <div class="problem-meta">
                <span class="problem-limits mono">{{ row.timeLimitMs }} ms · {{ row.memoryLimitMb }} MB</span>
                <span v-for="t in (row.tags || []).slice(0, 3)" :key="t" class="mini-tag">{{ t }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="92">
          <template #default="{ row }">
            <span class="oj-diff" :class="`diff-${row.difficulty}`">
              <i class="diff-pip" aria-hidden="true" />{{ DIFFICULTY_MAP[row.difficulty]?.label ?? '—' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="status-pill" :class="row.enabled ? 'is-on' : 'is-off'">
              <i class="pill-dot" aria-hidden="true" />{{ row.enabled ? '已上架' : '已下架' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="176" fixed="right" align="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button link type="primary" size="small" @click="$router.push(`/admin/problems/${row.id}/testcases`)">用例</el-button>
              <el-button link type="primary" size="small" @click="edit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="prev, pager, next"
        class="admin-pager"
        @current-change="load"
      />
    </div>

    <!-- 题目表单（含 Markdown 实时预览，论文 5.7） -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑题目' : '新建题目'" width="min(880px, 94vw)" class="problem-dialog" append-to-body>
      <el-form :model="form" label-position="top" class="problem-form">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="输入题目名称" maxlength="200" />
        </el-form-item>

        <div class="form-grid-3">
          <el-form-item label="难度">
            <el-select v-model="form.difficulty" style="width: 100%">
              <el-option label="简单" :value="1" />
              <el-option label="中等" :value="2" />
              <el-option label="困难" :value="3" />
            </el-select>
          </el-form-item>
          <el-form-item label="时间限制 (ms)">
            <el-input-number v-model="form.timeLimitMs" :min="100" :step="100" style="width: 100%" />
          </el-form-item>
          <el-form-item label="内存限制 (MB)">
            <el-input-number v-model="form.memoryLimitMb" :min="16" :max="1024" :step="16" style="width: 100%" />
            <span class="field-hint">当前所选语言至少 {{ minimumMemoryMb }} MB</span>
          </el-form-item>
        </div>

        <el-form-item label="题目描述">
          <div class="md-editor">
            <div class="md-pane">
              <div class="md-pane-title">Markdown 源码</div>
              <el-input v-model="form.description" type="textarea" :rows="10" class="md-source" placeholder="支持 Markdown：## 标题、**加粗**、`代码`" />
            </div>
            <div class="md-pane preview">
              <div class="md-pane-title">实时预览</div>
              <div class="preview-body">
                <MarkdownPreview :content="form.description" />
              </div>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="题目样例">
          <div class="samples-editor">
            <div v-for="(s, i) in form.samples" :key="i" class="sample-row">
              <div class="sample-head">
                <span class="sample-badge mono">样例 {{ i + 1 }}</span>
                <el-button link type="danger" size="small" @click="form.samples.splice(i, 1)">删除</el-button>
              </div>
              <div class="sample-io">
                <el-input v-model="s.input" type="textarea" :rows="2" class="mono-area" placeholder="样例输入" />
                <el-input v-model="s.output" type="textarea" :rows="2" class="mono-area" placeholder="样例输出" />
              </div>
            </div>
            <el-button size="small" @click="form.samples.push({ input: '', output: '' })">
              + 添加样例
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="标签">
          <el-select v-model="form.tags" multiple filterable allow-create default-first-option
            style="width: 100%" placeholder="选择或输入标签（回车创建）：动态规划 / 贪心 / 模拟…">
            <el-option v-for="t in ['动态规划', '贪心', '模拟', '字符串', '数学', '二分', '图论']" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>

        <el-form-item label="允许提交的语言" required>
          <el-checkbox-group v-model="form.languages">
            <el-checkbox value="c">C</el-checkbox>
            <el-checkbox value="cpp">C++</el-checkbox>
            <el-checkbox value="java">Java</el-checkbox>
            <el-checkbox value="python3">Python3</el-checkbox>
            <el-checkbox value="js">JavaScript</el-checkbox>
          </el-checkbox-group>
        </el-form-item>

        <el-form-item label="入口函数名">
          <div class="field-stack">
            <el-input
              v-model="form.entryFunction"
              placeholder="JS 场景题填入口函数名（如 solve），留空为标准 IO 题"
              maxlength="64"
              class="mono-input"
            />
            <span class="entry-fn-hint">
              场景题模式：学生实现该函数，平台按「用例输入 = 参数列表 JSON」传参并比对返回值——如 solve(a,b) 的用例输入为 [1,2]；参数本身是数组时套一层，如 dedupe(arr) 为 [[1,2,3]]
            </span>
          </div>
        </el-form-item>

        <el-form-item label="上架状态" class="switch-item">
          <div class="switch-row">
            <el-switch v-model="form.enabled" />
            <span class="field-hint">{{ form.enabled ? '已上架，学生可在题库中查看并提交' : '已下架，学生端暂不展示该题' }}</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 公告管理（教学场景：实验截止提醒） -->
    <el-dialog v-model="noticeVisible" title="公告管理" width="min(620px, 94vw)" class="problem-dialog" append-to-body>
      <div class="notice-publish-box">
        <div class="notice-box-title">发布新公告</div>
        <el-input v-model="noticeForm.title" placeholder="公告标题" maxlength="100" />
        <el-input v-model="noticeForm.content" type="textarea" :rows="3" placeholder="公告内容（实验截止时间、考场安排等）" />
        <div class="notice-box-foot">
          <span class="field-hint">发布后将在题库与公告页展示</span>
          <el-button type="primary" :loading="noticePublishing" @click="publishNotice">发布公告</el-button>
        </div>
      </div>
      <div class="notice-list-head">
        <span>历史公告</span>
        <span class="mono notice-count">{{ notices.length }}</span>
      </div>
      <div class="notice-table-wrap">
        <el-table :data="notices" size="small" empty-text="暂无公告，填写标题与内容后点「发布公告」">
          <el-table-column prop="title" label="标题" min-width="140" show-overflow-tooltip />
          <el-table-column prop="content" label="内容" min-width="200" show-overflow-tooltip />
          <el-table-column label="操作" width="64" align="right">
            <template #default="{ row }">
              <el-button link type="danger" size="small" @click="removeNotice(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </AdminShell>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageProblems, getProblem, createProblem, updateProblem, deleteProblem, type Problem } from '@/api/problem'
import { DIFFICULTY_MAP } from '@/utils/status'
import MarkdownPreview from '@/components/MarkdownPreview.vue'
import AdminShell from '@/components/AdminShell.vue'
import { publishAnnouncement, deleteAnnouncement, listAnnouncements, type AnnouncementItem } from '@/api/announcement'

const problems = ref<Problem[]>([])
const keyword = ref('')
const page = ref(1)
const size = ref(10)
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref<number>()
const noticeVisible = ref(false)
const notices = ref<AnnouncementItem[]>([])
const noticeForm = reactive({ title: '', content: '' })

const form = reactive({
  title: '',
  difficulty: 1,
  timeLimitMs: 1000,
  memoryLimitMb: 256,
  description: '',
  tags: [] as string[],
  samples: [] as { input: string; output: string }[],
  languages: ['c', 'cpp', 'java', 'python3', 'js'] as string[],
  entryFunction: '',
  enabled: true,
})
const minimumMemoryMb = computed(() =>
  form.languages.some((language) => language === 'java' || language === 'js') ? 64 : 16)

/** 搜索/清空都从第 1 页开始：旧页码超出命中结果时会显示假空表 */
function search() {
  page.value = 1
  load()
}

async function load() {
  loading.value = true
  try {
    const data = await pageProblems({ keyword: keyword.value || undefined, page: page.value, size: size.value })
    problems.value = data.records || []
    total.value = data.total
  } catch {
    // 拦截器已提示，表格保持原状
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = undefined
  Object.assign(form, {
    title: '',
    difficulty: 1,
    timeLimitMs: 1000,
    memoryLimitMb: 256,
    description: '',
    tags: [],
    samples: [],
    languages: ['c', 'cpp', 'java', 'python3', 'js'],
    entryFunction: '',
    enabled: true,
  })
  dialogVisible.value = true
}

async function edit(row: Problem) {
  editingId.value = row.id
  // 列表接口按契约瘦身（不返回 description/samples/languages），
  // 必须以详情接口回填，否则保存会用空值覆盖题面。
  // 先取详情再开弹窗：避免用户在空表单里先输入、随后被异步回填整体覆盖。
  try {
    const detail = await getProblem(row.id)
    Object.assign(form, {
      title: detail.title,
      difficulty: detail.difficulty,
      timeLimitMs: detail.timeLimitMs,
      memoryLimitMb: detail.memoryLimitMb,
      description: detail.description || '',
      tags: detail.tags || [],
      samples: (detail.samples || []).map((s) => ({ input: s.input, output: s.output })),
      languages: detail.languages || [],
      entryFunction: detail.entryFunction || '',
      enabled: detail.enabled,
    })
    dialogVisible.value = true
  } catch {
    // 详情失败（拦截器已提示）：不开空表单，避免保存覆盖题面
    editingId.value = undefined
  }
}

async function save() {
  // 前端校验（后端也会兜，但空 languages 会让该题任何语言都无法提交，必须提前拦）
  if (!form.title.trim()) {
    ElMessage.warning('请填写题目名称')
    return
  }
  if (!form.languages.length) {
    ElMessage.warning('至少勾选一种允许提交的语言')
    return
  }
  if (!form.timeLimitMs || form.timeLimitMs <= 0) {
    ElMessage.warning('时间限制必须大于 0')
    return
  }
  if (!form.memoryLimitMb || form.memoryLimitMb < minimumMemoryMb.value) {
    ElMessage.warning(`所选语言要求至少 ${minimumMemoryMb.value} MB 内存`)
    return
  }
  if (!form.difficulty) {
    ElMessage.warning('请选择难度')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateProblem(editingId.value, { ...form })
      ElMessage.success('已更新')
    } else {
      await createProblem({ ...form })
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row: Problem) {
  // ElMessageBox.confirm 在点「取消」时会 reject，不吞掉就是一个 unhandled rejection，
  // 所以改成 try/catch：取消即返回，确认后原有删除逻辑不变。
  try {
    await ElMessageBox.confirm(`确认删除题目「${row.title}」？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteProblem(row.id)
    ElMessage.success('已删除')
    load()
  } catch {
    // 有提交历史/被引用时后端返回 40000，拦截器已提示
  }
}

async function loadNotices() {
  notices.value = await listAnnouncements()
}

const noticePublishing = ref(false)

async function publishNotice() {
  if (noticePublishing.value) return // 双击防重：发布期间不允许再次提交
  if (!noticeForm.title.trim() || !noticeForm.content.trim()) {
    ElMessage.warning('标题与内容不能为空')
    return
  }
  noticePublishing.value = true
  try {
    await publishAnnouncement(noticeForm)
    ElMessage.success('公告已发布')
    noticeForm.title = ''
    noticeForm.content = ''
    await loadNotices()
  } catch {
    // 拦截器已提示
  } finally {
    noticePublishing.value = false
  }
}

async function removeNotice(row: AnnouncementItem) {
  // 与题目/用例删除同口径：敏感操作先确认
  try {
    await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteAnnouncement(row.id)
    ElMessage.success('已删除')
    loadNotices()
  } catch {
    // 拦截器已提示
  }
}

onMounted(load)
</script>

<style scoped>
.admin-table-shell {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}

.table-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 14px 18px;
  background: #fbfcfe;
  border-bottom: 1px solid var(--oj-border);
}
.toolbar-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.search-input {
  width: 260px;
}
.reset-btn {
  font-size: 12.5px;
  color: var(--oj-text-sub);
  margin-left: 0 !important;
}
.reset-btn:hover {
  color: var(--oj-primary);
}
.total-text {
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.total-text b {
  font-size: 13px;
  color: var(--oj-text);
  font-weight: 650;
}

.btn-icon {
  margin-right: 5px;
  flex-shrink: 0;
}

:deep(.el-table .el-button + .el-button) {
  margin-left: 0;
}
:deep(.el-table th.el-table__cell) {
  padding: 11px 0;
}
:deep(.el-table td.el-table__cell) {
  padding: 13px 0;
}

.id-cell {
  font-size: 12px;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
}
.problem-cell {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 2px 0;
  min-width: 0;
}
.problem-title {
  font-size: 14px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.problem-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}
.problem-limits {
  font-size: 11.5px;
  color: var(--oj-text-weak);
  margin-right: 2px;
}
.mini-tag {
  padding: 1px 7px;
  border-radius: 5px;
  background: var(--oj-gray-100);
  font-size: 11px;
  line-height: 1.5;
  color: var(--oj-text-sub);
}
.diff-pip {
  width: 5px;
  height: 5px;
  margin-right: 6px;
  border-radius: 50%;
  background: currentColor;
}
.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 24px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 550;
  white-space: nowrap;
}
.pill-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.status-pill.is-on {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.status-pill.is-off {
  background: var(--oj-gray-100);
  color: var(--oj-gray-500);
}

.row-actions {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
.row-actions :deep(.el-button.is-link) {
  font-size: 12.5px;
  font-weight: 550;
}

.admin-pager {
  margin: 0;
  padding: 12px 18px !important;
  justify-content: flex-end;
}

/* ---------- 弹窗内部排版 ---------- */
.form-grid-3 {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}
.field-hint {
  display: block;
  font-size: 12px;
  line-height: 1.6;
  color: var(--oj-text-sub);
}
.field-stack {
  display: flex;
  flex-direction: column;
  width: 100%;
  gap: 6px;
}
.mono-input :deep(input),
.mono-area :deep(textarea) {
  font-family: var(--oj-font-mono);
}

.md-editor {
  width: 100%;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}
.md-pane {
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 10px 12px 12px;
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  background: var(--oj-gray-50);
}
.md-pane.preview {
  background: var(--oj-card);
}
.md-pane-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
  margin-bottom: 8px;
}
.md-source :deep(textarea) {
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
  line-height: 1.65;
}
.preview-body {
  height: 256px;
  overflow: auto;
  padding-right: 4px;
  font-size: 13px;
}

.samples-editor {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
}
.sample-row {
  width: 100%;
  padding: 10px 12px 12px;
  border: 1px solid var(--oj-border);
  border-radius: 9px;
  background: var(--oj-gray-50);
}
.sample-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.sample-badge {
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
}
.sample-io {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.switch-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.notice-publish-box {
  padding: 14px 16px 16px;
  border: 1px solid var(--oj-border);
  border-radius: 11px;
  background: var(--oj-gray-50);
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.notice-box-title {
  font-size: 13.5px;
  font-weight: 650;
  color: var(--oj-text);
}
.notice-box-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.notice-list-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 18px 0 10px;
  font-size: 13.5px;
  font-weight: 650;
  color: var(--oj-text);
}
.notice-count {
  font-size: 11.5px;
  font-weight: 600;
  padding: 0 7px;
  border-radius: 999px;
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
}
.notice-table-wrap {
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  overflow: hidden;
}

@media (max-width: 700px) {
  .table-toolbar {
    padding: 12px 14px;
  }
  .toolbar-left {
    width: 100%;
  }
  .search-input {
    flex: 1 1 100%;
    width: 100%;
  }
  .toolbar-right {
    display: none;
  }
  .form-grid-3 {
    grid-template-columns: 1fr;
    gap: 0;
  }
  .md-editor,
  .sample-io {
    grid-template-columns: 1fr;
  }
  .admin-pager {
    justify-content: center;
    overflow-x: auto;
  }
}
</style>

<style>
.problem-dialog .el-form-item__label {
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-gray-700);
  padding-bottom: 6px !important;
  line-height: 1.4;
}
.problem-dialog .el-form-item {
  margin-bottom: 18px;
}
.problem-dialog .el-dialog__footer {
  padding-top: 16px;
  border-top: 1px solid var(--oj-border);
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.problem-dialog .el-dialog__footer .el-button + .el-button {
  margin-left: 0;
}
</style>
