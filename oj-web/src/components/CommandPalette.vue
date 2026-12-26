<template>
  <Teleport to="body">
    <Transition name="palette">
      <div v-if="open" class="palette-mask" @mousedown.self="close">
        <div class="palette" role="dialog" aria-modal="true" aria-label="命令面板">
          <div class="palette-search">
            <svg class="palette-search-icon" viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
              <circle cx="11" cy="11" r="7" /><path d="M20 20 L16.5 16.5" />
            </svg>
            <input
              ref="inputEl"
              v-model="query"
              class="palette-input"
              type="text"
              placeholder="搜索题目 / #编号直达 / 输入任意字浏览页面…"
              @keydown.down.prevent="move(1)"
              @keydown.up.prevent="move(-1)"
              @keydown.enter.prevent="go(visibleItems[active])"
              @keydown.esc.prevent="close"
            />
            <kbd class="palette-esc-cap" @click="close">ESC</kbd>
          </div>

          <div class="palette-group">
            <p class="palette-group-label">
              <span>{{ groupLabel }}</span>
              <span v-if="visibleItems.length" class="palette-count tabular">{{ visibleItems.length }}</span>
            </p>
            <template v-if="visibleItems.length">
              <button
                v-for="(item, i) in visibleItems"
                :key="item.key"
                type="button"
                class="palette-item"
                :class="{ active: i === active }"
                @mouseenter="active = i"
                @click="go(item)"
              >
                <span class="palette-item-left">
                  <span class="palette-item-icon" aria-hidden="true">
                    <svg v-if="item.pid" viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><polyline points="8 6 3 12 8 18" /><polyline points="16 6 21 12 16 18" /></svg>
                    <svg v-else viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14M13 6l6 6-6 6" /></svg>
                  </span>
                  <span class="palette-item-label">
                    <span v-if="item.pid" class="palette-pid">#{{ item.pid }}</span>{{ item.label }}
                  </span>
                </span>
                <span class="palette-item-right">
                  <span class="palette-item-hint">{{ item.hint }}</span>
                  <span class="palette-enter-hint" aria-hidden="true">↵</span>
                </span>
              </button>
            </template>
            <div v-else class="palette-empty">
              <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true">
                <circle cx="11" cy="11" r="7" /><path d="M20 20 L16.5 16.5M8.5 11h5" />
              </svg>
              <span>{{ searching ? '正在检索题目…' : '没有匹配的题目，换个关键词试试' }}</span>
            </div>
          </div>

          <div class="palette-foot">
            <span class="foot-key-group"><kbd>↑</kbd><kbd>↓</kbd><span class="foot-text">选择</span></span>
            <span class="foot-key-group"><kbd>Enter</kbd><span class="foot-text">打开</span></span>
            <span class="foot-key-group"><kbd>Esc</kbd><span class="foot-text">关闭</span></span>
            <button type="button" class="palette-close" @click="close">关闭面板</button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
// 全局命令面板（Ctrl/⌘ + K）：页面直达 + 题库搜索，类似编辑器的 quick open。
// 列表按上下文切换：无输入 → 页面清单；有输入 → 题目结果（#编号 直接生成直达项），
// 两组不同时显示，键盘 ↑↓ 的索引空间始终唯一。
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { pageProblems } from '@/api/problem'
import { DIFFICULTY_MAP } from '@/utils/status'
import { useUserStore } from '@/stores/user'

interface PaletteItem {
  key: string
  label: string
  hint: string
  to?: string
  pid?: number
}

const router = useRouter()
const userStore = useUserStore()
const open = ref(false)
const query = ref('')
const inputEl = ref<HTMLInputElement>()
const active = ref(0)

const pageItems: PaletteItem[] = [
  { key: 'p-home', label: '首页', to: '/home', hint: '落地页' },
  { key: 'p-problems', label: '题库', to: '/problems', hint: '全部题目' },
  { key: 'p-submissions', label: '提交记录', to: '/submissions', hint: '登录' },
  { key: 'p-wrongbook', label: '错题本', to: '/wrongbook', hint: '登录' },
  { key: 'p-statistics', label: '统计', to: '/statistics', hint: '登录' },
  { key: 'p-leaderboard', label: '排行榜', to: '/leaderboard', hint: 'AC 榜' },
  { key: 'p-contests', label: '竞赛', to: '/contests', hint: '比赛' },
  { key: 'p-announcements', label: '公告中心', to: '/announcements', hint: '通知' },
  { key: 'p-profile', label: '个人中心', to: '/profile', hint: '登录' },
  { key: 'p-settings', label: '账号设置', to: '/settings', hint: '登录' },
]

/** 管理端入口：仅管理员可见。之前只有主导航下拉有，命令面板搜不到，属于入口不一致 */
const adminItems: PaletteItem[] = [
  { key: 'a-problems', label: '题目管理', to: '/admin/problems', hint: '管理' },
  { key: 'a-contests', label: '竞赛管理', to: '/admin/contests', hint: '管理' },
  { key: 'a-courses', label: '班级作业', to: '/admin/courses', hint: '管理' },
  { key: 'a-users', label: '用户管理', to: '/admin/users', hint: '管理' },
  { key: 'a-queue', label: '队列监控', to: '/admin/queue', hint: '管理' },
  { key: 'a-audit', label: '数据对账', to: '/admin/counter-audit', hint: '管理' },
]

const problems = ref<PaletteItem[]>([])
const searching = ref(false)
let searchTimer: ReturnType<typeof setTimeout> | null = null
let searchVersion = 0

/** 输入以 # 开头时按编号精确直达（如 #12 → /problems/12） */
const directId = computed(() => {
  const m = /^#(\d{1,6})$/.exec(query.value.trim())
  return m ? Number(m[1]) : undefined
})

const visibleItems = computed<PaletteItem[]>(() => {
  if (directId.value) {
    return [{ key: 'direct', label: `跳转到题目`, to: `/problems/${directId.value}`, pid: directId.value, hint: '编号直达' }]
  }
  if (query.value.trim()) return problems.value
  return userStore.isAdmin ? [...pageItems, ...adminItems] : pageItems
})

const groupLabel = computed(() => {
  if (directId.value) return '直达'
  if (query.value.trim()) return '题目'
  return userStore.isAdmin ? '页面 / 管理' : '页面'
})

function openPalette() {
  open.value = true
  query.value = ''
  active.value = 0
  problems.value = []
  void nextTick(() => inputEl.value?.focus())
}

function close() {
  open.value = false
  if (searchTimer) clearTimeout(searchTimer)
}

function move(delta: number) {
  const total = visibleItems.value.length
  if (!total) return
  active.value = (active.value + delta + total) % total
  // 键盘越界滚动时把选中项滚入可视区（纯视觉滚动，不改选中索引逻辑）
  void nextTick(() => {
    const nodes = document.querySelectorAll('.palette-item')
    nodes[active.value]?.scrollIntoView({ block: 'nearest' })
  })
}

function go(item: PaletteItem) {
  if (!item.to) return
  close()
  router.push(item.to)
}

function searchProblems(keyword: string) {
  const version = ++searchVersion
  searching.value = true
  pageProblems({ keyword: keyword || undefined, page: 1, size: 8 })
    .then((data) => {
      if (version !== searchVersion) return
      problems.value = (data.records || []).map((r) => ({
        key: `prob-${r.id}`,
        label: r.title,
        hint: DIFFICULTY_MAP[r.difficulty]?.label ?? '',
        to: `/problems/${r.id}`,
        pid: r.id,
      }))
    })
    .catch(() => {
      // 拦截器已提示；面板保留空态
    })
    .finally(() => {
      if (version === searchVersion) searching.value = false
    })
}

watch(query, (value) => {
  active.value = 0
  if (searchTimer) clearTimeout(searchTimer)
  // #编号 直达不发起请求；页面清单也无须请求
  if (directId.value || !value.trim()) {
    problems.value = []
    return
  }
  searchTimer = setTimeout(() => searchProblems(value.trim()), 300)
})

function onGlobalKeydown(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && (e.key === 'k' || e.key === 'K')) {
    e.preventDefault()
    open.value ? close() : openPalette()
  }
}

window.addEventListener('keydown', onGlobalKeydown)
onBeforeUnmount(() => window.removeEventListener('keydown', onGlobalKeydown))

defineExpose({ openPalette })
</script>

<style scoped>
.palette-mask {
  position: fixed;
  inset: 0;
  z-index: 3000;
  background: rgba(10, 17, 34, 0.42);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding: 12vh 16px 0;
}
.palette {
  width: 580px;
  max-width: 100%;
  max-height: 68vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--oj-card);
  border: 1px solid rgba(255, 255, 255, 0.7);
  border-radius: 16px;
  box-shadow: 0 32px 80px -20px rgba(10, 17, 34, 0.4), 0 0 0 1px rgba(10, 17, 34, 0.06);
}

/* 搜索栏 */
.palette-search {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 54px;
  padding: 0 18px;
  border-bottom: 1px solid var(--oj-border);
  flex-shrink: 0;
  background: var(--oj-card);
}
.palette-search-icon {
  color: var(--oj-text-sub);
  flex-shrink: 0;
}
.palette-input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  outline: none;
  font-family: var(--oj-font-sans);
  font-size: 16px;
  font-weight: 500;
  letter-spacing: -0.005em;
  color: var(--oj-text);
  background: transparent;
}
.palette-input::placeholder {
  color: var(--oj-text-weak);
  font-weight: 400;
}
.palette-esc-cap {
  flex-shrink: 0;
  padding: 2px 6px;
  border: 1px solid var(--oj-border);
  border-bottom-width: 2px;
  border-radius: 5px;
  background: var(--oj-gray-50);
  font-family: var(--oj-font-mono);
  font-size: 10.5px;
  font-weight: 600;
  color: var(--oj-text-sub);
  cursor: pointer;
  user-select: none;
}

/* 结果分组与条目 */
.palette-group {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 8px 10px 10px;
}
.palette-group-label {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 4px 6px 6px;
  font-family: var(--oj-font-sans);
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: #667085;
}
.palette-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 20px;
  height: 18px;
  padding: 0 6px;
  border-radius: 9px;
  background: var(--oj-gray-100);
  font-family: var(--oj-font-mono);
  font-size: 10.5px;
  font-weight: 600;
  color: var(--oj-text-sub);
}

.palette-item {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 14px;
  margin: 1px 0;
  border: 0;
  border-radius: 9px;
  background: transparent;
  font-family: var(--oj-font-sans);
  font-size: 14px;
  color: var(--oj-text);
  cursor: pointer;
  text-align: left;
  transition: background 0.12s ease, color 0.12s ease;
}
.palette-item-left {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}
.palette-item-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
  flex-shrink: 0;
  transition: background 0.12s ease, color 0.12s ease;
}
.palette-item-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 550;
  transition: color 0.12s ease;
}
.palette-pid {
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
  font-weight: 500;
  color: var(--oj-text-sub);
  margin-right: 6px;
}

.palette-item-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.palette-item-hint {
  display: inline-flex;
  align-items: center;
  height: 22px;
  padding: 0 8px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-family: var(--oj-font-sans);
  font-size: 11.5px;
  font-weight: 500;
  color: var(--oj-text-sub);
  white-space: nowrap;
}
.palette-enter-hint {
  display: none;
  font-family: var(--oj-font-mono);
  font-size: 13px;
  font-weight: 700;
  color: var(--oj-primary);
}

.palette-item.active,
.palette-item:hover {
  background: var(--oj-primary-soft);
}
.palette-item.active .palette-item-label,
.palette-item:hover .palette-item-label {
  color: var(--oj-primary);
  font-weight: 650;
}
.palette-item.active .palette-item-icon,
.palette-item:hover .palette-item-icon {
  background: #fff;
  color: var(--oj-primary);
}
.palette-item.active .palette-pid,
.palette-item:hover .palette-pid {
  color: var(--oj-primary);
}
.palette-item.active .palette-item-hint,
.palette-item:hover .palette-item-hint {
  background: rgba(40, 85, 255, 0.1);
  color: var(--oj-primary);
}
.palette-item.active .palette-enter-hint,
.palette-item:hover .palette-enter-hint {
  display: inline-block;
}

.palette-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 34px 16px 30px;
  font-size: 13px;
  color: var(--oj-text-sub);
}
.palette-empty svg {
  color: var(--oj-text-weak);
}

/* 底部快捷键栏 */
.palette-foot {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 9px 18px;
  border-top: 1px solid var(--oj-border);
  background: var(--oj-card-muted);
  flex-shrink: 0;
}
.foot-key-group {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.palette-foot kbd {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 21px;
  height: 20px;
  padding: 0 5px;
  border: 1px solid var(--oj-border);
  border-bottom-color: var(--oj-border-strong);
  border-radius: 5px;
  background: #fff;
  box-shadow: 0 1px 0 rgba(15, 23, 42, 0.04);
  font-family: var(--oj-font-mono);
  font-size: 10.5px;
  font-weight: 500;
  line-height: 1;
  color: var(--oj-gray-700);
}
.foot-text {
  margin-left: 3px;
  font-family: var(--oj-font-sans);
  font-size: 11.5px;
  color: var(--oj-text-sub);
}
.palette-close {
  margin-left: auto;
  border: 0;
  border-radius: 6px;
  background: transparent;
  padding: 3px 8px;
  font-family: var(--oj-font-sans);
  font-size: 12px;
  font-weight: 500;
  color: var(--oj-text-sub);
  cursor: pointer;
}
.palette-close:hover {
  background: var(--oj-gray-100);
  color: var(--oj-primary);
}

@media (max-width: 600px) {
  .palette-mask {
    padding: 8vh 12px 0;
  }
  .palette {
    border-radius: 14px;
    max-height: 78vh;
  }
  .palette-search {
    padding: 0 14px;
    gap: 10px;
  }
  .palette-input {
    font-size: 15px;
  }
  .palette-group {
    padding: 6px 8px 8px;
  }
  .palette-item {
    padding: 8px 10px;
  }
  .palette-item-icon {
    width: 26px;
    height: 26px;
  }
  .palette-foot {
    gap: 10px;
    padding: 9px 12px;
  }
  .foot-text {
    font-size: 11px;
    margin-left: 2px;
  }
}

/* 过渡动画 */
.palette-enter-active,
.palette-leave-active {
  transition: opacity 0.16s ease;
}
.palette-enter-active .palette,
.palette-leave-active .palette {
  transition: transform 0.18s cubic-bezier(0.2, 0, 0, 1), opacity 0.16s ease;
}
.palette-enter-from,
.palette-leave-to {
  opacity: 0;
}
.palette-enter-from .palette,
.palette-leave-to .palette {
  transform: translateY(-10px) scale(0.98);
  opacity: 0;
}
</style>
