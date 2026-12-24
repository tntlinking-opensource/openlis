<template>
  <div class="doctor-report-page">
    <section class="patient-panel">
      <div class="panel-title">
        <div>
          <h3>患者列表</h3>
          <span>共 {{ patientTotal }} 人</span>
        </div>
        <el-button circle :icon="Refresh" :loading="patientLoading" @click="loadPatients" />
      </div>

      <div class="patient-filters">
        <el-input
          v-model="patientQuery.keyword"
          clearable
          :prefix-icon="Search"
          placeholder="患者姓名 / 就诊号 / 身份证"
          @keyup.enter="handlePatientQuery"
        />
        <div class="filter-grid">
          <el-select v-model="patientQuery.patientType" clearable placeholder="患者类型">
            <el-option v-for="item in patientTypes" :key="item" :label="item" :value="item" />
          </el-select>
          <el-select v-model="patientQuery.department" clearable filterable placeholder="就诊科室">
            <el-option v-for="item in departmentOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <el-date-picker
            v-model="patientQuery.dateRange"
            class="scope-select"
            type="daterange"
            unlink-panels
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
          />
        </div>
        <div class="filter-actions">
          <el-button :icon="RefreshLeft" @click="resetPatientQuery">重置</el-button>
          <el-button type="primary" :icon="Search" @click="handlePatientQuery">查询</el-button>
        </div>
      </div>

      <div v-loading="patientLoading" class="patient-list">
        <article
          v-for="patient in patients"
          :key="patient.patientKey"
          class="patient-item"
          :class="{ active: selectedPatient?.patientKey === patient.patientKey }"
          tabindex="0"
          @click="selectPatient(patient)"
          @keydown.enter="selectPatient(patient)"
        >
          <div class="patient-avatar">{{ patientNameInitial(patient.patientName) }}</div>
          <div class="patient-content">
            <div class="patient-row patient-name-row">
              <strong>{{ patient.patientName || '-' }}</strong>
              <span>{{ patient.sex || '-' }} / {{ ageText(patient) }}</span>
              <el-tag size="small" effect="plain">{{ patient.patientType || '未知' }}</el-tag>
            </div>
            <div class="patient-row patient-no-row">
              <span>就诊号：{{ patient.patientNo || '-' }}</span>
              <span v-if="patient.bedNumber">床号：{{ patient.bedNumber }}</span>
            </div>
            <div class="patient-row patient-meta-row">
              <span>{{ patient.department || '科室未设置' }}</span>
              <span>{{ patient.reportCount || 0 }} 份报告</span>
            </div>
            <div class="patient-row patient-time-row">
              <span>最近报告：{{ patient.latestReportTime || '-' }}</span>
              <el-tag size="small" :type="statusTagType(patient.latestStatusCode)" effect="plain">
                {{ patient.latestStatus || '未知' }}
              </el-tag>
            </div>
          </div>
        </article>
        <el-empty v-if="!patientLoading && !patients.length" :image-size="72" description="暂无患者数据" />
      </div>

      <div class="panel-pagination">
        <el-pagination
          v-model:current-page="patientQuery.page"
          v-model:page-size="patientQuery.pageSize"
          small
          :page-sizes="[10, 20, 50]"
          :total="patientTotal"
          layout="total, prev, pager, next"
          @current-change="loadPatients"
          @size-change="handlePatientSizeChange"
        />
      </div>
    </section>

    <section class="report-panel">
      <template v-if="selectedPatient">
        <div class="patient-summary">
          <div class="summary-heading">
            <strong>{{ selectedPatient.patientName || '-' }}</strong>
            <span>{{ selectedPatient.sex || '-' }} / {{ ageText(selectedPatient) }}</span>
            <el-tag size="small" effect="plain">{{ selectedPatient.patientType || '未知' }}</el-tag>
          </div>
          <div class="summary-grid">
            <span>患者 ID：{{ selectedPatient.patientNo || '-' }}</span>
            <span>身份证号：{{ maskIdCard(selectedPatient.idCard) }}</span>
            <span>就诊科室：{{ selectedPatient.department || '-' }}</span>
            <span>床号：{{ selectedPatient.bedNumber || '-' }}</span>
          </div>
        </div>

        <div class="report-filters">
          <el-radio-group v-model="reportQuery.reviewStatus" size="small" @change="loadReports">
            <el-radio-button label="all">全部</el-radio-button>
            <el-radio-button label="reviewed">已复审</el-radio-button>
            <el-radio-button label="unreviewed">未复审</el-radio-button>
          </el-radio-group>
          <el-radio-group v-model="reportQuery.periodScope" size="small" @change="loadReports">
            <el-radio-button label="all">全部时间</el-radio-button>
            <el-radio-button label="quarter">近3个月</el-radio-button>
            <el-radio-button label="month">近30天</el-radio-button>
          </el-radio-group>
        </div>

        <div v-loading="reportLoading" class="report-list">
          <article
            v-for="report in reports"
            :key="report.id"
            class="report-item"
            :class="{ active: selectedReport?.id === report.id, locked: !isReviewed(report) }"
            tabindex="0"
            @click="selectReport(report)"
            @keydown.enter="selectReport(report)"
          >
            <div class="report-date">
              <strong>{{ reportDay(report.testTime) }}</strong>
              <span>{{ reportMonth(report.testTime) }}</span>
            </div>
            <div class="report-content">
              <div class="report-title-row">
                <strong>{{ report.projectName || '检验报告' }}</strong>
                <el-tag size="small" :type="statusTagType(report.statusCode)" effect="plain">
                  {{ report.status || '未知' }}
                </el-tag>
              </div>
              <div class="report-meta-grid">
                <span>申请单号：{{ report.applicationNo || '-' }}</span>
                <span>报告号：{{ report.reportNo || '-' }}</span>
                <span>条码号：{{ report.barcode || '-' }}</span>
                <span>标本号：{{ report.sampleNo || '-' }}</span>
                <span>设备：{{ report.instrumentName || '-' }}</span>
              </div>
              <div class="report-foot">
                <span>{{ reportTimeText(report) }}</span>
                <span v-if="!isReviewed(report)" class="locked-tip">报告尚未复审，结果不可查看</span>
                <span v-else>{{ report.resultCount || 0 }} 项结果</span>
              </div>
            </div>
          </article>
          <el-empty v-if="!reportLoading && !reports.length" :image-size="72" description="暂无检验报告" />
        </div>
      </template>
      <el-empty v-else :image-size="88" description="请先选择左侧患者" />
    </section>

    <section class="result-panel" v-loading="resultLoading">
      <template v-if="selectedReport">
        <div class="result-header">
          <div class="result-title">
            <div>
              <strong>{{ selectedReport.patientName || '-' }}</strong>
              <span>{{ selectedReport.sex || '-' }} / {{ selectedReport.age || '-' }}{{ ageUnitText(selectedReport.ageUnit) }}</span>
            </div>
            <div class="result-tags">
              <el-tag :type="statusTagType(selectedReport.statusCode)" effect="plain">
                {{ selectedReport.status || '未知' }}
              </el-tag>
              <el-tag v-if="selectedReport.criticalCount" type="danger" effect="dark">
                危急值 {{ selectedReport.criticalCount }}
              </el-tag>
            </div>
          </div>
          <div class="result-meta">
            <span>报告号：{{ reportDetail?.barcode || selectedReport.reportNo || '-' }}</span>
            <span>标本号：{{ reportDetail?.sampleNo || selectedReport.sampleNo || '-' }}</span>
            <span>检验项目：{{ reportDetail?.projectName || selectedReport.projectName || '-' }}</span>
            <span>检验时间：{{ reportDetail?.runTime || selectedReport.testTime || '-' }}</span>
          </div>
          <div class="result-actions">
            <el-button :icon="Printer" :disabled="reportLocked" @click="handlePrint">打印报告</el-button>
            <el-button :icon="Document" @click="activeTab = 'preview'">报告预览</el-button>
          </div>
        </div>

        <el-tabs v-model="activeTab" class="result-tabs" @tab-change="handleTabChange">
          <el-tab-pane label="报告结果" name="results">
            <div v-if="reportLocked" class="locked-state">
              <div class="locked-watermark">未审核<br><small>结果暂不可查看</small></div>
              <el-icon><Lock /></el-icon>
              <strong>该报告尚未完成复审</strong>
              <p>{{ lockedMessage || '报告完成复审后，医生方可查看检验结果。' }}</p>
            </div>
            <el-table
              v-else
              :data="resultRows"
              border
              stripe
              height="100%"
              :row-class-name="resultRowClass"
              empty-text="暂无检验结果"
            >
              <el-table-column type="index" label="序号" width="60" align="center" />
              <el-table-column prop="name" label="项目中文名称" min-width="170" show-overflow-tooltip />
              <el-table-column prop="shortName" label="简称" width="90" show-overflow-tooltip />
              <el-table-column label="结果" min-width="120">
                <template #default="{ row }">
                  <el-tooltip :content="row.result || '-'" placement="top">
                    <span class="result-value" :class="{ critical: row.critical }">{{ row.result || '-' }}</span>
                  </el-tooltip>
                  <b v-if="row.flag" class="result-flag" :class="flagClass(row.flag)">{{ row.flag }}</b>
                </template>
              </el-table-column>
              <el-table-column prop="unit" label="单位" width="100" show-overflow-tooltip />
              <el-table-column label="标记" width="82" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.critical" type="danger" size="small" effect="dark">危急</el-tag>
                  <el-tag v-else-if="isAbnormal(row)" type="warning" size="small">异常</el-tag>
                  <span v-else>-</span>
                </template>
              </el-table-column>
              <el-table-column prop="refRange" label="参考值范围" min-width="150" show-overflow-tooltip />
            </el-table>
            <div v-if="!reportLocked" class="result-total">共 {{ resultTotal }} 个检验项目</div>
          </el-tab-pane>

          <el-tab-pane label="报告预览" name="preview">
            <div class="preview-scroll">
              <div class="report-preview-shell" :class="{ watermarked: reportLocked }">
                <div v-if="reportLocked" class="sheet-watermark">未审核<br><small>结果暂不可查看</small></div>
                <iframe
                  v-if="reportPreviewHtml"
                  :srcdoc="reportPreviewHtml"
                  class="doctor-report-frame"
                  title="报告预览"
                ></iframe>
                <el-empty
                  v-else
                  v-loading="reportPreviewLoading"
                  :image-size="72"
                  :description="reportPreviewLoading ? '正在加载报告预览' : '暂无报告预览'"
                />
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </template>
      <el-empty v-else :image-size="88" description="请选择报告查看结果" />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Document, Lock, Printer, Refresh, RefreshLeft, Search } from '@element-plus/icons-vue'
import {
  fetchDoctorReportOptions,
  fetchDoctorReportPatients,
  fetchDoctorReportPreview,
  fetchDoctorReportResults,
  fetchHisDoctorReport,
  fetchPatientReports
} from '../api/doctorReport'
import {
  checkPrintControl,
  fetchReportPdfForControl,
  getPrintControlConfig,
  getPrintControlSettings,
  printPdfViaControl
} from '@/utils/printControl'

const route = useRoute()
const patientTypes = ['门诊', '住院', '体检', '其他']
const departmentOptions = ref([])
const patients = ref([])
const patientTotal = ref(0)
const patientLoading = ref(false)
const selectedPatient = ref(null)
const reports = ref([])
const reportLoading = ref(false)
const selectedReport = ref(null)
const reportDetail = ref(null)
const resultRows = ref([])
const resultTotal = ref(0)
const resultLoading = ref(false)
const resultLocked = ref(false)
const lockedMessage = ref('')
const reportPreviewHtml = ref('')
const reportPreviewLoading = ref(false)
const reportPreviewReportId = ref(null)
const activeTab = ref('results')

const today = new Date()
const todayText = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`

const patientQuery = reactive({
  keyword: '',
  patientType: '',
  department: '',
  dateRange: [todayText, todayText],
  page: 1,
  pageSize: 20
})

const reportQuery = reactive({
  reviewStatus: 'all',
  periodScope: 'all'
})

const reportLocked = computed(() => (
  resultLocked.value || Boolean(selectedReport.value && !isReviewed(selectedReport.value))
))

const formatIsoDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const buildDateRange = (scope) => {
  if (!scope || scope === 'all') return { startDate: '', endDate: '' }
  const end = new Date()
  const start = new Date(end)
  if (scope === 'year') start.setFullYear(start.getFullYear() - 1)
  if (scope === 'quarter') start.setMonth(start.getMonth() - 3)
  if (scope === 'month') start.setMonth(start.getMonth() - 1)
  return { startDate: formatIsoDate(start), endDate: formatIsoDate(end) }
}

const loadOptions = async () => {
  try {
    const { data } = await fetchDoctorReportOptions()
    departmentOptions.value = Array.isArray(data?.departments) ? data.departments : []
  } catch (error) {
    departmentOptions.value = []
  }
}

const loadPatients = async () => {
  patientLoading.value = true
  try {
    const range = Array.isArray(patientQuery.dateRange) ? patientQuery.dateRange : []
    const { data } = await fetchDoctorReportPatients({
      keyword: patientQuery.keyword,
      patientType: patientQuery.patientType,
      department: patientQuery.department,
      startDate: range[0] || '',
      endDate: range[1] || '',
      page: patientQuery.page,
      pageSize: patientQuery.pageSize
    })
    patients.value = Array.isArray(data?.records) ? data.records : []
    patientTotal.value = Number(data?.total || 0)

    if (!patients.value.length) {
      selectedPatient.value = null
      reports.value = []
      selectedReport.value = null
      reportDetail.value = null
      resultRows.value = []
      resetReportPreview()
      return
    }

    const keepCurrent = selectedPatient.value
      && patients.value.some(item => item.patientKey === selectedPatient.value.patientKey)
    if (!keepCurrent) {
      await selectPatient(patients.value[0])
    }
  } catch (error) {
    patients.value = []
    patientTotal.value = 0
    ElMessage.error(error.response?.data?.message || error.message || '加载患者列表失败')
  } finally {
    patientLoading.value = false
  }
}

const selectPatient = async (patient) => {
  if (!patient) return
  if (selectedPatient.value?.patientKey === patient.patientKey && reports.value.length) return
  selectedPatient.value = patient
  reports.value = []
  selectedReport.value = null
  reportDetail.value = null
  resultRows.value = []
  resultTotal.value = 0
  resetReportPreview()
  await loadReports()
}

const reportMatchesOrderItemNo = (report, orderItemNo) => {
  const expected = String(orderItemNo || '').trim()
  if (!report || !expected) return false
  if (String(report.orderItemNo || '').trim() === expected) return true
  return String(report.orderItemNos || '')
    .split(',')
    .some(value => String(value).trim() === expected)
}

const loadReports = async (preferredOrderItemNo = '', selectFirst = true) => {
  if (!selectedPatient.value?.patientKey) return
  reportLoading.value = true
  try {
    const range = buildDateRange(reportQuery.periodScope)
    const { data } = await fetchPatientReports({
      patientKey: selectedPatient.value.patientKey,
      reviewStatus: reportQuery.reviewStatus === 'all' ? '' : reportQuery.reviewStatus,
      startDate: range.startDate,
      endDate: range.endDate
    })
    reports.value = Array.isArray(data?.records) ? data.records : []
    const expectedOrderItemNo = String(preferredOrderItemNo || '').trim()
    const target = expectedOrderItemNo
      ? reports.value.find(item => reportMatchesOrderItemNo(item, expectedOrderItemNo))
      : null
    if (target) {
      await selectReport(target)
      return target
    }

    const currentStillVisible = selectedReport.value
      && reports.value.some(item => Number(item.id) === Number(selectedReport.value.id))
    if (!currentStillVisible) {
      selectedReport.value = null
      reportDetail.value = null
      resultRows.value = []
      resultTotal.value = 0
      resetReportPreview()
      if (selectFirst && reports.value.length) {
        await selectReport(reports.value[0])
      }
    }
    return null
  } catch (error) {
    reports.value = []
    ElMessage.error(error.response?.data?.message || error.message || '加载患者报告失败')
    return null
  } finally {
    reportLoading.value = false
  }
}

const selectReport = async (report) => {
  if (!report) return
  selectedReport.value = report
  reportDetail.value = null
  resultRows.value = []
  resultTotal.value = 0
  resetReportPreview()
  resultLocked.value = !isReviewed(report)
  lockedMessage.value = resultLocked.value ? '报告尚未完成复审，结果暂不可查看' : ''
  activeTab.value = resultLocked.value ? 'preview' : 'results'
  await loadReportResults()
  if (activeTab.value === 'preview') {
    await loadReportPreview()
  }
}

const loadReportResults = async () => {
  if (!selectedReport.value?.id) return
  resultLoading.value = true
  try {
    const { data } = await fetchDoctorReportResults(selectedReport.value.id, { page: 1, pageSize: 500 })
    reportDetail.value = data?.detail || null
    resultLocked.value = Boolean(data?.locked)
    lockedMessage.value = data?.message || ''
    resultRows.value = Array.isArray(data?.records) ? data.records : []
    resultTotal.value = Number(data?.total || 0)
    activeTab.value = resultLocked.value ? 'preview' : 'results'
  } catch (error) {
    resultRows.value = []
    resultTotal.value = 0
    ElMessage.error(error.response?.data?.message || error.message || '加载报告结果失败')
  } finally {
    resultLoading.value = false
  }
}

const resetReportPreview = () => {
  reportPreviewHtml.value = ''
  reportPreviewLoading.value = false
  reportPreviewReportId.value = null
}

const loadReportPreview = async () => {
  const reportId = Number(selectedReport.value?.id || 0)
  if (!reportId) return
  if (reportPreviewReportId.value === reportId && reportPreviewHtml.value) return

  reportPreviewLoading.value = true
  try {
    const { data } = await fetchDoctorReportPreview(reportId)
    if (Number(selectedReport.value?.id || 0) !== reportId) return
    reportPreviewHtml.value = String(data?.html || '')
    reportPreviewReportId.value = reportId
  } catch (error) {
    if (Number(selectedReport.value?.id || 0) === reportId) {
      reportPreviewHtml.value = ''
      ElMessage.error(error.response?.data?.message || error.message || '加载报告预览失败')
    }
  } finally {
    if (Number(selectedReport.value?.id || 0) === reportId) {
      reportPreviewLoading.value = false
    }
  }
}

const handleTabChange = (name) => {
  if (name === 'preview') {
    loadReportPreview()
  }
}

const handlePatientQuery = () => {
  patientQuery.page = 1
  selectedPatient.value = null
  loadPatients()
}

const resetPatientQuery = () => {
  patientQuery.keyword = ''
  patientQuery.patientType = ''
  patientQuery.department = ''
  patientQuery.dateRange = [todayText, todayText]
  patientQuery.page = 1
  selectedPatient.value = null
  loadPatients()
}

const handlePatientSizeChange = () => {
  patientQuery.page = 1
  loadPatients()
}

const isReviewed = (report) => Number(report?.statusCode) === 3 || Number(report?.statusCode) === 6

const statusTagType = (status) => {
  if ([3, 6].includes(Number(status))) return 'success'
  if ([2, 5].includes(Number(status))) return 'warning'
  if ([1, 4].includes(Number(status))) return 'primary'
  return 'info'
}

const patientNameInitial = (name) => String(name || '?').trim().charAt(0) || '?'

const ageUnitText = (unit) => {
  const value = String(unit || '').toUpperCase()
  if (value === 'M' || value === '2') return '月'
  if (value === 'D' || value === '3') return '天'
  return unit ? '岁' : ''
}

const ageText = (patient) => `${patient?.age || '-'}${ageUnitText(patient?.ageUnit)}`

const maskIdCard = (value) => {
  const text = String(value || '')
  if (text.length < 8) return text || '-'
  return `${text.slice(0, 6)}****${text.slice(-4)}`
}

const reportDay = (value) => String(value || '').slice(8, 10) || '--'
const reportMonth = (value) => String(value || '').slice(0, 7) || '--'
const reportTimeText = (report) => report?.reportTime || report?.testTime || '-'

const parseFlag = (flag) => {
  const raw = String(flag || '').trim().toUpperCase()
  if (['H', 'HU', '↑', '高'].includes(raw)) return 'high'
  if (['L', 'LU', '↓', '低'].includes(raw)) return 'low'
  return ''
}

const isAbnormal = (row) => Number(row?.critical) === 1 || Boolean(parseFlag(row?.flag))
const resultRowClass = ({ row }) => Number(row?.critical) === 1 ? 'critical-row' : ''
const flagClass = (flag) => parseFlag(flag) === 'low' ? 'flag-low' : 'flag-high'

const handlePrint = async () => {
  if (reportLocked.value) {
    ElMessage.warning('报告尚未复审，不能打印')
    return
  }
  const reportId = Number(selectedReport.value?.id || 0)
  const printSettings = getPrintControlSettings()
  let cancelPreview = false
  if (reportId && printSettings.enabled) {
    try {
      const controlConfig = await getPrintControlConfig(printSettings.controlUrl)
      cancelPreview = controlConfig.cancelPreview === true
    } catch (error) {
      console.warn('读取打印控件配置失败，使用浏览器打印预览', error)
    }
    if (cancelPreview) {
      try {
        await checkPrintControl(printSettings.controlUrl)
        const printJob = await fetchReportPdfForControl(reportId)
        const result = await printPdfViaControl(printJob.pdf, printJob.templateId)
        if (result?.saved && result?.filePath) {
          ElMessage.success(`PDF 已保存：${result.filePath}`)
        }
        return
      } catch (error) {
        ElMessage.error(`静默打印失败：${error.message || error}`)
        return
      }
    }
  }
  window.print()
}

const loadHisReportFromRoute = async () => {
  const patientId = String(route.query.patientId || '').trim()
  const orderItemNo = String(route.query.orderItemNo || '').trim()
  if (!patientId || !orderItemNo) return false

  try {
    const { data } = await fetchHisDoctorReport({ patientId, orderItemNo, page: 1, pageSize: 500 })
    if (!data?.success) {
      ElMessage.warning(data?.message || '未找到对应的检验报告')
      return false
    }

    const patient = {
      patientKey: data.patient?.patientKey || `PID:${patientId}`,
      patientNo: data.patient?.patientNo || patientId,
      patientName: data.patient?.patientName || data.report?.patientName || '-',
      sex: data.patient?.sex || data.report?.sex || '',
      age: data.patient?.age || data.report?.age || '',
      ageUnit: data.patient?.ageUnit || data.report?.ageUnit || '',
      patientType: data.patient?.patientType || data.report?.patientType || '',
      department: data.patient?.department || data.report?.department || ''
    }

    patients.value = [patient]
    patientTotal.value = 1
    selectedPatient.value = patient
    reportQuery.reviewStatus = 'all'
    reportQuery.periodScope = 'all'
    const target = await loadReports(orderItemNo, false)
    if (target) {
      return true
    }

    const report = {
      ...(data.report || {}),
      id: data.report?.id || data.detail?.id,
      patientNo: data.report?.patientNo || patient.patientNo,
      patientName: data.report?.patientName || patient.patientName,
      sex: data.report?.sex || patient.sex,
      age: data.report?.age || patient.age,
      ageUnit: data.report?.ageUnit || patient.ageUnit,
      patientType: data.report?.patientType || patient.patientType,
      department: data.report?.department || patient.department,
      statusCode: data.report?.statusCode,
      status: data.report?.status,
      reviewed: Boolean(data.reviewed)
    }
    reports.value = [report]
    await selectReport(report)
    return true
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '加载检验报告失败')
    return false
  }
}

onMounted(async () => {
  await loadOptions()
  const positioned = await loadHisReportFromRoute()
  if (!positioned) {
    await loadPatients()
  }
})
</script>

<style scoped>
.doctor-report-page {
  height: 100%;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(286px, 19fr) minmax(310px, 25fr) minmax(500px, 56fr);
  gap: 8px;
  padding: 8px;
  overflow: hidden;
  background: #eef2f7;
}

.patient-panel,
.report-panel,
.result-panel {
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #dce5ef;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(28, 55, 90, 0.06);
}

.panel-title {
  flex: 0 0 auto;
  min-height: 54px;
  padding: 10px 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #e5ebf2;
  background: #f7f9fc;
}

.panel-title h3 {
  margin: 0;
  color: #253a52;
  font-size: 15px;
  font-weight: 700;
}

.panel-title span {
  display: block;
  margin-top: 3px;
  color: #8292a6;
  font-size: 12px;
}

.patient-filters {
  flex: 0 0 auto;
  padding: 10px;
  border-bottom: 1px solid #e5ebf2;
  background: #fbfcfe;
}

.filter-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 8px;
}

.scope-select {
  grid-column: 1 / -1;
  width: 100%;
}

.filter-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}

.filter-actions .el-button + .el-button {
  margin-left: 0;
}

.patient-list,
.report-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
}

.patient-item {
  position: relative;
  display: flex;
  gap: 10px;
  padding: 12px 12px 11px 14px;
  border-bottom: 1px solid #edf1f5;
  cursor: pointer;
  transition: background 0.15s ease, box-shadow 0.15s ease;
}

.patient-item:hover {
  background: #f6faff;
}

.patient-item.active {
  background: #eaf4ff;
  box-shadow: inset 3px 0 #2e7bd6;
}

.patient-avatar {
  flex: 0 0 34px;
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  border-radius: 50%;
  background: linear-gradient(145deg, #4a90dc, #2c6fb8);
}

.patient-content {
  flex: 1;
  min-width: 0;
}

.patient-row {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 6px;
}

.patient-name-row {
  padding-right: 2px;
}

.patient-name-row strong {
  color: #21354c;
  font-size: 14px;
}

.patient-name-row span {
  color: #6d7f93;
  font-size: 12px;
}

.patient-name-row .el-tag {
  margin-left: auto;
}

.patient-no-row,
.patient-meta-row,
.patient-time-row {
  margin-top: 5px;
  color: #718297;
  font-size: 12px;
}

.patient-no-row span,
.patient-meta-row span,
.patient-time-row > span:first-child {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.patient-meta-row {
  justify-content: space-between;
}

.patient-time-row {
  justify-content: space-between;
  gap: 8px;
}

.patient-time-row .el-tag {
  flex: 0 0 auto;
}

.panel-pagination {
  flex: 0 0 auto;
  padding: 8px 10px;
  display: flex;
  justify-content: center;
  border-top: 1px solid #e5ebf2;
  background: #fbfcfe;
}

.patient-summary {
  flex: 0 0 auto;
  padding: 12px 14px;
  border-bottom: 1px solid #e5ebf2;
  background: #f8fbff;
}

.summary-heading {
  display: flex;
  align-items: center;
  gap: 8px;
}

.summary-heading strong {
  color: #1f3550;
  font-size: 16px;
}

.summary-heading span {
  color: #697c91;
  font-size: 12px;
}

.summary-heading .el-tag {
  margin-left: auto;
}

.summary-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px 10px;
  margin-top: 9px;
  color: #66798f;
  font-size: 12px;
}

.summary-grid span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.report-filters {
  flex: 0 0 auto;
  padding: 8px 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  border-bottom: 1px solid #e5ebf2;
  background: #fff;
}

.report-filters .el-radio-group {
  min-width: 0;
}

.report-filters :deep(.el-radio-button__inner) {
  padding: 6px 9px;
  font-size: 12px;
}

.report-list {
  padding: 8px;
  background: #f6f8fb;
}

.report-item {
  display: flex;
  gap: 10px;
  margin-bottom: 8px;
  padding: 11px 10px;
  background: #fff;
  border: 1px solid #dfe7f0;
  border-radius: 5px;
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease, transform 0.15s ease;
}

.report-item:hover {
  border-color: #87b6e8;
  box-shadow: 0 3px 10px rgba(42, 95, 155, 0.1);
}

.report-item.active {
  border-color: #2e7bd6;
  box-shadow: 0 0 0 1px #2e7bd6 inset, 0 3px 10px rgba(42, 95, 155, 0.12);
}

.report-item.locked {
  background: #fffafa;
}

.report-date {
  flex: 0 0 50px;
  height: 52px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #2d73bf;
  background: #edf6ff;
  border-radius: 4px;
}

.report-date strong {
  font-size: 19px;
  line-height: 1;
}

.report-date span {
  margin-top: 4px;
  font-size: 10px;
}

.report-content {
  flex: 1;
  min-width: 0;
}

.report-title-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.report-title-row strong {
  flex: 1;
  min-width: 0;
  color: #263b53;
  font-size: 13px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.report-title-row .el-tag {
  flex: 0 0 auto;
}

.report-meta-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px 8px;
  margin-top: 7px;
  color: #78899c;
  font-size: 11px;
}

.report-meta-grid span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.report-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 8px;
  color: #8b98a8;
  font-size: 11px;
}

.locked-tip {
  color: #d34d4d;
}

.result-header {
  position: relative;
  flex: 0 0 auto;
  padding: 11px 13px 10px;
  border-bottom: 1px solid #e3eaf2;
  background: #f8fbff;
}

.result-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-right: 210px;
}

.result-title > div:first-child {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}

.result-title strong {
  color: #1f3550;
  font-size: 16px;
}

.result-title span {
  color: #6b7e92;
  font-size: 12px;
}

.result-tags {
  display: flex;
  align-items: center;
  gap: 6px;
}

.result-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 5px 14px;
  margin-top: 8px;
  color: #6f8195;
  font-size: 12px;
}

.result-actions {
  position: absolute;
  top: 10px;
  right: 12px;
  display: flex;
  gap: 8px;
}

.result-actions .el-button + .el-button {
  margin-left: 0;
}

.result-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0 10px 10px;
}

.result-tabs :deep(.el-tabs__header) {
  flex: 0 0 auto;
  margin-bottom: 8px;
}

.result-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}

.result-tabs :deep(.el-tab-pane) {
  height: 100%;
  min-height: 0;
  position: relative;
}

.result-tabs :deep(.el-table) {
  height: calc(100% - 30px) !important;
}

.result-total {
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  color: #7a8a9d;
  font-size: 12px;
}

.result-value {
  display: inline-block;
  max-width: calc(100% - 22px);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}

.result-value.critical {
  color: #d93025;
  font-weight: 700;
}

.result-flag {
  margin-left: 4px;
  font-size: 15px;
  line-height: 1;
}

.flag-high {
  color: #d93025;
}

.flag-low {
  color: #2878d0;
}

.result-tabs :deep(.critical-row td) {
  background: #fff4f3 !important;
}

.locked-state {
  position: relative;
  height: 100%;
  min-height: 300px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  color: #75869a;
  border: 1px dashed #d6e0eb;
  border-radius: 5px;
  background: #fbfcfe;
}

.locked-state .el-icon {
  position: relative;
  z-index: 2;
  color: #c29a35;
  font-size: 40px;
}

.locked-state strong,
.locked-state p {
  position: relative;
  z-index: 2;
}

.locked-state strong {
  margin-top: 12px;
  color: #52667d;
  font-size: 17px;
}

.locked-state p {
  margin: 7px 20px 0;
  font-size: 13px;
  text-align: center;
}

.locked-watermark,
.sheet-watermark {
  position: absolute;
  inset: 0;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: rgba(197, 54, 54, 0.14);
  font-size: 54px;
  font-weight: 800;
  line-height: 1.12;
  letter-spacing: 8px;
  text-align: center;
  transform: rotate(-25deg);
  pointer-events: none;
  user-select: none;
}

.locked-watermark small,
.sheet-watermark small {
  font-size: 19px;
  letter-spacing: 2px;
}

.preview-scroll {
  height: 100%;
  overflow: auto;
  padding: 8px 18px 22px;
  background: #edf1f5;
}

.report-preview-shell {
  position: relative;
  width: min(980px, 100%);
  min-height: 690px;
  margin: 0 auto;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 4px 18px rgba(32, 54, 80, 0.13);
}

.doctor-report-frame {
  display: block;
  width: 100%;
  height: calc(100vh - 275px);
  min-height: 690px;
  border: 0;
  background: #fff;
}

.report-sheet {
  position: relative;
  width: min(860px, 100%);
  min-height: 690px;
  margin: 0 auto;
  padding: 28px 34px 24px;
  overflow: hidden;
  color: #202b38;
  background: #fff;
  box-shadow: 0 4px 18px rgba(32, 54, 80, 0.13);
}

.report-sheet.watermarked {
  background: #fffdfdfd;
}

.sheet-header {
  position: relative;
  z-index: 2;
  text-align: center;
  border-bottom: 2px solid #26384d;
  padding-bottom: 10px;
}

.sheet-header h1 {
  margin: 0;
  color: #17283b;
  font-size: 25px;
  letter-spacing: 3px;
}

.sheet-header span {
  display: block;
  margin-top: 5px;
  color: #6e7d8e;
  font-size: 12px;
}

.sheet-patient-grid {
  position: relative;
  z-index: 2;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 18px;
  padding: 14px 0;
  color: #43566b;
  font-size: 12px;
  border-bottom: 1px solid #b9c5d2;
}

.sheet-result-table {
  position: relative;
  z-index: 2;
  width: 100%;
  margin-top: 14px;
  border-collapse: collapse;
  table-layout: fixed;
  font-size: 12px;
}

.sheet-result-table th,
.sheet-result-table td {
  padding: 7px 8px;
  border: 1px solid #aab7c6;
  text-align: center;
  word-break: break-word;
}

.sheet-result-table th {
  color: #2b4058;
  background: #f0f4f8;
}

.sheet-result-table td:nth-child(2) {
  text-align: left;
}

.sheet-critical {
  color: #d93025;
  font-weight: 700;
}

.sheet-locked-row {
  height: 120px;
  color: #c04a4a;
  font-size: 15px;
  font-weight: 700;
}

.sheet-footer {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: flex-end;
  gap: 26px;
  margin-top: 16px;
  color: #586b80;
  font-size: 12px;
}

@media print {
  :global(body *) {
    visibility: hidden !important;
  }

  .result-panel,
  .result-panel * {
    visibility: visible !important;
  }

  .result-panel {
    position: absolute;
    inset: 0;
    width: 100%;
    height: auto;
    border: none;
    box-shadow: none;
  }

  .result-header,
  .result-tabs :deep(.el-tabs__header),
  .locked-state {
    display: none !important;
  }

  .result-tabs,
  .result-tabs :deep(.el-tabs__content),
  .preview-scroll {
    display: block !important;
    height: auto !important;
    overflow: visible !important;
    padding: 0 !important;
    background: #fff !important;
  }

  .report-sheet {
    width: 100%;
    min-height: 0;
    padding: 12mm 10mm;
    box-shadow: none;
  }
}

@media (max-width: 1280px) {
  .doctor-report-page {
    grid-template-columns: minmax(270px, 19fr) minmax(300px, 25fr) minmax(460px, 56fr);
  }

  .result-title {
    padding-right: 0;
  }

  .result-actions {
    position: static;
    justify-content: flex-end;
    margin-top: 8px;
  }
}
</style>
