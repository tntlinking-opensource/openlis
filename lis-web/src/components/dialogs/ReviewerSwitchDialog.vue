<template>
  <el-dialog
    v-model="visible"
    :title="`更换${stageLabel}`"
    width="420px"
    append-to-body
    destroy-on-close
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="92px"
      @submit.prevent
    >
      <el-form-item label="操作人账号" prop="username">
        <el-input
          ref="usernameInputRef"
          v-model.trim="form.username"
          clearable
          :disabled="Boolean(verifiedReviewer)"
          placeholder="请输入操作人账号"
          @keyup.enter="handleEnter"
        />
      </el-form-item>
      <el-form-item label="操作人密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          :disabled="Boolean(verifiedReviewer)"
          placeholder="请输入操作人密码"
          @keyup.enter="handleEnter"
        />
      </el-form-item>
      <el-form-item label="记住操作人">
        <el-checkbox v-model="form.remember">当前账号下次默认使用该操作人</el-checkbox>
      </el-form-item>
      <el-alert
        v-if="verifiedReviewer"
        type="success"
        :closable="false"
        show-icon
        :title="`验证通过：${verifiedReviewer.name}（${verifiedReviewer.code}）`"
      />
    </el-form>

    <template #footer>
      <el-button :disabled="loading" @click="closeDialog">取消</el-button>
      <el-button
        v-if="!verifiedReviewer"
        type="primary"
        :loading="loading"
        @click="verifyCredentials"
      >
        校验
      </el-button>
      <el-button v-else type="primary" @click="confirmReviewer">确定</el-button>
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
  stage: {
    type: String,
    default: 'FIRST',
    validator: (value) => ['FIRST', 'FINAL'].includes(value)
  }
})

const emit = defineEmits(['update:modelValue', 'confirm'])

const formRef = ref(null)
const usernameInputRef = ref(null)
const loading = ref(false)
const verifiedReviewer = ref(null)
const form = reactive({
  username: '',
  password: '',
  remember: false
})

const rules = {
  username: [{ required: true, message: '请输入操作人账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入操作人密码', trigger: 'blur' }]
}

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const stageLabel = computed(() => (props.stage === 'FINAL' ? '复审人' : '初审人'))

const resetForm = () => {
  form.username = ''
  form.password = ''
  form.remember = false
  verifiedReviewer.value = null
  loading.value = false
  formRef.value?.clearValidate()
}

const closeDialog = () => {
  visible.value = false
}

const verifyCredentials = async () => {
  if (loading.value || verifiedReviewer.value) return
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }

  loading.value = true
  try {
    const { data } = await verifyReviewer({
      username: form.username,
      password: form.password
    })
    if (!data?.success || !data?.user) {
      verifiedReviewer.value = null
      ElMessage.error(data?.message || '账号或密码校验失败')
      return
    }
    verifiedReviewer.value = {
      code: data.user.code || form.username,
      name: data.user.name || data.user.code || form.username
    }
    ElMessage.success('操作人校验通过')
  } catch (error) {
    verifiedReviewer.value = null
    ElMessage.error(error.response?.data?.message || error.message || '账号或密码校验失败')
  } finally {
    loading.value = false
  }
}

const handleEnter = () => {
  if (verifiedReviewer.value) {
    confirmReviewer()
    return
  }
  verifyCredentials()
}

const confirmReviewer = () => {
  if (!verifiedReviewer.value) return
  emit('confirm', {
    stage: props.stage,
    reviewer: { ...verifiedReviewer.value },
    remember: form.remember
  })
  visible.value = false
}

watch(
  () => props.modelValue,
  (isVisible) => {
    if (!isVisible) return
    resetForm()
    nextTick(() => usernameInputRef.value?.focus())
  }
)
</script>
