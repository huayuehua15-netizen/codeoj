<template>
  <div class="markdown-body" v-html="rendered"></div>
</template>

<script setup lang="ts">
// 题面 Markdown 渲染（论文 4.7：富文本渲染转义防 XSS）
import { computed } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

const props = defineProps<{ content?: string }>()

const rendered = computed(() => {
  if (!props.content) return ''
  marked.setOptions({ async: false })
  const html = marked.parse(props.content, { async: false }) as string
  // 白名单净化：剔除 script/on* 属性等注入面，仅保留安全标签。
  // 额外禁用 <style> 与 style 属性（DOMPurify 默认白名单会放行，
  // 题面可借此注入 CSS 覆盖页面元素做视觉伪造）；排版由本组件 scoped CSS 提供。
  return DOMPurify.sanitize(html, {
    FORBID_TAGS: ['style'],
    FORBID_ATTR: ['style'],
  })
})
</script>

<style scoped>
.markdown-body {
  line-height: 1.8;
  word-break: break-word;
  overflow-wrap: anywhere;
  font-family: var(--oj-font-sans);
  font-size: 14.5px;
  color: var(--oj-gray-700);
}

/* 标题：层次分明的字阶与留白 */
.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  font-family: var(--oj-font-sans);
  font-weight: 700;
  line-height: 1.42;
  letter-spacing: -0.018em;
  color: var(--oj-gray-900);
}
.markdown-body :deep(h1) {
  margin: 26px 0 12px;
  font-size: 22px;
}
.markdown-body :deep(h2) {
  margin: 26px 0 12px;
  padding-bottom: 7px;
  font-size: 18px;
  border-bottom: 1px solid var(--oj-border);
}
.markdown-body :deep(h3) {
  margin: 20px 0 9px;
  font-size: 15.5px;
  color: var(--oj-gray-800);
}
.markdown-body :deep(h4) {
  margin: 16px 0 8px;
  font-size: 14.5px;
  letter-spacing: 0;
  color: var(--oj-gray-800);
}
.markdown-body :deep(h1:first-child),
.markdown-body :deep(h2:first-child),
.markdown-body :deep(h3:first-child) {
  margin-top: 4px;
}

/* 段落与强调 */
.markdown-body :deep(p) {
  margin: 11px 0;
  font-size: 14.5px;
  line-height: 1.8;
  color: var(--oj-gray-700);
}
.markdown-body :deep(p:first-child) {
  margin-top: 0;
}
.markdown-body :deep(strong) {
  font-weight: 700;
  color: var(--oj-gray-900);
}

/* 行内代码 */
.markdown-body :deep(code) {
  padding: 2px 5px;
  border: 0;
  border-radius: 4px;
  background: #f1f4f8;
  color: var(--oj-primary);
  font-family: var(--oj-font-mono);
  font-size: 0.88em;
  line-height: 1.6;
  word-break: break-word;
}

/* 块级代码 */
.markdown-body :deep(pre) {
  margin: 15px 0;
  padding: 16px 18px;
  border-radius: 10px;
  background: var(--oj-code-bg);
  color: var(--oj-code-text);
  border: 1px solid var(--oj-code-border);
  overflow-x: auto;
  max-width: 100%;
}
.markdown-body :deep(pre code) {
  display: block;
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: inherit;
  font-size: 13px;
  line-height: 1.75;
  word-break: normal;
  overflow-wrap: normal;
}
.markdown-body :deep(pre strong),
.markdown-body :deep(pre code strong) {
  color: inherit;
  font-weight: 700;
}

/* 列表 */
.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 10px 0;
  padding-left: 24px;
}
.markdown-body :deep(li) {
  margin: 5px 0;
  font-size: 14.5px;
  line-height: 1.78;
  color: var(--oj-gray-700);
  padding-left: 2px;
}
.markdown-body :deep(li::marker) {
  color: var(--oj-primary);
  font-weight: 600;
}
.markdown-body :deep(li > ul),
.markdown-body :deep(li > ol) {
  margin: 4px 0;
}

/* 引用块：品牌蓝竖条 + 浅蓝底 */
.markdown-body :deep(blockquote) {
  margin: 14px 0;
  padding: 11px 16px;
  border-left: 3px solid var(--oj-primary);
  border-radius: 0 9px 9px 0;
  background: var(--oj-primary-softer);
  color: var(--oj-gray-700);
  font-style: normal;
}
.markdown-body :deep(blockquote p) {
  margin: 4px 0;
  color: var(--oj-gray-700);
}
.markdown-body :deep(blockquote > :first-child) {
  margin-top: 0;
}
.markdown-body :deep(blockquote > :last-child) {
  margin-bottom: 0;
}

/* 链接与分隔线 */
.markdown-body :deep(a) {
  color: var(--oj-primary);
  text-decoration: underline;
  text-decoration-color: rgba(40, 85, 255, 0.3);
  text-underline-offset: 3px;
  transition: text-decoration-color var(--oj-duration) var(--oj-ease);
}
.markdown-body :deep(a:hover) {
  text-decoration-color: var(--oj-primary);
}
.markdown-body :deep(hr) {
  border: 0;
  border-top: 1px solid var(--oj-border);
  margin: 24px 0;
}

/* 表格：圆角外框 + 浅灰表头，单元格自动换行防止窄屏撑破 */
.markdown-body :deep(table) {
  width: 100%;
  max-width: 100%;
  margin: 16px 0;
  border-collapse: separate;
  border-spacing: 0;
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  font-size: 13.5px;
  table-layout: auto;
}
.markdown-body :deep(th),
.markdown-body :deep(td) {
  padding: 10px 14px;
  border: 0;
  border-bottom: 1px solid var(--oj-border);
  border-right: 1px solid var(--oj-border);
  text-align: left;
  vertical-align: top;
  line-height: 1.65;
  overflow-wrap: break-word;
}
.markdown-body :deep(th:last-child),
.markdown-body :deep(td:last-child) {
  border-right: 0;
}
.markdown-body :deep(tr:last-child td) {
  border-bottom: 0;
}
.markdown-body :deep(thead tr:first-child th:first-child) {
  border-top-left-radius: 9px;
}
.markdown-body :deep(thead tr:first-child th:last-child) {
  border-top-right-radius: 9px;
}
.markdown-body :deep(tbody:first-child tr:first-child th:first-child),
.markdown-body :deep(table > tr:first-child th:first-child),
.markdown-body :deep(table > tr:first-child td:first-child) {
  border-top-left-radius: 9px;
}
.markdown-body :deep(tbody:first-child tr:first-child th:last-child),
.markdown-body :deep(table > tr:first-child th:last-child),
.markdown-body :deep(table > tr:first-child td:last-child) {
  border-top-right-radius: 9px;
}
.markdown-body :deep(tr:last-child td:first-child) {
  border-bottom-left-radius: 9px;
}
.markdown-body :deep(tr:last-child td:last-child) {
  border-bottom-right-radius: 9px;
}
.markdown-body :deep(th) {
  background: #f8fafc;
  font-family: var(--oj-font-sans);
  font-size: 12.5px;
  font-weight: 650;
  letter-spacing: 0;
  color: var(--oj-gray-700);
}
@media (max-width: 560px) {
  .markdown-body :deep(th),
  .markdown-body :deep(td) {
    padding: 8px 10px;
    font-size: 12.5px;
  }
}

.markdown-body :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 10px;
}

/* 嵌入式交互控件 */
.markdown-body :deep(select) {
  appearance: none;
  margin: 4px 6px 4px 0;
  padding: 7px 32px 7px 12px;
  border: 1px solid var(--oj-border);
  border-radius: 8px;
  background: var(--oj-card)
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='12' viewBox='0 0 24 24' fill='none' stroke='%232855ff' stroke-width='2.2'%3E%3Cpath d='M6 9l6 6 6-6'/%3E%3C/svg%3E")
    no-repeat right 10px center;
  font-size: 13.5px;
  font-family: var(--oj-font-sans);
  color: var(--oj-text);
  cursor: pointer;
  transition: border-color var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.markdown-body :deep(select:hover) {
  border-color: var(--oj-border-strong);
}
.markdown-body :deep(select:focus) {
  outline: none;
  border-color: var(--oj-primary);
  box-shadow: var(--oj-ring-primary);
}
.markdown-body :deep(input[type='text']),
.markdown-body :deep(input:not([type])) {
  margin: 4px 6px 4px 0;
  padding: 7px 12px;
  border: 1px solid var(--oj-border);
  border-radius: 8px;
  font-size: 13.5px;
  font-family: inherit;
  background: var(--oj-card);
  color: var(--oj-text);
  transition: border-color var(--oj-duration) var(--oj-ease), box-shadow var(--oj-duration) var(--oj-ease);
}
.markdown-body :deep(input:focus) {
  outline: none;
  border-color: var(--oj-primary);
  box-shadow: var(--oj-ring-primary);
}
.markdown-body :deep(button) {
  margin: 4px 6px 4px 0;
  padding: 7px 16px;
  border: 1px solid var(--oj-primary);
  border-radius: 8px;
  background: var(--oj-primary);
  color: var(--oj-white);
  font-size: 13px;
  font-weight: 600;
  font-family: var(--oj-font-sans);
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), border-color var(--oj-duration) var(--oj-ease);
}
.markdown-body :deep(button:hover) {
  background: var(--oj-primary-hover);
  border-color: var(--oj-primary-hover);
}
.markdown-body :deep(details) {
  margin: 14px 0;
  border: 1px solid var(--oj-border);
  border-radius: 10px;
  padding: 12px 16px;
  background: var(--oj-gray-50);
}
.markdown-body :deep(summary) {
  color: var(--oj-primary);
  font-weight: 650;
  font-size: 14px;
  cursor: pointer;
  user-select: none;
}
.markdown-body :deep(summary + *) {
  margin-top: 10px;
}
</style>
