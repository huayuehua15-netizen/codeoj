<template>
  <div class="layout">
    <header class="topbar" :class="{ scrolled }">
      <div class="topbar-inner">
        <router-link to="/home" class="brand" aria-label="CodeOJ 首页">
          <span class="brand-mark" aria-hidden="true">&gt;_</span>
          <span class="brand-text">
            <span class="brand-word">Code<span>OJ</span></span>
            <span class="brand-sub">在线评测</span>
          </span>
        </router-link>

        <nav aria-label="主导航" class="nav">
          <router-link
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            class="nav-link"
            :class="{ active: activeMenu === item.to }"
          >
            {{ item.label }}
          </router-link>

          <el-dropdown v-if="userStore.isAdmin" trigger="click" @command="goAdmin">
            <button class="nav-link admin-trigger" type="button" :class="{ active: activeMenu === '/admin' }">
              <span>管理</span>
              <svg viewBox="0 0 24 24" width="10" height="10" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M6 9 L12 15 L18 9" />
              </svg>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="/admin/problems">题目管理</el-dropdown-item>
                <el-dropdown-item command="/admin/contests">竞赛管理</el-dropdown-item>
                <el-dropdown-item command="/admin/courses">班级作业</el-dropdown-item>
                <el-dropdown-item command="/admin/users">用户管理</el-dropdown-item>
                <el-dropdown-item command="/admin/queue">队列监控</el-dropdown-item>
                <el-dropdown-item command="/admin/counter-audit">数据对账</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </nav>

        <div class="user-area">
          <button type="button" class="palette-trigger" aria-label="打开命令面板（Ctrl+K）" @click="openPalette">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
              <circle cx="11" cy="11" r="7" /><path d="M20 20 L16.5 16.5" />
            </svg>
            <span class="palette-label">搜索</span>
            <kbd class="palette-kbd">Ctrl K</kbd>
          </button>
          <template v-if="userStore.isLoggedIn">
            <el-dropdown trigger="click" @command="handleCommand">
              <button class="username" type="button" aria-haspopup="menu">
                <img v-if="userStore.avatar" class="avatar avatar-img" :src="userStore.avatar" alt="" aria-hidden="true" />
                <span v-else class="avatar" aria-hidden="true">{{ (userStore.username || '?').slice(0, 1).toUpperCase() }}</span>
                <span class="uname">{{ userStore.username }}</span>
                <svg class="caret" viewBox="0 0 24 24" width="11" height="11" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M6 9 L12 15 L18 9" />
                </svg>
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="settings">账号设置</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <router-link class="auth-link" to="/login">登录</router-link>
            <router-link class="auth-cta" to="/register">注册</router-link>
          </template>
        </div>
      </div>
    </header>

    <main class="main">
      <!-- 页面切换用 CSS 动画而不是 <transition>：题目详情等页面在异步加载后会切换根节点，
           Vue Transition 会把 page-enter-from 留在新根节点上，导致整页 opacity: 0 一直不消失。 -->
      <div :key="route.path" class="page-fade">
        <router-view />
      </div>
    </main>

    <footer class="footer">
      <div class="footer-inner">
        <div class="foot-main">
          <div class="foot-brand">
            <span class="foot-mark" aria-hidden="true">&gt;_</span>
            <div>
              <p class="foot-name">CodeOJ</p>
              <p class="foot-meta">读题、写码、等待判定。</p>
            </div>
          </div>
          <nav class="foot-links" aria-label="页脚导航">
            <router-link to="/about">使用说明</router-link>
            <router-link to="/announcements">公告</router-link>
            <router-link to="/leaderboard">排行榜</router-link>
            <router-link v-if="userStore.isLoggedIn && !userStore.isAdmin" to="/courses">班级作业</router-link>
          </nav>
        </div>
        <div class="foot-bottom">
          <p class="foot-colophon">© 2026 CodeOJ · 在线代码评测平台</p>
          <p class="foot-stack">Spring Boot 3 · Vue 3 · Docker</p>
        </div>
      </div>
    </footer>

    <CommandPalette ref="palette" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { logout } from '@/api/auth'
import { connectWs, disconnectWs } from '@/api/ws'
import CommandPalette from '@/components/CommandPalette.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const palette = ref<InstanceType<typeof CommandPalette>>()

function openPalette() {
  palette.value?.openPalette()
}

/** 滚动后给顶栏加一层投影：内容从下面滑过时，工具栏才像真的浮在页面上 */
const scrolled = ref(false)
function onScroll() {
  scrolled.value = window.scrollY > 6
}

const NAV_ROOTS = ['/home', '/problems', '/submissions', '/wrongbook', '/statistics', '/contests', '/leaderboard', '/announcements']

/** 主导航：不编号，不用目录感；只保留清楚的功能入口 */
const navItems = computed(() => {
  const base = [
    { to: '/home', label: '首页' },
    { to: '/problems', label: '题库' },
    { to: '/submissions', label: '提交记录', auth: true },
    { to: '/wrongbook', label: '错题本', auth: true },
    { to: '/statistics', label: '统计', auth: true },
    { to: '/contests', label: '竞赛' },
    { to: '/leaderboard', label: '排行榜' },
    { to: '/announcements', label: '公告' },
  ]
  return base.filter((item) => !item.auth || userStore.isLoggedIn)
})

const activeMenu = computed(() => {
  if (route.path.startsWith('/admin')) return '/admin'
  const root = NAV_ROOTS.find((p) => route.path === p || route.path.startsWith(`${p}/`))
  return root ?? route.path
})

onMounted(async () => {
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
  if (userStore.isLoggedIn) {
    connectWs()
    try {
      await userStore.refreshUserInfo()
    } catch {
      // 40100 由响应拦截器统一处理；其它错误忽略
    }
  }
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  disconnectWs()
})

function goAdmin(path: string) {
  router.push(path)
}

function handleCommand(command: string) {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'settings') {
    router.push('/settings')
  } else if (command === 'logout') {
    handleLogout()
  }
}

async function handleLogout() {
  try {
    await logout()
  } finally {
    userStore.logout()
    disconnectWs()
    ElMessage.success('已退出登录')
    router.push('/problems')
  }
}
</script>

<style scoped>
.layout {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

/* ---------- 顶栏：一条干净的工具栏，不是报头 ---------- */
.topbar {
  position: sticky;
  top: 0;
  z-index: 30;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: saturate(180%) blur(14px);
  border-bottom: 1px solid var(--oj-border);
  transition: box-shadow var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease);
}
.topbar.scrolled {
  border-bottom-color: transparent;
  box-shadow: 0 1px 0 rgba(15, 23, 42, 0.05), 0 10px 30px -18px rgba(15, 23, 42, 0.3);
}
.topbar-inner {
  max-width: 1280px;
  height: 64px;
  margin: 0 auto;
  padding: 0 32px;
  display: flex;
  align-items: center;
  gap: 30px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: var(--oj-ink);
  color: #7fa3ff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 700;
  line-height: 1;
  user-select: none;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.12), 0 2px 6px -1px rgba(10, 17, 34, 0.4);
}
.brand-text {
  display: flex;
  flex-direction: column;
  gap: 1px;
}
.brand-word {
  font-size: 17px;
  font-weight: 720;
  letter-spacing: -0.03em;
  color: var(--oj-text);
  line-height: 1.15;
}
.brand-word span {
  color: var(--oj-primary);
}
.brand-sub {
  font-size: 10px;
  line-height: 1;
  letter-spacing: 0.14em;
  color: var(--oj-text-weak);
}

.nav {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 2px;
  overflow-x: auto;
  scrollbar-width: none;
}
.nav::-webkit-scrollbar {
  display: none;
}
.nav-link {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 8px 12px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  font-family: inherit;
  font-size: 13px;
  font-weight: 500;
  color: var(--oj-text-sub);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--oj-duration) var(--oj-ease), background var(--oj-duration) var(--oj-ease);
}
.nav-link:hover {
  color: var(--oj-text);
  background: var(--oj-gray-100);
}
.nav-link.active {
  color: var(--oj-primary);
  background: var(--oj-primary-softer);
  font-weight: 620;
}
.nav-link.active::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: -13px;
  width: 16px;
  height: 2px;
  margin-left: -8px;
  border-radius: 2px;
  background: var(--oj-primary);
}
.admin-trigger svg {
  opacity: 0.55;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}
.auth-link {
  font-size: 13px;
  font-weight: 500;
  color: var(--oj-text-sub);
  padding: 6px 2px;
}
.auth-link:hover {
  color: var(--oj-text);
}
/* 命令面板入口：细边幽灵按钮 + 等宽键位徽标 */
.palette-trigger {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 32px;
  padding: 0 9px 0 10px;
  border: 1px solid var(--oj-border);
  border-radius: 8px;
  background: var(--oj-card);
  color: var(--oj-text-weak);
  font-family: inherit;
  font-size: 12.5px;
  cursor: pointer;
  transition: color var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease),
    box-shadow var(--oj-duration) var(--oj-ease);
}
.palette-trigger:hover {
  color: var(--oj-text-sub);
  border-color: var(--oj-border-strong);
  box-shadow: var(--oj-shadow-sm);
}
.palette-label {
  color: var(--oj-text-sub);
}
.palette-kbd {
  font-family: var(--oj-font-mono);
  font-size: 10px;
  letter-spacing: 0.02em;
  color: var(--oj-text-weak);
  border: 1px solid var(--oj-border);
  border-radius: 5px;
  padding: 1px 5px;
  background: var(--oj-gray-50);
  line-height: 1.5;
}
.auth-cta {
  padding: 8px 16px;
  border-radius: 8px;
  background: var(--oj-ink);
  color: #fff;
  font-size: 13px;
  font-weight: 620;
  box-shadow: 0 1px 2px rgba(10, 17, 34, 0.3), inset 0 1px 0 rgba(255, 255, 255, 0.1);
  transition: background var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.auth-cta:hover {
  background: var(--oj-primary);
  box-shadow: 0 4px 14px -4px rgba(40, 85, 255, 0.55);
}

.username {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 36px;
  padding: 3px 6px 3px 3px;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  color: var(--oj-gray-700);
  font-family: inherit;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease);
}
.username:hover {
  background: var(--oj-card);
  border-color: var(--oj-border);
  box-shadow: var(--oj-shadow-sm);
}
.avatar {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(160deg, #eef2ff, #dbe4ff);
  color: var(--oj-primary);
  font-size: 12.5px;
  font-weight: 700;
  flex-shrink: 0;
}
.avatar-img {
  object-fit: cover;
  border: 1px solid var(--oj-border);
}
.uname {
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.caret {
  color: var(--oj-gray-400);
}

.main {
  flex: 1;
  min-height: 0;
}

/* ---------- 页脚：深色收尾，给整页一个明确的终点 ---------- */
.footer {
  margin-top: 24px;
  background: var(--oj-ink);
  color: #8f9bb3;
}
.footer-inner {
  max-width: 1280px;
  margin: 0 auto;
  padding: 34px 32px 26px;
}
.foot-main {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 32px;
  flex-wrap: wrap;
  padding-bottom: 26px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.foot-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}
.foot-mark {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #7fa3ff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}
.foot-name {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: #eef2f9;
  line-height: 1.3;
}
.foot-meta {
  margin: 2px 0 0;
  font-size: 12px;
  color: #8f9bb3;
}
.foot-links {
  display: flex;
  gap: 26px;
  font-size: 13px;
  padding-top: 8px;
}
.foot-links a {
  color: #aeb9cc;
  transition: color var(--oj-duration) var(--oj-ease);
}
.foot-links a:hover {
  color: #fff;
}
.foot-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding-top: 18px;
}
.foot-colophon {
  margin: 0;
  font-size: 12px;
  color: #74809a;
}
.foot-stack {
  margin: 0;
  font-family: var(--oj-font-mono);
  font-size: 10.5px;
  letter-spacing: 0.06em;
  color: #5d6982;
}

@media (max-width: 1080px) {
  .topbar-inner {
    gap: 16px;
    padding: 0 18px;
  }
  .brand-sub,
  .uname,
  .palette-label,
  .palette-kbd {
    display: none;
  }
  .palette-trigger {
    width: 32px;
    padding: 0;
    justify-content: center;
  }
}
@media (max-width: 860px) {
  .brand-word {
    display: none;
  }
  .topbar-inner {
    height: auto;
    padding: 10px 18px 9px;
    flex-wrap: wrap;
    gap: 8px 14px;
  }
  .brand {
    order: 1;
  }
  .user-area {
    order: 2;
    margin-left: auto;
  }
  .nav {
    order: 3;
    flex: 1 0 100%;
    flex-wrap: wrap;
    gap: 2px;
    padding-top: 7px;
    border-top: 1px solid var(--oj-border);
    overflow: visible;
    -webkit-overflow-scrolling: touch;
    mask-image: none;
  }
  .nav-link {
    padding: 6px 10px;
    font-size: 12.5px;
  }
  .nav-link.active::after {
    display: none;
  }
  .footer-inner {
    padding: 26px 18px 22px;
  }
  .foot-main {
    gap: 20px;
  }
  .foot-links {
    padding-top: 0;
    gap: 18px;
    font-size: 12.5px;
  }
  .foot-bottom {
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
  }
}
</style>

<style>
/* 管理菜单弹层：挂在 body 上，scoped 选不中 */
.el-dropdown__popper.admin-menu-popper .el-dropdown-menu {
  padding: 5px;
}
.el-dropdown-menu__item {
  font-size: 13px;
  padding: 8px 12px;
}
.el-dropdown-menu__item:not(.is-disabled):hover {
  background: var(--oj-gray-100);
  color: var(--oj-primary);
}
</style>
