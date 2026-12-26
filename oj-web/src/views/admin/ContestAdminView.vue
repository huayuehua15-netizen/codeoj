<template>
  <AdminShell
    title="竞赛管理"
    description="创建、编辑、删除竞赛，维护起止时间与题目集。"
  >
    <template #actions>
      <el-button type="primary" @click="openCreate">
        <svg class="btn-icon" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" aria-hidden="true">
          <path d="M12 5v14M5 12h14" />
        </svg>
        创建竞赛
      </el-button>
    </template>

    <div class="admin-table-shell">
      <div class="table-toolbar">
        <div class="toolbar-left">
          <span class="head-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M8 21h8M12 17v4" /><path d="M7 4h10v5a5 5 0 0 1-10 0V4z" /><path d="M17 5h3v2a4 4 0 0 1-4 4M7 5H4v2a4 4 0 0 0 4 4" />
            </svg>
          </span>
          <span class="toolbar-title">全部竞赛</span>
          <span class="count-pill mono">{{ contests.length }}</span>
        </div>
        <div class="toolbar-right">
          <span v-if="contests.some((c) => c.status === 1)" class="live-hint">
            <i class="live-dot" aria-hidden="true" />{{ contests.filter((c) => c.status === 1).length }} 场进行中
          </span>
          <span class="toolbar-hint">题目按选择顺序对应字母题号 A / B / C…</span>
        </div>
      </div>

      <el-table :data="contests" v-loading="loading" empty-text="还没有竞赛，点右上角「创建竞赛」开始">
        <el-table-column prop="id" label="ID" width="68">
          <template #default="{ row }">
            <span class="mono id-cell">#{{ row.id }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="比赛名称" min-width="260">
          <template #default="{ row }">
            <div class="contest-cell">
              <span class="contest-title">{{ row.title }}</span>
              <span v-if="row.description" class="contest-desc">{{ row.description }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="起止时间" width="212">
          <template #default="{ row }">
            <div class="time-stack">
              <div class="time-line">
                <span class="time-label">开始</span>
                <span class="mono time-cell">{{ formatDateTime(row.startTime) }}</span>
              </div>
              <div class="time-line">
                <span class="time-label">结束</span>
                <span class="mono time-cell">{{ formatDateTime(row.endTime) }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="status-pill" :class="row.status === 1 ? 'st-live' : row.status === 0 ? 'st-pending' : 'st-ended'">
              <i class="pill-dot" aria-hidden="true" />{{ statusInfo(row.status).label }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="problemCount" label="题数" width="72" align="center">
          <template #default="{ row }">
            <span class="count-num mono">{{ row.problemCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right" align="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑竞赛' : '创建竞赛'" width="min(620px, 94vw)" class="contest-dialog" append-to-body>
      <el-form :model="form" label-position="top">
        <el-form-item label="比赛名称"><el-input v-model="form.title" maxlength="200" placeholder="输入竞赛名称" /></el-form-item>
        <el-form-item label="比赛说明"><el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" placeholder="赛制说明、面向对象或注意事项（选填）" /></el-form-item>
        <el-form-item label="起止时间">
          <el-date-picker v-model="timeRange" type="datetimerange" value-format="YYYY-MM-DDTHH:mm:ss"
            start-placeholder="开始时间" end-placeholder="结束时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="比赛题目">
          <div class="field-stack">
            <el-select v-model="form.problemIds" multiple filterable style="width: 100%"
              placeholder="选择题目（按顺序对应字母题号 A/B/C…）">
              <el-option v-for="p in allProblems" :key="p.id" :label="`${p.id}. ${p.title}`" :value="p.id" />
            </el-select>
            <span class="field-hint">已选 {{ form.problemIds.length }} 题，顺序即题目字母编号顺序</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </AdminShell>
</template>

<script setup lang="ts">
// 竞赛管理（教师）：创建/编辑/删除，时间窗 + 题目集
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createContest, updateContest, deleteContest, listContests, getContest,
  type ContestVO,
} from '@/api/contest'
import { pageProblems, type Problem } from '@/api/problem'
import { contestStatus } from '@/utils/status'
import { formatDateTime, serverTimeToPicker, toBodyDateTime } from '@/utils/datetime'
import AdminShell from '@/components/AdminShell.vue'

const contests = ref<ContestVO[]>([])
const allProblems = ref<Problem[]>([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref<number>()
const form = reactive({ title: '', description: '', startTime: '', endTime: '', problemIds: [] as number[] })
const timeRange = ref<[string, string] | null>(null)

const statusInfo = (s: number) => contestStatus(s)

async function load() {
  loading.value = true
  try {
    contests.value = await listContests()
  } finally {
    loading.value = false
  }
}

async function loadProblems() {
  // 后端分页上限 maxLimit=100，传更大的值会被静默截断，题目数超过 100 时下拉会选不到后面的题
  const data = await pageProblems({ page: 1, size: 100 })
  allProblems.value = data.records || []
}

function openCreate() {
  editingId.value = undefined
  Object.assign(form, { title: '', description: '', startTime: '', endTime: '', problemIds: [] })
  timeRange.value = null
  dialogVisible.value = true
}

async function openEdit(row: ContestVO) {
  editingId.value = row.id
  // 详情失败时不开空弹窗（拦截器已提示），避免用户对着空表单误保存覆盖原题组
  try {
    const detail = await getContest(row.id)
    Object.assign(form, {
      title: detail.title,
      description: detail.description || '',
      problemIds: detail.problems.map((p) => p.problemId),
    })
    // 服务端 UTC → 本地时区回填，避免编辑后时间窗整体偏移
    timeRange.value = [serverTimeToPicker(detail.startTime), serverTimeToPicker(detail.endTime)]
    dialogVisible.value = true
  } catch {
    editingId.value = undefined
  }
}

async function save() {
  if (!form.title.trim() || !timeRange.value) {
    ElMessage.warning('请填写名称与起止时间')
    return
  }
  if (new Date(timeRange.value[0]).getTime() >= new Date(timeRange.value[1]).getTime()) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  saving.value = true
  try {
    const payload = {
      ...form,
      // JSON 请求体走 @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")，必须是空格分隔
      startTime: toBodyDateTime(timeRange.value[0])!,
      endTime: toBodyDateTime(timeRange.value[1])!,
    }
    if (editingId.value) {
      await updateContest(editingId.value, payload)
      ElMessage.success('已更新')
    } else {
      await createContest(payload)
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row: ContestVO) {
  // 取消会让 confirm reject，吞掉它避免 unhandled rejection；确认后的删除逻辑不变
  try {
    await ElMessageBox.confirm(`确认删除竞赛「${row.title}」？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteContest(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(() => {
  load()
  loadProblems()
})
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
.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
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
}
.toolbar-title {
  font-size: 15px;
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
.live-hint {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-success);
}
.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.toolbar-hint {
  font-size: 12px;
  color: var(--oj-text-weak);
}
.btn-icon {
  margin-right: 5px;
}
.id-cell {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.contest-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 2px 0;
  min-width: 0;
}
.contest-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.contest-desc {
  font-size: 12px;
  color: var(--oj-text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.time-stack {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.time-line {
  display: flex;
  align-items: center;
  gap: 8px;
}
.time-label {
  font-size: 11px;
  color: var(--oj-text-weak);
  flex-shrink: 0;
}
.time-cell {
  font-size: 12px;
  color: var(--oj-text-sub);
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
.st-live {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.st-pending {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.st-ended {
  background: var(--oj-gray-100);
  color: var(--oj-gray-500);
}
.count-num {
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-text);
}
.row-actions {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
.row-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}
.row-actions :deep(.el-button.is-link) {
  font-size: 12.5px;
  font-weight: 550;
}
.field-stack {
  display: flex;
  flex-direction: column;
  width: 100%;
  gap: 6px;
}
.field-hint {
  font-size: 12px;
  color: var(--oj-text-sub);
}

@media (max-width: 700px) {
  .table-toolbar {
    padding: 12px 14px;
  }
  .toolbar-hint {
    display: none;
  }
}
</style>

<style>
.contest-dialog .el-form-item__label {
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-gray-700);
  padding-bottom: 6px !important;
  line-height: 1.4;
}
.contest-dialog .el-form-item {
  margin-bottom: 18px;
}
.contest-dialog .el-dialog__footer {
  padding-top: 16px;
  border-top: 1px solid var(--oj-border);
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.contest-dialog .el-dialog__footer .el-button + .el-button {
  margin-left: 0;
}
</style>
