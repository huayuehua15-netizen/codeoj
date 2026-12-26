<template>
  <div class="colophon">
    <header class="about-hero">
      <div class="hero-copy">
        <h1 class="about-title">使用说明与关于</h1>
        <p class="about-sub">三分钟上手 CodeOJ：选题、提交、看懂判题状态，以及遇到问题时的排查方法。</p>
        <div class="hero-tags" aria-label="支持的编程语言">
          <span class="hero-tag-label">支持语言</span>
          <span v-for="lang in LANG_BADGES" :key="lang" class="lang-pill mono">{{ lang }}</span>
        </div>
      </div>
      <router-link to="/problems" class="hero-cta">
        开始刷题
        <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M5 12h14M13 6l6 6-6 6" />
        </svg>
      </router-link>
    </header>

    <div class="colophon-body">
      <aside class="toc-card" aria-label="页内目录">
        <p class="toc-caption">本页目录</p>
        <nav class="toc">
          <a
            v-for="item in TOC"
            :key="item.id"
            :href="`#${item.id}`"
            class="toc-link"
            :class="{ active: activeSection === item.id }"
            @click="activeSection = item.id"
          >
            <span class="toc-dot" aria-hidden="true" />
            {{ item.label }}
          </a>
        </nav>
        <div class="toc-help">
          <p class="toc-help-title">还没找到答案？</p>
          <p class="toc-help-desc">先看公告栏的维护通知，或联系课程助教。</p>
          <router-link to="/announcements" class="toc-help-link">查看平台公告 →</router-link>
        </div>
      </aside>

      <main class="chapters">
        <section id="guide" class="chapter" :class="{ current: activeSection === 'guide' }">
          <div class="chapter-head">
            <div class="chapter-heading">
              <span class="chapter-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" /><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
                </svg>
              </span>
              <h2>如何提交第一道题</h2>
            </div>
            <span class="chapter-meta">四步完成评测</span>
          </div>

          <div class="steps-grid">
            <div v-for="(s, i) in STEPS" :key="i" class="step-card">
              <span class="step-icon" aria-hidden="true">
                <svg v-if="i === 0" viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5M11 8v6M8 11h6" /></svg>
                <svg v-else-if="i === 1" viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><polyline points="8 6 3 12 8 18" /><polyline points="16 6 21 12 16 18" /><line x1="13.5" y1="4.5" x2="10.5" y2="19.5" /></svg>
                <svg v-else-if="i === 2" viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z" /></svg>
                <svg v-else viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 11l3 3L22 4" /><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11" /></svg>
              </span>
              <p class="step-title">{{ s.title }}</p>
              <p class="step-desc">{{ s.desc }}</p>
            </div>
          </div>

          <div class="flow-strip" aria-label="判题流转过程">
            <span class="flow-label">判题链路</span>
            <div class="flow-nodes">
              <span class="flow-node">提交入队</span>
              <span class="flow-arrow" aria-hidden="true">→</span>
              <span class="flow-node">沙箱编译运行</span>
              <span class="flow-arrow" aria-hidden="true">→</span>
              <span class="flow-node">比对测试点</span>
              <span class="flow-arrow" aria-hidden="true">→</span>
              <span class="flow-node flow-node-accent">实时推送结果</span>
            </div>
          </div>
        </section>

        <section id="status" class="chapter" :class="{ current: activeSection === 'status' }">
          <div class="chapter-head">
            <div class="chapter-heading">
              <span class="chapter-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="4" width="18" height="16" rx="2" /><path d="M3 10h18M9 4v16" />
                </svg>
              </span>
              <h2>判题状态对照表</h2>
            </div>
            <span class="chapter-meta">9 种判题状态 · 与判题机一致</span>
          </div>
          <div class="status-table-wrap">
            <div class="status-table">
              <div class="status-head" aria-hidden="true">
                <span>编码</span>
                <span>状态</span>
                <span>说明</span>
              </div>
              <div v-for="(s, code) in STATUS_MAP" :key="code" class="status-row">
                <span class="status-code mono">{{ code }}</span>
                <span>
                  <span class="status-pill" :style="{ color: statusColor(Number(code)), background: statusTint(Number(code)) }">{{ s.label }}</span>
                </span>
                <span class="status-desc">{{ STATUS_DESC[String(code)] }}</span>
              </div>
            </div>
          </div>
        </section>

        <section id="faq" class="chapter" :class="{ current: activeSection === 'faq' }">
          <div class="chapter-head">
            <div class="chapter-heading">
              <span class="chapter-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <circle cx="12" cy="12" r="9" /><path d="M9.5 9a2.5 2.5 0 0 1 5 .3c0 1.7-2.5 2-2.5 3.7M12 17h.01" />
                </svg>
              </span>
              <h2>常见问题</h2>
            </div>
          </div>
          <el-collapse v-model="openFaq" class="faq">
            <el-collapse-item v-for="(q, i) in FAQ" :key="i" :title="q.q" :name="i">
              <p class="faq-a">{{ q.a }}</p>
            </el-collapse-item>
          </el-collapse>
        </section>

        <section id="about" class="chapter" :class="{ current: activeSection === 'about' }">
          <div class="chapter-head">
            <div class="chapter-heading">
              <span class="chapter-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="3" width="7" height="7" rx="1.5" /><rect x="14" y="3" width="7" height="7" rx="1.5" /><rect x="3" y="14" width="7" height="7" rx="1.5" /><rect x="14" y="14" width="7" height="7" rx="1.5" />
                </svg>
              </span>
              <h2>关于 CodeOJ</h2>
            </div>
          </div>
          <p class="about-p">
            CodeOJ 是一个基于 Spring Boot 3 + Vue 3 + Docker 的在线代码评测与编程练习平台：
            判题服务消费消息队列、调度 Docker 沙箱完成真实编译与运行，业务侧提供题库、竞赛、
            统计与错题本等学习闭环。项目同时是一份毕业设计，设计文档见仓库 README。
          </p>

          <p class="stack-caption">技术栈</p>
          <div class="stack-grid">
            <div v-for="t in STACK" :key="t.name" class="stack-card">
              <span class="stack-dot" aria-hidden="true" />
              <div class="stack-body">
                <p class="stack-name">{{ t.name }}</p>
                <p class="stack-desc">{{ t.desc }}</p>
              </div>
            </div>
          </div>

          <div class="about-banner">
            <span class="banner-mark mono" aria-hidden="true">&gt;_</span>
            <div>
              <p class="banner-title">CodeOJ · 在线判题系统</p>
              <p class="banner-sub">用代码验证想法，让每一次提交都有清晰回响。</p>
            </div>
          </div>
        </section>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { STATUS_MAP, statusColor, statusTint } from '@/utils/status'

const TOC = [
  { id: 'guide', label: '如何提交第一道题' },
  { id: 'status', label: '判题状态对照' },
  { id: 'faq', label: '常见问题' },
  { id: 'about', label: '关于与致谢' },
]

const LANG_BADGES = ['C', 'C++', 'Java', 'Python3', 'JavaScript']
const activeSection = ref('guide')
const openFaq = ref<number[]>([0])

function syncSectionFromScroll() {
  const anchorY = 110
  let current = TOC[0].id
  for (const item of TOC) {
    const el = document.getElementById(item.id)
    if (el && el.getBoundingClientRect().top <= anchorY) current = item.id
  }
  activeSection.value = current
}

onMounted(() => {
  syncSectionFromScroll()
  window.addEventListener('scroll', syncSectionFromScroll, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', syncSectionFromScroll)
})

const STEPS = [
  { title: '在题库选题', desc: '按难度或标签筛选，点进题阅读题面与样例；题目支持 Markdown 与嵌入式交互示例。' },
  { title: '在线编写代码', desc: '编辑器带语法高亮与补全，切换语言会载入对应模板；JS 题目可在浏览器沙箱先自测。' },
  { title: '提交并等待判题', desc: '提交后进入队列，页面通过 WebSocket 实时推送「排队 → 判题中 → 出结果」。' },
  { title: '对照明细修改', desc: '判题结果给出用例级表格：每个测试点的状态、耗时、内存；点开错误信息定位问题。' },
]

/** 判题状态的一句话解释（与 CONTRACT §2 状态机口径一致） */
const STATUS_DESC: Record<string, string> = {
  0: '已入队，等待判题服务领取',
  1: '沙箱正在编译或执行用例',
  2: '全部测试点输出与期望一致',
  3: '程序跑完了，但输出和期望不一致',
  4: '超出题目时间限制，被沙箱终止',
  5: '超出题目内存限制，被沙箱终止',
  6: '运行时异常（数组越界、除零、栈溢出等）',
  7: '编译失败，见错误信息里的编译器输出',
  8: '判题系统异常（镜像缺失等），请联系管理员',
}

const FAQ = [
  { q: '为什么提交后一直「排队中」？', a: '判题服务（oj-judge）未启动或队列积压。判题服务每 20 秒向平台发一次心跳，可在管理端「队列监控」查看在线实例与积压量；若长时间无实例在线，请联系管理员。' },
  { q: '本地能跑，为什么判题是 WA？', a: '本地跑的是你自己的测试数据，判题用的是题目隐藏用例。先对照样例检查输出格式：行尾多余空格、末尾换行、大小写都可能导致不一致。' },
  { q: '同一份代码两次结果不一样？', a: '判题耗时/内存存在正常波动（沙箱冷启动、并发争抢）。以大多数用例的稳定表现为准；若差异巨大且可复现，请通过公告联系方式反馈。' },
  { q: '改密码后会话为什么失效？', a: '改密成功后当前令牌立即进入 Redis 黑名单，需要重新登录——这是防止旧令牌继续有效的安全设计。' },
]

const STACK = [
  { name: '后端框架', desc: 'JDK 17 · Spring Boot 3.2 · Spring Security (JWT) · MyBatis-Plus' },
  { name: '消息与缓存', desc: 'RabbitMQ 判题队列（手动 ACK + 死信恢复）· Redis 排行榜 / 限流 / 幂等' },
  { name: '判题沙箱', desc: 'docker-java 调度一次性容器，五语言独立镜像，双超时 + 16MB 输出截断' },
  { name: '前端工程', desc: 'Vue 3 · Vite · TypeScript · Pinia · Element Plus · Monaco Editor · ECharts' },
  { name: '数据存储', desc: 'MySQL 8（utf8mb4 / InnoDB）· Redis 7 持久化缓存' },
]
</script>

<style scoped>
.colophon {
  max-width: 1180px;
  margin: 0 auto;
  padding: 36px 32px 76px;
  scroll-behavior: smooth;
}

/* ---------- 页头 ---------- */
.about-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 30px;
  margin-bottom: 24px;
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  background: var(--oj-card);
  box-shadow: var(--oj-shadow-sm);
}
.hero-copy {
  min-width: 0;
}
.about-title {
  margin: 0;
  font-family: var(--oj-font-sans);
  font-size: 29px;
  font-weight: 720;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: var(--oj-text);
}
.about-sub {
  margin: 8px 0 0;
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--oj-text-sub);
}
.hero-tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 16px;
}
.hero-tag-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
  margin-right: 3px;
}
.lang-pill {
  display: inline-flex;
  align-items: center;
  height: 25px;
  padding: 0 10px;
  border-radius: 7px;
  background: var(--oj-primary-softer);
  border: 1px solid #dfe6ff;
  font-family: var(--oj-font-sans);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-primary-deep);
}
.hero-cta {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 38px;
  padding: 0 18px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-primary);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  white-space: nowrap;
  flex-shrink: 0;
  box-shadow: 0 4px 14px -4px rgba(40, 85, 255, 0.45);
  transition: background var(--oj-duration) var(--oj-ease), transform var(--oj-duration) var(--oj-ease);
}
.hero-cta:hover {
  background: var(--oj-primary-hover);
  transform: translateY(-1px);
}

/* ---------- 双栏：目录 + 说明书章节 ---------- */
.colophon-body {
  display: grid;
  grid-template-columns: 212px minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.toc-card {
  position: sticky;
  top: 84px;
  padding: 16px 12px 14px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.toc-caption {
  margin: 0 10px 10px;
  font-size: 12px;
  font-weight: 650;
  color: var(--oj-text-sub);
}
.toc {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.toc-link {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 8px 11px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 550;
  line-height: 1.5;
  color: var(--oj-text-sub);
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.toc-link:hover {
  color: var(--oj-primary);
  background: var(--oj-gray-50);
}
.toc-link.active {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-weight: 650;
}
.toc-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--oj-gray-300);
  flex-shrink: 0;
  transition: background var(--oj-duration) var(--oj-ease);
}
.toc-link.active .toc-dot {
  background: var(--oj-primary);
}
.toc-help {
  margin: 14px 4px 0;
  padding: 12px 10px 2px;
  border-top: 1px solid var(--oj-border);
}
.toc-help-title {
  font-size: 12.5px;
  font-weight: 650;
  color: var(--oj-text);
}
.toc-help-desc {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.65;
  color: var(--oj-text-sub);
}
.toc-help-link {
  display: inline-block;
  margin-top: 7px;
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-primary);
}

.chapters {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.chapter {
  scroll-margin-top: 84px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  padding: 24px 28px 26px;
  box-shadow: var(--oj-shadow-sm);
}
.chapter-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  padding-bottom: 16px;
  margin-bottom: 20px;
  border-bottom: 1px solid var(--oj-border);
}
.chapter-heading {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}
.chapter-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  flex-shrink: 0;
}
.chapter-head h2 {
  margin: 0;
  font-size: 17.5px;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: -0.015em;
  color: var(--oj-text);
}
.chapter-meta {
  font-size: 12px;
  color: var(--oj-text-sub);
  white-space: nowrap;
}

/* 步骤卡：图标 + 标题 + 说明 */
.steps-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}
.step-card {
  padding: 16px 18px;
  border: 1px solid var(--oj-border);
  border-radius: 12px;
  background: var(--oj-card-muted);
  transition: border-color var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.step-card:hover {
  border-color: #cfd9ff;
  box-shadow: var(--oj-shadow-sm);
  background: #fff;
}
.step-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  border: 1px solid var(--oj-border);
  color: var(--oj-primary);
  margin-bottom: 11px;
}
.step-title {
  margin: 0;
  font-size: 14.5px;
  font-weight: 680;
  line-height: 1.5;
  color: var(--oj-text);
}
.step-desc {
  margin: 6px 0 0;
  font-size: 13px;
  line-height: 1.75;
  color: var(--oj-text-sub);
}

.flow-strip {
  margin-top: 16px;
  padding: 13px 16px;
  border-radius: 10px;
  background: var(--oj-primary-softer);
  border: 1px solid #e6ecff;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 14px;
}
.flow-label {
  font-size: 12px;
  font-weight: 650;
  color: var(--oj-text-sub);
}
.flow-nodes {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
}
.flow-node {
  padding: 3px 10px;
  border-radius: 6px;
  background: #fff;
  border: 1px solid var(--oj-border);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-700);
}
.flow-node-accent {
  background: var(--oj-primary);
  border-color: var(--oj-primary);
  color: #fff;
}
.flow-arrow {
  color: var(--oj-primary);
  font-size: 13px;
  font-weight: 700;
}

/* 状态表 */
.status-table-wrap {
  border: 1px solid var(--oj-border);
  border-radius: 11px;
  overflow: hidden;
}
.status-table {
  min-width: 460px;
}
.status-table-wrap {
  overflow-x: auto;
}
.status-head,
.status-row {
  display: grid;
  grid-template-columns: 56px 112px minmax(0, 1fr);
  gap: 12px;
  align-items: center;
  padding: 10px 16px;
}
.status-head {
  background: var(--oj-gray-50);
  border-bottom: 1px solid var(--oj-border);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-600);
}
.status-row {
  border-bottom: 1px solid var(--oj-border);
  transition: background var(--oj-duration) var(--oj-ease);
}
.status-row:hover {
  background: #fafbff;
}
.status-row:last-child {
  border-bottom: 0;
}
.status-code {
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-text-sub);
}
.status-pill {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 600;
  white-space: nowrap;
}
.status-desc {
  font-size: 13px;
  line-height: 1.65;
  color: var(--oj-gray-700);
}

/* FAQ */
.faq {
  border: 1px solid var(--oj-border);
  border-radius: 11px;
  overflow: hidden;
  padding: 0 16px;
}
.faq :deep(.el-collapse-item:last-child .el-collapse-item__header),
.faq :deep(.el-collapse-item:last-child .el-collapse-item__wrap) {
  border-bottom-color: transparent;
}
.faq :deep(.el-collapse-item__header) {
  font-family: var(--oj-font-sans);
  font-size: 14px;
  font-weight: 650;
  color: var(--oj-text);
  height: 52px;
  line-height: 1.5;
}
.faq :deep(.el-collapse-item__header.is-active) {
  color: var(--oj-primary);
}
.faq :deep(.el-collapse-item__wrap) {
  border-bottom-color: var(--oj-border);
}
.faq-a {
  margin: 0;
  padding: 0 0 16px;
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--oj-text-sub);
}

/* 关于与技术栈 */
.about-p {
  margin: 0 0 20px;
  font-size: 14px;
  line-height: 1.85;
  color: var(--oj-gray-700);
}
.stack-caption {
  font-size: 12.5px;
  font-weight: 650;
  color: var(--oj-text-sub);
  margin: 0 0 10px;
}
.stack-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 12px;
}
.stack-card {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 13px 15px;
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  background: var(--oj-card-muted);
}
.stack-card:first-child {
  grid-column: 1 / -1;
}
.stack-dot {
  width: 7px;
  height: 7px;
  margin-top: 7px;
  border-radius: 50%;
  background: var(--oj-primary);
  flex-shrink: 0;
}
.stack-body {
  min-width: 0;
}
.stack-name {
  font-size: 13.5px;
  font-weight: 680;
  color: var(--oj-text);
}
.stack-desc {
  margin-top: 3px;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  line-height: 1.7;
  color: var(--oj-text-sub);
  word-break: break-word;
}

.about-banner {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 20px;
  padding: 18px 20px;
  border-radius: 12px;
  background: var(--oj-ink);
  color: #fff;
}
.banner-mark {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--oj-ink-3);
  color: #7fa3ff;
  font-family: var(--oj-font-mono);
  font-size: 15px;
  font-weight: 700;
  flex-shrink: 0;
}
.banner-title {
  font-size: 14.5px;
  font-weight: 680;
  color: #fff;
}
.banner-sub {
  margin-top: 3px;
  font-size: 12.5px;
  color: #a4b0c6;
}

@media (max-width: 900px) {
  .colophon {
    padding: 24px 18px 56px;
  }
  .about-hero {
    padding: 22px 22px;
  }
  .colophon-body {
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
  }
  .toc-card {
    position: static;
    padding: 12px;
  }
  .toc-caption {
    margin-bottom: 8px;
  }
  .toc {
    flex-direction: row;
    flex-wrap: wrap;
    gap: 6px;
  }
  .toc-link {
    padding: 6px 11px;
    border: 1px solid var(--oj-border);
    border-radius: 8px;
    font-size: 12.5px;
  }
  .toc-link.active {
    border-color: #c7d4ff;
  }
  .toc-dot {
    display: none;
  }
  .toc-help {
    display: none;
  }
  .chapter {
    padding: 20px 18px 22px;
    scroll-margin-top: 76px;
  }
}

@media (max-width: 560px) {
  .about-hero {
    flex-direction: column;
    align-items: flex-start;
    padding: 20px 18px;
  }
  .about-title {
    font-size: 25px;
  }
  .about-sub {
    font-size: 13px;
  }
  .steps-grid,
  .stack-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .chapter-meta {
    font-size: 11.5px;
  }
  .status-head,
  .status-row {
    grid-template-columns: 38px 92px minmax(0, 1fr);
    gap: 8px;
    padding: 9px 12px;
  }
  .status-table {
    min-width: 0;
  }
  .status-desc {
    font-size: 12.5px;
  }
}
</style>
