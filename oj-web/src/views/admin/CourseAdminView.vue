<template>
  <AdminShell
    title="班级作业"
    description="把题组发给班级：设置邀请码与截止时间，学生加入后即可领取作业。"
  >
    <template #actions>
      <el-button type="primary" @click="openCreate">
        <svg class="btn-icon" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" aria-hidden="true">
          <path d="M12 5v14M5 12h14" />
        </svg>
        新建作业
      </el-button>
    </template>

    <div class="admin-table-shell">
      <div class="table-toolbar">
        <div class="toolbar-left">
          <span class="head-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M3 7l9-4 9 4-9 4-9-4z" /><path d="M7 10v5c0 1.5 2.2 3 5 3s5-1.5 5-3v-5" />
            </svg>
          </span>
          <span class="toolbar-title">全部班级作业</span>
          <span class="count-pill mono">{{ courses.length }}</span>
        </div>
        <div class="toolbar-right">
          <span class="toolbar-hint">点击邀请码可复制 · 点「学情」查看学生 × 题目热力矩阵</span>
        </div>
      </div>

      <el-table :data="courses" v-loading="loading" empty-text="还没有作业，点右上角「新建作业」开始">
        <el-table-column prop="id" label="ID" width="66">
          <template #default="{ row }">
            <span class="mono id-cell">#{{ row.id }}</span>
          </template>
        </el-table-column>
        <el-table-column label="作业" min-width="250">
          <template #default="{ row }">
            <div class="course-cell">
              <span class="course-name">{{ row.name }}</span>
              <span class="course-desc">{{ row.description || '暂无描述' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="班级 / 题量" width="116">
          <template #default="{ row }">
            <div class="count-stack">
              <span class="count-line"><b class="mono">{{ row.memberCount }}</b> 人</span>
              <span class="count-sub"><b class="mono">{{ row.problemCount }}</b> 题</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="邀请码" width="176">
          <template #default="{ row }">
            <div v-if="row.joinCode" class="code-cell">
              <button type="button" class="code-text" title="点击复制邀请码" @click="copyCode(row.joinCode)">
                {{ row.joinCode }}
              </button>
              <button type="button" class="code-action" title="轮换邀请码" @click="rotateCode(row)">轮换</button>
            </div>
            <el-button v-else link type="primary" size="small" @click="rotateCode(row)">生成邀请码</el-button>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="176">
          <template #default="{ row }">
            <span v-if="row.deadline" class="deadline-cell mono" :class="{ 'is-overdue': isOverdue(row.deadline) }">
              {{ formatDateTime(row.deadline) }}
            </span>
            <span v-else class="unlimited-pill">不限时</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="166" fixed="right" align="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button link type="primary" size="small" @click="openRoster(row)">学情</el-button>
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 作业表单：名称/描述 + 题组 + 邀请码 + 截止时间 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑作业' : '新建作业'"
      width="min(600px, 94vw)"
      class="course-dialog"
      destroy-on-close
      append-to-body>
      <el-form :model="form" label-position="top">
        <el-form-item label="作业名称">
          <el-input v-model="form.name" maxlength="100" placeholder="例如：数据结构 · 第 3 周作业" />
        </el-form-item>
        <el-form-item label="作业说明">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="告诉学生本次作业的范围、要求或提示"
          />
        </el-form-item>
        <el-form-item label="题目分组">
          <el-select
            v-model="form.problemIds"
            multiple
            filterable
            style="width: 100%"
            placeholder="选择作业题目（按选择顺序编号）"
          >
            <el-option v-for="p in allProblems" :key="p.id" :label="`${p.id}. ${p.title}`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="截止时间">
          <div class="field-stack">
            <el-date-picker
              v-model="form.deadline"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="留空表示不限时"
              clearable
              style="width: 100%"
            />
            <p class="form-hint">截止后仍可提交，但只有截止前首次 AC 才计入「按时完成」。</p>
          </div>
        </el-form-item>
        <el-form-item label="邀请码">
          <div class="field-stack">
            <el-input
              v-model="form.joinCode"
              maxlength="12"
              placeholder="留空自动生成；编辑时留空保留原码"
              class="mono-input"
              @input="normalizeCode"
            />
            <p class="form-hint">
              4–12 位字母或数字。学生凭此码加入；泄露后可在列表里点「轮换」立即换新。
            </p>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 班级学情：学生 × 题目矩阵，教师据此看出谁掉队、哪道题卡住全班 -->
    <el-drawer
      v-model="rosterVisible"
      :title="roster ? `班级学情 · ${roster.course.name}` : '班级学情'"
      size="min(920px, 94vw)"
      class="roster-drawer"
      destroy-on-close
      append-to-body>
      <div v-loading="rosterLoading" class="roster">
        <template v-if="roster">
          <!-- 概览读数 -->
          <div class="roster-summary">
            <div class="sum-item">
              <span class="sum-num mono">{{ roster.members.length }}</span>
              <span class="sum-label">班级学生</span>
            </div>
            <div class="sum-item">
              <span class="sum-num mono">{{ roster.problems.length }}</span>
              <span class="sum-label">作业题目</span>
            </div>
            <div class="sum-item">
              <span class="sum-num mono accent">{{ overallRate }}%</span>
              <span class="sum-label">整体完成率</span>
            </div>
            <div class="sum-item deadline-item">
              <span class="sum-deadline" :class="{ mono: roster.course.deadline }">
                {{ roster.course.deadline ? formatDateTime(roster.course.deadline) : '不限时' }}
              </span>
              <span class="sum-label">截止时间</span>
            </div>
          </div>

          <el-empty v-if="!roster.members.length" description="还没有学生加入，把邀请码发给班级即可" :image-size="72" />

          <template v-else>
            <!-- 矩阵图例与操作提示 -->
            <div class="matrix-toolbar">
              <div class="matrix-legend">
                <span class="legend-item"><i class="legend-box lg-ac">✓</i>已通过</span>
                <span class="legend-item"><i class="legend-box lg-attempted">•</i>尝试过</span>
                <span class="legend-item"><i class="legend-box lg-none">—</i>未提交</span>
              </div>
              <span class="matrix-hint">悬停色块查看首次 AC 时间与提交次数</span>
            </div>

            <!-- 学生 × 题目 矩阵 -->
            <div class="matrix-shell">
              <table class="matrix">
                <thead>
                  <tr>
                    <th class="sticky-col">学生</th>
                    <th v-for="(p, i) in roster.problems" :key="p.problemId" :title="p.title" class="col-letter">
                      {{ letterOf(i) }}
                    </th>
                    <th class="rate-col">完成</th>
                    <th class="op-col"></th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="m in roster.members" :key="m.userId">
                    <td class="sticky-col">
                      <span class="stu-name">{{ m.username }}</span>
                      <span class="stu-sub"><b class="mono">{{ m.submitCount }}</b> 次提交</span>
                    </td>
                    <td v-for="st in m.statuses" :key="st.problemId" class="cell">
                      <span
                        class="dot"
                        :class="`dot-${st.status}`"
                        :title="cellTitle(st)"
                      >{{ st.status === 'ac' ? '✓' : st.status === 'attempted' ? '•' : '—' }}</span>
                    </td>
                    <td class="rate-col">
                      <span class="rate-main mono">{{ m.solvedCount }}/{{ roster.problems.length }}</span>
                      <span v-if="m.onTimeSolvedCount < m.solvedCount" class="on-time">
                        按时 {{ m.onTimeSolvedCount }}
                      </span>
                    </td>
                    <td class="op-col">
                      <el-button link type="danger" size="small" class="kick-btn" @click="kick(m)">移出</el-button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <!-- 题目侧统计：哪道题全班卡住 -->
            <h4 class="roster-h4">题目完成情况</h4>
            <div class="problem-stats">
              <div v-for="(p, i) in problemStats" :key="p.problemId" class="ps-row">
                <span class="ps-letter mono">{{ letterOf(i) }}</span>
                <span class="ps-title">{{ p.title }}</span>
                <el-progress
                  :percentage="p.rate"
                  :stroke-width="8"
                  :color="p.rate >= 80 ? 'var(--oj-success)' : p.rate >= 40 ? 'var(--oj-warning)' : 'var(--oj-danger)'"
                  class="ps-bar"
                />
                <span class="ps-count mono">{{ p.accepted }}/{{ p.memberCount }}</span>
              </div>
            </div>
          </template>
        </template>
      </div>
    </el-drawer>
  </AdminShell>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createCourse,
  updateCourse,
  deleteCourse,
  listCourses,
  getCourseProblems,
  getCourseCompletion,
  getCourseRoster,
  removeCourseMember,
  rotateCourseJoinCode,
  type Course,
  type CourseForm,
  type CourseMember,
  type CourseMemberStatus,
  type CourseRoster,
} from '@/api/course'
import { pageProblems, type Problem } from '@/api/problem'
import { formatDateTime, parseServerTime } from '@/utils/datetime'
import AdminShell from '@/components/AdminShell.vue'

const courses = ref<Course[]>([])
const allProblems = ref<Problem[]>([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref<number>()

const form = reactive<{
  name: string
  description: string
  problemIds: number[]
  joinCode: string
  deadline: string | null
}>({
  name: '',
  description: '',
  problemIds: [],
  joinCode: '',
  deadline: null,
})

async function load() {
  loading.value = true
  try {
    courses.value = await listCourses()
  } catch {
    courses.value = []
  } finally {
    loading.value = false
  }
}

async function loadProblems() {
  // 后端 maxLimit=100；逐页拉全，避免题量超过 100 时教师选不到后面的题。
  allProblems.value = []
  try {
    let page = 1
    while (page <= 20) {
      const data = await pageProblems({ page, size: 100 })
      const records = data.records || []
      allProblems.value.push(...records)
      if (records.length < 100 || allProblems.value.length >= data.total) break
      page++
    }
  } catch {
    // 题目下拉加载失败不应阻断课程列表；拦截器已提示，保留已拿到的部分
    ElMessage.warning('题目列表加载失败，可稍后重新打开页面')
  }
}

function normalizeCode(value: string) {
  form.joinCode = value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 12)
}

function openCreate() {
  editingId.value = undefined
  Object.assign(form, { name: '', description: '', problemIds: [], joinCode: '', deadline: null })
  dialogVisible.value = true
}

async function openEdit(row: Course) {
  editingId.value = row.id
  try {
    Object.assign(form, {
      name: row.name,
      description: row.description || '',
      problemIds: [],
      joinCode: row.joinCode || '',
      deadline: row.deadline || null,
    })
    const cps = await getCourseProblems(row.id)
    form.problemIds = cps.map((cp) => cp.problemId)
    dialogVisible.value = true
  } catch {
    editingId.value = undefined
  }
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入作业名称')
    return
  }
  saving.value = true
  try {
    const payload: CourseForm = {
      name: form.name.trim(),
      description: form.description.trim() || undefined,
      problemIds: form.problemIds,
      joinCode: form.joinCode.trim() ? form.joinCode.trim().toUpperCase() : undefined,
      deadline: form.deadline || null,
    }
    if (editingId.value) {
      await updateCourse(editingId.value, payload)
      ElMessage.success('已更新')
    } else {
      await createCourse(payload)
      ElMessage.success('已创建，邀请码已就绪')
    }
    dialogVisible.value = false
    await load()
  } catch {
    // 拦截器已提示（邀请码冲突、题目不存在等），保留表单让教师修正
  } finally {
    saving.value = false
  }
}

async function copyCode(code?: string | null) {
  if (!code) return
  try {
    await navigator.clipboard.writeText(code)
    ElMessage.success(`邀请码 ${code} 已复制`)
  } catch {
    // http 环境或浏览器拒绝剪贴板权限时，至少把码展示出来
    ElMessage.info(`邀请码：${code}`)
  }
}

async function rotateCode(row: Course) {
  if (row.joinCode) {
    try {
      await ElMessageBox.confirm(
        `轮换后旧邀请码「${row.joinCode}」立即失效，已加入的学生不受影响。`,
        '轮换邀请码',
        { type: 'warning', confirmButtonText: '确认轮换' },
      )
    } catch {
      return
    }
  }
  try {
    const { joinCode } = await rotateCourseJoinCode(row.id)
    row.joinCode = joinCode
    ElMessage.success(`新邀请码：${joinCode}`)
  } catch {
    // 拦截器已提示；保留旧码，避免教师误以为已轮换
  }
}

async function remove(row: Course) {
  try {
    await ElMessageBox.confirm(
      `确认删除作业「${row.name}」？班级成员关系会一并清除，题目本身不受影响。`,
      '删除作业',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteCourse(row.id)
    ElMessage.success('已删除')
    await load()
  } catch {
    // 拦截器已提示
  }
}

function isOverdue(value?: string | null) {
  const d = parseServerTime(value)
  return !!d && d.getTime() < Date.now()
}

// ---------------------------------------------------------------- 班级学情
const rosterVisible = ref(false)
const rosterLoading = ref(false)
const roster = ref<CourseRoster>()
const completion = ref<{ acceptedUsers: number; memberCount: number }[]>([])

/** 题号字母：0→A、25→Z，超过 26 用 A1/B1 这类后缀，避免题库大题时串号 */
function letterOf(index: number) {
  const base = String.fromCharCode(65 + (index % 26))
  const round = Math.floor(index / 26)
  return round > 0 ? `${base}${round}` : base
}

/** 整体完成率 = 所有学生已 AC 题次 / (学生数 × 题目数) */
const overallRate = computed(() => {
  const r = roster.value
  if (!r || !r.members.length || !r.problems.length) return 0
  const solved = r.members.reduce((sum, m) => sum + m.solvedCount, 0)
  return Math.round((solved / (r.members.length * r.problems.length)) * 100)
})

/** 逐题统计：按题目顺序对齐 completion 返回，算每题的班级通过率 */
const problemStats = computed(() => {
  const r = roster.value
  if (!r) return []
  return r.problems.map((p, i) => {
    const c = completion.value[i]
    const memberCount = c?.memberCount || r.members.length || 0
    const accepted = c?.acceptedUsers ?? 0
    return {
      problemId: p.problemId,
      title: p.title,
      memberCount,
      accepted,
      rate: memberCount ? Math.round((accepted / memberCount) * 100) : 0,
    }
  })
})

async function openRoster(row: Course) {
  rosterVisible.value = true
  rosterLoading.value = true
  roster.value = undefined
  completion.value = []
  try {
    // 两个接口都只读、互不依赖，并行取；completion 失败不影响矩阵主视图
    const [r, c] = await Promise.allSettled([getCourseRoster(row.id), getCourseCompletion(row.id)])
    if (r.status === 'fulfilled') roster.value = r.value
    if (c.status === 'fulfilled') completion.value = c.value || []
  } catch {
    // 拦截器已提示
  } finally {
    rosterLoading.value = false
  }
}

function cellTitle(st: CourseMemberStatus) {
  if (st.status === 'ac') {
    const when = st.firstAcAt ? formatDateTime(st.firstAcAt) : ''
    const onTime = st.onTime === false ? '（截止后）' : ''
    return `已通过 ${when}${onTime} · 提交 ${st.attempts} 次`
  }
  if (st.status === 'attempted') return `尝试未通过 · 提交 ${st.attempts} 次`
  return '未提交'
}

async function kick(m: CourseMember) {
  if (!roster.value) return
  try {
    await ElMessageBox.confirm(
      `将「${m.username}」移出「${roster.value.course.name}」？其历史提交不受影响，重新加入需再输邀请码。`,
      '移出班级',
      { type: 'warning', confirmButtonText: '确认移出' },
    )
  } catch {
    return
  }
  try {
    await removeCourseMember(roster.value.course.id, m.userId)
    ElMessage.success('已移出')
    await openRoster(roster.value.course)
    await load()
  } catch {
    // 拦截器已提示
  }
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
  font-variant-numeric: tabular-nums;
}
.course-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 2px 0;
  min-width: 0;
}
.course-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  font-weight: 600;
  color: var(--oj-text);
}
.course-desc {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.count-stack {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.count-line {
  font-size: 12.5px;
  color: var(--oj-text);
}
.count-line b {
  font-size: 13px;
  font-weight: 650;
}
.count-sub {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.count-sub b {
  font-weight: 550;
}
.code-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.code-text {
  font-family: var(--oj-font-mono);
  letter-spacing: 0.1em;
  background: var(--oj-gray-100);
  padding: 2px 8px;
  border-radius: 5px;
  border: 1px solid transparent;
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text);
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.code-text:hover {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.code-action {
  padding: 2px 4px;
  border: 0;
  background: none;
  font-size: 12px;
  font-weight: 500;
  color: var(--oj-text-sub);
  cursor: pointer;
  border-radius: 4px;
}
.code-action:hover {
  color: var(--oj-primary);
  background: var(--oj-primary-soft);
}
.deadline-cell {
  font-size: 12px;
  color: var(--oj-text-sub);
}
.deadline-cell.is-overdue {
  color: var(--oj-text-weak);
}
.unlimited-pill {
  display: inline-flex;
  align-items: center;
  height: 23px;
  padding: 0 9px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-size: 12px;
  color: var(--oj-text-sub);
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
  gap: 4px;
}
.form-hint {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--oj-text-sub);
}
.mono-input :deep(input) {
  font-family: var(--oj-font-mono);
  letter-spacing: 0.08em;
}

/* ---------------------------------------------------------------- 班级学情 */
.roster {
  min-height: 160px;
}
.roster-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  padding: 16px 18px;
  margin-bottom: 18px;
  border: 1px solid var(--oj-border);
  border-radius: 12px;
  background: #fbfcfe;
}
.sum-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.sum-item + .sum-item {
  padding-left: 16px;
  border-left: 1px solid var(--oj-border);
}
.sum-num {
  font-size: 24px;
  font-weight: 650;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: var(--oj-text);
}
.sum-num.accent {
  color: var(--oj-primary);
}
.sum-deadline {
  font-size: 13.5px;
  font-weight: 600;
  line-height: 1.5;
  color: var(--oj-text);
}
.sum-label {
  font-size: 12px;
  color: var(--oj-text-sub);
}

.matrix-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}
.matrix-legend {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}
.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.legend-box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 5px;
  font-style: normal;
  font-size: 11px;
  font-weight: 700;
}
.lg-ac {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.lg-attempted {
  background: var(--oj-warning-soft);
  color: var(--oj-warning);
}
.lg-none {
  background: var(--oj-gray-100);
  color: var(--oj-text-weak);
}
.matrix-hint {
  font-size: 11.5px;
  color: var(--oj-text-weak);
}

/* 矩阵：横向可滚，首列固定，学号多时不丢姓名 */
.matrix-shell {
  overflow-x: auto;
  border: 1px solid var(--oj-border);
  border-radius: 10px;
}
.matrix {
  width: 100%;
  min-width: 560px;
  border-collapse: separate;
  border-spacing: 0;
  font-size: 12.5px;
}
.matrix th,
.matrix td {
  padding: 9px 8px;
  text-align: center;
  border-bottom: 1px solid var(--oj-border);
  white-space: nowrap;
}
.matrix thead th {
  position: sticky;
  top: 0;
  z-index: 2;
  height: 40px;
  background: #f8fafc;
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-600);
  border-bottom: 1px solid var(--oj-border);
}
.col-letter {
  min-width: 44px;
  font-family: var(--oj-font-mono);
}
.matrix tbody tr:last-child td {
  border-bottom: 0;
}
.matrix tbody tr:hover td {
  background: #f7f9fd;
}
.sticky-col {
  position: sticky;
  left: 0;
  z-index: 1;
  min-width: 136px;
  text-align: left !important;
  background: var(--oj-card);
  padding-left: 14px !important;
  border-right: 1px solid var(--oj-border);
}
.matrix tbody tr:hover .sticky-col {
  background: #f7f9fd;
}
.matrix thead .sticky-col {
  z-index: 3;
  background: #f8fafc;
}
.stu-name {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-gray-900);
}
.stu-sub {
  display: block;
  margin-top: 1px;
  font-size: 11.5px;
  color: var(--oj-text-weak);
}
.stu-sub b {
  font-weight: 500;
}
.cell {
  width: 44px;
  min-width: 44px;
}
/* 热力格：绿=已通过，浅橙=试过，浅灰=未提交 */
.dot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 7px;
  font-size: 13px;
  font-weight: 700;
  line-height: 1;
  cursor: default;
  transition: transform var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.dot:hover {
  transform: scale(1.12);
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.12);
}
.dot-ac {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.dot-attempted {
  background: var(--oj-warning-soft);
  color: var(--oj-warning);
  font-size: 18px;
}
.dot-none {
  background: var(--oj-gray-100);
  color: #b5bdc9;
  font-weight: 400;
}
.rate-col {
  min-width: 96px;
  padding-left: 10px !important;
}
.rate-main {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-text);
}
.on-time {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: var(--oj-warning);
}
.op-col {
  width: 64px;
  padding-right: 12px !important;
}
.kick-btn {
  font-size: 12px !important;
}

.roster-h4 {
  margin: 24px 0 10px;
  font-size: 14.5px;
  font-weight: 680;
  color: var(--oj-text);
}
.problem-stats {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  overflow: hidden;
}
.ps-row {
  display: grid;
  grid-template-columns: 28px minmax(120px, 1fr) minmax(90px, 1.6fr) 60px;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  border-bottom: 1px solid var(--oj-gray-100);
}
.ps-row:last-child {
  border-bottom: 0;
}
.ps-letter {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-700);
}
.ps-title {
  overflow: hidden;
  font-size: 13px;
  color: var(--oj-gray-800);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ps-bar {
  min-width: 0;
}
.ps-count {
  font-size: 12px;
  text-align: right;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
}

@media (max-width: 700px) {
  .table-toolbar {
    padding: 12px 14px;
  }
  .toolbar-hint {
    display: none;
  }
  .roster-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px;
    padding: 14px;
  }
  .sum-item:nth-child(3) {
    padding-left: 0;
    border-left: 0;
  }
  .sum-item:nth-child(n + 3) {
    padding-top: 12px;
    border-top: 1px solid var(--oj-border);
  }
  .matrix-hint {
    display: none;
  }
  .ps-row {
    grid-template-columns: 24px minmax(80px, 1fr) 52px;
  }
  .ps-bar {
    grid-column: 1 / -1;
    grid-row: 2;
  }
}
</style>

<style>
.course-dialog .el-form-item__label {
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-gray-700);
  padding-bottom: 6px !important;
  line-height: 1.4;
}
.course-dialog .el-form-item {
  margin-bottom: 18px;
}
.course-dialog .el-dialog__footer {
  padding-top: 16px;
  border-top: 1px solid var(--oj-border);
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.course-dialog .el-dialog__footer .el-button + .el-button {
  margin-left: 0;
}
.roster-drawer .el-drawer__header {
  margin-bottom: 0;
  padding: 18px 22px;
  border-bottom: 1px solid var(--oj-border);
  font-size: 16px;
  font-weight: 680;
  color: var(--oj-text);
  gap: 14px;
}
.roster-drawer .el-drawer__title {
  line-height: 1.45;
  word-break: break-word;
}
.roster-drawer .el-drawer__body {
  padding: 20px 22px 32px;
}
</style>
