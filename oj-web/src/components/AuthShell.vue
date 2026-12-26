<template>
  <div class="auth-page">
    <!-- 左侧：墨色品牌面板。认证页是整站少数可以使用深色面的地方，给登录一个“入口感” -->
    <aside class="auth-aside">
      <router-link to="/home" class="aside-brand" aria-label="返回 CodeOJ 首页">
        <span class="brand-mark" aria-hidden="true">&gt;_</span>
        <span class="brand-word">Code<span>OJ</span></span>
      </router-link>

      <div class="aside-main">
        <p class="aside-kicker">在线判题 · 编程练习</p>
        <h1 v-if="mode === 'register'">注册，<br /><span>开始提交。</span></h1>
        <h1 v-else>登录，<br /><span>继续提交。</span></h1>
        <p class="aside-copy">
          {{ mode === 'register'
            ? '注册后即可提交代码，判题结果实时推送，提交记录、错题和排名都跟着账号走。'
            : '判题结果实时推送，提交记录随时回看。错题、统计和排名都跟着账号走。' }}
        </p>

        <ul class="auth-points">
          <li>
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <polyline points="8 6 3 12 8 18" /><polyline points="16 6 21 12 16 18" /><line x1="13.5" y1="4.5" x2="10.5" y2="19.5" />
            </svg>
            <span>五种语言沙箱编译</span>
          </li>
          <li>
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 11l3 3L22 4" /><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11" />
            </svg>
            <span>测试点级判定，结果实时推送</span>
          </li>
          <li>
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M3 3v18h18" /><path d="M7 15l4-5 3 3 4-6" />
            </svg>
            <span>提交记录、错题本和个人统计</span>
          </li>
        </ul>
      </div>

      <p class="aside-foot">© 2026 CodeOJ · 读题、写码、等待判定。</p>
    </aside>

    <!-- 右侧：表单区 -->
    <div class="auth-pane">
      <header class="auth-top">
        <router-link class="auth-back" to="/problems">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M19 12H5M12 19l-7-7 7-7" />
          </svg>
          <span>返回题库</span>
        </router-link>
      </header>

      <main class="auth-main">
        <section class="auth-card">
          <header class="auth-head">
            <h2 class="auth-title">{{ title }}</h2>
            <p v-if="subtitle" class="auth-sub">{{ subtitle }}</p>
          </header>
          <slot />
        </section>
      </main>

      <footer class="auth-foot">
        <span>CodeOJ · 在线代码评测平台</span>
      </footer>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string
  subtitle?: string
  mode?: 'login' | 'register'
}>()
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(380px, 0.92fr) minmax(0, 1.08fr);
  background: var(--oj-bg);
}

/* ---------- 左侧墨色面板 ---------- */
.auth-aside {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 36px 44px 30px;
  background: var(--oj-ink);
  color: #e8edf6;
  overflow: hidden;
}
/* 网格 + 顶部蓝色光晕：只做背景肌理，不抢文字 */
.auth-aside::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    radial-gradient(620px 420px at 88% -8%, rgba(40, 85, 255, 0.36), transparent 66%),
    radial-gradient(520px 380px at 0% 112%, rgba(79, 110, 255, 0.16), transparent 62%),
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: auto, auto, 44px 44px, 44px 44px;
  mask-image: linear-gradient(180deg, #000 0%, #000 70%, transparent 100%);
}
.auth-aside > * {
  position: relative;
}
.aside-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  align-self: flex-start;
}
.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.12);
  color: #8fb0ff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 700;
  line-height: 1;
}
.brand-word {
  font-size: 18px;
  font-weight: 720;
  letter-spacing: -0.03em;
  color: #fff;
  line-height: 1;
}
.brand-word span {
  color: #7fa3ff;
}

.aside-main {
  padding: 24px 0;
}
.aside-kicker {
  margin: 0 0 18px;
  font-size: 12px;
  letter-spacing: 0.16em;
  color: #7d8aa6;
}
.auth-aside h1 {
  margin: 0;
  font-size: clamp(36px, 3.6vw, 50px);
  line-height: 1.16;
  letter-spacing: -0.045em;
  font-weight: 740;
  color: #f4f7fc;
}
.auth-aside h1 span {
  color: #8fb0ff;
}
.aside-copy {
  margin: 20px 0 0;
  max-width: 26em;
  font-size: 13.5px;
  line-height: 1.9;
  color: #98a4bd;
}
.auth-points {
  list-style: none;
  margin: 34px 0 0;
  padding: 0;
  max-width: 380px;
}
.auth-points li {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  font-size: 13px;
  color: #c3cde0;
}
.auth-points li:last-child {
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.auth-points svg {
  color: #7fa3ff;
  flex-shrink: 0;
}
.aside-foot {
  margin: 0;
  font-size: 11.5px;
  color: #5f6b85;
}

/* ---------- 右侧表单区 ---------- */
.auth-pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.auth-top {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding: 26px 36px 0;
}
.auth-back {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 13px;
  color: var(--oj-text-sub);
  transition: color var(--oj-duration) var(--oj-ease);
}
.auth-back:hover {
  color: var(--oj-primary);
}

.auth-main {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 36px 40px;
}
.auth-card {
  width: 100%;
  max-width: 404px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 18px;
  padding: 34px 34px 30px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04), 0 28px 64px -32px rgba(15, 23, 42, 0.3);
}
.auth-head {
  margin-bottom: 24px;
}
.auth-title {
  margin: 0;
  font-size: 24px;
  font-weight: 720;
  letter-spacing: -0.03em;
  color: var(--oj-text);
}
.auth-sub {
  margin: 8px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}
.auth-card :deep(.el-form-item) {
  margin-bottom: 16px;
}
.auth-card :deep(.el-input__wrapper) {
  background: var(--oj-gray-50);
  box-shadow: 0 0 0 1px var(--oj-border) inset;
  padding: 3px 14px;
  border-radius: 10px;
}
.auth-card :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px var(--oj-border-strong) inset;
}
.auth-card :deep(.el-input__wrapper.is-focus) {
  background: var(--oj-card);
  box-shadow: 0 0 0 1px var(--oj-primary) inset, var(--oj-ring-primary);
}
.auth-card :deep(.el-input__inner) {
  height: 42px;
  font-size: 14px;
}
.auth-card :deep(.auth-btn) {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 650;
}
.auth-card :deep(.auth-links) {
  margin: 18px 0 0;
  text-align: center;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.auth-card :deep(.auth-links a) {
  color: var(--oj-primary);
  font-weight: 600;
}
.auth-card :deep(.auth-links a:hover) {
  color: var(--oj-primary-hover);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.auth-foot {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 14px 24px 22px;
  font-size: 11.5px;
  color: var(--oj-text-weak);
}

@media (max-width: 900px) {
  .auth-page {
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr;
  }
  .auth-aside {
    padding: 22px 22px 26px;
  }
  .aside-main,
  .aside-foot {
    display: none;
  }
  .auth-top {
    padding: 18px 20px 0;
  }
  .auth-main {
    padding: 22px 20px 36px;
    align-items: flex-start;
  }
  .auth-card {
    padding: 28px 22px 24px;
  }
}
</style>
