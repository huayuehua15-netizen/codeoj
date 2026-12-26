<template>
  <AdminShell
    title="用户管理"
    description="调整用户角色、封禁或解封账号，以及重置密码。"
  >
    <template #actions>
      <span class="head-hint">
        <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <circle cx="12" cy="12" r="9" /><path d="M12 8h.01M11 12h1v4h1" />
        </svg>
        封禁后账号立即无法登录，既有登录态同时失效
      </span>
    </template>

    <div class="admin-table-shell">
      <div class="table-toolbar">
        <div class="toolbar-left">
          <el-input
            v-model="keyword"
            placeholder="按用户名搜索"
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
          <span class="total-text">共 <b class="mono">{{ total }}</b> 位用户</span>
        </div>
      </div>

      <el-table :data="users" v-loading="loading" empty-text="没有匹配的用户，试试换个用户名">
        <el-table-column prop="id" label="ID" width="62">
          <template #default="{ row }">
            <span class="mono id-cell">#{{ row.id }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="用户" width="124">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="avatar-dot" :class="{ teacher: row.role === 1 }">{{ (row.username || 'U').slice(0, 1).toUpperCase() }}</span>
              <span class="username-text">{{ row.username }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="email-cell">{{ row.email || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="80">
          <template #default="{ row }">
            <span class="pill" :class="row.role === 1 ? 'pill-teacher' : 'pill-student'">
              {{ row.role === 1 ? '教师' : '学生' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'pill-banned' : 'pill-ok'">
              <i class="pill-dot" aria-hidden="true" />{{ row.status === 1 ? '已封禁' : '正常' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">
            <span class="mono time-cell">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="216" fixed="right" align="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button link :type="row.role === 1 ? 'info' : 'warning'" size="small" @click="setRole(row)">
                {{ row.role === 1 ? '降为学生' : '提为教师' }}
              </el-button>
              <el-button link :type="row.status === 1 ? 'success' : 'danger'" size="small" @click="toggleBan(row)">
                {{ row.status === 1 ? '解封' : '封禁' }}
              </el-button>
              <el-button link type="primary" size="small" @click="resetPwd(row)">重置密码</el-button>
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
  </AdminShell>
</template>

<script setup lang="ts">
// 用户管理（教师）：提权/降权、封禁/解封、重置密码
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageAdminUsers, changeUserRole, changeUserStatus, resetUserPassword, type AdminUserItem } from '@/api/adminUser'
import { formatDateTime } from '@/utils/datetime'
import AdminShell from '@/components/AdminShell.vue'

const users = ref<AdminUserItem[]>([])
const keyword = ref('')
const page = ref(1)
const size = ref(10)
const total = ref(0)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await pageAdminUsers({ keyword: keyword.value || undefined, page: page.value, size: size.value })
    users.value = data.records || []
    total.value = data.total
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

/** 搜索/清空从第 1 页开始：停留在末页时输入新关键词会看到假空表 */
function search() {
  page.value = 1
  load()
}

async function setRole(row: AdminUserItem) {
  const target = row.role === 1 ? 0 : 1
  // 提权/降权立即改变别人的能力边界，与其余敏感操作同口径先确认
  const action = target === 1 ? `确认为教师` : `降为学生`
  try {
    await ElMessageBox.confirm(`确认将「${row.username}」${action}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await changeUserRole(row.id, target)
    ElMessage.success(target === 1 ? '已提为教师' : '已降为学生')
    load()
  } catch {
    // 拦截器已提示
  }
}

async function toggleBan(row: AdminUserItem) {
  const banning = row.status !== 1
  // 取消会让 confirm reject，吞掉它避免 unhandled rejection；确认后的封禁/解封逻辑不变
  try {
    await ElMessageBox.confirm(
      banning ? `确认封禁「${row.username}」？其登录态将立即失效。` : `确认解封「${row.username}」？`,
      '提示', { type: 'warning' })
  } catch {
    return
  }
  await changeUserStatus(row.id, banning ? 1 : 0)
  ElMessage.success(banning ? '已封禁' : '已解封')
  load()
}

async function resetPwd(row: AdminUserItem) {
  // 取消会让 confirm reject，吞掉它避免 unhandled rejection；确认后的重置逻辑不变
  try {
    await ElMessageBox.confirm(`确认重置「${row.username}」的密码？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  const temp = await resetUserPassword(row.id)
  ElMessageBox.alert(`临时密码：${temp}（请转告该学生，登录后可在个人中心修改）`, '重置成功')
  load()
}

onMounted(load)
</script>

<style scoped>
.head-hint {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.head-hint svg {
  flex-shrink: 0;
  color: var(--oj-text-weak);
}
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
.id-cell {
  font-size: 12px;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
}
.user-cell {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.avatar-dot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-size: 12.5px;
  font-weight: 650;
  flex-shrink: 0;
}
.avatar-dot.teacher {
  background: var(--oj-ink);
  color: #fff;
}
.username-text {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--oj-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.email-cell {
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: var(--oj-text-sub);
  word-break: break-all;
}
.time-cell {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.pill {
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
.pill-teacher {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.pill-student {
  background: var(--oj-gray-100);
  color: var(--oj-gray-600);
}
.pill-ok {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.pill-banned {
  background: var(--oj-danger-soft);
  color: var(--oj-danger);
}
.row-actions {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}
.row-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}
.row-actions :deep(.el-button.is-link) {
  font-size: 12.5px;
  font-weight: 550;
}
.row-actions :deep(.el-button--info.is-link) {
  color: var(--oj-text-sub);
}
.admin-pager {
  margin: 0;
  padding: 12px 18px !important;
  justify-content: flex-end;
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
  .admin-pager {
    justify-content: center;
    overflow-x: auto;
  }
}
</style>
