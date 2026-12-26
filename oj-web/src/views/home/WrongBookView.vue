<template>
  <div class="errata">
    <header class="errata-head">
      <div class="head-copy">
        <h1 class="errata-title">错题本</h1>
        <p class="errata-sub">有提交记录但尚未 AC 的题目，AC 后自动移出。</p>
      </div>
      <div class="head-badge" aria-label="未攻克错题数">
        <span class="badge-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
            <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" /><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
          </svg>
        </span>
        <span class="badge-num tabular">{{ items.length }}</span>
        <span class="badge-unit">道待攻克</span>
      </div>
    </header>

    <section class="errata-card" aria-label="错题列表">
      <div class="index-bar">
        <div class="index-note">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <circle cx="12" cy="12" r="9" /><path d="M12 8h.01M11 12h1v4h1" />
          </svg>
          <span>统计尝试过但尚未 AC 的题目，按最近提交倒序</span>
        </div>
        <div class="index-actions">
          <span v-if="totalAttempts > 0" class="attempt-total">
            累计尝试 <b class="tabular">{{ totalAttempts }}</b> 次
          </span>
          <button type="button" class="refresh-btn" :disabled="loading" @click="loadWrongBook">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" :class="{ spinning: loading }" aria-hidden="true">
              <path d="M21 12a9 9 0 1 1-2.64-6.36" /><polyline points="21 3 21 9 15 9" />
            </svg>
            刷新
          </button>
        </div>
      </div>

      <div class="errata-body" v-loading="loading">
        <div v-if="items.length" class="errata-scroll">
          <div class="errata-table">
            <div class="errata-cols" aria-hidden="true">
              <span>题目</span>
              <span>难度</span>
              <span>尝试次数</span>
              <span>最近结果</span>
              <span>最近语言</span>
              <span>最近提交时间</span>
              <span class="col-right">操作</span>
            </div>

            <ul class="errata-list">
              <li v-for="row in items" :key="row.problemId">
                <div class="errata-row">
                  <router-link :to="`/problems/${row.problemId}`" class="row-problem" :title="row.title">
                    <span class="row-no mono">#{{ row.problemId }}</span>
                    <span class="row-title">{{ row.title }}</span>
                  </router-link>

                  <span class="row-diff">
                    <span class="oj-diff" :class="`diff-${row.difficulty}`">
                      <i class="diff-pip" aria-hidden="true" />
                      {{ DIFFICULTY_MAP[row.difficulty]?.label || ({ 1: '简单', 2: '中等', 3: '困难' } as Record<number, string>)[row.difficulty] || '?' }}
                    </span>
                  </span>

                  <span class="row-attempts">
                    <span class="attempts-pill tabular">{{ row.attempts }} 次</span>
                  </span>

                  <span class="row-status">
                    <span
                      class="status-pill"
                      :style="{ color: statusColor(row.lastStatus), background: statusTint(row.lastStatus) }"
                    >
                      {{ statusLabel(row.lastStatus) }}
                    </span>
                  </span>

                  <span class="row-lang">
                    <span class="lang-pill mono">{{ languageLabel(row.lastLanguage) }}</span>
                  </span>

                  <time class="row-time mono">{{ formatDateTime(row.lastAt) }}</time>

                  <span class="row-op">
                    <router-link :to="`/problems/${row.problemId}`" class="retry-btn">
                      重新挑战
                      <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                        <path d="M9 6l6 6-6 6" />
                      </svg>
                    </router-link>
                  </span>
                </div>
              </li>
            </ul>
          </div>
        </div>

        <div v-else-if="!loading" class="errata-empty">
          <template v-if="loadFailed">
            <span class="empty-illustration error" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="9" /><path d="M12 8v4M12 16h.01" />
              </svg>
            </span>
            <p class="empty-title">错题本暂时读取失败</p>
            <p class="empty-desc">请检查网络连接后重新加载。</p>
            <el-button type="primary" @click="loadWrongBook">重新加载</el-button>
          </template>
          <template v-else>
            <span class="empty-illustration" aria-hidden="true">
              <svg viewBox="0 0 48 48" width="48" height="48" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M11 39.5A2.5 2.5 0 0 1 13.5 37H38V6H13.5A2.5 2.5 0 0 0 11 8.5v31z" fill="#fff" />
                <path d="M11 39.5A2.5 2.5 0 0 0 13.5 42H38v-5" fill="#fff" />
                <circle cx="33" cy="29" r="11" fill="#fff" />
                <circle cx="33" cy="29" r="11" fill="#e8f7f0" />
                <path d="M28.5 29.2l3 3 6-6.2" stroke="#0e9f6e" stroke-width="2.4" />
              </svg>
            </span>
            <p class="empty-title">太棒了，当前没有未攻克的错题</p>
            <p class="empty-desc">尝试过的题目一旦全部 AC，就会自动从这里移出。继续保持！</p>
            <router-link to="/problems" class="go-btn">去题库刷题</router-link>
          </template>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getWrongBook, type WrongBookItem } from '@/api/submission'
import { DIFFICULTY_MAP, LANGUAGE_OPTIONS, statusColor, statusLabel, statusTint } from '@/utils/status'
import { formatDateTime } from '@/utils/datetime'

const items = ref<WrongBookItem[]>([])
const loading = ref(false)
const loadFailed = ref(false)

const totalAttempts = computed(() => items.value.reduce((sum, row) => sum + (row.attempts || 0), 0))

function languageLabel(lang?: string) {
  return LANGUAGE_OPTIONS.find((l) => l.value === lang)?.label || lang || '-'
}

async function loadWrongBook() {
  loading.value = true
  loadFailed.value = false
  try {
    items.value = await getWrongBook()
  } catch {
    // 拦截器已提示具体错误；标记失败，避免把「读取失败」误显示成「没有错题」
    items.value = []
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadWrongBook)
</script>

<style scoped>
.errata {
  max-width: 1200px;
  margin: 0 auto;
  padding: 36px 32px 72px;
}

.errata-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}
.head-copy {
  min-width: 0;
}
.errata-title {
  margin: 0;
  font-family: var(--oj-font-sans);
  font-size: 29px;
  font-weight: 720;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: var(--oj-text);
}
.errata-sub {
  margin: 8px 0 0;
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--oj-text-sub);
}
.head-badge {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 10px 16px;
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius-md);
  background: var(--oj-card);
  box-shadow: var(--oj-shadow-sm);
  flex-shrink: 0;
}
.badge-icon {
  display: inline-flex;
  color: var(--oj-primary);
}
.badge-num {
  font-family: var(--oj-font-mono);
  font-size: 22px;
  font-weight: 700;
  line-height: 1;
  letter-spacing: -0.02em;
  color: var(--oj-text);
}
.badge-unit {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--oj-text-sub);
}

/* ---------- 索引白卡 ---------- */
.errata-card {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.index-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid var(--oj-border);
  background: var(--oj-card-muted);
}
.index-note {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.index-note svg {
  color: var(--oj-primary);
  flex-shrink: 0;
}
.index-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}
.attempt-total {
  font-size: 12.5px;
  color: var(--oj-text-sub);
}
.attempt-total b {
  font-family: var(--oj-font-mono);
  font-weight: 700;
  color: var(--oj-text);
}
.refresh-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 30px;
  padding: 0 12px;
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius-sm);
  background: var(--oj-card);
  color: var(--oj-gray-700);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  transition: border-color var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}
.refresh-btn:hover:not(:disabled) {
  border-color: #b9cbff;
  color: var(--oj-primary);
}
.refresh-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.refresh-btn svg.spinning {
  animation: wb-spin 0.9s linear infinite;
}
@keyframes wb-spin {
  to { transform: rotate(360deg); }
}

.errata-body {
  min-height: 260px;
}
.errata-scroll {
  overflow-x: auto;
}
.errata-table {
  min-width: 920px;
}

.errata-cols,
.errata-row {
  display: grid;
  grid-template-columns: minmax(190px, 2.1fr) 74px 88px 106px 88px 150px 104px;
  gap: 12px;
  align-items: center;
}
.errata-cols {
  padding: 11px 22px;
  background: var(--oj-gray-50);
  border-bottom: 1px solid var(--oj-border);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-600);
  letter-spacing: 0.01em;
}
.col-right {
  text-align: right;
}

.errata-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.errata-row {
  padding: 13px 22px;
  border-bottom: 1px solid var(--oj-border);
  transition: background var(--oj-duration) var(--oj-ease);
}
.errata-list li:last-child .errata-row {
  border-bottom: 0;
}
.errata-row:hover {
  background: #f8faff;
}

.row-problem {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.row-no {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 23px;
  min-width: 36px;
  padding: 0 6px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  color: var(--oj-text-sub);
  flex-shrink: 0;
}
.row-title {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--oj-text);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color var(--oj-duration) var(--oj-ease);
}
.row-problem:hover .row-title {
  color: var(--oj-primary);
}

.oj-diff {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 620;
  white-space: nowrap;
}
.oj-diff.diff-1 { color: var(--oj-success); }
.oj-diff.diff-2 { color: var(--oj-warning); }
.oj-diff.diff-3 { color: var(--oj-danger); }
.diff-pip {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.attempts-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 24px;
  padding: 0 9px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-family: var(--oj-font-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-gray-700);
  white-space: nowrap;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
  white-space: nowrap;
}

.lang-pill {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 9px;
  border-radius: 6px;
  background: var(--oj-primary-softer);
  border: 1px solid #e3e9ff;
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
  font-weight: 600;
  color: var(--oj-primary-deep);
  white-space: nowrap;
}

.row-time {
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: var(--oj-text-sub);
  white-space: nowrap;
}

.row-op {
  text-align: right;
}
.retry-btn {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  height: 29px;
  padding: 0 10px;
  border: 1px solid #d7e0ff;
  border-radius: 7px;
  background: var(--oj-primary-softer);
  color: var(--oj-primary);
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  transition: background var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease);
}
.retry-btn:hover {
  background: var(--oj-primary-soft);
  border-color: #b9cbff;
}

/* ---------- 空态 ---------- */
.errata-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 64px 24px 68px;
}
.empty-illustration {
  width: 84px;
  height: 84px;
  border-radius: 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at 50% 40%, #f0f5ff 0%, #f8faff 100%);
  border: 1px solid #e4ebff;
  color: var(--oj-primary);
  margin-bottom: 18px;
}
.empty-illustration.error {
  background: var(--oj-danger-soft);
  border-color: var(--oj-danger-border);
  color: var(--oj-danger);
}
.empty-title {
  margin: 0;
  font-size: 16.5px;
  font-weight: 680;
  letter-spacing: -0.01em;
  color: var(--oj-text);
}
.empty-desc {
  margin: 8px 0 22px;
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--oj-text-sub);
}
.go-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 38px;
  padding: 0 22px;
  border-radius: var(--oj-radius-md);
  background: var(--oj-primary);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  box-shadow: 0 4px 14px -4px rgba(40, 85, 255, 0.45);
  transition: background var(--oj-duration) var(--oj-ease);
}
.go-btn:hover {
  background: var(--oj-primary-hover);
}

@media (max-width: 1024px) {
  .errata-table {
    min-width: 880px;
  }
}

@media (max-width: 768px) {
  .errata {
    padding: 24px 16px 52px;
  }
  .errata-title {
    font-size: 26px;
  }
  .errata-sub {
    font-size: 13px;
  }
  .errata-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
    margin-bottom: 18px;
  }
  .head-badge {
    padding: 8px 12px;
    gap: 7px;
  }
  .badge-num {
    font-size: 19px;
  }
  .badge-unit {
    font-size: 12px;
  }
  .index-bar {
    padding: 12px 14px;
  }
  .index-note {
    font-size: 12px;
    line-height: 1.6;
  }
  .attempt-total {
    display: none;
  }

  .errata-scroll {
    overflow-x: visible;
  }
  .errata-table {
    min-width: 0;
  }
  .errata-cols {
    display: none;
  }
  .errata-list {
    padding: 4px 12px 8px;
  }
  .errata-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    padding: 14px 4px;
  }
  .row-problem {
    flex: 1 1 calc(100% - 104px);
  }
  .row-op {
    margin-left: auto;
  }
  .row-diff {
    order: 3;
  }
  .row-status {
    order: 4;
  }
  .row-attempts {
    order: 5;
  }
  .row-lang {
    order: 6;
  }
  .row-time {
    order: 7;
    margin-left: auto;
    font-size: 11.5px;
  }
}
</style>
