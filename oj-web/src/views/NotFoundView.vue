<template>
  <div class="nf-page">
    <div class="nf-frame">
      <div class="nf-emblem" aria-hidden="true">
        <span class="nf-emblem-ring" />
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5M8.5 11h5" />
        </svg>
      </div>

      <p class="nf-code">404</p>
      <h1 class="nf-title">页面走丢了</h1>
      <p class="nf-desc">你访问的地址不存在或已被移动。</p>

      <div class="nf-actions">
        <el-button type="primary" size="large" class="nf-btn" @click="router.replace('/')">回到首页</el-button>
        <el-button size="large" class="nf-btn" @click="router.push('/problems')">浏览题库</el-button>
      </div>

      <div v-if="displayPath" class="nf-attempted">
        <span class="nf-path-label">访问路径</span>
        <code class="nf-path-code">{{ displayPath }}</code>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

// 路径过长时截断展示，避免撑破卡片布局
const displayPath = computed(() => {
  const full = route?.fullPath || ''
  return full.length > 72 ? `${full.slice(0, 70)}…` : full
})
</script>

<style scoped>
.nf-page {
  min-height: calc(100vh - 210px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 20px 64px;
}

.nf-frame {
  width: min(520px, 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.nf-emblem {
  position: relative;
  width: 54px;
  height: 54px;
  border-radius: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  color: var(--oj-primary);
  box-shadow: var(--oj-shadow);
  margin-bottom: 8px;
}
.nf-emblem-ring {
  position: absolute;
  inset: -9px;
  border-radius: 22px;
  border: 1px dashed rgba(40, 85, 255, 0.25);
  pointer-events: none;
}

.nf-code {
  margin: 14px 0 0;
  font-family: var(--oj-font-sans);
  font-size: 132px;
  font-weight: 800;
  line-height: 1.05;
  letter-spacing: -0.055em;
  background: linear-gradient(135deg, #2855ff 0%, #5b84ff 55%, #7fa3ff 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  user-select: none;
}

.nf-title {
  margin: 12px 0 0;
  font-family: var(--oj-font-sans);
  font-size: 28px;
  font-weight: 720;
  line-height: 1.3;
  letter-spacing: -0.03em;
  color: var(--oj-text);
}

.nf-desc {
  margin: 10px 0 0;
  font-size: 14px;
  line-height: 1.8;
  color: var(--oj-text-sub);
}

.nf-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 30px;
}
.nf-btn {
  min-width: 124px;
  border-radius: var(--oj-radius-md) !important;
  font-weight: 600 !important;
}
.nf-actions .nf-btn + .nf-btn {
  margin-left: 0;
}

.nf-attempted {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  max-width: 100%;
  margin-top: 32px;
  padding: 8px 14px;
  border-radius: 9px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  box-shadow: var(--oj-shadow-sm);
}
.nf-path-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-sub);
  flex-shrink: 0;
}
.nf-path-code {
  font-family: var(--oj-font-mono);
  font-size: 12px;
  color: var(--oj-gray-700);
  background: transparent;
  padding: 0;
  word-break: break-all;
  text-align: left;
}

@media (max-width: 560px) {
  .nf-page {
    padding: 40px 16px 56px;
  }
  .nf-code {
    font-size: 100px;
  }
  .nf-title {
    font-size: 24px;
  }
  .nf-actions {
    width: 100%;
    gap: 10px;
    margin-top: 26px;
  }
  .nf-btn {
    flex: 1;
    min-width: 0;
  }
}
</style>
