<template>
  <el-dialog
    v-model="visible"
    title="设置初审人和复审人"
    width="780px"
    append-to-body
    destroy-on-close
  >
    <div class="reviewer-settings">
      <section class="reviewer-card">
        <header class="reviewer-card-header">
          <div>
            <strong>初审人</strong>
            <span>当前：{{ firstReviewer?.name || firstReviewer?.code || '未设置' }}</span>
          </div>
          <el-tag v-if="verifiedFirst" type="success" effect="plain">已校验</el-tag>
        </header>
        <el-form
          ref="firstFormRef"
          :model="firstForm"
          :rules="rules"
          label-width="74px"
          @submit.prevent
        >
          <el-form-item label="账号" prop="username">
            <el-input
              ref="firstInputRef"
              v-model.trim="firstForm.username"
              clearable
              :disabled="Boolean(verifiedFirst)"
              placeholder="请输入初审人账号"
              @keyup.enter="handleEnter('FIRST')"
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="firstForm.password"
              type="password"
              show-password
              :disabled="Boolean(verifiedFirst)"
              placeholder="请输入初审人密码"
              @keyup.enter="handleEnter('FIRST')"
            />
          </el-form-item>
        </el-form>
        <div class="reviewer-card-actions">
          <el-button
            v-if="!verifiedFirst"
            type="primary"
            :loading="loadingStage === 'FIRST'"
            @click="verifyCredentials('FIRST')"
          >
            校验初审人
          </el-button>
          <template v-else>
            <el-alert
              type="success"
              :closable="false"
              show-icon
              :title="`校验通过：${verifiedFirst.name}（${verifiedFirst.code}）`"
            />
            <el-button link type="primary" @click="resetStage('FIRST')">重新输入</el-button>
          </template>
        </div>
      </section>

      <section class="reviewer-card">
        <header class="reviewer-card-header">
          <div>
            <strong>复审人</strong>
            <span>当前：{{ secondReviewer?.name || secondReviewer?.code || '未设置' }}</span>
          </div>
          <el-tag v-if="verifiedSecond" type="success" effect="plain">已校验</el-tag>
        </header>
        <el-form
          ref="secondFormRef"
          :model="secondForm"
          :rules="rules"
          label-width="74px"
          @submit.prevent
        >
          <el-form-item label="账号" prop="username">
            <el-input
              ref="secondInputRef"
              v-model.trim="secondForm.username"
              clearable
              :disabled="Boolean(verifiedSecond)"
              placeholder="请输入复审人账号"
              @keyup.enter="handleEnter('FINAL')"
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="secondForm.password"
              type="password"
              show-password
              :disabled="Boolean(verifiedSecond)"
              placeholder="请输入复审人密码"
              @keyup.enter="handleEnter('FINAL')"
            />
          </el-form-item>
        </el-form>
        <div class="reviewer-card-actions">
          <el-button
            v-if="!verifiedSecond"
            type="primary"
            :loading="loadingStage === 'FINAL'"
            @click="verifyCredentials('FINAL')"
          >
            校验复审人
          </el-button>
          <template v-else>
            <el-alert
              type="success"
              :closable="false"
              show-icon
              :title="`校验通过：${verifiedSecond.name}（${verifiedSecond.code}）`"
            />
            <el-button link type="primary" @click="resetStage('FINAL')">重新输入</el-button>
          </template>
        </div>
      </section>
    </div>

    <div class="remember-row">
      <el-checkbox v-model="remember">记住当前初审人和复审人</el-checkbox>
      <span>未修改的一侧保持原值，不会同步变化</span>
    </div>

    <template #footer>
      <el-button :disabled="saving" @click="closeDialog">取消</el-button>
      <el-button type="primary" :loading="saving" @click="confirmSettings">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { verifyReviewer } from '@/api/auth'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  firstReviewer: {
    type: Object,
    default: () => ({})
  },
  secondReviewer: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['update:modelValue', 'confirm'])

const firstFormRef = ref(null)
const secondFormRef = ref(null)
const firstInputRef = ref(null)
const secondInputRef = ref(null)
const verifiedFirst = ref(null)
const verifiedSecond = ref(null)
const loadingStage = ref('')
const saving = ref(false)
const remember = ref(false)

const firstForm = reactive({
  username: '',
  password: ''
})

const secondForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入操作人账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入操作人密码', trigger: 'blur' }]
}

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const stageLabel = (stage) => (stage === 'FINAL' ? '复审人' : '初审人')

const clearStage = (stage, focus = false) => {
  if (stage === 'FINAL') {
    secondForm.username = ''
    secondForm.password = ''
    verifiedSecond.value = null
    secondFormRef.value?.clearValidate()
    if (focus) nextTick(() => secondInputRef.value?.focus())
    return
  }
  firstForm.username = ''
  firstForm.password = ''
  verifiedFirst.value = null
  firstFormRef.value?.clearValidate()
  if (focus) nextTick(() => firstInputRef.value?.focus())
}

const resetStage = (stage) => clearStage(stage, true)

const resetForm = () => {
  clearStage('FIRST')
  clearStage('FINAL')
  remember.value = false
  loadingStage.value = ''
  saving.value = false
  nextTick(() => firstInputRef.value?.focus())
}

const closeDialog = () => {
  visible.value = false
}

const verifyCredentials = async (stage) => {
  if (loadingStage.value) return
  const isFirst = stage !== 'FINAL'
  const formRef = isFirst ? firstFormRef.value : secondFormRef.value
  const form = isFirst ? firstForm : secondForm
  if (!formRef) return
  try {
    await formRef.validate()
  } catch (error) {
    return
  }

  loadingStage.value = stage
  try {
    const { data } = await verifyReviewer({
      username: form.username,
      password: form.password
    })
    if (!data?.success || !data?.user) {
      ElMessage.error(data?.message || '账号或密码校验失败')
      return
    }
    const reviewer = {
      code: data.user.code || form.username,
      name: data.user.name || data.user.code || form.username
    }
    if (isFirst) {
      verifiedFirst.value = reviewer
    } else {
      verifiedSecond.value = reviewer
    }
    ElMessage.success(`${stageLabel(stage)}校验通过`)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '账号或密码校验失败')
  } finally {
    loadingStage.value = ''
  }
}

const handleEnter = (stage) => {
  const verified = stage === 'FINAL' ? verifiedSecond.value : verifiedFirst.value
  if (!verified) verifyCredentials(stage)
}

const confirmSettings = () => {
  if (!verifiedFirst.value && !verifiedSecond.value) {
    ElMessage.warning('请至少校验一个需要修改的操作人')
    return
  }
  if (firstForm.username && !verifiedFirst.value) {
    ElMessage.warning('初审人账号尚未校验')
    return
  }
  if (secondForm.username && !verifiedSecond.value) {
    ElMessage.warning('复审人账号尚未校验')
    return
  }
  saving.value = true
  emit('confirm', {
    firstReviewer: verifiedFirst.value ? { ...verifiedFirst.value } : null,
    secondReviewer: verifiedSecond.value ? { ...verifiedSecond.value } : null,
    remember: remember.value
  })
  saving.value = false
  visible.value = false
}

watch(
  () => props.modelValue,
  (isVisible) => {
    if (!isVisible) return
    resetForm()
  }
)
</script>

<style scoped>
.reviewer-settings {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.reviewer-card {
  padding: 14px;
  border: 1px solid #dbe4ef;
  border-radius: 8px;
  background: #f8fbff;
}

.reviewer-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.reviewer-card-header strong {
  display: block;
  color: #1f2d3d;
  font-size: 15px;
}

.reviewer-card-header span {
  display: block;
  margin-top: 4px;
  color: #7a8797;
  font-size: 12px;
}

.reviewer-card-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.reviewer-card-actions .el-alert {
  flex: 1;
  padding: 6px 10px;
}

.remember-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 16px;
  color: #7a8797;
  font-size: 12px;
}
</style>
