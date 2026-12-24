<template>
  <div v-if="messages.length" class="order-sync-error-notice" role="alert">
    <div class="notice-label">
      <el-icon><WarningFilled /></el-icon>
      <span>申请单同步异常</span>
    </div>
    <div class="notice-marquee">
      <div class="notice-track" :style="{ animationDuration: animationDuration }">
        <span v-for="(message, index) in repeatedMessages" :key="`${index}-${message}`" class="notice-message">
          {{ message }}
        </span>
      </div>
    </div>
    <div class="notice-action">请联系工程师处理</div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { WarningFilled } from '@element-plus/icons-vue'
import { fetchInterfaceOrderRetries } from '../api/interfaceManagement'

const messages = ref([])
let refreshTimer = null

const repeatedMessages = computed(() => messages.value.length ? [...messages.value, ...messages.value] : [])
const animationDuration = computed(() => {
  const length = messages.value.join(' ').length
  return `${Math.max(24, Math.min(90, length * 0.35))}s`
})

const loadSyncErrors = async () => {
  try {
    const { data } = await fetchInterfaceOrderRetries({ syncType: 'ORDER_COMBO', status: 'PENDING' })
    const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
    messages.value = rows
      .map(item => item.errorMessage || `申请单号[${item.hisOrderNo || '-'}] 同步失败`)
      .filter(Boolean)
  } catch (error) {
    messages.value = []
  }
}

onMounted(() => {
  loadSyncErrors()
  refreshTimer = window.setInterval(loadSyncErrors, 30000)
})

onBeforeUnmount(() => {
  if (refreshTimer) window.clearInterval(refreshTimer)
})
</script>

<style scoped>
.order-sync-error-notice {
  display: flex;
  align-items: center;
  min-height: 40px;
  margin-bottom: 10px;
  overflow: hidden;
  color: #7a2e0e;
  background: #fdf6ec;
  border: 1px solid #f3d19e;
  border-radius: 4px;
}

.notice-label {
  display: flex;
  align-items: center;
  align-self: stretch;
  gap: 6px;
  flex: 0 0 auto;
  padding: 0 12px;
  color: #fff;
  font-weight: 600;
  background: #e6a23c;
}

.notice-marquee {
  flex: 1;
  min-width: 0;
  overflow: hidden;
}

.notice-track {
  display: inline-flex;
  align-items: center;
  min-width: 200%;
  white-space: nowrap;
  animation-name: order-sync-scroll;
  animation-timing-function: linear;
  animation-iteration-count: infinite;
}

.notice-track:hover {
  animation-play-state: paused;
}

.notice-message {
  display: inline-block;
  padding-right: 80px;
}

.notice-action {
  flex: 0 0 auto;
  padding: 0 12px;
  color: #c45656;
  font-weight: 600;
  white-space: nowrap;
}

@keyframes order-sync-scroll {
  from {
    transform: translateX(0);
  }

  to {
    transform: translateX(-50%);
  }
}

@media (prefers-reduced-motion: reduce) {
  .notice-track {
    animation: none;
  }
}
</style>
