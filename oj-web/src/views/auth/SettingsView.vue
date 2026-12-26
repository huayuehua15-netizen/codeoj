<template>
  <div class="settings-page">
    <header class="settings-head">
      <div>
        <h1>账号设置</h1>
        <p class="settings-sub">
          管理公开资料、登录安全与在线编辑器偏好。账号资料写回服务端，编辑器偏好只保存在当前浏览器。
        </p>
      </div>
      <router-link class="back-link" to="/profile">
        <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M19 12H5M11 18l-6-6 6-6" />
        </svg>
        返回个人中心
      </router-link>
    </header>

    <section class="identity-strip" aria-label="当前账号与头像">
      <div class="identity-left">
        <button
          class="avatar-button"
          type="button"
          :disabled="uploadingAvatar"
          aria-label="更换头像"
          @click="avatarInput?.click()"
        >
          <img v-if="avatarUrl" class="avatar avatar-img" :src="avatarUrl" alt="我的头像" />
          <span v-else class="avatar">{{ initial }}</span>
          <span class="avatar-mask" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M14.5 4h-5L7.8 6.5H4.5A2.5 2.5 0 0 0 2 9v8a2.5 2.5 0 0 0 2.5 2.5h15A2.5 2.5 0 0 0 22 17V9a2.5 2.5 0 0 0-2.5-2.5h-3.3L14.5 4z" />
              <circle cx="12" cy="12.5" r="3.5" />
            </svg>
            <span>{{ uploadingAvatar ? '上传中…' : '更换' }}</span>
          </span>
        </button>
        <input
          ref="avatarInput"
          type="file"
          accept="image/png,image/jpeg,image/webp"
          class="visually-hidden"
          tabindex="-1"
          @change="onAvatarFile"
        />
        <div class="identity-copy">
          <div class="identity-name">
            <strong>{{ userStore.username || '未登录' }}</strong>
            <span class="role-text">{{ roleLabel }}</span>
            <span class="identity-state"><i aria-hidden="true" />已登录</span>
          </div>
          <p class="identity-meta">
            <span class="mono">ID #{{ info?.userId ?? userStore.userId }}</span>
            <span class="sep" aria-hidden="true">·</span>
            <span>{{ info?.email || '邮箱未设置' }}</span>
          </p>
        </div>
      </div>
      <div class="avatar-upload-side">
        <el-button :loading="uploadingAvatar" :disabled="uploadingAvatar" @click="avatarInput?.click()">
          上传头像
        </el-button>
        <p class="avatar-hint">支持 JPG / PNG / WebP 图片，原图大小不超过 5MB</p>
      </div>
    </section>

    <div class="settings-layout">
      <nav class="settings-nav" aria-label="设置分区">
        <p class="nav-caption">设置导航</p>
        <button
          v-for="item in SECTION_LINKS"
          :key="item.id"
          type="button"
          class="settings-nav-link"
          :class="{ active: activeSection === item.id }"
          :aria-current="activeSection === item.id ? 'location' : undefined"
          @click="jumpTo(item.id)"
        >
          <svg v-if="item.id === 'account'" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <circle cx="12" cy="8" r="3.5" /><path d="M5 20a7 7 0 0 1 14 0" />
          </svg>
          <svg v-else-if="item.id === 'security'" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <rect x="4.5" y="10.5" width="15" height="10" rx="2" /><path d="M8 10.5V7a4 4 0 0 1 8 0v3.5" /><line x1="12" y1="14.5" x2="12" y2="17" />
          </svg>
          <svg v-else-if="item.id === 'editor'" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <polyline points="16 18 22 12 16 6" /><polyline points="8 6 2 12 8 18" /><line x1="14.5" y1="4" x2="9.5" y2="20" />
          </svg>
          <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <ellipse cx="12" cy="5.5" rx="7.5" ry="3" /><path d="M4.5 5.5v13c0 1.66 3.36 3 7.5 3s7.5-1.34 7.5-3v-13" /><path d="M4.5 12c0 1.66 3.36 3 7.5 3s7.5-1.34 7.5-3" />
          </svg>
          <span>{{ item.label }}</span>
        </button>
      </nav>

      <main class="settings-main">
        <section id="account" class="settings-panel">
          <div class="panel-head">
            <div>
              <h2>账号资料</h2>
              <p class="panel-desc">公开昵称、联系邮箱与个人主页签名。用户名与账号角色由平台分配，不可自行修改。</p>
            </div>
          </div>

          <div class="field-grid">
            <label class="field">
              <span class="field-label">用户名</span>
              <el-input :model-value="userStore.username" disabled />
            </label>
            <label class="field">
              <span class="field-label">账号角色</span>
              <el-input :model-value="roleLabel" disabled />
            </label>
          </div>

          <label class="field">
            <span class="field-label">邮箱 <small>用于账号通知与找回，可留空</small></span>
            <el-input v-model="email" placeholder="example@example.com" autocomplete="off" name="oj-email" />
          </label>

          <label class="field">
            <span class="field-label">个性签名 <small>展示在个人中心，1–200 字</small></span>
            <el-input
              v-model="signature"
              type="textarea"
              :rows="3"
              maxlength="200"
              show-word-limit
              placeholder="一句话介绍自己"
            />
          </label>

          <div class="panel-actions">
            <el-button type="primary" :loading="savingProfile" :disabled="!profileDirty" @click="saveProfile">
              保存资料
            </el-button>
            <span class="action-hint">修改邮箱后建议重新登录，确保新联系方式生效。</span>
          </div>
        </section>

        <section id="security" class="settings-panel">
          <div class="panel-head">
            <div>
              <h2>登录安全</h2>
              <p class="panel-desc">定期更换密码有助于保护账号安全。密码修改成功后当前令牌立即失效。</p>
            </div>
          </div>

          <div class="field-grid">
            <label class="field">
              <span class="field-label">原密码</span>
              <el-input v-model="pwdForm.oldPassword" type="password" show-password autocomplete="current-password" />
            </label>
            <label class="field">
              <span class="field-label">新密码 <small>6–32 位</small></span>
              <el-input v-model="pwdForm.newPassword" type="password" show-password autocomplete="new-password" />
            </label>
          </div>
          <label class="field">
            <span class="field-label">确认新密码</span>
            <el-input v-model="pwdForm.confirm" type="password" show-password autocomplete="new-password" />
          </label>

          <div class="security-note">
            <span class="note-mark" aria-hidden="true">!</span>
            <span>修改密码成功后当前登录状态会立即失效，需要重新登录。请确保新密码没有在其他地方复用。</span>
          </div>

          <div class="panel-actions">
            <el-button type="primary" :loading="savingPwd" @click="savePassword">修改密码</el-button>
          </div>

          <div class="session-row">
            <div>
              <p class="session-title">当前会话</p>
              <p class="session-sub">退出后该令牌进入黑名单，需要重新登录才能继续提交。</p>
            </div>
            <el-button plain @click="signOut">退出登录</el-button>
          </div>
        </section>

        <section id="editor" class="settings-panel">
          <div class="panel-head">
            <div>
              <h2>编辑器偏好</h2>
              <p class="panel-desc">自定义题目详情页在线代码编辑器的默认语言、字号与缩进方式，修改后立即生效。</p>
            </div>
          </div>

          <div class="pref-list">
            <div class="setting-row">
              <div class="setting-copy">
                <span class="setting-label">默认语言</span>
                <p class="setting-desc">进入题目详情页时默认选中的编程语言</p>
              </div>
              <div class="setting-control">
                <el-select v-model="prefs.defaultLanguage" class="lang-select" aria-label="默认编程语言">
                  <el-option v-for="item in LANGUAGE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </div>
            </div>

            <div class="setting-row">
              <div class="setting-copy">
                <span class="setting-label">编辑器字号</span>
                <p class="setting-desc">调整代码字号，范围为 {{ FONT_SIZE_MIN }}–{{ FONT_SIZE_MAX }}px</p>
              </div>
              <div class="setting-control range-control">
                <span class="pref-value mono tabular">{{ prefs.fontSize }}<small>px</small></span>
                <div class="range-row">
                  <el-slider v-model="prefs.fontSize" :min="FONT_SIZE_MIN" :max="FONT_SIZE_MAX" :step="1" :show-tooltip="false" />
                </div>
              </div>
            </div>

            <div class="setting-row">
              <div class="setting-copy">
                <span class="setting-label">缩进宽度</span>
                <p class="setting-desc">每次按下 Tab 键插入的空格数量</p>
              </div>
              <div class="setting-control">
                <el-radio-group v-model="prefs.tabSize" aria-label="缩进宽度">
                  <el-radio v-for="size in TAB_SIZE_OPTIONS" :key="size" :value="size">{{ size }} 空格</el-radio>
                </el-radio-group>
              </div>
            </div>

            <div class="setting-row">
              <div class="setting-copy">
                <span class="setting-label">自动换行</span>
                <p class="setting-desc">代码超出一行宽度时自动折行显示</p>
              </div>
              <div class="setting-control">
                <el-switch v-model="prefs.wordWrap" />
              </div>
            </div>

            <div class="setting-row">
              <div class="setting-copy">
                <span class="setting-label">代码地图</span>
                <p class="setting-desc">在编辑器右侧显示代码缩略导航条</p>
              </div>
              <div class="setting-control">
                <el-switch v-model="prefs.minimap" />
              </div>
            </div>
          </div>

          <div class="editor-preview">
            <div class="preview-head">
              <span>编辑器预览</span>
              <span class="mono">{{ prefs.fontSize }}px · 缩进 {{ prefs.tabSize }}{{ prefs.wordWrap ? ' · 自动换行' : '' }}</span>
            </div>
            <pre
              class="preview-code"
              :class="{ wrap: prefs.wordWrap }"
              :style="{ fontSize: `${prefs.fontSize}px`, tabSize: String(prefs.tabSize) }"
            >{{ previewCode }}</pre>
          </div>

          <div class="panel-actions">
            <el-button plain @click="resetPrefs">恢复默认偏好</el-button>
            <span class="action-hint">修改后立即作用于题目详情页的编辑器，无需刷新。</span>
          </div>
        </section>

        <section id="local" class="settings-panel">
          <div class="panel-head">
            <div>
              <h2>本地数据</h2>
              <p class="panel-desc">管理仅保存在当前浏览器中的偏好数据，或重新同步服务端账号信息。</p>
            </div>
          </div>
          <div class="local-row">
            <p class="local-copy">
              编辑器偏好保存在当前浏览器的 localStorage 中，不会同步到其他设备，也不会写入用户数据库。
              清除浏览器站点数据后会回到默认值。
            </p>
            <div class="local-actions">
              <el-button plain @click="refreshInfo">刷新账号资料</el-button>
              <el-button plain @click="resetPrefs">恢复默认</el-button>
            </div>
          </div>
        </section>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  changePassword,
  getUserInfo,
  logout,
  updateAvatar,
  updateEmail,
  updateSignature,
  type LoginVO,
} from '@/api/auth'
import { disconnectWs } from '@/api/ws'
import { useUserStore } from '@/stores/user'
import { usePreferencesStore } from '@/stores/preferences'
import { cropToSquareDataUrl } from '@/utils/avatar'
import { LANGUAGE_OPTIONS } from '@/utils/status'
import { FONT_SIZE_MAX, FONT_SIZE_MIN, TAB_SIZE_OPTIONS } from '@/utils/preferences'

const router = useRouter()
const userStore = useUserStore()
const prefs = usePreferencesStore()

/** 左侧分区导航：滚动时高亮当前分区，而不是永久高亮第一项 */
const SECTION_LINKS = [
  { id: 'account', no: '01', label: '账号资料' },
  { id: 'security', no: '02', label: '登录安全' },
  { id: 'editor', no: '03', label: '编辑器偏好' },
  { id: 'local', no: '04', label: '本地数据' },
] as const

type SectionId = (typeof SECTION_LINKS)[number]['id']
const activeSection = ref<SectionId>('account')
let scrollRaf = 0

/** 以视口上方 120px 为基准线：最后一个越过基准线的分区就是当前分区 */
function updateActiveSection() {
  let current: SectionId = SECTION_LINKS[0].id
  for (const item of SECTION_LINKS) {
    const el = document.getElementById(item.id)
    if (!el) continue
    if (el.getBoundingClientRect().top <= 120) current = item.id
  }
  const reachedBottom =
    window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 4
  if (reachedBottom) current = SECTION_LINKS[SECTION_LINKS.length - 1].id
  activeSection.value = current
}

/** 点击分区导航：立即高亮 + 平滑滚动。不用 <a href="#id">——它会往 URL 里塞 hash，
 *  刷新/回退行为变怪；scroll-spy（onScroll）仍以实际滚动位置为准。 */
function jumpTo(id: SectionId) {
  activeSection.value = id
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function onScroll() {
  if (scrollRaf) return
  scrollRaf = requestAnimationFrame(() => {
    scrollRaf = 0
    updateActiveSection()
  })
}

const info = ref<LoginVO>()
const email = ref('')
const signature = ref('')
const initialEmail = ref('')
const initialSignature = ref('')
const savingProfile = ref(false)
const savingPwd = ref(false)
const uploadingAvatar = ref(false)
const avatarInput = ref<HTMLInputElement>()

const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const previewCode = `#include <iostream>

int main() {
    std::cout << "Hello, CodeOJ" << std::endl;
    return 0;
}`

const initial = computed(() => (userStore.username || '?').slice(0, 1).toUpperCase())
const avatarUrl = computed(() => userStore.avatar || info.value?.avatar || '')
const roleLabel = computed(() => (userStore.isAdmin ? '管理员' : '普通用户'))
const profileDirty = computed(
  () => email.value.trim() !== initialEmail.value || signature.value.trim() !== initialSignature.value,
)

async function load() {
  const data = await getUserInfo()
  info.value = data
  email.value = data.email || ''
  signature.value = data.signature || ''
  initialEmail.value = email.value
  initialSignature.value = signature.value
}

onMounted(() => {
  load().catch(() => ElMessage.error('账号资料加载失败，请稍后重试'))
  updateActiveSection()
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', onScroll)
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', onScroll)
  if (scrollRaf) cancelAnimationFrame(scrollRaf)
})

async function saveProfile() {
  if (!profileDirty.value) return
  const nextEmail = email.value.trim()
  const nextSignature = signature.value.trim()

  if (nextEmail && !EMAIL_RE.test(nextEmail)) {
    ElMessage.warning('请输入合法的邮箱地址')
    return
  }
  if (nextEmail !== initialEmail.value && !nextEmail) {
    ElMessage.warning('邮箱不能清空；如需更换请联系管理员')
    return
  }
  if (nextSignature !== initialSignature.value && !nextSignature) {
    ElMessage.warning('个性签名不能为空')
    return
  }

  savingProfile.value = true
  try {
    if (nextEmail !== initialEmail.value) await updateEmail(nextEmail)
    if (nextSignature !== initialSignature.value) await updateSignature(nextSignature)
    const refreshed = await getUserInfo()
    info.value = refreshed
    initialEmail.value = nextEmail
    initialSignature.value = nextSignature
    ElMessage.success('账号资料已更新')
  } finally {
    savingProfile.value = false
  }
}

async function onAvatarFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/^image\/(png|jpeg|webp)$/.test(file.type)) {
    ElMessage.warning('仅支持 PNG / JPG / WebP 图片')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('原图请控制在 5MB 以内')
    return
  }

  uploadingAvatar.value = true
  try {
    let dataUrl: string
    try {
      dataUrl = await cropToSquareDataUrl(file)
    } catch {
      ElMessage.error('图片处理失败，请换一张图片重试')
      return
    }
    await updateAvatar(dataUrl)
    await userStore.refreshUserInfo()
    info.value = await getUserInfo()
    ElMessage.success('头像已更新')
  } finally {
    uploadingAvatar.value = false
  }
}

async function savePassword() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  if (pwdForm.newPassword.length < 6 || pwdForm.newPassword.length > 32) {
    ElMessage.warning('新密码需为 6–32 位')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }

  savingPwd.value = true
  try {
    await changePassword(pwdForm.oldPassword, pwdForm.newPassword)
    ElMessage.success('密码已修改，请重新登录')
    userStore.logout()
    disconnectWs()
    await router.replace({ name: 'login', query: { redirect: '/settings' } })
  } finally {
    savingPwd.value = false
  }
}

async function signOut() {
  try {
    await logout()
  } catch {
    // token 已过期时也继续清本地状态
  } finally {
    userStore.logout()
    disconnectWs()
    await router.push('/login')
  }
}

function resetPrefs() {
  prefs.reset()
  ElMessage.success('已恢复默认编辑器偏好')
}

async function refreshInfo() {
  try {
    await load()
    ElMessage.success('账号资料已刷新')
  } catch {
    ElMessage.error('刷新失败，请稍后重试')
  }
}
</script>

<style scoped>
.settings-page {
  max-width: 1160px;
  margin: 0 auto;
  padding: 28px 32px 80px;
}

.settings-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px 24px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.settings-head h1 {
  margin: 0;
  color: var(--oj-text);
  font-family: var(--oj-font-sans);
  font-size: 28px;
  font-weight: 720;
  line-height: 1.2;
  letter-spacing: -0.03em;
}

.settings-sub {
  max-width: 640px;
  margin: 8px 0 0;
  color: var(--oj-text-sub);
  font-size: 13.5px;
  line-height: 1.7;
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 36px;
  padding: 0 14px;
  border-radius: 9px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  box-shadow: var(--oj-shadow-sm);
  color: var(--oj-gray-700);
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
  white-space: nowrap;
  transition: border-color var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}

.back-link:hover {
  border-color: var(--oj-border-strong);
  color: var(--oj-primary);
}

/* ---------- 账号头像与当前身份卡 ---------- */
.identity-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  padding: 22px 26px;
  margin-bottom: 24px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: var(--oj-radius);
  box-shadow: var(--oj-shadow-sm);
}

.identity-left {
  display: flex;
  align-items: center;
  gap: 20px;
  min-width: 0;
}

.avatar-button {
  position: relative;
  flex: none;
  width: 96px;
  height: 96px;
  padding: 0;
  overflow: hidden;
  border: 3px solid #ffffff;
  outline: 1px solid var(--oj-border);
  outline-offset: 0;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--oj-primary-soft), #dfe8ff);
  box-shadow: 0 0 0 4px var(--oj-primary-softer);
  cursor: pointer;
}

.avatar-button:disabled {
  cursor: wait;
}

.avatar {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  color: var(--oj-primary);
  font-family: var(--oj-font-sans);
  font-size: 34px;
  font-weight: 720;
}

.avatar-img {
  object-fit: cover;
}

.avatar-mask {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #fff;
  background: rgba(10, 17, 34, 0.68);
  font-size: 12px;
  font-weight: 500;
  opacity: 0;
  transition: opacity var(--oj-duration) var(--oj-ease);
}

.avatar-button:hover .avatar-mask,
.avatar-button:focus-visible .avatar-mask {
  opacity: 1;
}

.identity-copy {
  min-width: 0;
}

.identity-name {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.identity-name strong {
  color: var(--oj-text);
  font-family: var(--oj-font-sans);
  font-size: 20px;
  font-weight: 700;
  letter-spacing: -0.015em;
}

.role-text {
  display: inline-flex;
  align-items: center;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-size: 12px;
  font-weight: 600;
}

.identity-state {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--oj-text-sub);
}

.identity-state i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--oj-success);
}

.identity-meta {
  margin: 8px 0 0;
  color: var(--oj-text-sub);
  font-size: 13px;
  word-break: break-all;
}

.identity-meta .mono {
  font-family: var(--oj-font-mono);
  font-size: 12.5px;
}

.identity-meta .sep {
  margin: 0 8px;
  color: var(--oj-gray-300);
}

.avatar-upload-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.avatar-hint {
  margin: 0;
  color: var(--oj-text-sub);
  font-size: 12px;
  line-height: 1.5;
}

/* ---------- 左侧粘性导航 + 右侧分区卡片 ---------- */
.settings-layout {
  display: grid;
  grid-template-columns: 200px minmax(0, 1fr);
  gap: 26px;
  align-items: start;
}

.settings-nav {
  position: sticky;
  top: 88px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 14px;
  box-shadow: var(--oj-shadow-sm);
}

.nav-caption {
  margin: 2px 10px 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--oj-text-weak);
}

.settings-nav button {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  text-align: left;
  font-family: var(--oj-font-sans);
  font-size: 13.5px;
  font-weight: 500;
  color: var(--oj-gray-600);
  cursor: pointer;
  transition: background var(--oj-duration) var(--oj-ease), color var(--oj-duration) var(--oj-ease);
}

.settings-nav button svg {
  flex-shrink: 0;
  opacity: 0.8;
}

.settings-nav button:hover {
  background: var(--oj-gray-50);
  color: var(--oj-text);
}

.settings-nav button.active,
.settings-nav button.active:hover {
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-weight: 600;
}

.settings-nav button.active svg {
  opacity: 1;
}

.settings-main {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 20px;
  min-width: 0;
}

.settings-panel {
  min-width: 0;
  padding: 26px 28px;
  background: var(--oj-card);
  border: 1px solid var(--oj-border);
  border-radius: 14px;
  box-shadow: var(--oj-shadow-sm);
  scroll-margin-top: 88px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 18px;
  margin-bottom: 22px;
  border-bottom: 1px solid var(--oj-border);
}

.panel-head > div {
  min-width: 0;
}

.panel-head h2 {
  margin: 0;
  color: var(--oj-text);
  font-family: var(--oj-font-sans);
  font-size: 16px;
  font-weight: 700;
  line-height: 1.4;
  letter-spacing: -0.01em;
}

.panel-desc {
  margin-top: 5px;
  color: var(--oj-text-sub);
  font-size: 13px;
  line-height: 1.65;
}

.field {
  display: grid;
  gap: 8px;
  margin-bottom: 18px;
}

.field-label {
  display: flex;
  align-items: baseline;
  gap: 8px;
  flex-wrap: wrap;
  color: var(--oj-gray-700);
  font-size: 13.5px;
  font-weight: 600;
}

.field-label small {
  color: var(--oj-text-sub);
  font-size: 12px;
  font-weight: 400;
}

.field-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 0 18px;
}

.field-grid .field {
  min-width: 0;
}

.settings-panel :deep(.el-input__wrapper),
.settings-panel :deep(.el-select__wrapper) {
  min-height: 40px;
  border-radius: 8px;
  padding-left: 13px;
  padding-right: 13px;
  font-size: 13.5px;
}

.settings-panel :deep(.el-textarea__inner) {
  border-radius: 8px;
  font-size: 13.5px;
  line-height: 1.65;
  padding: 10px 13px;
}

.settings-panel :deep(.el-button) {
  height: 38px;
  padding: 0 18px;
  border-radius: 8px;
  font-size: 13.5px;
  font-weight: 600;
}

.panel-actions {
  display: flex;
  align-items: center;
  gap: 12px 14px;
  flex-wrap: wrap;
  margin-top: 8px;
}

.action-hint {
  color: var(--oj-text-sub);
  font-size: 12.5px;
  line-height: 1.6;
}

.security-note {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 14px;
  margin: 2px 0 18px;
  color: #b45309;
  background: var(--oj-warning-soft);
  border: 1px solid var(--oj-warning-border);
  border-radius: 10px;
  font-size: 12.5px;
  line-height: 1.65;
}

.note-mark {
  display: grid;
  flex: none;
  width: 18px;
  height: 18px;
  margin-top: 1px;
  place-items: center;
  border: 1.5px solid currentColor;
  border-radius: 50%;
  font-family: var(--oj-font-mono);
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}

.session-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-top: 20px;
  margin-top: 24px;
  border-top: 1px solid var(--oj-border);
}

.session-title {
  margin: 0;
  color: var(--oj-text);
  font-size: 14px;
  font-weight: 650;
}

.session-sub {
  margin: 4px 0 0;
  color: var(--oj-text-sub);
  font-size: 12.5px;
  line-height: 1.6;
}

/* ---------- 编辑器偏好 setting-row ---------- */
.pref-list {
  display: flex;
  flex-direction: column;
}

.setting-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 16px 0;
  border-bottom: 1px solid var(--oj-gray-100);
}

.setting-row:first-child {
  padding-top: 2px;
}

.setting-copy {
  min-width: 0;
}

.setting-label {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--oj-gray-700);
}

.setting-desc {
  margin: 4px 0 0;
  font-size: 12.5px;
  line-height: 1.5;
  color: var(--oj-text-sub);
}

.setting-control {
  flex-shrink: 0;
}

.lang-select {
  width: 200px;
}

.range-control {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 280px;
}

.pref-value {
  display: inline-flex;
  align-items: baseline;
  justify-content: center;
  min-width: 56px;
  padding: 4px 9px;
  border-radius: 7px;
  background: var(--oj-primary-soft);
  color: var(--oj-primary);
  font-family: var(--oj-font-mono);
  font-size: 13.5px;
  font-weight: 650;
}

.pref-value small {
  margin-left: 2px;
  font-size: 11px;
  font-weight: 500;
}

.range-row {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
}

.range-row :deep(.el-slider) {
  flex: 1;
}

.setting-control :deep(.el-radio) {
  margin-right: 16px;
  height: 32px;
}

.setting-control :deep(.el-radio:last-child) {
  margin-right: 0;
}

.editor-preview {
  overflow: hidden;
  margin-top: 20px;
  border: 1px solid var(--oj-code-border);
  border-radius: 10px;
  background: var(--oj-code-bg);
}

.preview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 16px;
  color: var(--oj-code-text-sub);
  background: var(--oj-code-bg-soft);
  border-bottom: 1px solid var(--oj-code-border);
  font-size: 12px;
}

.preview-head .mono {
  font-family: var(--oj-font-mono);
  font-size: 11.5px;
}

.preview-code {
  min-height: 150px;
  padding: 16px 18px;
  margin: 0;
  overflow: auto;
  color: var(--oj-code-text);
  font-family: var(--oj-font-mono);
  line-height: 1.75;
  white-space: pre;
}

.preview-code.wrap {
  white-space: pre-wrap;
  word-break: break-word;
}

.local-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.local-copy {
  max-width: 520px;
  margin: 0;
  color: var(--oj-text-sub);
  font-size: 13px;
  line-height: 1.7;
}

.local-actions {
  display: flex;
  flex: none;
  gap: 10px;
  flex-wrap: wrap;
}

.local-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

@media (max-width: 960px) {
  .settings-page {
    padding: 26px 20px 64px;
  }

  .settings-layout {
    grid-template-columns: 1fr;
    gap: 18px;
  }

  .settings-nav {
    position: static;
    flex-direction: row;
    flex-wrap: nowrap;
    overflow-x: auto;
    gap: 8px;
    padding: 8px;
    scrollbar-width: none;
  }

  .settings-nav::-webkit-scrollbar {
    display: none;
  }

  .nav-caption {
    display: none;
  }

  .settings-nav button {
    flex: 0 0 auto;
    width: auto;
    justify-content: center;
    padding: 8px 14px;
    border-radius: 999px;
    border: 1px solid var(--oj-border);
    background: var(--oj-card);
    font-size: 13px;
    white-space: nowrap;
  }

  .settings-nav button.active,
  .settings-nav button.active:hover {
    border-color: transparent;
    background: var(--oj-primary-soft);
    color: var(--oj-primary);
  }

  .settings-panel {
    scroll-margin-top: 112px;
  }

  .local-row {
    align-items: flex-start;
    flex-direction: column;
    gap: 16px;
  }
}

@media (max-width: 600px) {
  .settings-page {
    padding: 20px 16px 56px;
  }

  .settings-head {
    align-items: flex-start;
    flex-direction: column;
    gap: 12px;
  }

  .settings-head h1 {
    font-size: 26px;
  }

  .identity-strip {
    flex-direction: column;
    align-items: stretch;
    gap: 18px;
    padding: 20px 18px;
  }

  .identity-left {
    gap: 16px;
  }

  .avatar-button {
    width: 80px;
    height: 80px;
  }

  .avatar {
    font-size: 28px;
  }

  .avatar-upload-side {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 10px 14px;
    padding-top: 14px;
    border-top: 1px solid var(--oj-gray-100);
  }

  .avatar-upload-side :deep(.el-button) {
    margin-left: 0;
    flex-shrink: 0;
  }

  .avatar-hint {
    font-size: 12px;
    flex: 1;
    min-width: 180px;
  }

  .settings-panel {
    padding: 20px 18px;
  }

  .panel-head {
    flex-direction: column;
    gap: 10px;
    margin-bottom: 18px;
  }

  .field-grid {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .setting-row {
    flex-wrap: wrap;
    gap: 12px;
    padding: 14px 0;
  }

  .setting-copy {
    flex: 1 1 100%;
  }

  .range-control {
    width: 100%;
    max-width: 280px;
  }

  .lang-select {
    width: 180px;
  }

  .setting-control :deep(.el-radio) {
    margin-right: 14px;
  }

  .session-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .preview-head {
    align-items: flex-start;
    flex-direction: column;
    gap: 3px;
  }
}
</style>
