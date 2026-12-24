<template>
  <FloatingPanel
    v-model="visible"
    title="人员信息设置"
    :width="1280"
    :height="740"
    :min-width="980"
    :min-height="600"
    :embedded="embedded"
    class="staff-setting-panel"
  >
    <div class="staff-workspace" v-loading="loading">
      <aside class="staff-dept-panel">
        <div class="side-heading">
          <div>
            <strong>科室列表</strong>
            <span>共 {{ departments.length }} 个</span>
          </div>
          <el-button link :icon="Refresh" title="刷新科室和用户数据" @click="loadAll" />
        </div>
        <div class="side-search">
          <el-input
            v-model="deptKeyword"
            clearable
            :prefix-icon="Search"
            placeholder="搜索科室名称 / 代码"
          />
        </div>
        <div class="dept-scroll">
          <button
            type="button"
            class="dept-item"
            :class="{ active: selectedDept === '' }"
            @click="selectDepartment('')"
          >
            <span class="dept-icon"><el-icon><OfficeBuilding /></el-icon></span>
            <span class="dept-copy">
              <strong>全部人员</strong>
              <small>全部科室</small>
            </span>
            <em>{{ allStaffRows.length }}</em>
          </button>
          <button
            v-for="dept in filteredDepartments"
            :key="dept.ksdm"
            type="button"
            class="dept-item"
            :class="{ active: selectedDept === dept.ksdm }"
            @click="selectDepartment(dept.ksdm)"
          >
            <span class="dept-icon"><el-icon><Grid /></el-icon></span>
            <span class="dept-copy">
              <strong>{{ dept.ksmc || '-' }}</strong>
              <small>{{ dept.ksdm || '-' }}</small>
            </span>
            <em>{{ deptCountMap[dept.ksdm] || 0 }}</em>
          </button>
          <el-empty v-if="!filteredDepartments.length" description="暂无科室" :image-size="54" />
        </div>
      </aside>

      <section class="staff-list-panel">
        <div class="staff-toolbar">
          <div class="toolbar-title">
            <strong>{{ selectedDept ? departmentName(selectedDept) : '全部人员' }}</strong>
            <span>{{ selectedDept || '全部科室' }}</span>
          </div>
          <div class="toolbar-filters">
            <el-input
              v-model="searchKeyword"
              clearable
              :prefix-icon="Search"
              placeholder="账号 / 姓名 / 拼音码"
              style="width: 210px"
              @keyup.enter="applySearch"
              @clear="applySearch"
            />
            <el-select v-model="searchStatus" style="width: 112px" @change="applySearch">
              <el-option label="全部状态" value="ALL" />
              <el-option label="正常" value="ACTIVE" />
              <el-option label="停用" value="INACTIVE" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="applySearch">查询</el-button>
            <el-button :icon="RefreshLeft" @click="resetSearch">重置</el-button>
            <el-button type="primary" plain :icon="Plus" @click="startAdd">新增用户</el-button>
          </div>
        </div>

        <div class="staff-summary">
          <span>当前列表 <strong>{{ filteredStaff.length }}</strong> 人</span>
          <span>正常账号 <strong>{{ enabledStaffCount }}</strong> 人</span>
          <span>管理员 <strong>{{ adminStaffCount }}</strong> 人</span>
        </div>

        <div class="staff-table-wrap">
          <el-table
            ref="tableRef"
            :data="pageRows"
            height="100%"
            border
            stripe
            size="small"
            row-key="czydm"
            highlight-current-row
            empty-text="暂无用户数据"
            @current-change="onStaffSelect"
          >
            <el-table-column type="index" label="序号" width="58" align="center" />
            <el-table-column prop="czydm" label="用户账号" min-width="120" show-overflow-tooltip />
            <el-table-column prop="czyxm" label="姓名" width="110" show-overflow-tooltip />
            <el-table-column label="所属科室" min-width="150" show-overflow-tooltip>
              <template #default="{ row }">{{ departmentName(row.ksdm) }}</template>
            </el-table-column>
            <el-table-column label="业务角色" min-width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <el-tag v-if="row.roleId" type="warning" effect="plain" size="small">
                  {{ roleName(row.roleId) }}
                </el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="业务身份" min-width="180">
              <template #default="{ row }">
                <div class="role-tags">
                  <el-tag v-if="isAdminRole(row.roleId)" type="danger" effect="light" size="small">系统管理员</el-tag>
                  <el-tag v-if="isOperator(row.czybz)" type="primary" effect="light" size="small">操作员</el-tag>
                  <el-tag v-if="isTrue(row.ysbz)" type="success" effect="light" size="small">医生</el-tag>
                  <el-tag v-if="!isAdminRole(row.roleId) && !isOperator(row.czybz) && !isTrue(row.ysbz)" type="info" effect="plain" size="small">普通用户</el-tag>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="zcdm" label="职称" width="90" show-overflow-tooltip>
              <template #default="{ row }">{{ row.zcdm || '-' }}</template>
            </el-table-column>
            <el-table-column label="电子签" width="82" align="center">
              <template #default="{ row }">
                <el-tag :type="row.hasDzqm || row.dzqm ? 'success' : 'info'" effect="plain" size="small">
                  {{ row.hasDzqm || row.dzqm ? '已上传' : '未上传' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="84" align="center">
              <template #default="{ row }">
                <el-tag :type="isEnabled(row) ? 'success' : 'info'" effect="light" size="small">
                  {{ isEnabled(row) ? '正常' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="132" align="center" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click.stop="selectStaff(row)">编辑</el-button>
                <el-button link type="warning" size="small" @click.stop="openResetPassword(row)">重置密码</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="pagination-row">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :page-sizes="[20, 50, 100]"
            :total="filteredStaff.length"
            small
            layout="total, sizes, prev, pager, next"
            @current-change="handlePageChange"
            @size-change="handlePageSizeChange"
          />
        </div>
      </section>

      <aside class="staff-editor-panel">
        <div class="editor-heading">
          <div>
            <strong>{{ formMode === 'add' ? '新增用户' : '用户详情' }}</strong>
            <span>{{ formMode === 'add' ? '创建新的操作员账号' : (selectedStaff?.czydm || '请选择用户') }}</span>
          </div>
          <el-tag v-if="formMode === 'edit' && selectedStaff" :type="Number(form.sybz) === 1 ? 'success' : 'info'" effect="light">
            {{ Number(form.sybz) === 1 ? '正常' : '停用' }}
          </el-tag>
        </div>

        <el-form class="staff-form" label-position="top" :model="form">
          <div class="form-grid">
            <el-form-item label="用户账号" required>
              <el-input v-model.trim="form.czydm" :disabled="formMode === 'edit'" placeholder="请输入登录账号" />
            </el-form-item>
            <el-form-item label="姓名" required>
              <el-input v-model.trim="form.czyxm" placeholder="请输入姓名" @keyup.enter="form.pym = generatePinyinCode(form.czyxm)" />
            </el-form-item>
            <el-form-item label="拼音码">
              <el-input v-model.trim="form.pym" placeholder="如：ZHANGSAN" />
            </el-form-item>
            <el-form-item label="HIS账号">
              <el-input v-model.trim="form.hisCzydm" placeholder="HIS 用户编码" />
            </el-form-item>
            <el-form-item label="所属科室" required class="span-2">
              <el-select v-model="form.ksdm" filterable clearable placeholder="请选择所属科室" style="width: 100%">
                <el-option
                  v-for="dept in departments"
                  :key="dept.ksdm"
                  :label="`${dept.ksmc || '-'}（${dept.ksdm || '-'}）`"
                  :value="dept.ksdm"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="职称代码">
              <el-input v-model.trim="form.zcdm" placeholder="请输入职称代码" />
            </el-form-item>
            <el-form-item label="工作组">
              <el-select v-model="form.gzzdm" filterable clearable placeholder="请选择工作组" style="width: 100%">
                <el-option
                  v-for="group in workgroups"
                  :key="group.gzzdm"
                  :label="group.gzzmc || group.gzzdm"
                  :value="group.gzzdm"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="身份证号" class="span-2">
              <el-input v-model.trim="form.czysfzhm" placeholder="请输入身份证号码" />
            </el-form-item>
          </div>

          <div class="form-section">
            <div class="form-section-title">电子签名</div>
            <div class="signature-editor">
              <div class="signature-preview" :class="{ 'is-empty': !signaturePreview }">
                <img v-if="signaturePreview" :src="signaturePreview" alt="电子签名预览" />
                <span v-else>暂无电子签名</span>
              </div>
              <div class="signature-actions">
                <el-upload
                  ref="signatureUploadRef"
                  action="#"
                  accept="image/png,image/jpeg,image/webp"
                  :auto-upload="false"
                  :show-file-list="false"
                  :on-change="handleSignatureChange"
                >
                  <el-button type="primary" plain :icon="UploadFilled">
                    {{ signaturePreview ? '更换签名' : '上传签名' }}
                  </el-button>
                </el-upload>
                <el-button v-if="signaturePreview" link type="danger" :icon="Delete" @click="clearSignature">
                  清除签名
                </el-button>
                <span class="signature-hint">支持 PNG / JPG / WEBP，建议使用透明底图片，大小不超过 5MB</span>
              </div>
            </div>
          </div>

          <div class="form-section">
            <div class="form-section-title">角色授权</div>
            <el-form-item label="业务角色" class="role-select-item" required>
              <el-select v-model="form.roleId" filterable clearable placeholder="请选择角色" style="width: 100%">
                <el-option
                  v-for="role in roles"
                  :key="role.roleId"
                  :label="`${role.roleName || role.roleCode}（${role.roleCode}）`"
                  :value="role.roleId"
                />
              </el-select>
            </el-form-item>
            <div class="role-checkboxes">
              <el-checkbox v-model="form.czybz">操作员</el-checkbox>
              <el-checkbox v-model="form.ysbz">医生</el-checkbox>
            </div>
            <div class="role-permission-tip">菜单和操作权限由所选业务角色统一决定，此处身份标识仅用于业务区分。</div>
          </div>

          <div class="form-section">
            <div class="form-section-title">账号状态</div>
            <div class="switch-row">
              <div>
                <strong>启用账号</strong>
                <span>{{ Number(form.sybz) === 1 ? '当前账号可正常使用' : '当前账号已停用' }}</span>
              </div>
              <el-switch v-model="form.sybz" :active-value="1" :inactive-value="0" />
            </div>
          </div>
        </el-form>

        <div class="editor-actions">
          <el-button @click="cancelEdit">取消</el-button>
          <el-button type="primary" :loading="saving" @click="saveForm">保存用户</el-button>
        </div>
      </aside>
    </div>

    <el-dialog
      v-model="resetPasswordVisible"
      title="重置用户密码"
      width="420px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-form label-width="88px">
        <el-form-item label="用户账号">
          <el-input :model-value="resetPasswordForm.czydm" disabled />
        </el-form-item>
        <el-form-item label="用户姓名">
          <el-input :model-value="resetPasswordForm.czyxm" disabled />
        </el-form-item>
        <el-form-item label="新密码" required>
          <el-input
            v-model="resetPasswordForm.newPassword"
            type="password"
            show-password
            placeholder="请输入不少于 6 位的新密码"
            @keyup.enter="submitResetPassword"
          />
        </el-form-item>
        <el-form-item label="确认密码" required>
          <el-input
            v-model="resetPasswordForm.confirmPassword"
            type="password"
            show-password
            placeholder="请再次输入新密码"
            @keyup.enter="submitResetPassword"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetPasswordVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetPasswordSaving" @click="submitResetPassword">确认重置</el-button>
      </template>
    </el-dialog>
  </FloatingPanel>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import {
  Grid,
  OfficeBuilding,
  Plus,
  Delete,
  Refresh,
  RefreshLeft,
  Search,
  UploadFilled
} from '@element-plus/icons-vue'
import FloatingPanel from '@/components/FloatingPanel.vue'
import { generatePinyinCode } from '@/utils/pinyin'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  embedded: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const loading = ref(false)
const saving = ref(false)
const resetPasswordVisible = ref(false)
const resetPasswordSaving = ref(false)
const tableRef = ref(null)
const signatureUploadRef = ref(null)
const departments = ref([])
const workgroups = ref([])
const roles = ref([])
const allStaffRows = ref([])
const selectedStaff = ref(null)
const selectedDept = ref('')
const formMode = ref('edit')
const deptKeyword = ref('')
const searchKeyword = ref('')
const queryKeyword = ref('')
const searchStatus = ref('ALL')
const queryStatus = ref('ALL')
const page = ref(1)
const pageSize = ref(20)

const emptyForm = () => ({
  czydm: '',
  czyxm: '',
  pym: '',
  ksdm: '',
  zcdm: '',
  hisCzydm: '',
  gzzdm: '',
  czysfzhm: '',
  dzqm: '',
  dzqmMimeType: '',
  hasDzqm: false,
  qkdzqm: false,
  roleId: null,
  ysbz: false,
  czybz: true,
  sybz: 1
})
const form = reactive(emptyForm())
const resetPasswordForm = reactive({
  czydm: '',
  czyxm: '',
  newPassword: '',
  confirmPassword: ''
})

const isTrue = value => value === true || Number(value) === 1
const isOperator = value => value === null || value === undefined || isTrue(value)
const isEnabled = row => Number(row?.sybz ?? 1) === 1
const departmentMap = computed(() => new Map(departments.value.map(item => [item.ksdm, item.ksmc])))
const workgroupMap = computed(() => new Map(workgroups.value.map(item => [item.gzzdm, item.gzzmc || item.gzzdm])))
const roleMap = computed(() => new Map(roles.value.map(item => [Number(item.roleId), item.roleName || item.roleCode])))
const roleCodeMap = computed(() => new Map(roles.value.map(item => [Number(item.roleId), String(item.roleCode || '').toUpperCase()])))
const signaturePreview = computed(() => {
  const value = String(form.dzqm || '')
  if (!value) return ''
  if (value.startsWith('data:')) return value
  return `data:${form.dzqmMimeType || 'image/png'};base64,${value}`
})
const deptCountMap = computed(() => allStaffRows.value.reduce((result, item) => {
  const key = item.ksdm || ''
  result[key] = (result[key] || 0) + 1
  return result
}, {}))
const filteredDepartments = computed(() => {
  const keyword = deptKeyword.value.trim().toLowerCase()
  if (!keyword) return departments.value
  return departments.value.filter(item => [item.ksdm, item.ksmc, item.pym]
    .some(value => String(value || '').toLowerCase().includes(keyword)))
})
const filteredStaff = computed(() => {
  const keyword = queryKeyword.value.trim().toLowerCase()
  return allStaffRows.value.filter(item => {
    if (selectedDept.value && item.ksdm !== selectedDept.value) return false
    if (queryStatus.value === 'ACTIVE' && !isEnabled(item)) return false
    if (queryStatus.value === 'INACTIVE' && isEnabled(item)) return false
    if (!keyword) return true
    return [item.czydm, item.czyxm, item.pym, item.hisCzydm]
      .some(value => String(value || '').toLowerCase().includes(keyword))
  })
})
const pageRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredStaff.value.slice(start, start + pageSize.value)
})
const enabledStaffCount = computed(() => filteredStaff.value.filter(isEnabled).length)
const adminStaffCount = computed(() => filteredStaff.value.filter(item => isAdminRole(item.roleId)).length)

const departmentName = ksdm => departmentMap.value.get(ksdm) || ksdm || '-'
const roleName = roleId => roleMap.value.get(Number(roleId)) || `角色 ${roleId}`
const isAdminRole = roleId => roleCodeMap.value.get(Number(roleId)) === 'SYS_ADMIN'
const workgroupName = gzzdm => workgroupMap.value.get(gzzdm) || gzzdm || '-'

const fillForm = row => {
  Object.assign(form, emptyForm(), row || {}, {
    ysbz: isTrue(row?.ysbz),
    czybz: isTrue(row?.czybz ?? true),
    sybz: Number(row?.sybz ?? 1)
  })
  form.dzqm = row?.dzqm || ''
  form.dzqmMimeType = row?.dzqmMimeType || ''
  form.hasDzqm = Boolean(row?.hasDzqm ?? form.dzqm)
  form.qkdzqm = false
  form.roleId = row?.roleId == null ? null : Number(row.roleId)
}

const resetForm = () => {
  fillForm(null)
  form.ksdm = selectedDept.value || ''
}

const selectStaff = row => {
  selectedStaff.value = row || null
  formMode.value = 'edit'
  fillForm(row)
  nextTick(() => tableRef.value?.setCurrentRow(row || null))
}

const onStaffSelect = row => {
  if (!row) return
  selectStaff(row)
}

const selectDepartment = ksdm => {
  selectedDept.value = ksdm || ''
  page.value = 1
  nextTick(() => {
    const first = pageRows.value[0]
    if (first) selectStaff(first)
    else {
      selectedStaff.value = null
      resetForm()
    }
  })
}

const loadAll = async (keepSelection = false) => {
  loading.value = true
  try {
    const [deptResult, staffResult, groupResult, roleResult] = await Promise.allSettled([
      axios.get('/api/basic/dept/list'),
      axios.get('/api/basic/staff/list'),
      axios.get('/api/basic/workgroup/list'),
      axios.get('/api/system/role/options')
    ])
    if (deptResult.status === 'fulfilled') {
      departments.value = Array.isArray(deptResult.value.data) ? deptResult.value.data : []
    }
    if (staffResult.status === 'fulfilled') {
      allStaffRows.value = Array.isArray(staffResult.value.data) ? staffResult.value.data : []
    }
    if (groupResult.status === 'fulfilled') {
      workgroups.value = Array.isArray(groupResult.value.data) ? groupResult.value.data : []
    }
    if (roleResult.status === 'fulfilled') {
      roles.value = Array.isArray(roleResult.value.data) ? roleResult.value.data : []
    }
    const selectedCode = keepSelection ? selectedStaff.value?.czydm : ''
    const next = selectedCode
      ? allStaffRows.value.find(item => item.czydm === selectedCode)
      : filteredStaff.value[0]
    if (next) selectStaff(next)
    else if (formMode.value !== 'add') resetForm()
  } catch (error) {
    ElMessage.error('读取人员信息失败：' + (error.response?.data?.message || error.message))
  } finally {
    loading.value = false
  }
}

const applySearch = () => {
  queryKeyword.value = searchKeyword.value
  queryStatus.value = searchStatus.value
  page.value = 1
  nextTick(() => {
    const first = pageRows.value[0]
    if (first) selectStaff(first)
    else {
      selectedStaff.value = null
      resetForm()
    }
  })
}

const resetSearch = () => {
  searchKeyword.value = ''
  searchStatus.value = 'ALL'
  queryKeyword.value = ''
  queryStatus.value = 'ALL'
  page.value = 1
  nextTick(() => {
    const first = pageRows.value[0]
    if (first) selectStaff(first)
  })
}

const startAdd = () => {
  formMode.value = 'add'
  selectedStaff.value = null
  resetForm()
  tableRef.value?.setCurrentRow(null)
}

const cancelEdit = () => {
  if (selectedStaff.value) fillForm(selectedStaff.value)
  else resetForm()
  formMode.value = selectedStaff.value ? 'edit' : 'add'
}

const handlePageChange = () => {
  const first = pageRows.value[0]
  if (first) selectStaff(first)
}

const handlePageSizeChange = () => {
  page.value = 1
  const first = pageRows.value[0]
  if (first) selectStaff(first)
}

const handleSignatureChange = uploadFile => {
  const file = uploadFile?.raw
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    signatureUploadRef.value?.clearFiles()
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('电子签名图片不能超过 5MB')
    signatureUploadRef.value?.clearFiles()
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    form.dzqm = String(reader.result || '')
    form.dzqmMimeType = file.type || 'image/png'
    form.hasDzqm = true
    form.qkdzqm = false
    signatureUploadRef.value?.clearFiles()
  }
  reader.onerror = () => ElMessage.error('读取签名图片失败')
  reader.readAsDataURL(file)
}

const clearSignature = () => {
  form.dzqm = ''
  form.dzqmMimeType = ''
  form.hasDzqm = false
  form.qkdzqm = true
  signatureUploadRef.value?.clearFiles()
}

const saveForm = async () => {
  if (!form.czydm.trim()) return ElMessage.warning('用户账号不能为空')
  if (!form.czyxm.trim()) return ElMessage.warning('姓名不能为空')
  if (!form.ksdm.trim()) return ElMessage.warning('所属科室不能为空')
  if (!form.roleId) return ElMessage.warning('业务角色不能为空')
  saving.value = true
  try {
    const response = await axios.post('/api/basic/staff/save', { ...form, xgbz: formMode.value === 'edit' })
    if (response.data?.success) {
      ElMessage.success(response.data.message || '保存成功')
      await loadAll(true)
    } else {
      ElMessage.warning(response.data?.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error('保存失败：' + (error.response?.data?.message || error.message))
  } finally {
    saving.value = false
  }
}

const openResetPassword = row => {
  resetPasswordForm.czydm = row?.czydm || ''
  resetPasswordForm.czyxm = row?.czyxm || ''
  resetPasswordForm.newPassword = ''
  resetPasswordForm.confirmPassword = ''
  resetPasswordVisible.value = true
}

const submitResetPassword = async () => {
  if (!resetPasswordForm.czydm) return ElMessage.warning('用户账号不能为空')
  if (!resetPasswordForm.newPassword || resetPasswordForm.newPassword.length < 6) {
    return ElMessage.warning('新密码长度不能少于 6 位')
  }
  if (resetPasswordForm.newPassword !== resetPasswordForm.confirmPassword) {
    return ElMessage.warning('两次输入的密码不一致')
  }
  resetPasswordSaving.value = true
  try {
    const { data } = await axios.post('/api/basic/staff/reset-password', {
      czydm: resetPasswordForm.czydm,
      newPassword: resetPasswordForm.newPassword
    })
    if (data?.success) {
      ElMessage.success(data.message || '密码重置成功')
      resetPasswordVisible.value = false
    } else {
      ElMessage.warning(data?.message || '密码重置失败')
    }
  } catch (error) {
    ElMessage.error('密码重置失败：' + (error.response?.data?.message || error.message))
  } finally {
    resetPasswordSaving.value = false
  }
}

watch(visible, async value => {
  if (!value) return
  selectedDept.value = ''
  selectedStaff.value = null
  formMode.value = 'edit'
  deptKeyword.value = ''
  searchKeyword.value = ''
  queryKeyword.value = ''
  searchStatus.value = 'ALL'
  queryStatus.value = 'ALL'
  page.value = 1
  resetForm()
  await loadAll()
}, { immediate: true })
</script>

<style scoped>
.staff-setting-panel :deep(.panel-content) {
  padding: 0;
  overflow: hidden;
  background: #f2f6fa;
}

.staff-workspace {
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr) 350px;
  height: 100%;
  min-height: 0;
  color: #303133;
}

.staff-dept-panel,
.staff-list-panel,
.staff-editor-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  background: #fff;
}

.staff-dept-panel,
.staff-list-panel {
  border-right: 1px solid #dfe7f0;
}

.side-heading,
.staff-toolbar,
.editor-heading,
.panel-heading {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  min-height: 56px;
  padding: 9px 12px;
  border-bottom: 1px solid #edf1f6;
  box-sizing: border-box;
}

.side-heading > div,
.staff-toolbar .toolbar-title,
.editor-heading > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.side-heading strong,
.staff-toolbar strong,
.editor-heading strong,
.panel-heading strong {
  font-size: 14px;
}

.side-heading span,
.staff-toolbar span,
.editor-heading span,
.panel-heading span,
.switch-row span {
  overflow: hidden;
  color: #8a94a6;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.side-search {
  flex: none;
  padding: 8px 10px;
  border-bottom: 1px solid #edf1f6;
}

.dept-scroll {
  flex: 1;
  min-height: 0;
  padding: 6px;
  overflow-y: auto;
}

.dept-item {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 8px;
  min-height: 46px;
  padding: 6px 7px;
  color: #334155;
  text-align: left;
  background: transparent;
  border: 0;
  border-radius: 4px;
  cursor: pointer;
  box-sizing: border-box;
}

.dept-item:hover {
  background: #f3f7fc;
}

.dept-item.active {
  color: #1d63b5;
  background: #eaf3ff;
}

.dept-icon {
  display: inline-flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  color: #5d7898;
  background: #eef3f8;
  border-radius: 4px;
}

.dept-item.active .dept-icon {
  color: #fff;
  background: #409eff;
}

.dept-copy {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.dept-copy strong,
.dept-copy small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dept-copy strong {
  font-size: 13px;
  font-weight: 500;
}

.dept-copy small {
  color: #94a3b8;
  font-size: 11px;
}

.dept-item em {
  flex: none;
  min-width: 20px;
  color: #64748b;
  font-size: 11px;
  font-style: normal;
  text-align: right;
}

.staff-toolbar {
  align-items: flex-start;
  flex-direction: column;
  min-height: 86px;
}

.toolbar-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 7px;
  width: 100%;
}

.staff-summary {
  display: flex;
  flex: none;
  flex-wrap: wrap;
  gap: 18px;
  padding: 9px 12px;
  color: #64748b;
  font-size: 12px;
  background: #f8fafc;
  border-bottom: 1px solid #edf1f6;
}

.staff-summary strong {
  color: #1d4f91;
}

.staff-table-wrap {
  flex: 1;
  min-height: 0;
}

.staff-list-panel :deep(.el-table) {
  height: 100%;
}

.role-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.pagination-row {
  display: flex;
  flex: none;
  justify-content: flex-end;
  padding: 8px 10px;
  border-top: 1px solid #edf1f6;
}

.editor-heading {
  min-height: 56px;
}

.staff-form {
  flex: 1;
  min-height: 0;
  padding: 14px;
  overflow-y: auto;
}

.form-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 0 10px;
}

.span-2 {
  grid-column: span 2;
}

.form-section {
  margin-top: 4px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e8eef5;
}

.form-section + .form-section {
  margin-top: 10px;
}

.form-section-title {
  margin-bottom: 8px;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
}

.signature-editor {
  display: grid;
  grid-template-columns: 132px minmax(0, 1fr);
  gap: 12px;
  align-items: center;
}

.signature-preview {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 76px;
  overflow: hidden;
  background: #fff;
  border: 1px dashed #b8c8dc;
  border-radius: 4px;
}

.signature-preview img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.signature-preview.is-empty {
  color: #94a3b8;
  font-size: 12px;
}

.signature-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  min-width: 0;
}

.signature-actions :deep(.el-upload) {
  display: inline-flex;
}

.signature-hint {
  color: #8a94a6;
  font-size: 11px;
  line-height: 1.5;
}

.role-checkboxes {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
}

.role-select-item {
  margin-bottom: 8px;
}

.role-permission-tip {
  margin-top: 6px;
  color: #7a8496;
  font-size: 12px;
  line-height: 1.5;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.switch-row > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.switch-row strong {
  color: #334155;
  font-size: 13px;
}

.editor-actions {
  display: flex;
  flex: none;
  justify-content: flex-end;
  gap: 8px;
  padding: 10px 14px;
  background: #fafcff;
  border-top: 1px solid #edf1f6;
}

@media (max-width: 1100px) {
  .staff-workspace {
    grid-template-columns: 180px minmax(0, 1fr) 320px;
  }
}
</style>
