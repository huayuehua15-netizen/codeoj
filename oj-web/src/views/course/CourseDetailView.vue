<template>
  <div class="course-detail-page">
    <router-link to="/courses" class="back-link">
      <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 18l-6-6 6-6" /></svg>
      返回班级作业
    </router-link>

    <div v-loading="loading" class="detail-shell">
      <template v-if="course">
        <header class="course-head">
          <div class="head-main">
            <div class="head-kicker">
              <span class="course-badge">班级作业</span>
              <span class="course-no">#{{ String(course.id).padStart(3, '0') }}</span>
            </div>
            <h1 class="course-title">{{ course.name }}</h1>
            <p v-if="course.description" class="course-desc">{{ course.description }}</p>
            <div class="head-meta">
              <span class="meta-chip">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="8" r="4" /><path d="M4 21v-1a7 7 0 0 1 14 0v1" /></svg>
                任课教师：{{ course.teacherName || '未署名' }}
              </span>
              <span v-if="course.joinedAt" class="meta-chip">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M16 3v4M8 3v4M3 11h18" /></svg>
                加入于 {{ formatDateTime(course.joinedAt).slice(0, 10) }}
              </span>
              <span class="meta-chip">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 5h7a2 2 0 0 1 2 2v13a2 2 0 0 0-2-2H4V5z" /><path d="M20 5h-5a2 2 0 0 0-2 2v13a2 2 0 0 1 2-2h5V5z" /></svg>
                共 {{ course.problemCount }} 道题
              </span>
            </div>
          </div>

          <aside class="deadline-card" :class="`deadline-${deadlineState.key}`">
            <div class="deadline-top">
              <span class="deadline-label">{{ deadlineState.label }}</span>
              <svg v-if="deadlineState.key === 'ended'" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 9v4M12 17h.01" /><path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z" /></svg>
              <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
            </div>
            <p class="deadline-value">{{ deadlineState.value }}</p>
            <p class="deadline-hint">{{ deadlineState.hint }}</p>
          </aside>
        </header>

        <el-alert
          v-if="deadlineState.key === 'ended'"
          title="本次作业截止时间已过：仍可继续提交补做，但不再计入「按时完成」。"
          type="warning"
          :closable="false"
          show-icon
          class="deadline-banner"
        />

        <section class="progress-strip" aria-label="作业完成情况">
          <div class="progress-main">
            <div class="progress-caption">
              <span class="pc-title">我的完成进度</span>
              <span class="pc-pct mono" :class="{ done: progressPercent === 100 }">{{ progressPercent }}%</span>
            </div>
            <div class="progress-track" role="progressbar" :aria-valuenow="progressPercent" aria-valuemin="0" aria-valuemax="100">
              <span :style="{ width: progressPercent + '%' }" :class="{ complete: progressPercent === 100 }" />
            </div>
            <p class="progress-note">{{ progressNote }}</p>
          </div>
          <dl class="progress-stats">
            <div>
              <dt>已完成</dt>
              <dd>{{ course.solvedCount }}<small>/{{ course.problemCount }}</small></dd>
            </div>
            <div>
              <dt>按时通过</dt>
              <dd class="stat-on-time">{{ course.onTimeSolvedCount }}<small>题</small></dd>
            </div>
            <div>
              <dt>提交次数</dt>
              <dd>{{ course.submitCount }}<small>次</small></dd>
            </div>
            <div>
              <dt>最近提交</dt>
              <dd class="small">{{ course.lastSubmitAt ? relativeTime(course.lastSubmitAt) : '暂无' }}</dd>
            </div>
          </dl>
        </section>

        <section class="problem-panel" aria-labelledby="problem-set-title">
          <header class="panel-head">
            <div>
              <div class="panel-title-row">
                <h2 id="problem-set-title">作业题目</h2>
                <span class="count-pill">{{ course.problems.length }}</span>
              </div>
              <p class="panel-sub">按教师安排的顺序完成；截止后的通过会标记为迟交，但仍保留记录。</p>
            </div>
            <el-button type="primary" :disabled="!course.problems.length" class="next-btn" @click="goNext">
              {{ nextLabel }}
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="margin-left: 4px"><path d="M5 12h14M13 6l6 6-6 6" /></svg>
            </el-button>
          </header>

          <div v-if="course.problems.length" class="problem-head" aria-hidden="true">
            <span>序号</span>
            <span>题目</span>
            <span>难度</span>
            <span>我的状态</span>
            <span>尝试次数</span>
            <span>首次通过 / 最近提交</span>
            <span class="ph-right">操作</span>
          </div>

          <div class="problem-list">
            <article
              v-for="(problem, index) in course.problems"
              :key="problem.problemId"
              class="problem-row"
              :class="`row-${problem.status}`"
            >
              <span class="row-index">{{ String(index + 1).padStart(2, '0') }}</span>

              <div class="row-main">
                <router-link :to="`/problems/${problem.problemId}?course=${course.id}`" class="row-title">
                  {{ problem.title }}
                </router-link>
                <div class="row-tags">
                  <span v-for="tag in (problem.tags || []).slice(0, 2)" :key="tag" class="tag">{{ tag }}</span>
                </div>
              </div>

              <span class="difficulty" :class="`diff-${problem.difficulty ?? 0}`">
                <i class="diff-pip" aria-hidden="true" />{{ difficultyLabel(problem.difficulty) }}
              </span>

              <div class="row-status">
                <span class="status-badge" :class="`badge-${problem.status}`">
                  <svg v-if="problem.status === 'ac'" viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 13l4 4L19 7" /></svg>
                  <svg v-else-if="problem.status === 'attempted'" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" aria-hidden="true"><path d="M12 6v7M12 17.5h.01" /></svg>
                  <svg v-else viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><circle cx="12" cy="12" r="8" /></svg>
                  {{ statusLabel(problem.status) }}
                </span>
                <span v-if="problem.status === 'ac' && problem.onTime === false" class="late-tag">迟交</span>
              </div>

              <span class="row-attempts">
                <template v-if="problem.attempts > 0"><b>{{ problem.attempts }}</b><small>次</small></template>
                <span v-else class="muted-dash">—</span>
              </span>

              <div class="row-detail">
                <template v-if="problem.status === 'ac'">
                  <span class="rd-label">首次通过</span>
                  <span class="rd-time mono">{{ formatDateTime(problem.firstAcAt).slice(0, 16) }}</span>
                </template>
                <template v-else-if="problem.status === 'attempted'">
                  <span class="rd-label">最后提交</span>
                  <span class="rd-time">{{ relativeTime(problem.lastAt) }}</span>
                </template>
                <template v-else>
                  <span class="rd-none">尚未提交</span>
                </template>
              </div>

              <router-link :to="`/problems/${problem.problemId}?course=${course.id}`" class="row-action" :class="`act-${problem.status}`">
                {{ actionLabel(problem.status) }}
              </router-link>
            </article>
          </div>

          <div v-if="!course.problems.length" class="empty-problems">
            <div class="empty-problems-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5h7a2 2 0 0 1 2 2v13a2 2 0 0 0-2-2H4V5z" /><path d="M20 5h-5a2 2 0 0 0-2 2v13a2 2 0 0 1 2-2h5V5z" /></svg>
            </div>
            <p>教师还没有为这次作业添加题目，稍后再来看看。</p>
          </div>
        </section>

        <footer class="course-foot">
          <p>
            <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M12 11v5M12 8h.01" /></svg>
            作业进度只统计加入班级后的提交；退出后重新加入会从新的加入时间重新计算。
          </p>
          <button type="button" class="leave-btn" @click="onLeave">退出班级</button>
        </footer>
      </template>

      <div v-else-if="loadError" class="error-panel">
        <div class="error-mark" aria-hidden="true">
          <svg viewBox="0 0 40 40" width="32" height="32" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
            <circle cx="20" cy="20" r="14" /><path d="M20 12v9M20 26h.01" />
          </svg>
        </div>
        <h2>{{ forbidden ? '你还不是这个班级的成员' : '作业打不开' }}</h2>
        <p>
          {{
            forbidden
              ? '请向任课教师索取邀请码，加入后即可查看作业题目与进度。'
              : loadError
          }}
        </p>
        <form v-if="forbidden" class="error-join" @submit.prevent="onJoin">
          <el-input v-model="joinCode" placeholder="输入班级邀请码" maxlength="12" @input="normalizeCode" />
          <el-button type="primary" native-type="submit" :loading="joining">加入班级</el-button>
        </form>
        <router-link to="/courses" class="error-back">返回班级作业</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCourseDetail, joinCourse, leaveCourse, type CourseDetail, type CourseProblemStatus } from '@/api/course'
import { DIFFICULTY_MAP } from '@/utils/status'
import { formatDateTime, parseServerTime, relativeTime } from '@/utils/datetime'

const route = useRoute()
const router = useRouter()
const course = ref<CourseDetail | null>(null)
const loading = ref(false)
const loadError = ref('')
const forbidden = ref(false)
const joining = ref(false)
const joinCode = ref('')
const nowTick = ref(Date.now())

let clock: number | undefined
onMounted(() => {
  clock = window.setInterval(() => { nowTick.value = Date.now() }, 30_000)
  load()
})
onBeforeUnmount(() => window.clearInterval(clock))
// 同一组件被复用到另一门课程时（浏览器前进/后退或直接改 URL），要重新取详情
watch(() => route.params.id, () => load())

const progressPercent = computed(() => {
  const c = course.value
  if (!c || !c.problemCount) return 0
  return Math.min(100, Math.round((c.solvedCount * 100) / c.problemCount))
})

const progressNote = computed(() => {
  const c = course.value
  if (!c || !c.problemCount) return '等待教师添加题目'
  if (c.solvedCount >= c.problemCount) {
    return c.deadline && c.onTimeSolvedCount < c.problemCount
      ? '题目已全部完成，但有迟交题目'
      : '全部完成，可以回顾错题或帮助同学'
  }
  return `还剩 ${c.problemCount - c.solvedCount} 题，继续保持`
})

const deadlineState = computed(() => {
  const c = course.value
  const d = parseServerTime(c?.deadline)
  if (!d) {
    return { key: 'open', label: '长期开放', value: '不限时', hint: '按自己的节奏完成作业题目' }
  }
  const diff = d.getTime() - nowTick.value
  if (diff <= 0) {
    return {
      key: 'ended',
      label: '已截止',
      value: formatDateTime(c?.deadline),
      hint: '迟交仍可提交，但不计入「按时完成」',
    }
  }
  const hours = Math.floor(diff / 3_600_000)
  const days = Math.floor(hours / 24)
  const minutes = Math.max(1, Math.floor(diff / 60_000))
  const remain = days >= 1 ? `${days} 天 ${hours % 24} 小时` : hours >= 1 ? `${hours} 小时` : `${minutes} 分钟`
  return {
    key: hours <= 24 ? 'urgent' : 'running',
    label: hours <= 24 ? '即将截止' : '进行中',
    value: formatDateTime(c?.deadline),
    hint: `剩余 ${remain}`,
  }
})

const nextProblem = computed(() =>
  course.value?.problems.find((p) => p.status !== 'ac') ?? null,
)
const nextLabel = computed(() => {
  const c = course.value
  if (!c?.problems.length) return '暂无题目'
  if (!nextProblem.value) return '全部完成 · 回顾第一题'
  const index = c.problems.findIndex((p) => p.problemId === nextProblem.value?.problemId)
  return index === 0 ? '开始第 1 题' : `继续第 ${index + 1} 题`
})

function difficultyLabel(value?: number | null) {
  if (value == null) return '未分级'
  return DIFFICULTY_MAP[value]?.label ?? '未分级'
}

function statusLabel(status: CourseProblemStatus) {
  return status === 'ac' ? '已通过' : status === 'attempted' ? '尝试过' : '未开始'
}

function actionLabel(status: CourseProblemStatus) {
  return status === 'ac' ? '再做一次' : status === 'attempted' ? '继续尝试' : '开始做题'
}

function goNext() {
  const c = course.value
  if (!c?.problems.length) return
  const target = nextProblem.value ?? c.problems[0]
  router.push(`/problems/${target.problemId}?course=${c.id}`)
}

function normalizeCode(value: string) {
  joinCode.value = value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 12)
}

async function load() {
  loading.value = true
  loadError.value = ''
  forbidden.value = false
  try {
    course.value = await getCourseDetail(String(route.params.id))
  } catch (error) {
    course.value = null
    const message = error instanceof Error ? error.message : '作业加载失败'
    loadError.value = message
    forbidden.value = message.includes('无权限')
  } finally {
    loading.value = false
  }
}

async function onJoin() {
  if (joinCode.value.trim().length < 4) {
    ElMessage.warning('请输入完整邀请码')
    return
  }
  joining.value = true
  try {
    await joinCourse(joinCode.value.trim())
    ElMessage.success('加入成功')
    joinCode.value = ''
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    joining.value = false
  }
}

async function onLeave() {
  try {
    await ElMessageBox.confirm(
      '退出后，这个班级将不再出现在「班级作业」；重新加入会从新的加入时间重新计算进度。',
      '退出班级',
      { type: 'warning', confirmButtonText: '确认退出', cancelButtonText: '再想想' },
    )
  } catch {
    return
  }
  try {
    await leaveCourse(String(route.params.id))
    ElMessage.success('已退出班级')
    router.push('/courses')
  } catch {
    // 拦截器已提示
  }
}
</script>

<style scoped>
.course-detail-page {
  max-width: 1140px;
  margin: 0 auto;
  padding: 28px 32px 72px;
}
.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 14px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--oj-text-sub);
  transition: color var(--oj-duration) var(--oj-ease);
}
.back-link:hover {
  color: var(--oj-primary);
}
.detail-shell {
  min-height: 420px;
}

/* ---------- 课程头卡 ---------- */
.course-head {
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 28px;
  padding: 26px 28px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.head-main {
  flex: 1;
  min-width: 0;
}
.head-kicker {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.course-badge {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: var(--oj-radius-pill);
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
}
.course-no {
  font-size: 12px;
  color: var(--oj-text-weak);
  font-variant-numeric: tabular-nums;
}
.course-title {
  margin: 0;
  font-size: 28px;
  font-weight: 720;
  letter-spacing: -0.03em;
  line-height: 1.28;
  color: var(--oj-text);
}
.course-desc {
  max-width: 680px;
  margin: 10px 0 0;
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--oj-text-sub);
}
.head-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 22px;
  margin-top: 18px;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.meta-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.meta-chip svg {
  color: var(--oj-text-weak);
  flex-shrink: 0;
}

/* 截止时间卡片 */
.deadline-card {
  width: 256px;
  flex-shrink: 0;
  padding: 18px 20px;
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius-md);
  background: var(--oj-gray-50);
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.deadline-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.deadline-label {
  margin: 0;
  font-size: 12.5px;
  font-weight: 650;
}
.deadline-value {
  margin: 10px 0 0;
  font-family: var(--oj-font-mono);
  font-size: 15px;
  font-weight: 650;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
  word-break: break-all;
}
.deadline-hint {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--oj-text-sub);
}
.deadline-card.deadline-running {
  background: var(--oj-primary-softer);
  border-color: var(--oj-info-border);
  color: var(--oj-primary);
}
.deadline-card.deadline-running .deadline-value {
  color: var(--oj-primary-deep);
}
.deadline-card.deadline-urgent {
  background: var(--oj-warning-soft);
  border-color: var(--oj-warning-border);
  color: var(--oj-warning);
}
.deadline-card.deadline-urgent .deadline-value {
  color: #b45309;
}
.deadline-card.deadline-ended {
  background: var(--oj-warning-soft);
  border-color: var(--oj-warning-border);
  color: var(--oj-warning);
}
.deadline-card.deadline-ended .deadline-value {
  color: #92400e;
}
.deadline-card.deadline-open {
  background: var(--oj-success-soft);
  border-color: #c4eedc;
  color: var(--oj-success);
}

.deadline-banner {
  margin-top: 14px;
  border: 1px solid var(--oj-warning-border);
  border-radius: var(--oj-radius-md);
  background: var(--oj-warning-soft);
}
.deadline-banner :deep(.el-alert__title) {
  font-size: 13px;
  font-weight: 600;
  color: #92400e;
}

/* ---------- 进度概览条 ---------- */
.progress-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  margin-top: 16px;
  padding: 22px 26px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.progress-main {
  flex: 1;
  min-width: 220px;
  max-width: 400px;
}
.progress-caption {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}
.pc-title {
  font-size: 13.5px;
  font-weight: 650;
  color: var(--oj-text);
}
.pc-pct {
  font-size: 18px;
  font-weight: 700;
  color: var(--oj-primary);
  font-variant-numeric: tabular-nums;
}
.pc-pct.done {
  color: var(--oj-success);
}
.progress-track {
  overflow: hidden;
  height: 8px;
  margin-top: 12px;
  border-radius: 99px;
  background: var(--oj-gray-100);
}
.progress-track span {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: var(--oj-primary);
  transition: width 0.3s var(--oj-ease);
}
.progress-track span.complete {
  background: var(--oj-success);
}
.progress-note {
  margin: 10px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.progress-stats {
  display: flex;
  align-items: stretch;
  margin: 0;
  padding: 0;
  flex-shrink: 0;
}
.progress-stats > div {
  min-width: 96px;
  padding: 2px 22px;
  border-left: 1px solid var(--oj-border);
  text-align: left;
}
.progress-stats > div:last-child {
  padding-right: 0;
}
.progress-stats dt {
  font-size: 12px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.progress-stats dd {
  margin: 7px 0 0;
  font-family: var(--oj-font-mono);
  font-size: 24px;
  line-height: 1.1;
  font-weight: 650;
  color: var(--oj-text);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.progress-stats dd.stat-on-time {
  color: var(--oj-success);
}
.progress-stats dd small {
  margin-left: 3px;
  font-family: var(--oj-font-sans);
  font-size: 12px;
  font-weight: 500;
  color: var(--oj-text-weak);
}
.progress-stats dd.small {
  font-size: 13px;
  line-height: 28px;
  font-weight: 600;
  color: var(--oj-gray-700);
}

/* ---------- 题目面板 ---------- */
.problem-panel {
  margin-top: 20px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 20px 24px 18px;
}
.panel-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.panel-head h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 680;
  letter-spacing: -0.01em;
  color: var(--oj-text);
}
.count-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 22px;
  height: 22px;
  padding: 0 7px;
  border-radius: var(--oj-radius-pill);
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 650;
}
.panel-sub {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.next-btn {
  height: 36px;
  padding: 0 18px;
  border-radius: var(--oj-radius-md);
  flex-shrink: 0;
  font-size: 13px;
}

.problem-head,
.problem-row {
  display: grid;
  grid-template-columns: 38px minmax(0, 1fr) 74px 152px 76px 166px 106px;
  gap: 14px;
  align-items: center;
}
.problem-head {
  padding: 10px 24px;
  border-top: 1px solid var(--oj-border);
  border-bottom: 1px solid var(--oj-border);
  background: #f8fafc;
  font-size: 12px;
  font-weight: 600;
  font-family: var(--oj-font-sans);
  color: var(--oj-text-sub);
}
.ph-right {
  text-align: right;
}
.problem-list {
  display: flex;
  flex-direction: column;
}
.problem-row {
  padding: 16px 24px;
  border-bottom: 1px solid var(--oj-gray-100);
  transition: background var(--oj-duration) var(--oj-ease);
}
.problem-row:last-child {
  border-bottom: 0;
}
.problem-row:hover {
  background: var(--oj-primary-softer);
}
.row-index {
  font-family: var(--oj-font-mono);
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-text-weak);
  font-variant-numeric: tabular-nums;
}
.row-main {
  min-width: 0;
}
.row-title {
  display: block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  font-weight: 600;
  color: var(--oj-text);
  transition: color var(--oj-duration) var(--oj-ease);
}
.row-title:hover,
.problem-row:hover .row-title {
  color: var(--oj-primary);
}
.row-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
}
.row-tags:empty {
  display: none;
}
.tag {
  padding: 1px 7px;
  border-radius: var(--oj-radius-sm);
  background: var(--oj-gray-100);
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--oj-text-sub);
}

.difficulty {
  display: inline-flex;
  align-items: center;
  font-size: 12.5px;
  font-weight: 600;
  white-space: nowrap;
}
.diff-pip {
  width: 6px;
  height: 6px;
  margin-right: 6px;
  border-radius: 50%;
  background: currentColor;
  flex-shrink: 0;
}
.diff-0 { color: var(--oj-text-sub); }
.diff-1 { color: var(--oj-success); }
.diff-2 { color: var(--oj-warning); }
.diff-3 { color: var(--oj-danger); }

.row-status {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}
.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 9px;
  border-radius: var(--oj-radius-pill);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
  white-space: nowrap;
}
.status-badge svg {
  flex-shrink: 0;
}
.badge-ac {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.badge-attempted {
  background: var(--oj-warning-soft);
  color: var(--oj-warning);
}
.badge-none {
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
}
.late-tag {
  padding: 1px 6px;
  border-radius: var(--oj-radius-sm);
  font-size: 11px;
  font-weight: 600;
  line-height: 1.6;
  color: var(--oj-danger);
  background: var(--oj-danger-soft);
  white-space: nowrap;
}

.row-attempts {
  font-size: 12px;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
}
.row-attempts b {
  font-family: var(--oj-font-mono);
  font-size: 14px;
  font-weight: 650;
  color: var(--oj-text);
}
.row-attempts small {
  margin-left: 3px;
  font-size: 11.5px;
  color: var(--oj-text-weak);
}
.muted-dash {
  color: var(--oj-text-weak);
}

.row-detail {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}
.rd-label {
  font-size: 11px;
  color: var(--oj-text-weak);
}
.rd-time {
  font-size: 12px;
  color: var(--oj-gray-700);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.rd-none {
  font-size: 12px;
  color: var(--oj-text-weak);
}

.row-action {
  justify-self: end;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 86px;
  height: 32px;
  padding: 0 12px;
  border-radius: var(--oj-radius-md);
  font-size: 12.5px;
  font-weight: 600;
  white-space: nowrap;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.row-action:hover {
  background: var(--oj-primary);
  color: #fff;
}
.row-action.act-ac {
  background: var(--oj-gray-100);
  color: var(--oj-gray-700);
}
.row-action.act-ac:hover {
  background: var(--oj-primary);
  color: #fff;
}

.empty-problems {
  padding: 44px 24px 36px;
  text-align: center;
  border-top: 1px solid var(--oj-border);
}
.empty-problems-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
}
.empty-problems p {
  margin: 12px 0 0;
  font-size: 13px;
  color: var(--oj-text-sub);
}

/* ---------- 底部说明 ---------- */
.course-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 16px;
  padding: 0 2px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--oj-text-weak);
}
.course-foot p {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
}
.course-foot svg {
  flex-shrink: 0;
}
.leave-btn {
  flex-shrink: 0;
  padding: 5px 12px;
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius-md);
  background: var(--oj-card);
  font-family: inherit;
  font-size: 12px;
  font-weight: 550;
  color: var(--oj-text-sub);
  cursor: pointer;
  transition: all var(--oj-duration) var(--oj-ease);
}
.leave-btn:hover {
  border-color: var(--oj-danger-border);
  background: var(--oj-danger-soft);
  color: var(--oj-danger);
}

/* ---------- 错误/未加入面板 ---------- */
.error-panel {
  padding: 64px 28px 52px;
  text-align: center;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.error-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 18px;
  background: var(--oj-warning-soft);
  color: var(--oj-warning);
}
.error-panel h2 {
  margin: 16px 0 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--oj-text);
}
.error-panel p {
  max-width: 420px;
  margin: 10px auto 0;
  font-size: 13px;
  line-height: 1.8;
  color: var(--oj-text-sub);
}
.error-join {
  display: flex;
  justify-content: center;
  gap: 10px;
  max-width: 380px;
  margin: 22px auto 0;
}
.error-back {
  display: inline-block;
  margin-top: 20px;
  font-size: 13px;
  font-weight: 600;
  color: var(--oj-primary);
}

@media (max-width: 1080px) {
  .progress-strip {
    flex-direction: column;
    align-items: stretch;
    gap: 22px;
  }
  .progress-main {
    max-width: none;
  }
  .progress-stats {
    justify-content: space-between;
  }
  .progress-stats > div {
    flex: 1;
    min-width: 0;
    padding: 0 16px;
  }
  .progress-stats > div:first-child {
    border-left: 0;
    padding-left: 0;
  }
  .problem-head {
    display: none;
  }
  .problem-row {
    grid-template-columns: 32px minmax(0, 1fr) auto auto;
    gap: 10px 16px;
    padding: 16px 20px;
  }
  .row-index {
    grid-column: 1;
    grid-row: 1;
    align-self: start;
    padding-top: 2px;
  }
  .row-main {
    grid-column: 2;
    grid-row: 1;
  }
  .difficulty {
    grid-column: 3;
    grid-row: 1;
    align-self: start;
    padding-top: 2px;
  }
  .row-status {
    grid-column: 4;
    grid-row: 1;
    justify-content: flex-end;
  }
  .row-attempts {
    grid-column: 2;
    grid-row: 2;
  }
  .row-detail {
    grid-column: 3;
    grid-row: 2;
  }
  .row-action {
    grid-column: 4;
    grid-row: 2;
  }
}

@media (max-width: 768px) {
  .course-detail-page {
    padding: 20px 16px 48px;
  }
  .course-head {
    flex-direction: column;
    gap: 20px;
    padding: 22px 20px;
  }
  .course-title {
    font-size: 23px;
  }
  .course-desc {
    font-size: 13px;
  }
  .head-meta {
    flex-direction: column;
    gap: 8px;
  }
  .deadline-card {
    width: 100%;
  }
  .deadline-value {
    font-size: 15px;
  }
  .progress-strip {
    padding: 20px;
    gap: 20px;
  }
  .progress-stats {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px 0;
  }
  .progress-stats > div {
    padding: 0 12px;
  }
  .progress-stats > div:nth-child(odd) {
    border-left: 0;
    padding-left: 0;
  }
  .progress-stats dd {
    font-size: 21px;
  }
  .panel-head {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
    padding: 18px 18px 16px;
  }
  .next-btn {
    width: 100%;
    margin-left: 0;
  }
  .problem-row {
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 10px 12px;
    padding: 16px;
  }
  .row-index {
    display: none;
  }
  .row-main {
    grid-column: 1;
    grid-row: 1;
  }
  .row-status {
    grid-column: 2;
    grid-row: 1;
    flex-direction: column;
    align-items: flex-end;
    gap: 4px;
  }
  .difficulty {
    grid-column: 1;
    grid-row: 2;
    align-self: center;
    padding-top: 0;
  }
  .row-attempts {
    grid-column: 1;
    grid-row: 3;
  }
  .row-detail {
    grid-column: 2;
    grid-row: 3;
    align-items: flex-end;
    align-self: center;
  }
  .row-action {
    grid-column: 2;
    grid-row: 2;
    align-self: center;
  }
  .course-foot {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }
  .course-foot p {
    align-items: flex-start;
  }
  .error-join {
    flex-direction: column;
  }
}
</style>
