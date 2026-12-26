<template>
  <AdminShell
    title="判题队列监控"
    description="查看判题队列积压与今日吞吐，用于排查拥堵。"
  >
    <template #actions>
      <el-button :loading="loading" @click="load">
        <svg class="btn-icon" :class="{ spinning: loading }" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M20 11a8 8 0 1 0-2.3 5.7" /><path d="M20 5v6h-6" />
        </svg>
        刷新
      </el-button>
    </template>

    <div v-loading="loading" class="queue-dashboard">
      <!-- KPI 指标卡 -->
      <div class="monitor">
        <div class="monitor-cell" :class="backlogClass">
          <div class="cell-top">
            <span class="metric-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M4 6h16M4 12h11M4 18h7" /><circle cx="19" cy="17" r="2.5" />
              </svg>
            </span>
            <span class="status-tag" :class="backlogClass">
              <i class="tag-dot" aria-hidden="true" />{{ backlogState }}
            </span>
          </div>
          <div class="metric-body">
            <span class="monitor-label">判题积压</span>
            <span class="monitor-num">{{ status ? status.backlog : '—' }}</span>
          </div>
          <p class="monitor-hint">{{ backlogHint }}</p>
        </div>

        <div class="monitor-cell">
          <div class="cell-top">
            <span class="metric-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="8.5" /><path d="M12 7.5V12l3 2" />
              </svg>
            </span>
            <span class="status-tag tag-neutral">今日累计</span>
          </div>
          <div class="metric-body">
            <span class="monitor-label">今日已判题</span>
            <span class="monitor-num num-ink">{{ status ? status.judgedToday : '—' }}</span>
          </div>
          <p class="monitor-hint">自今日 00:00 起累计完成的判题任务数</p>
        </div>

        <div class="monitor-cell" :class="{ 'is-alarm': status && status.judgeInstances === 0 }">
          <div class="cell-top">
            <span class="metric-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <rect x="3" y="4" width="18" height="6" rx="1.6" /><rect x="3" y="14" width="18" height="6" rx="1.6" /><path d="M7 7h.01M7 17h.01" />
              </svg>
            </span>
            <span class="status-tag" :class="status && status.judgeInstances === 0 ? 'is-busy' : 'is-idle'">
              <i class="tag-dot" aria-hidden="true" />{{ status && status.judgeInstances === 0 ? '无在线实例' : '实例在线' }}
            </span>
          </div>
          <div class="metric-body">
            <span class="monitor-label">判题实例数</span>
            <span class="monitor-num num-ink">{{ status ? status.judgeInstances : '—' }}</span>
          </div>
          <p class="monitor-hint">{{ instancesHint }}</p>
        </div>
      </div>

      <!-- 状态与刷新说明卡 -->
      <section class="status-card">
        <div class="status-card-head">
          <div class="status-head-left">
            <span class="head-title-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z" /><path d="M12 12l8-4.5M12 12v9M12 12L4 7.5" />
              </svg>
            </span>
            <div>
              <h3 class="status-card-title">队列运行状态</h3>
              <p class="status-card-sub">指标来自判题服务与 Redis 实时心跳汇总</p>
            </div>
          </div>
          <span class="refresh-pill" :class="{ 'is-loading': loading }">
            <i class="pill-dot" aria-hidden="true" />
            {{ loading ? '正在拉取最新状态…' : '监控数据正常同步' }}
          </span>
        </div>

        <div class="status-list">
          <div class="status-row">
            <div class="row-label">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="12" cy="12" r="8.5" /><path d="M12 7.5V12l3 2" />
              </svg>
              最后更新时间
            </div>
            <div class="row-value">
              <span v-if="status?.queriedAt" class="mono queried-time">{{ status.queriedAt }}</span>
              <span v-else class="text-muted">尚未获取查询时间</span>
              <span v-if="status?.queriedAt" class="lag-badge">缓存最多滞后 30s</span>
            </div>
          </div>

          <div class="status-row">
            <div class="row-label">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M20 11a8 8 0 1 0-2.3 5.7" /><path d="M20 5v6h-6" />
              </svg>
              数据刷新策略
            </div>
            <div class="row-value text-value">服务端每 30 秒刷新一次缓存；点击右上角「刷新」立即拉取最新快照</div>
          </div>

          <div class="status-row">
            <div class="row-label">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M4 6h16M4 12h11M4 18h7" />
              </svg>
              积压统计口径
            </div>
            <div class="row-value text-value">统计队列中尚未被消费者取走的任务（不含已取走未确认的）</div>
          </div>

          <div class="status-row">
            <div class="row-label">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z" />
              </svg>
              吞吐参考
            </div>
            <div class="row-value text-value">
              <template v-if="status">
                在线 <b class="mono">{{ status.judgeInstances }}</b> 个判题实例 · 今日已完成
                <b class="mono">{{ status.judgedToday }}</b> 次判题
              </template>
              <span v-else class="text-muted">等待首次查询返回</span>
            </div>
          </div>
        </div>

        <div class="status-foot">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <circle cx="12" cy="12" r="9" /><path d="M12 8h.01M11 12h1v4h1" />
          </svg>
          <span>积压量统计的是队列中尚未被消费者取走的任务，每 30 秒刷新一次缓存。</span>
        </div>
      </section>
    </div>
  </AdminShell>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getQueueStatus } from '@/api/admin'
import AdminShell from '@/components/AdminShell.vue'

const status = ref<Awaited<ReturnType<typeof getQueueStatus>>>()
const loading = ref(false)

/** 积压量分档：0 空闲、<10 正常、>=10 拥堵，颜色跟着变 */
const backlogClass = computed(() => {
  const backlog = status.value?.backlog ?? 0
  if (backlog === 0) return 'is-idle'
  if (backlog < 10) return 'is-normal'
  return 'is-busy'
})

const backlogState = computed(() => {
  const backlog = status.value?.backlog ?? 0
  if (!status.value) return '读取中'
  if (backlog === 0) return '空闲'
  if (backlog < 10) return '正常'
  return '拥堵'
})

const backlogHint = computed(() => {
  if (!status.value) return '加载中…'
  const backlog = status.value.backlog
  if (backlog === 0) return '队列空闲，没有等待中的任务'
  if (backlog < 10) return '有少量任务排队，属正常波动'
  return '积压较多，请检查判题实例是否在线'
})

const instancesHint = computed(() => {
  if (!status.value) return '来自 Redis 心跳统计'
  return status.value.judgeInstances === 0
    ? '当前没有在线实例，提交将一直排队'
    : '来自 Redis 心跳统计，0 表示判题服务未启动'
})

async function load() {
  loading.value = true
  try {
    status.value = await getQueueStatus()
  } catch {
    // 拦截器已提示具体错误；清空后界面回到“读取中”，避免把上一轮旧数据当成实时状态
    status.value = undefined
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.queue-dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-height: 320px;
}
.btn-icon {
  margin-right: 5px;
}
.btn-icon.spinning {
  animation: spin 1s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}

/* ---------- KPI 指标卡 ---------- */
.monitor {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}
.monitor-cell {
  display: flex;
  flex-direction: column;
  padding: 20px 22px 18px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  position: relative;
  overflow: hidden;
  transition: border-color var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.monitor-cell:hover {
  border-color: var(--oj-border-strong);
  box-shadow: var(--oj-shadow);
}
.monitor-cell::before {
  content: '';
  position: absolute;
  left: 22px;
  right: 22px;
  top: 0;
  height: 2px;
  border-radius: 0 0 4px 4px;
  background: transparent;
}
.monitor-cell.is-idle::before {
  background: var(--oj-success);
}
.monitor-cell.is-normal::before {
  background: var(--oj-warning);
}
.monitor-cell.is-busy::before,
.monitor-cell.is-alarm::before {
  background: var(--oj-danger);
}

.cell-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 16px;
}
.metric-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  flex-shrink: 0;
}
.monitor-cell.is-idle .metric-icon {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.monitor-cell.is-normal .metric-icon {
  background: var(--oj-warning-soft);
  color: var(--oj-warning);
}
.monitor-cell.is-busy .metric-icon,
.monitor-cell.is-alarm .metric-icon {
  background: var(--oj-danger-soft);
  color: var(--oj-danger);
}

.status-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 24px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}
.tag-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.status-tag.is-idle {
  background: var(--oj-success-soft);
  color: var(--oj-success);
}
.status-tag.is-normal {
  background: var(--oj-warning-soft);
  color: var(--oj-warning);
}
.status-tag.is-busy {
  background: var(--oj-danger-soft);
  color: var(--oj-danger);
}
.status-tag.tag-neutral {
  background: var(--oj-gray-100);
  color: var(--oj-text-sub);
}

.metric-body {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.monitor-label {
  font-size: 13px;
  font-weight: 550;
  color: var(--oj-text-sub);
}
.monitor-num {
  font-family: var(--oj-font-mono);
  font-size: 36px;
  font-weight: 650;
  line-height: 1.15;
  letter-spacing: -0.03em;
  font-variant-numeric: tabular-nums;
  color: var(--oj-ink);
}
.monitor-num.num-ink {
  color: var(--oj-ink);
}
.monitor-cell.is-idle .monitor-num {
  color: var(--oj-success);
}
.monitor-cell.is-normal .monitor-num {
  color: var(--oj-warning);
}
.monitor-cell.is-busy .monitor-num,
.monitor-cell.is-alarm .monitor-num {
  color: var(--oj-danger);
}
.monitor-hint {
  margin: 12px 0 0;
  padding-top: 11px;
  border-top: 1px solid var(--oj-gray-100);
  font-size: 12px;
  line-height: 1.65;
  color: var(--oj-text-sub);
}

/* ---------- 状态信息卡 ---------- */
.status-card {
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
  overflow: hidden;
}
.status-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 16px 22px;
  background: #fbfcfe;
  border-bottom: 1px solid var(--oj-border);
}
.status-head-left {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}
.head-title-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  flex-shrink: 0;
}
.status-card-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 680;
  color: var(--oj-text);
}
.status-card-sub {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--oj-text-sub);
}
.refresh-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 26px;
  padding: 0 11px;
  border-radius: 999px;
  background: var(--oj-success-soft);
  color: var(--oj-success);
  font-size: 12px;
  font-weight: 600;
}
.refresh-pill.is-loading {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
}
.pill-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.status-list {
  padding: 4px 22px;
}
.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px 24px;
  padding: 14px 0;
  border-bottom: 1px solid var(--oj-gray-100);
}
.status-row:last-child {
  border-bottom: 0;
}
.row-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 550;
  color: var(--oj-text-sub);
  flex-shrink: 0;
}
.row-label svg {
  color: var(--oj-text-weak);
}
.row-value {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 10px;
  font-size: 13px;
  color: var(--oj-text);
}
.text-value {
  font-size: 12.5px;
  color: var(--oj-gray-700);
}
.text-value b {
  font-size: 13px;
  color: var(--oj-text);
  font-weight: 650;
}
.queried-time {
  font-size: 12.5px;
  font-weight: 550;
  color: var(--oj-text);
}
.lag-badge {
  padding: 2px 8px;
  border-radius: 6px;
  background: var(--oj-gray-100);
  font-size: 11.5px;
  color: var(--oj-text-sub);
}
.text-muted {
  font-size: 12.5px;
  color: var(--oj-text-weak);
}
.status-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 22px;
  background: #fbfcfe;
  border-top: 1px solid var(--oj-border);
  font-size: 12px;
  color: var(--oj-text-sub);
}
.status-foot svg {
  flex-shrink: 0;
  color: var(--oj-text-weak);
}

@media (max-width: 960px) {
  .monitor {
    grid-template-columns: 1fr;
    gap: 12px;
  }
  .monitor-cell {
    padding: 18px 18px 16px;
  }
  .cell-top {
    margin-bottom: 12px;
  }
}
@media (max-width: 640px) {
  .status-card-head,
  .status-list,
  .status-foot {
    padding-left: 16px;
    padding-right: 16px;
  }
  .status-row {
    align-items: flex-start;
    flex-direction: column;
    gap: 6px;
  }
  .row-value {
    justify-content: flex-start;
  }
}
</style>
