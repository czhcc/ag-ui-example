<script setup lang="ts">
import {computed, nextTick, ref, watch} from 'vue'
import {McpAppPart, RunActivityPanel, UiSurfacePart, useAgent} from '@ac/agent-ui'
import type {RichMessage} from '@ac/agent-ui'
import RunLogPanel from './chat/RunLogPanel.vue'
import {clearLegacyHistory, useDemoHistory} from './chat/demoHistory'

const identityHeaders = (): HeadersInit => import.meta.env.DEV ? {
  'X-Tenant-Id': import.meta.env.VITE_TENANT_ID || 'local-tenant',
  'X-User-Id': import.meta.env.VITE_USER_ID || 'local-user',
} : {}
const {threadId, activeRunId, richMessages, activities, running: isSending, error, interrupts, send: sendQuestion,
  drillDown, cancel, resume, switchThread} = useAgent({
  headers: identityHeaders, credentials: 'include',
  metadata: {locale: navigator.language, timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone},
  app: {sandboxUrl: import.meta.env.VITE_MCP_APP_SANDBOX_URL || 'http://localhost:5174/proxy.html'},
})

clearLegacyHistory()
const demo = import.meta.env.DEV ? useDemoHistory(Object.fromEntries(new Headers(identityHeaders()))) : undefined
watch(activeRunId, (id, previous) => {
  if (!id && previous && activities.value[previous]) demo?.record(activities.value[previous].status)
})

const welcome: RichMessage = {
  id: 'welcome', runId: 'welcome', role: 'assistant',
  parts: [{kind: 'text', text: '你好，我是智能分析助手。告诉我你想查询或分析什么，我会按需调用工具。'}],
}
const messages = computed(() => [welcome, ...richMessages.value])
const input = ref('')
const formError = ref('')
const errorMessage = computed(() => formError.value || error.value)
const list = ref<HTMLElement | null>(null)
const decisions = ref<Record<string, 'approve' | 'reject' | 'cancel'>>({})
const waiting = computed(() => interrupts.value.length > 0)
const approvalsComplete = computed(() => interrupts.value.every(({id}) => Boolean(decisions.value[id])))

watch(() => interrupts.value.map(({id}) => id).join('\n'), () => { decisions.value = {} })
watch(richMessages, async () => {
  await nextTick()
  list.value?.scrollTo({top: list.value.scrollHeight, behavior: 'smooth'})
})

async function send() {
  const content = input.value.trim()
  if (!content || isSending.value || waiting.value) return
  input.value = ''
  formError.value = ''
  await sendQuestion(content)
}

async function decide(abandon = false) {
  formError.value = ''
  try {
    await resume(abandon ? Object.fromEntries(interrupts.value.map(({id}) => [id, 'cancel'])) : decisions.value)
  } catch (failure) {
    formError.value = failure instanceof Error ? failure.message : '审批提交失败'
  }
}

function text(message: RichMessage): string {
  return message.parts.filter(part => part.kind === 'text').map(part => part.text).join('\n')
}

function copyMessage(message: RichMessage) {
  return navigator.clipboard?.writeText(text(message))
}

function reset() {
  switchThread()
  formError.value = ''
  input.value = ''
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    void send()
  }
}
</script>

<template>
  <main class="workspace">
    <aside class="sidebar">
      <div>
        <p class="eyebrow">AI MCP PLATFORM</p>
        <h1>Agent Workspace</h1>
        <p class="muted">AG-UI · ac.rich-ui/1.0</p>
      </div>
      <button class="new-chat" type="button" @click="reset">＋ 新建对话</button>
      <div class="session-card">
        <span :class="['status-dot', {active: isSending}]"></span>
        <div><strong>{{ isSending ? '智能体执行中' : '准备就绪' }}</strong><small>{{ threadId }}</small></div>
      </div>
      <div v-if="demo">
        <label><input v-model="demo.enabled.value" type="checkbox"> 保存演示运行摘要</label>
        <div v-if="demo.enabled.value">
          <p>最近的运行记录 {{ demo.entries.value.length }} 条</p>
          <button type="button" @click="demo.clear">清除摘要</button>
        </div>
      </div>
      <p class="sidebar-note">文本、工具、状态、推理和 Rich UI 均由标准 AG-UI 事件驱动。</p>
    </aside>

    <section class="chat-shell">
      <header><div><h2>智能分析助手</h2><p>正式 AG-UI 流式会话</p></div></header>
      <div ref="list" class="message-list">
        <article v-for="message in messages" :key="message.id" :class="['message', message.role]" :data-run-id="message.runId" :data-run-status="activities[message.runId]?.status">
          <div class="avatar">{{ message.role === 'user' ? '你' : 'AI' }}</div>
          <div class="message-body">
            <div class="message-meta">{{ message.role === 'user' ? '你' : 'Agent' }}</div>
            <template v-for="(part, index) in message.parts" :key="part.kind === 'ui' ? part.surfaceId : index">
              <div v-if="part.kind === 'text'" :class="['text-part', {failed: message.failed}]">
                {{ part.text }}<i v-if="message.streaming && index === message.parts.length - 1" class="cursor"></i>
              </div>
              <UiSurfacePart v-else-if="part.kind === 'ui'" :surface="part.surface" @drill-down="drillDown"/>
              <McpAppPart v-else-if="part.kind === 'mcp_app'" :descriptor="part.descriptor"/>
            </template>
            <div v-if="message.role === 'assistant' && message.runId !== 'welcome'" class="message-actions">
              <RunLogPanel v-if="activities[message.runId]?.logs.length" :entries="activities[message.runId].logs"/>
              <RunActivityPanel :activity="activities[message.runId]"/>
              <button v-if="text(message)" type="button" @click="copyMessage(message)">复制</button>
            </div>
          </div>
        </article>
      </div>
      <footer>
        <section v-if="waiting" aria-label="人工审批">
          <label v-for="interrupt in interrupts" :key="interrupt.id">
            {{ interrupt.reason }}
            <select v-model="decisions[interrupt.id]" :disabled="isSending">
              <option disabled value="">请选择</option>
              <option value="approve">批准</option>
              <option value="reject">拒绝</option>
              <option value="cancel">放弃</option>
            </select>
          </label>
          <button type="button" :disabled="!approvalsComplete || isSending" @click="decide()">提交审批</button>
          <button type="button" :disabled="isSending" @click="decide(true)">全部放弃</button>
        </section>
        <p v-if="errorMessage" class="error-banner">{{ errorMessage }}</p>
        <div class="composer">
          <textarea v-model="input" rows="1" maxlength="8000" :disabled="isSending || waiting"
                    placeholder="输入问题；Enter 发送，Shift + Enter 换行" @keydown="onKeydown"></textarea>
          <button type="button" :disabled="!input.trim() || isSending || waiting" @click="send()">
            {{ isSending ? '执行中' : '发送' }}
          </button>
          <button v-if="isSending" type="button" @click="cancel()">停止</button>
        </div>
      </footer>
    </section>
  </main>
</template>

<style scoped>
.workspace { min-height: 100vh; display: grid; grid-template-columns: 270px minmax(0, 1fr); gap: 1.25rem;
  padding: 1.25rem; background: radial-gradient(circle at 10% 10%, #eef2ff, transparent 35%), #f8fafc; color: #0f172a; }
.sidebar, .chat-shell { border: 1px solid rgb(255 255 255 / .9); border-radius: 1.5rem; background: rgb(255 255 255 / .82);
  box-shadow: 0 18px 55px rgb(15 23 42 / .08); backdrop-filter: blur(18px); }
.sidebar { display: flex; flex-direction: column; padding: 1.5rem; }
.eyebrow { margin: 0 0 .5rem; color: #6366f1; font-size: .65rem; font-weight: 800; letter-spacing: .16em; }
.sidebar h1, header h2 { margin: 0; font-size: 1.05rem; }
.muted, header p { margin: .35rem 0 0; color: #94a3b8; font-size: .72rem; }
.new-chat { margin-top: 2rem; padding: .8rem; border: 0; border-radius: .85rem; background: #0f172a; color: white; cursor: pointer; }
.session-card { display: flex; gap: .65rem; align-items: center; margin-top: 1.5rem; padding: .8rem; border-radius: .85rem; background: #f8fafc; }
.session-card strong, .session-card small { display: block; max-width: 180px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.session-card strong { font-size: .76rem; }.session-card small { margin-top: .2rem; color: #94a3b8; font-size: .6rem; }
.status-dot { width: .55rem; height: .55rem; flex: none; border-radius: 50%; background: #22c55e; }.status-dot.active { background: #6366f1; }
.sidebar-note { margin-top: auto; color: #64748b; font-size: .72rem; line-height: 1.7; }
.chat-shell { min-height: calc(100vh - 2.5rem); display: grid; grid-template-rows: auto minmax(0, 1fr) auto; overflow: hidden; }
header { padding: 1.2rem 1.75rem; border-bottom: 1px solid #e2e8f0; }
.message-list { overflow-y: auto; padding: 1.75rem max(1rem, calc((100% - 800px) / 2)); }
.message { display: flex; gap: .8rem; margin-bottom: 1.8rem; }.message.user { flex-direction: row-reverse; }
.avatar { width: 2.1rem; height: 2.1rem; display: grid; place-items: center; flex: none; border-radius: .7rem; background: #0f172a; color: white; font-size: .65rem; font-weight: 700; }
.user .avatar { background: #e0e7ff; color: #4338ca; }.message-body { width: min(88%, 720px); }.user .message-body { text-align: right; }
.message-meta { margin-bottom: .35rem; color: #94a3b8; font-size: .65rem; }.text-part { white-space: pre-wrap; line-height: 1.75; color: #334155; font-size: .9rem; }
.user .text-part { display: inline-block; padding: .65rem 1rem; border-radius: 1rem 1rem .25rem 1rem; background: #4f46e5; color: white; text-align: left; }
.text-part.failed { color: #be123c; }.cursor { display: inline-block; width: 2px; height: .9rem; margin-left: .2rem; background: #6366f1; animation: blink 1s infinite; }
.message-actions { display: flex; align-items: center; gap: .4rem; margin-top: .55rem; }.message-actions > button { border: 0; background: transparent; color: #94a3b8; font-size: .68rem; cursor: pointer; }
footer { padding: 1rem max(1rem, calc((100% - 800px) / 2)) 1.5rem; }.composer { display: flex; gap: .6rem; padding: .55rem; border: 1px solid #dbe2ea; border-radius: 1.1rem; background: white; box-shadow: 0 8px 28px rgb(15 23 42 / .06); }
.composer textarea { min-height: 2.5rem; flex: 1; resize: vertical; border: 0; padding: .55rem .7rem; outline: none; font: inherit; }.composer button { border: 0; border-radius: .8rem; padding: 0 1.15rem; background: #4f46e5; color: white; cursor: pointer; }.composer button:disabled { background: #cbd5e1; cursor: not-allowed; }
.error-banner { margin: 0 0 .5rem; padding: .55rem .8rem; border-radius: .6rem; background: #fff1f2; color: #be123c; font-size: .72rem; }
@keyframes blink { 50% { opacity: 0; } }
@media (max-width: 800px) { .workspace { display: block; padding: 0; }.sidebar { display: none; }.chat-shell { min-height: 100vh; border-radius: 0; } }
</style>
