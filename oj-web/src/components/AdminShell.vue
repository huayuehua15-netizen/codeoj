<template>
  <div class="admin">
    <aside class="admin-rail">
      <div class="rail-head">
        <span class="rail-mark" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z" /><path d="M12 12l8-4.5M12 12v9M12 12L4 7.5" />
          </svg>
        </span>
        <div>
          <h1 class="rail-title">管理台</h1>
          <p class="rail-sub">仅管理员可见</p>
        </div>
      </div>
      <nav class="rail-nav" aria-label="管理导航">
        <router-link
          v-for="item in NAV"
          :key="item.to"
          :to="item.to"
          class="rail-link"
          :class="{ active: isActive(item.to) }"
        >
          <span class="rail-icon" aria-hidden="true" v-html="item.icon" />
          <span>{{ item.label }}</span>
        </router-link>
      </nav>
      <p class="rail-note">修改即时生效，请谨慎操作。</p>
    </aside>

    <main class="admin-main">
      <header class="admin-head">
        <div class="admin-head-text">
          <h2 class="admin-title">{{ title }}</h2>
          <p v-if="description" class="admin-desc">{{ description }}</p>
        </div>
        <div v-if="$slots.actions" class="admin-actions">
          <slot name="actions" />
        </div>
      </header>
      <div class="admin-body">
        <slot />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'

defineProps<{
  title: string
  description?: string
}>()

const route = useRoute()

const ic = (body: string) =>
  `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${body}</svg>`

const NAV = [
  { to: '/admin/problems', label: '题目管理', icon: ic('<path d="M4 5h16v14H4z"/><path d="M8 9h8M8 13h5"/>') },
  { to: '/admin/contests', label: '竞赛管理', icon: ic('<path d="M8 21h8M12 17v4"/><path d="M7 4h10v5a5 5 0 0 1-10 0V4z"/><path d="M17 5h3v2a4 4 0 0 1-4 4M7 5H4v2a4 4 0 0 0 4 4"/>') },
  { to: '/admin/courses', label: '班级作业', icon: ic('<path d="M3 7l9-4 9 4-9 4-9-4z"/><path d="M7 10v5c0 1.5 2.2 3 5 3s5-1.5 5-3v-5"/>') },
  { to: '/admin/users', label: '用户管理', icon: ic('<circle cx="9" cy="8" r="3.2"/><path d="M2.5 19c.6-3 3.2-5 6.5-5s5.9 2 6.5 5"/><path d="M16 8.5a2.6 2.6 0 1 0 0-5.2M17 13.6c2.2.5 3.8 2.2 4.3 4.6"/>') },
  { to: '/admin/queue', label: '队列监控', icon: ic('<rect x="3" y="4" width="18" height="5" rx="1.4"/><rect x="3" y="13" width="18" height="5" rx="1.4"/><path d="M7 6.5h.01M7 15.5h.01"/>') },
  { to: '/admin/counter-audit', label: '数据对账', icon: ic('<path d="M4 6h16M4 12h16M4 18h10"/><path d="M17 16l2.5 2.5L23 15"/>') },
]

function isActive(to: string) {
  return route.path.startsWith(to)
}
</script>

<style scoped>
.admin {
  max-width: 1240px;
  margin: 0 auto;
  padding: 28px 32px 72px;
  display: grid;
  grid-template-columns: 196px minmax(0, 1fr);
  gap: 22px;
  align-items: start;
}

.admin-rail {
  position: sticky;
  top: 88px;
  padding: 16px 12px 14px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}
.rail-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 6px 13px;
  border-bottom: 1px solid var(--oj-border);
}
.rail-mark {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: var(--oj-ink);
  color: #7fa3ff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.rail-title {
  margin: 0;
  font-size: 15px;
  font-weight: 720;
  letter-spacing: -0.02em;
  color: var(--oj-text);
  line-height: 1.25;
}
.rail-sub {
  margin: 1px 0 0;
  font-size: 11px;
  color: var(--oj-text-weak);
  line-height: 1.3;
}
.rail-nav {
  display: flex;
  flex-direction: column;
  gap: 3px;
  margin-top: 10px;
}
.rail-link {
  position: relative;
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 10px;
  border-radius: 9px;
  font-size: 13px;
  font-weight: 500;
  color: var(--oj-text-sub);
  transition: color var(--oj-duration) var(--oj-ease), background var(--oj-duration) var(--oj-ease);
}
.rail-link:hover {
  background: var(--oj-gray-50);
  color: var(--oj-text);
}
.rail-link.active {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-weight: 620;
}
.rail-icon {
  display: inline-flex;
  flex-shrink: 0;
  opacity: 0.85;
}
.rail-note {
  margin: 13px 6px 0;
  padding-top: 11px;
  border-top: 1px solid var(--oj-border);
  font-size: 11px;
  line-height: 1.75;
  color: var(--oj-text-weak);
}

.admin-main {
  min-width: 0;
}
.admin-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding-bottom: 15px;
  border-bottom: 1px solid var(--oj-border);
}
.admin-head-text {
  min-width: 0;
}
.admin-title {
  margin: 0;
  font-size: 24px;
  font-weight: 720;
  letter-spacing: -0.03em;
  line-height: 1.25;
}
.admin-desc {
  margin: 6px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}
.admin-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.admin-body {
  margin-top: 18px;
  min-height: 240px;
}

@media (max-width: 960px) {
  .admin {
    grid-template-columns: 1fr;
    padding: 20px 18px 56px;
    gap: 16px;
  }
  .admin-rail {
    position: static;
    min-width: 0;
    padding: 12px;
  }
  .rail-head {
    border-bottom: 0;
    padding-bottom: 4px;
  }
  .rail-sub,
  .rail-note {
    display: none;
  }
  .rail-nav {
    flex-direction: row;
    flex-wrap: wrap;
    max-width: 100%;
    gap: 5px;
    margin-top: 6px;
  }
  .rail-link {
    padding: 7px 10px;
    white-space: nowrap;
  }
  .admin-main {
    padding-left: 0;
  }
}
</style>
