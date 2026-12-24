<template>
  <div class="patient-application-page">
    <div class="application-layout">
      <section class="application-panel">
        <div class="panel-header">患者申请信息</div>
        <div class="panel-content">
          <div class="filter-bar lis-search-panel lis-search-form">
            <div class="filter-row lis-search-row lis-search-row-primary">
              <div class="filter-field lis-search-field lis-search-date">
                <label>申请时间</label>
                <el-date-picker
                  v-model="dateRange"
                  type="daterange"
                  value-format="YYYY-MM-DD"
                  range-separator="~"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  :clearable="false"
                  class="date-range"
                />
              </div>
              <div class="filter-field lis-search-field">
                <label>查询</label>
                <el-input
                  v-model="keyword"
                  clearable
                  placeholder="申请单号/姓名/患者ID/门诊号/住院号"
                  class="keyword-input"
                  @keyup.enter="loadApplications"
                />
              </div>
              <div class="filter-actions lis-search-actions">
                <el-button @click="resetFilters">重置</el-button>
                <el-button type="primary" @click="loadApplications">搜索</el-button>
              </div>
            </div>
          </div>

          <div class="action-bar">
            <div>
              <el-button type="primary" @click="openNewApplication">新增</el-button>
              <el-button :disabled="!selectedApplication" @click="openEditApplication()">
                修改
              </el-button>
              <el-button
                type="danger"
                :disabled="!selectedApplication"
                @click="deleteApplication"
              >
                删除
              </el-button>
            </div>
            <span>共 {{ applicationRows.length }} 条</span>
          </div>

          <div class="application-table">
            <el-table
              v-loading="applicationLoading"
              :data="applicationRows"
              height="100%"
              border
              stripe
              highlight-current-row
              row-key="id"
              empty-text="暂无患者申请单"
              @current-change="selectApplication"
            >
              <el-table-column prop="applicationNo" label="申请单号" min-width="150" />
              <el-table-column prop="visitType" label="就诊类别" width="90" />
              <el-table-column prop="patientName" label="姓名" min-width="90" />
              <el-table-column prop="gender" label="性别" width="64" />
              <el-table-column prop="age" label="年龄" width="72" />
              <el-table-column prop="applicationTime" label="申请时间" min-width="160" />
              <el-table-column prop="idNumber" label="身份证号" min-width="160" show-overflow-tooltip />
              <el-table-column prop="phone" label="联系电话" min-width="120" />
              <el-table-column label="操作" width="80" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click.stop="openEditApplication(row)">
                    修改
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
      </section>

      <section class="item-panel">
        <div class="panel-header">
          <span>申请项目信息</span>
          <div class="right-header-actions">
            <span v-if="selectedApplication" class="selected-application">
              {{ selectedApplication.applicationNo }} / {{ selectedApplication.patientName }}
            </span>
            <el-button
              type="primary"
              :disabled="!selectedApplication"
              @click="openAddItemsDialog"
            >
              添加项目
            </el-button>
          </div>
        </div>
        <div class="panel-content item-content">
          <el-table
            v-loading="itemLoading"
            :data="itemRows"
            height="100%"
            border
            stripe
            empty-text="请选择左侧申请单后添加项目"
          >
            <el-table-column type="index" label="序号" width="58" />
            <el-table-column prop="projectName" label="项目名称" min-width="180" />
            <el-table-column prop="specimenType" label="标本种类" min-width="110" />
            <el-table-column label="紧急" width="76" align="center">
              <template #default="{ row }">
                <el-tag :type="row.urgent === 1 ? 'danger' : 'info'" effect="light">
                  {{ row.urgent === 1 ? '是' : '否' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="projectCode" label="项目代码" min-width="110" />
            <el-table-column prop="statusCode" label="状态编码" min-width="100" />
            <el-table-column label="操作" width="210" fixed="right">
              <template #default="{ row }">
                <div class="item-actions">
                  <span>待打印条码</span>
                  <el-switch
                    v-model="row.printBarcode"
                    :active-value="1"
                    :inactive-value="0"
                    @change="handlePrintBarcodeChange(row)"
                  />
                  <el-button link type="danger" @click="deleteItem(row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>
    </div>

    <el-dialog
      v-model="applicationDialogVisible"
      :title="applicationForm.id ? '修改申请单' : '添加申请单'"
      width="860px"
      :close-on-click-modal="false"
      append-to-body
    >
      <el-form
        ref="applicationFormRef"
        :model="applicationForm"
        :rules="applicationRules"
        label-width="90px"
      >
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="申请单号" prop="applicationNo">
              <el-input v-model="applicationForm.applicationNo" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="就诊类别" prop="visitType">
              <el-select v-model="applicationForm.visitType" style="width:100%">
                <el-option label="门诊" value="门诊" />
                <el-option label="住院" value="住院" />
                <el-option label="体检" value="体检" />
                <el-option label="急诊" value="急诊" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="证件类型" prop="idType">
              <el-select v-model="applicationForm.idType" style="width:100%">
                <el-option label="身份证" value="身份证" />
                <el-option label="护照" value="护照" />
                <el-option label="港澳台通行证" value="港澳台通行证" />
                <el-option label="其他" value="其他" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="证件号码" prop="idNumber">
              <el-input v-model="applicationForm.idNumber" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="patientName">
              <el-input v-model="applicationForm.patientName" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别" prop="gender">
              <el-select v-model="applicationForm.gender" style="width:100%">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
                <el-option label="未知" value="未知" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年龄" prop="age">
              <el-input v-model="applicationForm.age" placeholder="例如：35岁" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="民族">
              <el-input v-model="applicationForm.ethnicity" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出生日期">
              <el-date-picker
                v-model="applicationForm.birthDate"
                type="date"
                value-format="YYYY-MM-DD"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话" prop="phone">
              <el-input v-model="applicationForm.phone" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="身高">
              <el-input-number v-model="applicationForm.height" :min="0" :precision="1" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="体重">
              <el-input-number v-model="applicationForm.weight" :min="0" :precision="1" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="ABO血型">
              <el-select v-model="applicationForm.aboBlood" clearable style="width:100%">
                <el-option label="A型" value="A" />
                <el-option label="B型" value="B" />
                <el-option label="AB型" value="AB" />
                <el-option label="O型" value="O" />
                <el-option label="不详" value="不详" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Rh血型">
              <el-select v-model="applicationForm.rhBlood" clearable style="width:100%">
                <el-option label="阳性" value="阳性" />
                <el-option label="阴性" value="阴性" />
                <el-option label="不详" value="不详" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="门诊号">
              <el-input v-model="applicationForm.outpatientNo" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="住院号">
              <el-input v-model="applicationForm.inpatientNo" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="主诊断" prop="primaryDiagnosis">
              <el-input v-model="applicationForm.primaryDiagnosis" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="注意事项">
              <el-input v-model="applicationForm.attention" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="applicationDialogVisible = false">关闭</el-button>
        <el-button type="primary" :loading="applicationSaving" @click="submitApplication">
          提交
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="itemDialogVisible"
      title="添加申请单项目"
      width="760px"
      :close-on-click-modal="false"
      append-to-body
    >
      <div class="dialog-filter-bar lis-search-form">
        <div class="filter-row lis-search-row">
          <div class="filter-field lis-search-field">
            <label>项目分类</label>
            <el-select v-model="itemCategory" clearable placeholder="项目分类">
              <el-option
                v-for="item in comboCategories"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </div>
          <div class="filter-field lis-search-field">
            <label>项目</label>
            <el-input
              v-model="itemKeyword"
              clearable
              placeholder="项目名称/项目代码"
              @keyup.enter="loadAvailableCombos"
            />
          </div>
          <div class="filter-actions lis-search-actions">
            <el-button type="primary" @click="loadAvailableCombos">查询</el-button>
          </div>
        </div>
      </div>

      <el-table
        ref="comboTableRef"
        v-loading="comboLoading"
        :data="availableCombos"
        height="390"
        border
        stripe
        row-key="comboId"
        @selection-change="selectedCombos = $event"
      >
        <el-table-column type="selection" width="48" />
        <el-table-column prop="projectName" label="项目名称" min-width="180" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column prop="projectCode" label="项目代码" width="120" />
        <el-table-column prop="amount" label="金额" width="100" />
      </el-table>

      <template #footer>
        <el-button @click="itemDialogVisible = false">关闭</el-button>
        <el-button
          type="primary"
          :disabled="selectedCombos.length === 0"
          :loading="itemSaving"
          @click="submitItems"
        >
          提交
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addPatientApplicationItems,
  deletePatientApplication,
  deletePatientApplicationItem,
  fetchPatientApplicationComboCategories,
  fetchPatientApplicationCombos,
  fetchPatientApplicationItems,
  fetchPatientApplications,
  savePatientApplication,
  updateItemPrintBarcode
} from '../api/patientApplication'

const applicationRows = ref([])
const applicationLoading = ref(false)
const selectedApplication = ref(null)

const itemRows = ref([])
const itemLoading = ref(false)

const applicationDialogVisible = ref(false)
const applicationSaving = ref(false)
const applicationFormRef = ref(null)
const applicationForm = reactive(createEmptyApplication())

const itemDialogVisible = ref(false)
const itemSaving = ref(false)
const comboLoading = ref(false)
const comboTableRef = ref(null)
const comboCategories = ref([])
const itemCategory = ref('')
const itemKeyword = ref('')
const availableCombos = ref([])
const selectedCombos = ref([])

const keyword = ref('')
const dateRange = ref(currentMonthRange())

const applicationRules = {
  applicationNo: [{ required: true, message: '请输入申请单号', trigger: 'blur' }],
  visitType: [{ required: true, message: '请选择就诊类别', trigger: 'change' }],
  idType: [{ required: true, message: '请选择证件类型', trigger: 'change' }],
  idNumber: [{ required: true, message: '请输入证件号码', trigger: 'blur' }],
  patientName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  age: [{ required: true, message: '请输入年龄', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }],
  primaryDiagnosis: [{ required: true, message: '请输入主诊断', trigger: 'blur' }]
}

function createEmptyApplication() {
  return {
    id: null,
    applicationNo: '',
    visitType: '门诊',
    idType: '身份证',
    idNumber: '',
    patientName: '',
    gender: '',
    age: '',
    ethnicity: '',
    birthDate: '',
    height: null,
    weight: null,
    phone: '',
    aboBlood: '',
    rhBlood: '',
    primaryDiagnosis: '',
    attention: '',
    outpatientNo: '',
    inpatientNo: ''
  }
}

function formatDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function currentMonthRange() {
  const now = new Date()
  return [
    formatDate(new Date(now.getFullYear(), now.getMonth(), 1)),
    formatDate(now)
  ]
}

function suggestedApplicationNo() {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `PA${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`
}

const loadApplications = async () => {
  applicationLoading.value = true
  try {
    const [beginDate, endDate] = dateRange.value || ['', '']
    const { data } = await fetchPatientApplications({
      beginDate,
      endDate,
      keyword: keyword.value.trim()
    })
    applicationRows.value = data || []
    if (selectedApplication.value) {
      const matched = applicationRows.value.find(row => row.id === selectedApplication.value.id)
      if (matched) {
        selectedApplication.value = matched
      } else {
        selectedApplication.value = null
        itemRows.value = []
      }
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载患者申请单失败')
  } finally {
    applicationLoading.value = false
  }
}

const selectApplication = async (row) => {
  selectedApplication.value = row || null
  if (!row?.id) {
    itemRows.value = []
    return
  }
  await loadItems(row.id)
}

const loadItems = async (applicationId) => {
  itemLoading.value = true
  try {
    const { data } = await fetchPatientApplicationItems(applicationId)
    itemRows.value = data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载申请项目失败')
  } finally {
    itemLoading.value = false
  }
}

const resetFilters = () => {
  dateRange.value = currentMonthRange()
  keyword.value = ''
  selectedApplication.value = null
  itemRows.value = []
  loadApplications()
}

const openNewApplication = () => {
  Object.assign(applicationForm, createEmptyApplication(), {
    applicationNo: suggestedApplicationNo()
  })
  applicationDialogVisible.value = true
}

const openEditApplication = (row = selectedApplication.value) => {
  if (!row) {
    ElMessage.warning('请先选择患者申请单')
    return
  }
  selectedApplication.value = row
  Object.assign(applicationForm, createEmptyApplication(), row)
  applicationDialogVisible.value = true
}

const submitApplication = async () => {
  if (!applicationFormRef.value) return
  await applicationFormRef.value.validate(async valid => {
    if (!valid) return
    applicationSaving.value = true
    try {
      const { data } = await savePatientApplication({ ...applicationForm })
      if (data.success) {
        ElMessage.success(data.message || '保存成功')
        applicationDialogVisible.value = false
        await loadApplications()
        const matched = applicationRows.value.find(row => row.id === data.id)
        if (matched) {
          await selectApplication(matched)
        }
      } else {
        ElMessage.error(data.message || '保存失败')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '保存失败')
    } finally {
      applicationSaving.value = false
    }
  })
}

const deleteApplication = async () => {
  if (!selectedApplication.value) return
  try {
    await ElMessageBox.confirm(
      `确定删除申请单“${selectedApplication.value.applicationNo}”及其所有项目吗？`,
      '提示',
      { type: 'warning' }
    )
    const { data } = await deletePatientApplication(selectedApplication.value.id)
    ElMessage.success(data.message || '删除成功')
    selectedApplication.value = null
    itemRows.value = []
    await loadApplications()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '删除失败')
    }
  }
}

const openAddItemsDialog = async () => {
  if (!selectedApplication.value) return
  itemCategory.value = ''
  itemKeyword.value = ''
  selectedCombos.value = []
  itemDialogVisible.value = true
  await Promise.all([loadComboCategories(), loadAvailableCombos()])
}

const loadComboCategories = async () => {
  try {
    const { data } = await fetchPatientApplicationComboCategories()
    comboCategories.value = data || []
  } catch (error) {
    comboCategories.value = []
  }
}

const loadAvailableCombos = async () => {
  if (!selectedApplication.value) return
  comboLoading.value = true
  try {
    const { data } = await fetchPatientApplicationCombos({
      applicationId: selectedApplication.value.id,
      category: itemCategory.value,
      keyword: itemKeyword.value.trim()
    })
    availableCombos.value = data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载项目组合失败')
  } finally {
    comboLoading.value = false
  }
}

const submitItems = async () => {
  if (!selectedApplication.value || selectedCombos.value.length === 0) return
  itemSaving.value = true
  try {
    const comboIds = selectedCombos.value.map(item => item.comboId)
    const { data } = await addPatientApplicationItems(selectedApplication.value.id, comboIds)
    ElMessage.success(data.message || '添加项目成功')
    itemDialogVisible.value = false
    await loadItems(selectedApplication.value.id)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '添加项目失败')
  } finally {
    itemSaving.value = false
  }
}

const deleteItem = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除项目“${row.projectName}”吗？`, '提示', { type: 'warning' })
    const { data } = await deletePatientApplicationItem(row.id)
    ElMessage.success(data.message || '删除成功')
    await loadItems(selectedApplication.value.id)
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '删除失败')
    }
  }
}

const handlePrintBarcodeChange = async (row) => {
  try {
    await updateItemPrintBarcode(row.id, row.printBarcode)
  } catch (error) {
    row.printBarcode = row.printBarcode === 1 ? 0 : 1
    ElMessage.error(error.response?.data?.message || '更新待打印条码状态失败')
  }
}

onMounted(() => {
  loadApplications()
})
</script>

<style scoped>
.patient-application-page {
  height: 100%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 10px;
  background: #eef3f8;
  overflow: hidden;
}

.page-title {
  height: 42px;
  padding: 0 14px;
  display: flex;
  align-items: center;
  color: #273548;
  font-size: 16px;
  font-weight: 600;
  background: #ffffff;
  border: 1px solid #dbe4ee;
  border-bottom: none;
}

.application-layout {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(650px, 0.95fr) minmax(560px, 1.05fr);
  gap: 10px;
}

.application-panel,
.item-panel {
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #ffffff;
  border: 1px solid #dbe4ee;
}

.panel-header {
  height: 38px;
  padding: 0 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #3d4d61;
  font-size: 14px;
  font-weight: 600;
  background: #f5f8fb;
  border-bottom: 1px solid #dbe4ee;
}

.panel-content {
  flex: 1;
  min-height: 0;
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.date-range {
  width: 100%;
}

.keyword-input {
  width: 100%;
}

.action-bar {
  min-height: 38px;
  padding: 4px 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #66758a;
  font-size: 12px;
  background: #f8fbfe;
  border: 1px solid #dbe4ee;
}

.application-table,
.item-content {
  flex: 1;
  min-height: 0;
}

.item-content {
  padding: 0;
}

.right-header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.selected-application {
  color: #1f6fbf;
  font-size: 12px;
  font-weight: 400;
}

.item-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}

.dialog-filter-bar {
  margin-bottom: 10px;
}

.patient-application-page :deep(.el-table) {
  font-size: 12px;
}

.patient-application-page :deep(.el-table th.el-table__cell) {
  color: #425166;
  font-weight: 600;
  background: #edf3f8;
}

.patient-application-page :deep(.el-form-item) {
  margin-bottom: 14px;
}

@media (max-width: 1350px) {
  .application-layout {
    grid-template-columns: 1fr;
    overflow-y: auto;
  }

  .application-panel,
  .item-panel {
    min-height: 520px;
  }
}
</style>
