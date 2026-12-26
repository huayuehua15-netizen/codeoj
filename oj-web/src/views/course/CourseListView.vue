<template>
  <div class="course-page">
    <header class="page-head course-head">
      <div>
        <h1 class="page-head-title">班级作业</h1>
        <p class="page-head-sub">
          教师发作业后会生成邀请码。加入后按截止时间查看题目与完成情况。
        </p>
      </div>
      <dl v-if="courses.length" class="course-summary" aria-label="班级概览">
        <div class="cs-item">
          <dt><span class="cs-dot dot-running" aria-hidden="true" />进行中</dt>
          <dd>{{ courses.filter((c) => deadlineInfo(c.deadline).key === 'running').length }}</dd>
        </div>
        <div class="cs-item">
          <dt><span class="cs-dot dot-open" aria-hidden="true" />长期开放</dt>
          <dd>{{ courses.filter((c) => deadlineInfo(c.deadline).key === 'open').length }}</dd>
        </div>
        <div class="cs-item">
          <dt><span class="cs-dot dot-ended" aria-hidden="true" />已截止</dt>
          <dd>{{ courses.filter((c) => deadlineInfo(c.deadline).key === 'ended').length }}</dd>
        </div>
      </dl>
    </header>

    <section class="join-panel" aria-labelledby="join-title">
      <div class="join-left">
        <div class="join-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M22 10L12 5 2 10l10 5 10-5z" /><path d="M6 12.5V17c0 1.7 2.7 3 6 3s6-1.3 6-3v-4.5" /><path d="M22 10v6" />
          </svg>
        </div>
        <div class="join-copy">
          <h2 id="join-title">用邀请码加入班级</h2>
          <p>向任课教师索取 4–12 位邀请码。加入后即可看到题目、截止时间与个人进度。</p>
        </div>
      </div>
      <form class="join-form" @submit.prevent="onJoin">
        <label class="sr-only" for="join-code">班级邀请码</label>
        <el-input
          id="join-code"
          v-model="joinCode"
          class="join-input"
          placeholder="例如 ABCD2345"
          maxlength="12"
          clearable
          @input="normalizeJoinCode"
        >
          <template #prefix>
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M4 7h16v13H4z" /><path d="M8 7V5a4 4 0 0 1 8 0v2" /><path d="M9 13h6" />
            </svg>
          </template>
        </el-input>
        <el-button type="primary" native-type="submit" :loading="joining" :disabled="!joinCode.trim()">
          加入班级
        </el-button>
      </form>
    </section>

    <section class="course-section" aria-labelledby="my-courses-title">
      <div class="section-head">
        <div class="section-head-left">
          <h2 id="my-courses-title">我的班级</h2>
          <span class="count-pill">{{ courses.length }}</span>
        </div>
        <p class="section-meta">按状态与截止时间排序</p>
      </div>

      <div v-loading="loading" class="course-grid">
        <article
          v-for="course in courses"
          :key="course.id"
          class="course-card"
          :class="{ 'is-ended': deadlineInfo(course.deadline).key === 'ended' }"
        >
          <div class="card-top">
            <span class="course-status" :class="`status-${deadlineInfo(course.deadline).key}`">
              <span class="status-dot" aria-hidden="true" />
              {{ deadlineInfo(course.deadline).label }}
            </span>
            <span class="course-id mono">#{{ String(course.id).padStart(3, '0') }}</span>
          </div>

          <h3 class="course-title">
            <router-link :to="`/courses/${course.id}`">{{ course.name }}</router-link>
          </h3>
          <p class="course-desc">{{ course.description || '暂无作业说明' }}</p>

          <div class="course-meta">
            <span class="meta-item">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="8" r="4" /><path d="M4 21v-1a7 7 0 0 1 14 0v1" /></svg>
              {{ course.teacherName || '未署名' }}
            </span>
            <span class="meta-item">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 5h7a2 2 0 0 1 2 2v13a2 2 0 0 0-2-2H4V5z" /><path d="M20 5h-5a2 2 0 0 0-2 2v13a2 2 0 0 1 2-2h5V5z" /></svg>
              共 {{ course.problemCount }} 题
            </span>
          </div>

          <div class="progress-box">
            <div class="progress-caption">
              <span class="pc-label">我的进度</span>
              <span class="pc-count">
                <b>{{ course.solvedCount }}</b>
                <span class="pc-sep">/ {{ course.problemCount }}</span>
              </span>
              <span class="pc-pct mono" :class="{ done: percentOf(course) === 100 }">{{ percentOf(course) }}%</span>
            </div>
            <div class="progress-track" role="progressbar" :aria-valuenow="percentOf(course)" aria-valuemin="0" aria-valuemax="100">
              <span :style="{ width: percentOf(course) + '%' }" :class="{ complete: percentOf(course) === 100 }" />
            </div>
          </div>

          <div class="card-foot">
            <span class="deadline-text" :class="{ ended: deadlineInfo(course.deadline).key === 'ended' }">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
              {{ deadlineInfo(course.deadline).text }}
            </span>
            <router-link :to="`/courses/${course.id}`" class="card-link">
              {{ course.problemCount && course.solvedCount >= course.problemCount ? '回顾作业' : '进入作业' }}
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg>
            </router-link>
          </div>
        </article>
      </div>

      <div v-if="!loading && !courses.length" class="empty-state">
        <div class="empty-mark" aria-hidden="true">
          <svg viewBox="0 0 48 48" width="36" height="36" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 10h22a4 4 0 0 1 4 4v24H13a4 4 0 0 1-4-4V10Z" />
            <path d="M9 34a4 4 0 0 1 4-4h22" /><path d="M16 18h12M16 24h8" />
          </svg>
        </div>
        <h3>还没有加入任何班级</h3>
        <p>向老师要到邀请码后，在上面输入即可看到作业与进度。没有班级也可以先去题库自由练习。</p>
        <router-link to="/problems" class="empty-link">
          去题库练习
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6" /></svg>
        </router-link>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { joinCourse, listMyCourses, type StudentCourse } from '@/api/course'
import { formatDateTime, parseServerTime } from '@/utils/datetime'

const router = useRouter()
const courses = ref<StudentCourse[]>([])
const loading = ref(false)
const joining = ref(false)
const joinCode = ref('')
const nowTick = ref(Date.now())
let clock: number | undefined

type DeadlineState = { key: 'running' | 'ended' | 'open'; label: string; text: string }

function deadlineInfo(value?: string | null): DeadlineState {
  const d = parseServerTime(value)
  if (!d) return { key: 'open', label: '长期开放', text: '不设截止时间' }
  const diff = d.getTime() - nowTick.value
  if (diff <= 0) {
    return { key: 'ended', label: '已截止', text: `${formatDateTime(value)} 截止` }
  }
  const days = Math.ceil(diff / 86_400_000)
  return {
    key: 'running',
    label: '进行中',
    text: days <= 1 ? `${formatDateTime(value)} 截止` : `剩余 ${days} 天 · ${formatDateTime(value)}`,
  }
}

function percentOf(course: StudentCourse) {
  if (!course.problemCount) return 0
  return Math.min(100, Math.round((course.solvedCount * 100) / course.problemCount))
}

function normalizeJoinCode(value: string) {
  joinCode.value = value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 12)
}

async function load() {
  loading.value = true
  try {
    courses.value = await listMyCourses()
  } catch {
    courses.value = []
  } finally {
    loading.value = false
  }
}

async function onJoin() {
  const code = joinCode.value.trim()
  if (code.length < 4) {
    ElMessage.warning('请输入教师提供的邀请码')
    return
  }
  joining.value = true
  try {
    const course = await joinCourse(code)
    joinCode.value = ''
    ElMessage.success(`已加入《${course.name}》`)
    await load()
    router.push(`/courses/${course.id}`)
  } catch {
    // 拦截器已提示具体错误（邀请码无效等），保留输入方便修改
  } finally {
    joining.value = false
  }
}

onMounted(() => {
  load()
  // 停留页面时跨过截止时间，状态与剩余天数需要自动更新
  clock = window.setInterval(() => { nowTick.value = Date.now() }, 30_000)
})
onBeforeUnmount(() => window.clearInterval(clock))
</script>

<style scoped>
.course-page {
  max-width: 1140px;
  margin: 0 auto;
  padding: 36px 32px 72px;
}

.course-head {
  border-bottom: 0;
  padding-bottom: 0;
  margin-bottom: 20px;
  align-items: center;
}
.course-summary {
  display: flex;
  align-items: stretch;
  margin: 0;
  padding: 10px 6px;
  flex-shrink: 0;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.cs-item {
  min-width: 104px;
  padding: 2px 20px;
}
.cs-item + .cs-item {
  border-left: 1px solid var(--oj-border);
}
.cs-item dt {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.cs-item dd {
  margin: 6px 0 0;
  font-family: var(--oj-font-mono);
  font-size: 24px;
  font-weight: 650;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
  color: var(--oj-text);
}
.cs-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.dot-running { background: var(--oj-primary); }
.dot-open { background: var(--oj-success); }
.dot-ended { background: var(--oj-gray-300); }

/* 加入班级：干净的卡片式登记工具条 */
.join-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 22px 24px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.join-left {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 0;
}
.join-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  flex-shrink: 0;
}
.join-copy h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 680;
  letter-spacing: -0.01em;
  color: var(--oj-text);
}
.join-copy p {
  max-width: 520px;
  margin: 5px 0 0;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--oj-text-sub);
}
.join-form {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.join-input {
  width: 224px;
}
.join-input :deep(.el-input__wrapper) {
  min-height: 38px;
  border-radius: var(--oj-radius-md);
  box-shadow: 0 0 0 1px var(--oj-border) inset;
}
.join-input :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--oj-primary) inset, var(--oj-ring-primary);
}
.join-input :deep(.el-input__inner) {
  font-family: var(--oj-font-mono);
  font-size: 13px;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}
.join-form :deep(.el-button) {
  height: 38px;
  padding: 0 20px;
  border-radius: var(--oj-radius-md);
  font-size: 13px;
}

.course-section {
  margin-top: 30px;
}
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}
.section-head-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.section-head h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: -0.015em;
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
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 650;
}
.section-meta {
  margin: 0;
  font-size: 12px;
  color: var(--oj-text-weak);
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
  margin-top: 14px;
  min-height: 120px;
}

.course-card {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 22px 24px 0;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
  transition: transform var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease),
    border-color var(--oj-duration) var(--oj-ease);
}
.course-card:hover {
  transform: translateY(-2px);
  border-color: #c7d4ff;
  box-shadow: var(--oj-shadow);
}
.course-card.is-ended {
  background: #fcfcfd;
}
.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.course-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border-radius: var(--oj-radius-pill);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
}
.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.status-running {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.status-ended {
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
}
.status-open {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.course-id {
  font-size: 11.5px;
  color: var(--oj-text-weak);
  font-variant-numeric: tabular-nums;
}

.course-title {
  margin: 14px 0 0;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: -0.015em;
  line-height: 1.45;
}
.course-title a {
  color: var(--oj-text);
  transition: color var(--oj-duration) var(--oj-ease);
}
.course-title a:hover {
  color: var(--oj-primary);
}
.course-desc {
  display: -webkit-box;
  overflow: hidden;
  margin: 7px 0 0;
  min-height: 42px;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}
.course-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  margin-top: 14px;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.meta-item svg {
  color: var(--oj-text-weak);
  flex-shrink: 0;
}

.progress-box {
  margin: 18px 0 16px;
  padding: 14px 16px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-gray-50);
  border: 1px solid var(--oj-gray-100);
}
.course-card.is-ended .progress-box {
  background: var(--oj-gray-50);
}
.progress-caption {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.pc-label {
  font-size: 12.5px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.pc-count {
  margin-left: auto;
  font-family: var(--oj-font-mono);
  font-variant-numeric: tabular-nums;
}
.pc-count b {
  font-size: 21px;
  font-weight: 700;
  color: var(--oj-text);
  letter-spacing: -0.02em;
}
.pc-sep {
  font-size: 13px;
  color: var(--oj-text-weak);
}
.pc-pct {
  min-width: 40px;
  text-align: right;
  font-size: 12px;
  font-weight: 650;
  color: var(--oj-primary);
  font-variant-numeric: tabular-nums;
}
.pc-pct.done {
  color: var(--oj-success);
}
.progress-track {
  overflow: hidden;
  height: 6px;
  margin-top: 10px;
  border-radius: 99px;
  background: var(--oj-gray-200);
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

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: auto;
  padding: 13px 0 16px;
  border-top: 1px solid var(--oj-gray-100);
}
.deadline-text {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
  font-size: 11.5px;
  line-height: 1.5;
  color: var(--oj-text-sub);
  font-variant-numeric: tabular-nums;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.deadline-text svg {
  flex-shrink: 0;
  color: var(--oj-text-weak);
}
.deadline-text.ended {
  color: var(--oj-text-weak);
}
.card-link {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  flex-shrink: 0;
  height: 30px;
  padding: 0 11px;
  border-radius: var(--oj-radius-sm);
  background: var(--oj-primary-soft);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-primary);
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.card-link:hover {
  background: var(--oj-primary);
  color: #fff;
}

.empty-state {
  margin-top: 14px;
  padding: 48px 24px 40px;
  text-align: center;
  background: var(--oj-card);
  border: 1px dashed var(--oj-border-strong);
  border-radius: var(--oj-radius);
}
.empty-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 18px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.empty-state h3 {
  margin: 16px 0 0;
  font-size: 17px;
  font-weight: 700;
  color: var(--oj-text);
}
.empty-state p {
  max-width: 450px;
  margin: 8px auto 0;
  font-size: 13px;
  line-height: 1.8;
  color: var(--oj-text-sub);
}
.empty-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 18px;
  padding: 8px 18px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-primary);
  font-size: 13px;
  font-weight: 600;
  color: #fff;
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

@media (max-width: 860px) {
  .join-panel {
    flex-direction: column;
    align-items: stretch;
    gap: 18px;
    padding: 20px;
  }
  .join-form {
    width: 100%;
  }
  .join-input {
    flex: 1;
    width: auto;
    min-width: 0;
  }
  .course-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 640px) {
  .course-page {
    padding: 24px 16px 48px;
  }
  .page-head-title {
    font-size: 26px;
  }
  .course-summary {
    width: 100%;
  }
  .cs-item {
    flex: 1;
    min-width: 0;
    padding: 2px 12px;
  }
  .join-left {
    align-items: flex-start;
  }
  .join-icon {
    width: 40px;
    height: 40px;
    border-radius: 10px;
  }
  .join-form {
    flex-wrap: wrap;
  }
  .join-input {
    flex: 1 1 100%;
    width: 100%;
  }
  .join-form :deep(.el-button) {
    width: 100%;
  }
  .section-head {
    align-items: flex-end;
  }
  .course-card {
    padding: 18px 18px 0;
  }
  .progress-box {
    padding: 12px 13px;
  }
  .deadline-text {
    white-space: normal;
  }
}
</style>
