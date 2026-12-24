<template>
  <div class="inpatient-page">
    <OrderSyncErrorNotice />
    <el-tabs v-model="activeTab" class="inpatient-tabs" @tab-change="handleTabChange">
      <el-tab-pane label="申请单项目" name="application">
        <section class="filter-panel lis-search-panel">
          <div class="filter-grid lis-search-form">
            <div class="filter-row lis-search-row lis-search-row-primary">
              <div class="filter-field lis-search-field lis-search-date">
                <label>申请时间</label>
                <el-date-picker
                  v-model="applicationFilter.dateRange"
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
                <label>申请科室</label>
                <el-select v-model="applicationFilter.deptCode" filterable clearable placeholder="全部科室">
                  <el-option
                    v-for="item in options.departments"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-field lis-search-field">
                <label>申请医生</label>
                <el-select v-model="applicationFilter.doctorCode" filterable clearable placeholder="全部医生">
                  <el-option
                    v-for="item in options.doctors"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-field lis-search-field">
                <label>标本类型</label>
                <el-select v-model="applicationFilter.specimenTypeCode" filterable clearable placeholder="全部类型">
                  <el-option
                    v-for="item in options.specimenTypes"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-actions lis-search-actions">
                <el-button type="primary" :loading="syncing" @click="handleSync">
                  <el-icon><Refresh /></el-icon>
                  同步申请单
                </el-button>
                <el-button @click="resetApplicationFilter">重置</el-button>
                <el-button type="success" @click="loadApplications">查询</el-button>
              </div>
            </div>

            <div class="filter-row lis-search-row lis-search-row-secondary">
              <div class="filter-field lis-search-field">
                <label>患者姓名/就诊号</label>
                <el-input
                  v-model="applicationFilter.patientKeyword"
                  clearable
                  placeholder="姓名或就诊号"
                  @keyup.enter="loadApplications"
                />
              </div>

              <div class="filter-field lis-search-field">
                <label>患者ID</label>
                <el-input
                  v-model="applicationFilter.patientId"
                  clearable
                  placeholder="患者唯一ID精准检索"
                  @keyup.enter="loadApplications"
                />
              </div>
              <div class="filter-check lis-search-check">
                <el-checkbox v-model="applicationFilter.showInvalid">显示作废信息</el-checkbox>
              </div>
            </div>
          </div>
        </section>

        <section class="action-bar">
          <div>
            <el-button
              type="primary"
              :loading="samplingItemsLoading"
              :disabled="selectedApplicationRows.length === 0"
              @click="handlePrintSelectedItems"
            >
              <el-icon><Printer /></el-icon>
              打印条码
            </el-button>
          </div>
          <span>已选择 {{ selectedApplicationRows.length }} 个项目</span>
        </section>

        <div class="table-shell">
          <el-table
            v-loading="loadingApplications"
            :data="applicationRows"
            height="100%"
            border
            stripe
            row-key="itemId"
            empty-text="当前条件下暂无待采样住院申请项目"
            @selection-change="selectedApplicationRows = $event"
          >
            <el-table-column type="selection" width="46" fixed="left" />
            <el-table-column type="index" label="序号" width="58" fixed="left" />
            <el-table-column label="急查标记" width="82" align="center">
              <template #default="{ row }">
                <span :class="urgencyClass(row)">{{ urgencyText(row) || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="applicationNo" label="申请单号" min-width="155" fixed="left" />
            <el-table-column prop="patientName" label="患者姓名" min-width="90" fixed="left" />
            <el-table-column prop="bedNo" label="床号" width="76" />
            <el-table-column prop="gender" label="性别" width="64" />
            <el-table-column prop="age" label="年龄" width="76" />
            <el-table-column prop="visitNo" label="住院号" min-width="120" />
            <el-table-column prop="specimenType" label="标本类型" min-width="100" />
            <el-table-column prop="projectName" label="申请项目" min-width="220" show-overflow-tooltip />
            <el-table-column prop="category" label="项目分类" min-width="110" />
            <el-table-column prop="amount" label="金额" width="86" align="right" />
            <el-table-column prop="applicationTime" label="申请时间" min-width="165" />
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="已开申请列表" name="sampling">
        <section class="filter-panel lis-search-panel">
          <div class="filter-grid lis-search-form">
            <div class="filter-row lis-search-row lis-search-row-primary">
              <div class="filter-field lis-search-field lis-search-date">
                <label>申请时间</label>
                <el-date-picker
                  v-model="samplingFilter.dateRange"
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
                <label>申请科室</label>
                <el-select v-model="samplingFilter.deptCode" filterable clearable placeholder="全部科室">
                  <el-option
                    v-for="item in options.departments"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-field lis-search-field">
                <label>申请医生</label>
                <el-select v-model="samplingFilter.doctorCode" filterable clearable placeholder="全部医生">
                  <el-option
                    v-for="item in options.doctors"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-field lis-search-field">
                <label>执行人</label>
                <el-select v-model="samplingFilter.samplerCode" filterable clearable placeholder="全部执行人">
                  <el-option
                    v-for="item in options.samplers"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-actions lis-search-actions">
                <el-button @click="resetSamplingFilter">重置</el-button>
                <el-button type="success" @click="loadSamplingApplications">查询</el-button>
              </div>
            </div>

            <div class="filter-row lis-search-row lis-search-row-secondary">
              <div class="filter-field lis-search-field">
                <label>标本类型</label>
                <el-select v-model="samplingFilter.specimenTypeCode" filterable clearable placeholder="全部类型">
                  <el-option
                    v-for="item in options.specimenTypes"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-field lis-search-field">
                <label>状态</label>
                <el-select v-model="samplingFilter.sampleStatus" clearable placeholder="全部状态">
                  <el-option
                    v-for="item in options.statuses"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>

              <div class="filter-field lis-search-field">
                <label>患者姓名/就诊号</label>
                <el-input
                  v-model="samplingFilter.patientKeyword"
                  clearable
                  placeholder="姓名或就诊号"
                  @keyup.enter="loadSamplingApplications"
                />
              </div>

              <div class="filter-field lis-search-field">
                <label>患者ID</label>
                <el-input
                  v-model="samplingFilter.patientId"
                  clearable
                  placeholder="患者唯一ID精准检索"
                  @keyup.enter="loadSamplingApplications"
                />
              </div>
            </div>
          </div>
        </section>

        <section class="action-bar sampling-actions">
          <div class="action-group">
            <el-button
              type="primary"
              :disabled="!canRegisterSelected"
              :loading="registering"
              @click="handleRegisterSelected"
            >
              采样登记并送出
            </el-button>
            <el-button type="success" @click="scanDialogVisible = true">扫码登记</el-button>
            <el-button :disabled="selectedSamplingRows.length === 0" @click="printBarcodes(selectedSamplingRows)">
              打印条码
            </el-button>
            <el-button :disabled="selectedSamplingRows.length !== 1" @click="openSplitDialog">手工拆管</el-button>
            <el-button :disabled="selectedSamplingRows.length !== 1" @click="openModifyDialog">修改登记</el-button>
            <el-button :disabled="selectedSamplingRows.length !== 1" @click="openAppendDialog">追加项目</el-button>
            <el-button
              :disabled="selectedSamplingRows.length !== 1 || ![2, 3, 6, 7].includes(Number(selectedSamplingRows[0]?.sampleStatus))"
              @click="handlePrintReport"
            >
              打印报告
            </el-button>
          </div>
          <span>已选择 {{ selectedSamplingRows.length }} 条</span>
        </section>

        <div class="table-shell">
          <el-table
            v-loading="loadingSampling"
            :data="samplingRows"
            height="100%"
            border
            stripe
            row-key="id"
            empty-text="暂无已开申请单"
            @selection-change="selectedSamplingRows = $event"
          >
            <el-table-column type="selection" width="46" fixed="left" />
            <el-table-column type="index" label="序号" width="58" fixed="left" />
            <el-table-column label="状态" width="90" fixed="left">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.sampleStatus)" effect="light">
                  {{ statusText(row.sampleStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="急/外标记" width="92" align="center">
              <template #default="{ row }">
                <span :class="urgencyClass(row)">{{ samplingFlagText(row) || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="patientName" label="患者姓名" min-width="90" fixed="left" />
            <el-table-column prop="bedNo" label="床号" width="76" />
            <el-table-column prop="sex" label="性别" width="64" />
            <el-table-column label="年龄" width="76">
              <template #default="{ row }">{{ row.age || '' }}{{ row.ageUnit || '' }}</template>
            </el-table-column>
            <el-table-column prop="containerType" label="样本容器" min-width="120" />
            <el-table-column prop="testItems" label="送检项目" min-width="240" show-overflow-tooltip />
            <el-table-column prop="barcode" label="条码号" min-width="150" />
            <el-table-column prop="applicationNo" label="申请单号" min-width="150" />
            <el-table-column prop="deptName" label="申请科室" min-width="110" />
            <el-table-column prop="doctorName" label="申请医生" min-width="100" />
            <el-table-column prop="visitNo" label="住院号" min-width="120" />
          </el-table>
        </div>

        <footer class="statistics-bar">
          <span>待采样:<strong class="status-pending">{{ statistics.pending }}</strong></span>
          <span>已采集:<strong class="status-sampled">{{ statistics.sampled }}</strong></span>
          <span>已送出:<strong class="status-sampled">{{ statistics.sentOut }}</strong></span>
          <span>已核收:<strong class="status-audited">{{ statistics.received }}</strong></span>
          <span>已复审:<strong class="status-audited">{{ statistics.finalReviewed }}</strong></span>
        </footer>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="scanDialogVisible" title="扫码登记" width="440px" @opened="focusScanInput">
      <el-form label-width="80px">
        <el-form-item label="标本条码">
          <el-input
            ref="scanInputRef"
            v-model="scanBarcode"
            clearable
            placeholder="请使用扫码枪扫描条码"
            @keyup.enter="handleScanRegister"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scanDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="scanLoading" @click="handleScanRegister">登记</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="splitDialogVisible" title="手工拆管" width="460px">
      <el-form label-width="100px">
        <el-form-item label="申请单号">
          <span>{{ selectedSamplingRows[0]?.applicationNo }}</span>
        </el-form-item>
        <el-form-item label="拆管数量">
          <el-input-number v-model="splitTubeCount" :min="2" :max="20" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="splitDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="splitLoading" @click="handleSplitTubes">确认拆管</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="modifyDialogVisible" title="修改登记" width="520px">
      <el-form label-width="100px">
        <el-form-item label="执行人">
          <el-select v-model="modifyForm.samplerCode" filterable>
            <el-option
              v-for="item in options.samplers"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="采样时间">
          <el-date-picker
            v-model="modifyForm.samplingTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择采样时间"
          />
        </el-form-item>
        <el-form-item label="样本容器">
          <el-input v-model="modifyForm.containerType" placeholder="如：紫帽管、黄帽管" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="modifyForm.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modifyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="modifyLoading" @click="handleModifyRegistration">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="appendDialogVisible" title="追加检验项目" width="520px">
      <el-form label-width="100px">
        <el-form-item label="申请单号">
          <span>{{ selectedSamplingRows[0]?.applicationNo }}</span>
        </el-form-item>
        <el-form-item label="追加项目">
          <el-input
            v-model="appendItemsText"
            type="textarea"
            :rows="4"
            placeholder="多个项目使用中文逗号或顿号分隔"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appendDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="appendLoading" @click="handleAppendItems">确认追加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import OrderSyncErrorNotice from '../components/OrderSyncErrorNotice.vue'
import {
  appendInpatientItems,
  fetchInpatientOptions,
  fetchInpatientSampleReport,
  fetchInpatientSamplingItems,
  fetchSamplingApplications,
  modifyInpatientSampleRegistration,
  printInpatientBarcodes,
  registerInpatientSamples,
  prepareInpatientBarcodes,
  scanRegisterInpatientSampling,
  splitInpatientTubes,
  syncInpatientApplications
} from '../api/inpatientSampling'
import { printPdfBlobWithControlOrPreview } from '../utils/printControl'

const activeTab = ref('application')
const loadingApplications = ref(false)
const loadingSampling = ref(false)
const syncing = ref(false)
const samplingItemsLoading = ref(false)
const applicationRows = ref([])
const samplingRows = ref([])
const selectedApplicationRows = ref([])
const selectedSamplingRows = ref([])
const registering = ref(false)
const statistics = reactive({
  pending: 0,
  sampled: 0,
  sentOut: 0,
  received: 0,
  testing: 0,
  firstReviewed: 0,
  finalReviewed: 0,
  reportPrinted: 0
})

const scanDialogVisible = ref(false)
const scanBarcode = ref('')
const scanInputRef = ref(null)
const scanLoading = ref(false)

const splitDialogVisible = ref(false)
const splitTubeCount = ref(2)
const splitLoading = ref(false)

const modifyDialogVisible = ref(false)
const modifyLoading = ref(false)
const modifyForm = reactive({
  samplerCode: '',
  samplingTime: '',
  containerType: '',
  remark: ''
})

const appendDialogVisible = ref(false)
const appendLoading = ref(false)
const appendItemsText = ref('')

const options = reactive({
  departments: [],
  doctors: [],
  samplers: [],
  specimenTypes: [],
  statuses: [
    { value: 0, label: '待采样' },
    { value: 1, label: '已采集' },
    { value: 2, label: '已送出' },
    { value: 3, label: '已核收' },
    { value: 4, label: '检验中' },
    { value: 5, label: '已初审' },
    { value: 6, label: '已复审' },
    { value: 7, label: '已打印报告' },
    { value: 9, label: '已拒收' }
  ]
})

const formatDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const createDefaultRange = () => {
  const end = new Date()
  const begin = new Date(end)
  begin.setDate(end.getDate() - 1)
  return [formatDate(begin), formatDate(end)]
}

const applicationFilter = reactive({
  dateRange: createDefaultRange(),
  deptCode: '',
  doctorCode: '',
  specimenTypeCode: '',
  patientKeyword: '',
  patientId: '',
  showInvalid: false
})

const samplingFilter = reactive({
  dateRange: createDefaultRange(),
  deptCode: '',
  doctorCode: '',
  samplerCode: '',
  specimenTypeCode: '',
  sampleStatus: '',
  patientKeyword: '',
  patientId: ''
})

const currentOperator = computed(() => readCurrentOperator())

// 支持多选批量采样登记并送出：勾选的每条都必须是待采样/已采集
const canRegisterSelected = computed(() => {
  const rows = selectedSamplingRows.value
  return rows.length > 0
    && rows.every(row => [0, 1].includes(Number(row.sampleStatus)))
})

const readCurrentOperator = () => {
  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    return {
      code: user.czydm || 'admin',
      name: user.czyxm || user.czydm || '系统管理员'
    }
  } catch (error) {
    return { code: 'admin', name: '系统管理员' }
  }
}

const buildQuery = (filter) => {
  const [beginDate, endDate] = filter.dateRange || createDefaultRange()
  return {
    beginDate,
    endDate,
    deptCode: filter.deptCode || '',
    doctorCode: filter.doctorCode || '',
    samplerCode: filter.samplerCode || '',
    specimenTypeCode: filter.specimenTypeCode || '',
    sampleStatus: filter.sampleStatus === '' ? '' : filter.sampleStatus,
    patientKeyword: filter.patientKeyword || '',
    patientId: filter.patientId || '',
    showInvalid: filter.showInvalid === true
  }
}

const loadOptions = async () => {
  const { data } = await fetchInpatientOptions()
  Object.assign(options, {
    departments: data.departments || [],
    doctors: data.doctors || [],
    samplers: data.samplers || [],
    specimenTypes: data.specimenTypes || [],
    statuses: data.statuses || options.statuses
  })
}

const loadApplications = async () => {
  loadingApplications.value = true
  try {
    const { data } = await fetchInpatientSamplingItems(buildQuery(applicationFilter))
    applicationRows.value = data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载住院申请项目失败')
  } finally {
    loadingApplications.value = false
  }
}

const loadSamplingApplications = async () => {
  loadingSampling.value = true
  try {
    const { data } = await fetchSamplingApplications(buildQuery(samplingFilter))
    samplingRows.value = data.data || []
    statistics.pending = data.statistics?.pending || 0
    statistics.sampled = data.statistics?.sampled || 0
    statistics.sentOut = data.statistics?.sentOut || 0
    statistics.received = data.statistics?.received || 0
    statistics.testing = data.statistics?.testing || 0
    statistics.firstReviewed = data.statistics?.firstReviewed || 0
    statistics.finalReviewed = data.statistics?.finalReviewed || 0
    statistics.reportPrinted = data.statistics?.reportPrinted || 0
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载采样列表失败')
  } finally {
    loadingSampling.value = false
  }
}

const handleSync = async () => {
  syncing.value = true
  try {
    const { data } = await syncInpatientApplications(buildQuery(applicationFilter))
    ElMessage.success(data.message || '同步完成')
    await Promise.all([loadOptions(), loadApplications(), loadSamplingApplications()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '同步失败')
  } finally {
    syncing.value = false
  }
}

const resetApplicationFilter = () => {
  Object.assign(applicationFilter, {
    dateRange: createDefaultRange(),
    deptCode: '',
    doctorCode: '',
    specimenTypeCode: '',
    patientKeyword: '',
    patientId: '',
    showInvalid: false
  })
  loadApplications()
}

const resetSamplingFilter = () => {
  Object.assign(samplingFilter, {
    dateRange: createDefaultRange(),
    deptCode: '',
    doctorCode: '',
    samplerCode: '',
    specimenTypeCode: '',
    sampleStatus: '',
    patientKeyword: '',
    patientId: ''
  })
  loadSamplingApplications()
}

const handleTabChange = (name) => {
  if (name === 'application') {
    loadApplications()
  } else {
    loadSamplingApplications()
  }
}

const handleSampleSelectedItems = async () => {
  const itemIds = selectedApplicationRows.value.map(row => row.itemId).filter(Boolean)
  if (itemIds.length === 0) {
    ElMessage.warning('请选择需要采样的申请项目')
    return
  }
  samplingItemsLoading.value = true
  try {
    const { data } = await prepareInpatientBarcodes({
      itemIds,
      collectorCode: currentOperator.value.code,
      collectorName: currentOperator.value.name,
      samplingTime: nowText(),
      autoSend: false
    })
    const sampleIds = (data.tubes || []).map(item => item.sampleId).filter(Boolean)
    ElMessage.success(`项目采样完成，共生成 ${data.tubeCount || sampleIds.length || 0} 管样本`)
    await Promise.all([loadApplications(), loadSamplingApplications()])
    if (sampleIds.length > 0) {
      await printBarcodes(sampleIds.map(id => ({ id })))
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '住院项目采样失败')
  } finally {
    samplingItemsLoading.value = false
  }
}

const handlePrintSelectedItems = async () => {
  const itemIds = selectedApplicationRows.value.map(row => row.itemId).filter(Boolean)
  if (itemIds.length === 0) {
    ElMessage.warning('请选择需要分管的申请项目')
    return
  }
  samplingItemsLoading.value = true
  try {
    const { data } = await prepareInpatientBarcodes({
      itemIds,
      collectorCode: currentOperator.value.code,
      collectorName: currentOperator.value.name,
      samplingTime: nowText()
    })
    const sampleIds = (data.tubes || []).map(item => item.sampleId).filter(Boolean)
    ElMessage.success(`分管完成，共生成 ${data.tubeCount || sampleIds.length || 0} 管，正在打印条码`)
    await Promise.all([loadApplications(), loadSamplingApplications()])
    if (sampleIds.length > 0) {
      await printBarcodes(sampleIds.map(id => ({ id })))
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '住院项目分管失败')
  } finally {
    samplingItemsLoading.value = false
  }
}

const printBarcodes = async (rows) => {
  const ids = rows
    .map(row => row.sampleId || row.id)
    .filter(Boolean)
  if (ids.length === 0) {
    ElMessage.warning('请先选择需要打印条码的标本')
    return
  }
  try {
    const response = await printInpatientBarcodes(ids)
    const blob = new Blob([response.data], { type: 'application/pdf' })
    const result = await printPdfBlobWithControlOrPreview(blob)
    if (result.direct) {
      if (result.result?.saved && result.result?.filePath) {
        ElMessage.success(`条码 PDF 已保存：${result.result.filePath}`)
      } else {
        ElMessage.success('条码已发送到打印控件')
      }
    }
    await Promise.all([loadApplications(), loadSamplingApplications()])
  } catch (error) {
    ElMessage.error(await readBlobError(error) || error.message || '条码打印失败')
  }
}

const readBlobError = async (error) => {
  const data = error.response?.data
  if (data instanceof Blob) {
    try {
      const text = await data.text()
      const json = JSON.parse(text)
      return json.message
    } catch (ignored) {
      return ''
    }
  }
  return data?.message
}

const handleRegisterSelected = async () => {
  const rows = selectedSamplingRows.value
  if (rows.length === 0) return
  registering.value = true
  try {
    const { data } = await registerInpatientSamples(rows.map(row => row.id), {
      samplerCode: currentOperator.value.code,
      samplerName: currentOperator.value.name,
      samplingTime: nowText(),
      autoSend: true
    })
    const message = data.message || '采样登记并送出成功'
    if (data.failCount > 0) {
      const detail = (data.errors || []).slice(0, 5).join('；')
      ElMessage.warning(detail ? `${message}（${detail}）` : message)
    } else {
      ElMessage.success(message)
    }
    selectedSamplingRows.value = []
    await loadSamplingApplications()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '采样登记并送出失败')
  } finally {
    registering.value = false
  }
}

const focusScanInput = () => {
  scanInputRef.value?.focus()
}

const handleScanRegister = async () => {
  if (!scanBarcode.value.trim()) {
    ElMessage.warning('请输入或扫描条码')
    return
  }
  scanLoading.value = true
  try {
    const { data } = await scanRegisterInpatientSampling({
      barcode: scanBarcode.value.trim(),
      samplerCode: currentOperator.value.code,
      samplerName: currentOperator.value.name,
      samplingTime: nowText(),
      autoSend: true
    })
    ElMessage.success(data.message || '扫码登记成功')
    scanBarcode.value = ''
    scanDialogVisible.value = false
    await loadSamplingApplications()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '扫码登记失败')
  } finally {
    scanLoading.value = false
  }
}

const openSplitDialog = () => {
  splitTubeCount.value = 2
  splitDialogVisible.value = true
}

const handleSplitTubes = async () => {
  const row = selectedSamplingRows.value[0]
  if (!row?.applicationId) {
    ElMessage.warning('当前样本未关联住院申请单，不能拆管')
    return
  }
  splitLoading.value = true
  try {
    const { data } = await splitInpatientTubes(row.applicationId, splitTubeCount.value)
    ElMessage.success(data.message || '拆管成功')
    splitDialogVisible.value = false
    await Promise.all([loadSamplingApplications(), loadApplications()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '拆管失败')
  } finally {
    splitLoading.value = false
  }
}

const openModifyDialog = () => {
  const row = selectedSamplingRows.value[0]
  if (!row) return
  modifyForm.samplerCode = row.collectorCode || currentOperator.value.code
  modifyForm.samplingTime = row.samplingTime || nowText()
  modifyForm.containerType = row.containerType || ''
  modifyForm.remark = row.remark || ''
  modifyDialogVisible.value = true
}

const handleModifyRegistration = async () => {
  const row = selectedSamplingRows.value[0]
  if (!row) return
  modifyLoading.value = true
  try {
    const sampler = options.samplers.find(item => item.value === modifyForm.samplerCode)
    const { data } = await modifyInpatientSampleRegistration(row.id, {
      ...modifyForm,
      samplerName: sampler?.label || modifyForm.samplerCode
    })
    ElMessage.success(data.message || '修改成功')
    modifyDialogVisible.value = false
    await loadSamplingApplications()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '修改失败')
  } finally {
    modifyLoading.value = false
  }
}

const openAppendDialog = () => {
  appendItemsText.value = ''
  appendDialogVisible.value = true
}

const handleAppendItems = async () => {
  const row = selectedSamplingRows.value[0]
  if (!row?.applicationId) {
    ElMessage.warning('当前样本未关联住院申请单，不能追加项目')
    return
  }
  if (!appendItemsText.value.trim()) {
    ElMessage.warning('请输入需要追加的检验项目')
    return
  }
  appendLoading.value = true
  try {
    const { data } = await appendInpatientItems(row.applicationId, appendItemsText.value.trim())
    ElMessage.success(data.message || '项目追加成功')
    appendDialogVisible.value = false
    await Promise.all([loadSamplingApplications(), loadApplications()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '追加项目失败')
  } finally {
    appendLoading.value = false
  }
}

const handlePrintReport = async () => {
  const row = selectedSamplingRows.value[0]
  if (!row) return
  try {
    const { data } = await fetchInpatientSampleReport(row.id)
    window.open(data.url, '_blank')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '报告打印失败')
  }
}

const nowText = () => {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

const statusText = (status) => {
  const labels = ['待采样', '已采集', '已送出', '已核收', '检验中', '已初审', '已复审', '已打印报告', '取消审核', '已拒收']
  return labels[Number(status)] || '未知'
}

const statusTagType = (status) => {
  if (status === 0) return 'info'
  if (status === 1) return 'primary'
  if (status === 2) return 'warning'
  if ([3, 5, 6].includes(Number(status))) return 'success'
  if (status === 4) return 'primary'
  return 'info'
}

const urgencyText = (row) => {
  if (row.urgency === 3) return '危'
  if (row.urgency === 2) return '急'
  return ''
}

const samplingFlagText = (row) => {
  const flags = []
  if (row.urgency === 3) flags.push('危')
  if (row.urgency === 2) flags.push('急')
  if (row.externalFlag === 1) flags.push('外')
  return flags.join('/')
}

const urgencyClass = (row) => ({
  'flag-danger': row.urgency === 3,
  'flag-warning': row.urgency === 2
})

onMounted(async () => {
  try {
    await loadOptions()
  } catch (error) {
    ElMessage.warning('科室、医生等下拉选项加载失败')
  }
  await Promise.all([loadApplications(), loadSamplingApplications()])
})
</script>

<style scoped>
.inpatient-page {
  height: 100%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #eef3f8;
  overflow: hidden;
}

.page-heading {
  height: 62px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  border-bottom: 1px solid #d9e2ec;
}

.page-heading h2 {
  margin: 0;
  color: #1f2d3d;
  font-size: 18px;
  font-weight: 600;
}

.page-heading p {
  margin: 3px 0 0;
  color: #728096;
  font-size: 12px;
}

.heading-state {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #66758a;
  font-size: 12px;
}

.heading-state strong {
  color: #1f6fbf;
}

.inpatient-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0 12px 10px;
}

.inpatient-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 4px;
  background: #ffffff;
}

.inpatient-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}

.inpatient-tabs :deep(.el-tab-pane) {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-top: 8px;
}

.filter-panel {
  flex: 0 0 auto;
  padding: 10px 12px;
  background: #ffffff;
  border: 1px solid #dbe4ee;
}

.filter-check {
  min-width: 120px;
}

.filter-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.action-bar {
  flex: 0 0 auto;
  min-height: 42px;
  padding: 5px 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  background: #f8fbfe;
  border: 1px solid #dbe4ee;
  color: #66758a;
  font-size: 12px;
}

.action-group {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.action-bar :deep(.el-button + .el-button) {
  margin-left: 0;
}

.table-shell {
  flex: 1;
  min-height: 260px;
  background: #ffffff;
  border: 1px solid #dbe4ee;
  overflow: hidden;
}

.table-shell :deep(.el-table) {
  --el-table-header-bg-color: #edf3f8;
  --el-table-row-hover-bg-color: #eef7ff;
  font-size: 12px;
}

.table-shell :deep(.el-table th.el-table__cell) {
  color: #425166;
  font-weight: 600;
}

.flag-danger {
  color: #c62828;
  font-weight: 700;
}

.flag-warning {
  color: #d97706;
  font-weight: 700;
}

.statistics-bar {
  flex: 0 0 auto;
  height: 38px;
  padding: 0 14px;
  display: flex;
  align-items: center;
  gap: 28px;
  background: #ffffff;
  border: 1px solid #dbe4ee;
  color: #4d5c70;
  font-size: 13px;
}

.statistics-bar strong {
  margin-left: 4px;
  font-size: 15px;
}

.status-pending {
  color: #d97706;
}

.status-sampled {
  color: #1f6fbf;
}

.status-audited {
  color: #2f855a;
}

:deep(.el-dialog .el-select),
:deep(.el-dialog .el-date-editor) {
  width: 100%;
}

@media (max-width: 1100px) {
  .heading-state {
    display: none;
  }
}
</style>
