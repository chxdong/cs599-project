<script setup>
import { onMounted, ref } from 'vue'

const apiBase = 'http://127.0.0.1:8080'
const sessionKey = 'legal-assistant-session-id'
const loading = ref(false)
const question = ref('')
const traceId = ref('')
const followUpQuestions = ref([])
const messages = ref([
  {
    role: 'assistant',
    content:
      '你好，我是劳动法律助手。你可以向我咨询试用期、拖欠工资、加班费、解除劳动合同、经济补偿等劳动法问题。'
  }
])
const references = ref([])
const suggestions = ref([])

function getSessionId() {
  let current = localStorage.getItem(sessionKey)
  if (!current) {
    current = `session-${crypto.randomUUID()}`
    localStorage.setItem(sessionKey, current)
  }
  return current
}

async function loadHealth() {
  try {
    await fetch(`${apiBase}/api/health`)
  } catch (error) {
    // Keep UI clean; connectivity errors are surfaced during chat requests.
  }
}

async function loadSuggestions() {
  try {
    const response = await fetch(`${apiBase}/api/suggestions`)
    const payload = await response.json()
    suggestions.value = payload.suggestions ?? []
  } catch (error) {
    suggestions.value = [
      '试用期被辞退，公司需要说明理由吗？',
      '公司拖欠工资，我可以怎么办？',
      '休息日安排上班但不补休，应该如何支付加班费？',
      '劳动者解除劳动合同，哪些情形可以拿到经济补偿？'
    ]
  }
}

async function sendQuestion(preset) {
  const content = (preset ?? question.value).trim()
  if (!content || loading.value) {
    return
  }

  messages.value.push({ role: 'user', content })
  question.value = ''
  loading.value = true

  try {
    const response = await fetch(`${apiBase}/api/chat`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        message: content,
        history: messages.value,
        sessionId: getSessionId()
      })
    })
    const payload = await response.json()
    messages.value.push({ role: 'assistant', content: payload.answer })
    references.value = payload.references ?? []
    followUpQuestions.value = payload.followUpQuestions ?? []
    traceId.value = payload.traceId ?? ''
  } catch (error) {
    messages.value.push({
      role: 'assistant',
      content: '请求失败，请检查后端服务是否启动，或确认 8080 端口可访问。'
    })
    references.value = []
    followUpQuestions.value = []
  } finally {
    loading.value = false
  }
}

function clearChat() {
  messages.value = [
    {
      role: 'assistant',
      content:
        '你好，我是劳动法律助手。你可以向我咨询试用期、拖欠工资、加班费、解除劳动合同、经济补偿等劳动法问题。'
    }
  ]
  references.value = []
  followUpQuestions.value = []
  question.value = ''
  traceId.value = ''
  localStorage.removeItem(sessionKey)
}

onMounted(async () => {
  getSessionId()
  await Promise.all([loadHealth(), loadSuggestions()])
})
</script>

<template>
  <div class="page-shell">
    <aside class="hero-panel">
      <p class="eyebrow">CS599 Agent Demo</p>
      <h1>劳动法律助手</h1>
      <p class="hero-copy">
        一个面向劳动法场景的智能问答前端。用户输入问题后，系统会返回法条摘要，并同步展示命中的法律依据。
      </p>

      <div class="suggestions">
        <button
          v-for="item in suggestions"
          :key="item"
          class="suggestion-chip"
          type="button"
          @click="sendQuestion(item)"
        >
          {{ item }}
        </button>
      </div>
    </aside>

    <main class="workspace">
      <section class="chat-card">
        <div class="chat-header">
          <div>
            <p class="panel-title">对话区</p>
            <h2>提出你的劳动法问题</h2>
          </div>
          <button class="ghost-button" type="button" @click="clearChat">清空对话</button>
        </div>

        <div class="chat-messages">
          <article
            v-for="(message, index) in messages"
            :key="index"
            class="message"
            :class="message.role"
          >
            <p class="message-role">{{ message.role === 'assistant' ? '助手' : '用户' }}</p>
            <div class="message-bubble">{{ message.content }}</div>
          </article>
        </div>

        <form class="chat-form" @submit.prevent="sendQuestion()">
          <textarea
            v-model="question"
            rows="4"
            maxlength="2000"
            placeholder="例如：公司未签劳动合同，我可以主张什么权利？"
          />
          <div class="form-actions">
            <p class="tip-text">接口：POST /api/chat <span v-if="traceId">| Trace: {{ traceId }}</span></p>
            <button class="primary-button" type="submit" :disabled="loading">
              {{ loading ? '处理中...' : '发送问题' }}
            </button>
          </div>
        </form>
      </section>

      <section class="reference-card">
        <div class="chat-header">
          <div>
            <p class="panel-title">法律依据</p>
            <h2>命中法条</h2>
          </div>
        </div>

        <div v-if="references.length === 0" class="reference-list">
          <div class="empty-state">提交问题后，这里会展示相关法条、摘要和匹配得分。</div>
        </div>

        <div v-else class="reference-list">
          <article v-for="item in references" :key="item.title" class="reference-item">
            <p class="reference-meta">{{ item.sourceFile }}</p>
            <h3>{{ item.title }}</h3>
            <p>{{ item.excerpt }}</p>
            <div class="reference-score">匹配得分 {{ Number(item.score).toFixed(2) }}</div>
          </article>

          <article v-if="followUpQuestions.length" class="reference-item">
            <p class="reference-meta">下一步建议</p>
            <h3>推荐追问</h3>
            <div class="follow-up-list">
              <button
                v-for="item in followUpQuestions"
                :key="item"
                class="follow-up-chip"
                type="button"
                @click="sendQuestion(item)"
              >
                {{ item }}
              </button>
            </div>
          </article>
        </div>
      </section>
    </main>
  </div>
</template>
