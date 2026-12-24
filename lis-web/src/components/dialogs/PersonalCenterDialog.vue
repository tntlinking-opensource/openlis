<template>
  <FloatingPanel
    v-model="visible"
    title="个人中心"
    :width="720"
    :height="620"
    :resizable="false"
    class="personal-center-panel"
  >
    <div class="personal-center" v-loading="loading">
      <div class="account-banner">
        <div class="account-avatar">{{ avatarText }}</div>
        <div class="account-copy">
          <strong>{{ profile.czyxm || profile.czydm || '当前用户' }}</strong>
          <span>{{ profile.czydm || '-' }} · {{ departmentLabel }}</span>
        </div>
        <el-tag v-if="profile.glybz" type="danger" effect="light">管理员</el-tag>
        <el-tag v-else-if="profile.ysbz" type="success" effect="light">医生</el-tag>
        <el-tag v-else type="primary" effect="light">操作员</el-tag>
      </div>

      <el-tabs v-model="activeTab" class="personal-tabs">
        <el-tab-pane label="基本资料" name="profile">
          <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="94px">
            <div class="form-grid">
              <el-form-item label="用户账号">
                <el-input v-model="profileForm.czydm" disabled />
              </el-form-item>
              <el-form-item label="姓名" prop="czyxm">
                <el-input v-model.trim="profileForm.czyxm" placeholder="请输入姓名" @keyup.enter="profileForm.pym = generatePinyinCode(profileForm.czyxm)" />
              </el-form-item>
              <el-form-item label="拼音码">
                <el-input v-model.trim="profileForm.pym" placeholder="请输入拼音码" />
              </el-form-item>
              <el-form-item label="职称代码">
                <el-input v-model.trim="profileForm.zcdm" placeholder="请输入职称代码" />
              </el-form-item>
              <el-form-item label="所属科室" class="span-2">
                <el-select v-model="profileForm.ksdm" filterable clearable placeholder="请选择所属科室" style="width: 100%">
                  <el-option
                    v-for="dept in departments"
                    :key="dept.ksdm"
                    :label="`${dept.ksmc || '-'}（${dept.ksdm || '-'}）`"
                    :value="dept.ksdm"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="工作组">
                <el-select v-model="profileForm.gzzdm" filterable clearable placeholder="请选择工作组" style="width: 100%">
                  <el-option
                    v-for="group in workgroups"
                    :key="group.gzzdm"
                    :label="group.gzzmc || group.gzzdm"
                    :value="group.gzzdm"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="身份证号">
                <el-input v-model.trim="profileForm.czysfzhm" placeholder="请输入身份证号码" />
              </el-form-item>
            </div>
            <div class="form-actions">
              <el-button @click="loadProfile">重新读取</el-button>
              <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存资料</el-button>
            </div>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="电子签名" name="signature">
          <div class="security-tip">
            <el-icon><Lock /></el-icon>
            <span>上传、更换或清除电子签名前，需要先验证当前账号密码。</span>
          </div>
          <div class="signature-card">
            <div class="signature-preview" :class="{ empty: !signaturePreview }">
              <img v-if="signaturePreview" :src="signaturePreview" alt="电子签名预览" />
              <span v-else>暂无电子签名</span>
            </div>
            <div class="signature-controls">
              <el-input
                v-model="signaturePassword"
                type="password"
                show-password
                placeholder="请输入当前账号密码"
                @keyup.enter="verifySignatureIdentity"
              >
                <template #append>
                  <el-button :loading="verifyingSignature" @click="verifySignatureIdentity">校验身份</el-button>
                </template>
              </el-input>
              <div class="signature-hint">支持 PNG / JPG / WEBP，大小不超过 5MB。</div>
              <div class="signature-actions">
                <el-upload
                  ref="signatureUploadRef"
                  action="#"
                  accept="image/png,image/jpeg,image/webp"
                  :auto-upload="false"
                  :show-file-list="false"
                  :disabled="!signatureVerified"
                  :on-change="handleSignatureChange"
                >
                  <el-button type="primary" plain :disabled="!signatureVerified" :icon="UploadFilled">
                    {{ signaturePreview ? '更换电子签' : '上传电子签' }}
                  </el-button>
                </el-upload>
                <el-button
                  v-if="signaturePreview"
                  type="danger"
                  plain
                  :disabled="!signatureVerified"
                  :icon="Delete"
                  @click="clearSignature"
                >清除电子签</el-button>
                <el-tag v-if="signatureVerified" type="success" effect="plain">身份已校验</el-tag>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="修改密码" name="password">
          <div class="security-tip">
            <el-icon><Lock /></el-icon>
            <span>修改登录密码前，需要先验证当前账号密码。</span>
          </div>
          <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="94px" class="password-form">
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="至少 6 位" />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="changingPassword" @click="changePassword">确认修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </FloatingPanel>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { Delete, Lock, UploadFilled } from '@element-plus/icons-vue'
import FloatingPanel from '@/components/FloatingPanel.vue'
import { generatePinyinCode } from '@/utils/pinyin'

const props = defineProps({
  modelValue: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const activeTab = ref('profile')
const loading = ref(false)
const savingProfile = ref(false)
const changingPassword = ref(false)
const verifyingSignature = ref(false)
const signatureVerified = ref(false)
const signaturePassword = ref('')
const signatureUploadRef = ref(null)
const profileFormRef = ref(null)
const passwordFormRef = ref(null)
const departments = ref([])
const workgroups = ref([])
const profile = reactive({
  czydm: '',
  czyxm: '',
  pym: '',
  ksdm: '',
  zcdm: '',
  gzzdm: '',
  czysfzhm: '',
  dzqm: '',
  dzqmMimeType: '',
  hasDzqm: false,
  glybz: false,
  ysbz: false
})
const profileForm = reactive({
  czydm: '',
  czyxm: '',
  pym: '',
  ksdm: '',
  zcdm: '',
  gzzdm: '',
  czysfzhm: ''
})
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== passwordForm.newPassword) callback(new Error('两次输入的新密码不一致'))
  else callback()
}
const profileRules = {
  czyxm: [{ required: true, message: '姓名不能为空', trigger: 'blur' }]
}
const passwordRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码长度不能少于 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const avatarText = computed(() => String(profile.czyxm || profile.czydm || '用').slice(-2))
const departmentMap = computed(() => new Map(departments.value.map(item => [item.ksdm, item.ksmc])))
const departmentLabel = computed(() => departmentMap.value.get(profile.ksdm) || profile.ksdm || '未设置科室')
const signaturePreview = computed(() => profile.dzqm
  ? `data:${profile.dzqmMimeType || 'image/png'};base64,${profile.dzqm}`
  : '')

const currentCode = () => {
  try {
    return JSON.parse(localStorage.getItem('user') || '{}').czydm || ''
  } catch (e) {
    return ''
  }
}

const fillProfile = data => {
  Object.assign(profile, data || {})
  Object.assign(profileForm, {
    czydm: profile.czydm || '',
    czyxm: profile.czyxm || '',
    pym: profile.pym || '',
    ksdm: profile.ksdm || '',
    zcdm: profile.zcdm || '',
    gzzdm: profile.gzzdm || '',
    czysfzhm: profile.czysfzhm || ''
  })
}

const loadProfile = async () => {
  const czydm = currentCode()
  if (!czydm) return ElMessage.error('未读取到当前登录账号，请重新登录')
  loading.value = true
  try {
    const [profileResult, deptResult, groupResult] = await Promise.allSettled([
      axios.get('/api/system/personal-center/profile', { params: { czydm } }),
      axios.get('/api/basic/dept/list'),
      axios.get('/api/basic/workgroup/list')
    ])
    if (profileResult.status === 'fulfilled' && profileResult.value.data?.success) {
      fillProfile(profileResult.value.data.data)
    } else if (profileResult.status === 'fulfilled') {
      ElMessage.warning(profileResult.value.data?.message || '读取个人资料失败')
    }
    if (deptResult.status === 'fulfilled') {
      departments.value = Array.isArray(deptResult.value.data) ? deptResult.value.data : []
    }
    if (groupResult.status === 'fulfilled') {
      workgroups.value = Array.isArray(groupResult.value.data) ? groupResult.value.data : []
    }
  } catch (error) {
    ElMessage.error('读取个人资料失败：' + (error.response?.data?.message || error.message))
  } finally {
    loading.value = false
  }
}

const saveProfile = async () => {
  if (!profileFormRef.value) return
  try {
    await profileFormRef.value.validate()
    savingProfile.value = true
    const { data } = await axios.post('/api/system/personal-center/profile/save', {
      ...profileForm,
      czydm: currentCode()
    })
    if (!data?.success) throw new Error(data?.message || '保存失败')
    fillProfile(data.data)
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    localStorage.setItem('user', JSON.stringify({ ...user, ...data.data }))
    ElMessage.success(data.message || '个人信息保存成功')
  } catch (error) {
    if (error?.message && !error.message.includes('validation')) {
      ElMessage.error(error.message)
    }
  } finally {
    savingProfile.value = false
  }
}

const verifySignatureIdentity = async () => {
  if (!signaturePassword.value) return ElMessage.warning('请输入当前账号密码')
  verifyingSignature.value = true
  try {
    const { data } = await axios.post('/api/system/personal-center/verify-password', {
      czydm: currentCode(),
      password: signaturePassword.value
    })
    if (!data?.success) throw new Error(data?.message || '身份校验失败')
    signatureVerified.value = true
    ElMessage.success('身份校验通过')
  } catch (error) {
    signatureVerified.value = false
    ElMessage.error(error.message || '身份校验失败')
  } finally {
    verifyingSignature.value = false
  }
}

const persistSignature = async (dzqm, clear = false) => {
  if (!signatureVerified.value) return ElMessage.warning('请先校验当前账号密码')
  const { data } = await axios.post('/api/system/personal-center/signature/save', {
    czydm: currentCode(),
    password: signaturePassword.value,
    dzqm,
    clear
  })
  if (!data?.success) throw new Error(data?.message || '电子签名保存失败')
  fillProfile(data.data)
  ElMessage.success(data.message || '电子签名已更新')
}

const handleSignatureChange = uploadFile => {
  const file = uploadFile?.raw
  if (!file) return
  if (!file.type.startsWith('image/')) {
    signatureUploadRef.value?.clearFiles()
    return ElMessage.warning('请选择图片文件')
  }
  if (file.size > 5 * 1024 * 1024) {
    signatureUploadRef.value?.clearFiles()
    return ElMessage.warning('电子签名图片不能超过 5MB')
  }
  const reader = new FileReader()
  reader.onload = async () => {
    try {
      await persistSignature(String(reader.result || ''))
    } catch (error) {
      ElMessage.error(error.message || '电子签名保存失败')
    } finally {
      signatureUploadRef.value?.clearFiles()
    }
  }
  reader.onerror = () => ElMessage.error('读取电子签名图片失败')
  reader.readAsDataURL(file)
}

const clearSignature = async () => {
  try {
    await persistSignature('', true)
  } catch (error) {
    ElMessage.error(error.message || '清除电子签名失败')
  }
}

const changePassword = async () => {
  if (!passwordFormRef.value) return
  try {
    await passwordFormRef.value.validate()
    changingPassword.value = true
    const { data } = await axios.post('/api/system/password/change', {
      czydm: currentCode(),
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    if (!data?.success) throw new Error(data?.message || '密码修改失败')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    signaturePassword.value = ''
    signatureVerified.value = false
    passwordFormRef.value.clearValidate()
    ElMessage.success('密码修改成功，请使用新密码进行后续身份校验')
  } catch (error) {
    if (error?.message && !error.message.includes('validation')) {
      ElMessage.error(error.message)
    }
  } finally {
    changingPassword.value = false
  }
}

watch(visible, value => {
  if (!value) return
  activeTab.value = 'profile'
  signaturePassword.value = ''
  signatureVerified.value = false
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  loadProfile()
})
</script>

<style scoped>
.personal-center-panel :deep(.panel-content) {
  padding: 0;
  overflow: hidden;
  background: #f4f7fb;
}

.personal-center {
  height: 100%;
  min-height: 0;
  padding: 16px 18px 18px;
  overflow-y: auto;
  box-sizing: border-box;
}

.account-banner {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: #fff;
  border: 1px solid #e3ebf4;
  border-radius: 6px;
}

.account-avatar {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  background: #2f6fbd;
  border-radius: 50%;
}

.account-copy {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.account-copy strong {
  color: #26364a;
  font-size: 16px;
}

.account-copy span {
  overflow: hidden;
  color: #7d8999;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.personal-tabs {
  margin-top: 12px;
}

.personal-tabs :deep(.el-tabs__header) {
  margin-bottom: 14px;
  padding: 0 12px;
  background: #fff;
  border: 1px solid #e3ebf4;
  border-radius: 6px 6px 0 0;
}

.personal-tabs :deep(.el-tabs__content) {
  padding: 18px;
  background: #fff;
  border: 1px solid #e3ebf4;
  border-top: 0;
  border-radius: 0 0 6px 6px;
}

.form-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 0 14px;
}

.span-2 {
  grid-column: span 2;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 4px;
}

.security-tip {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 16px;
  padding: 10px 12px;
  color: #8a6515;
  font-size: 12px;
  background: #fff8e8;
  border: 1px solid #f3dfb4;
  border-radius: 4px;
}

.signature-card {
  display: grid;
  grid-template-columns: 210px minmax(0, 1fr);
  gap: 22px;
  align-items: center;
}

.signature-preview {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 126px;
  color: #8c98a8;
  font-size: 13px;
  background: #fbfcfe;
  border: 1px dashed #b9c8da;
  border-radius: 4px;
}

.signature-preview img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.signature-controls {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.signature-hint {
  color: #8a94a6;
  font-size: 12px;
}

.signature-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.signature-actions :deep(.el-upload) {
  display: inline-flex;
}

.password-form {
  max-width: 520px;
}

@media (max-width: 680px) {
  .form-grid,
  .signature-card {
    grid-template-columns: 1fr;
  }

  .span-2 {
    grid-column: auto;
  }
}
</style>
