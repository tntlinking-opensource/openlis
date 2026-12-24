<template>
  <div class="report-review-page">
    <section class="filter-band lis-search-panel">
      <el-form class="filter-form lis-search-form" @submit.prevent>
        <div class="filter-row lis-search-row lis-search-row-primary">
          <el-form-item label="上机时间" class="filter-field lis-search-field lis-search-date">
            <el-date-picker
              v-model="query.dateRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
            />
          </el-form-item>
          <el-form-item label="收费项目" class="filter-field lis-search-field">
            <el-select v-model="query.chargeItem" clearable filterable placeholder="选择收费项目">
              <el-option v-for="item in chargeItems" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
          <el-form-item label="标本状态" class="filter-field lis-search-field">
            <el-select v-model="query.status" clearable placeholder="全部状态">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="标本范围" class="filter-field scope-field lis-search-field">
            <div class="scope-checks lis-search-check">
              <el-checkbox v-model="query.urgentOnly">仅加急</el-checkbox>
              <el-checkbox v-model="query.externalOnly">仅外检</el-checkbox>
            </div>
          </el-form-item>
          <div class="filter-actions lis-search-actions">
            <el-button :icon="RefreshLeft" @click="handleReset">重置</el-button>
            <el-button type="primary" :icon="Search" @click="handleQuery">查询</el-button>
            <el-button :icon="Refresh" :loading="loading" @click="refreshAll">刷新</el-button>
            <el-dropdown trigger="click" @command="handleMoreFilter">
              <el-button :icon="MoreFilled">{{ moreFilterLabel }}<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="none">全部报告</el-dropdown-item>
                  <el-dropdown-item command="critical">仅危急值</el-dropdown-item>
                  <el-dropdown-item command="abnormal">仅异常结果</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
        <div class="filter-row lis-search-row lis-search-row-secondary">
          <el-form-item label="姓名 / 条码" class="filter-field lis-search-field">
            <el-input v-model="query.keyword" clearable placeholder="输入患者姓名 / 条码号等查询" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="患者 ID" class="filter-field lis-search-field">
            <el-input v-model="query.patientId" clearable placeholder="患者 ID / 门诊号" @keyup.enter="handleQuery" />
          </el-form-item>
        </div>
      </el-form>
    </section>

    <section class="workspace">
      <div class="sample-pane">
        <div class="list-toolbar">
          <div class="summary-strip">
            <span>报告总数 <strong>{{ statistics.total || 0 }}</strong></span>
            <span class="text-danger">危急值报告 <strong>{{ statistics.criticalCount || 0 }}</strong></span>
            <span class="text-warning">异常报告 <strong>{{ statistics.abnormalCount || 0 }}</strong></span>
            <span>本页外检 <strong>{{ statistics.pageExternalCount || 0 }}</strong></span>
          </div>
          <div class="toolbar-buttons">
            <el-button :icon="Printer" :disabled="!selected" @click="printSelected">打印</el-button>
            <el-button :icon="Download" :disabled="!selected" @click="exportSelected">导出</el-button>
            <el-button :icon="Document" :disabled="!selected" @click="downloadPdf">PDF</el-button>
            <el-button :icon="MagicStick" :disabled="!selected" @click="openAiDialog">AI 解读</el-button>
            <el-popover placement="bottom-end" width="230" trigger="click">
              <template #reference>
                <el-button :icon="Setting">列设置</el-button>
              </template>
              <div class="column-settings">
                <el-checkbox v-for="item in columnOptions" :key="item.key" v-model="columnVisible[item.key]">
                  {{ item.label }}
                </el-checkbox>
              </div>
            </el-popover>
          </div>
        </div>
        <div class="table-wrap">
          <el-table
            ref="sampleTableRef"
            v-loading="loading"
            :data="rows"
            height="100%"
            border
            stripe
            highlight-current-row
            row-key="id"
            empty-text="暂无报告数据"
            @row-click="selectSample"
          >
            <el-table-column label="机构" min-width="100" fixed="left" show-overflow-tooltip>
              <template #default="{ row }">{{ row.institution || '-' }}</template>
            </el-table-column>
            <el-table-column label="标识" width="94" align="center" fixed="left">
              <template #default="{ row }">
                <el-tag v-if="row.critical" type="danger" size="small" effect="dark">危</el-tag>
                <el-tag v-else-if="row.abnormal" type="warning" size="small">异常</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="86" align="center" fixed="left">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.statusCode)" size="small">{{ row.status || '未知' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="patientName" label="姓名" min-width="82" fixed="left" />
            <el-table-column prop="barcode" label="条码号" min-width="138" />
            <el-table-column prop="outpatientNo" label="门诊号" min-width="100" />
            <el-table-column v-if="columnVisible.instrumentName" prop="instrumentName" label="设备名称" min-width="118" show-overflow-tooltip />
            <el-table-column v-if="columnVisible.sampleNo" prop="sampleNo" label="标本号" min-width="108" />
            <el-table-column v-if="columnVisible.patientId" prop="patientId" label="患者 ID" min-width="105" />
            <el-table-column v-if="columnVisible.runTime" prop="runTime" label="上机时间" min-width="152" />
            <el-table-column v-if="columnVisible.testPurpose" prop="testPurpose" label="检验目的" min-width="180" show-overflow-tooltip />
            <el-table-column v-if="columnVisible.firstReviewer" prop="firstReviewer" label="初审人" min-width="86" />
            <el-table-column v-if="columnVisible.finalReviewer" prop="finalReviewer" label="复审人" min-width="86" />
            <el-table-column v-if="columnVisible.finalReviewDate" prop="finalReviewDate" label="复审日期" min-width="152" />
          </el-table>
        </div>
        <div class="pagination-bar">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :page-sizes="[20, 50, 100, 200]"
            :total="total"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="loadList"
          />
        </div>
      </div>

      <div class="detail-pane" v-loading="detailLoading">
        <template v-if="selected && detail">
          <div class="patient-header">
            <div class="patient-main">
              <div class="patient-title">
                <strong>{{ detail.patientName || '-' }}</strong>
                <span>{{ detail.sex || '-' }} / {{ detail.age || '-' }}{{ ageUnitLabel(detail.ageUnit) }}</span>
                <el-tag :type="statusTagType(detail.statusCode)" effect="plain">{{ detail.status }}</el-tag>
              </div>
              <div class="reviewer-operators">
                <button type="button" title="更换初审人" @click="openReviewerSwitch('FIRST')">
                  初审人：<strong>{{ reviewerStore.firstReviewer.name }}</strong>
                </button>
                <button type="button" title="更换复审人" @click="openReviewerSwitch('FINAL')">
                  复审人：<strong>{{ reviewerStore.secondReviewer.name }}</strong>
                </button>
              </div>
            </div>
            <div class="review-actions">
              <el-button :icon="Clock" @click="openHistoryDialog">历史回顾</el-button>
              <el-button v-if="canFirstReview" type="primary" :loading="reviewLoading" @click="openReviewDialog('FIRST')">
                提交初审
              </el-button>
              <el-button v-if="canFinalReview" type="success" :loading="reviewLoading" @click="openReviewDialog('FINAL')">
                提交复审
              </el-button>
              <el-tag v-if="isLocked" type="success" effect="dark" class="lock-tag">
                <el-icon><Lock /></el-icon> 已锁定
              </el-tag>
            </div>
          </div>

          <el-tabs v-model="activeTab" class="detail-tabs" @tab-change="handleTabChange">
            <el-tab-pane label="报告结果" name="results">
              <div class="tab-toolbar">
                <span>共 {{ resultsTotal }} 个检验项目</span>
                <span class="text-danger">危急值项目 {{ criticalResultCount }} 项</span>
              </div>
              <el-table
                v-loading="resultsLoading"
                :data="resultRows"
                :row-class-name="resultRowClass"
                border
                stripe
                height="100%"
                empty-text="暂无检验结果"
              >
                <el-table-column type="index" label="序号" width="52" :index="resultIndex" />
                <el-table-column prop="name" label="项目中文名称" min-width="140" show-overflow-tooltip />
                <el-table-column prop="shortName" label="简称" min-width="76" show-overflow-tooltip />
                <el-table-column label="结果" min-width="112">
                  <template #default="{ row }">
                    <el-tooltip :content="row.result || '-'" placement="top" popper-class="result-tooltip">
                      <span class="result-value" :class="{ 'critical-result': row.critical }">{{ row.result || '-' }}</span>
                    </el-tooltip>
                    <b :class="flagClass(row)" class="result-flag">{{ flagText(row) }}</b>
                  </template>
                </el-table-column>
                <el-table-column label="标记" width="80" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.critical" type="danger" size="small" effect="dark">危急</el-tag>
                    <el-tag v-else-if="isAbnormal(row)" type="warning" size="small">异常</el-tag>
                    <span v-else>-</span>
                  </template>
                </el-table-column>
                <el-table-column prop="refRange" label="参考值范围" min-width="135" show-overflow-tooltip />
              </el-table>
              <div class="tab-pagination">
                <el-pagination
                  v-model:current-page="resultsPage"
                  v-model:page-size="resultsPageSize"
                  :page-sizes="[20, 50, 100]"
                  :total="resultsTotal"
                  layout="total, sizes, prev, pager, next"
                  @size-change="handleResultSizeChange"
                  @current-change="loadResults"
                />
              </div>
            </el-tab-pane>
            <el-tab-pane label="报告预览" name="preview">
              <div class="preview-wrap">
                <iframe v-if="reportHtml" :srcdoc="reportHtml" class="report-frame" title="报告预览"></iframe>
                <el-empty v-else description="正在加载报告预览" />
              </div>
            </el-tab-pane>
            <el-tab-pane label="标本进程" name="process">
              <el-table v-loading="processLoading" :data="processRows" border stripe height="100%" empty-text="暂无流转记录">
                <el-table-column prop="stageName" label="流程节点" width="120" />
                <el-table-column prop="eventTime" label="操作时间" width="160" />
                <el-table-column prop="operatorName" label="操作人" width="110" />
                <el-table-column prop="description" label="流转说明" min-width="260" show-overflow-tooltip />
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </template>
        <el-empty v-else description="请选择左侧标本查看报告详情" />
      </div>
    </section>

    <el-dialog v-model="reviewDialogVisible" :title="reviewStage === 'FIRST' ? '提交初审' : '提交复审'" width="460px">
      <el-form label-position="top">
        <el-form-item label="审核意见">
          <el-input v-model="reviewRemark" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="可填写复核说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewLoading" @click="confirmReview">确认提交</el-button>
      </template>
    </el-dialog>

    <ReviewerSwitchDialog
      v-model="reviewerSwitchVisible"
      :stage="reviewerStage"
      @confirm="handleReviewerConfirmed"
    />

    <el-dialog v-model="historyDialogVisible" title="历史回顾" width="96%" top="2vh" destroy-on-close>
      <div v-loading="historyLoading" class="history-container">
        <div class="history-patient-bar">
          <div class="history-patient-main">
            <div class="history-patient-title">
              <strong>{{ historyData.patient.name || detail?.patientName || '-' }}</strong>
              <span>{{ historyData.patient.sex || detail?.sex || '-' }} / {{ historyData.patient.age || detail?.age || '-' }}{{ ageUnitLabel(historyData.patient.ageUnit || detail?.ageUnit) }}</span>
              <el-tag v-if="historyData.patient.patientType" effect="plain">{{ historyData.patient.patientType }}</el-tag>
            </div>
            <div class="history-patient-meta">
              <span>患者 ID：{{ historyData.patient.patientId || detail?.patientId || '-' }}</span>
              <span>门诊号：{{ historyData.patient.outpatientNo || detail?.outpatientNo || '-' }}</span>
              <span>身份证号：{{ historyData.patient.idCard || '-' }}</span>
              <span>联系电话：{{ historyData.patient.phone || '-' }}</span>
            </div>
          </div>
          <div class="history-summary">
            <span>报告总数 <strong>{{ historyData.summary.total || 0 }}</strong></span>
            <span class="text-danger">危急值报告 <strong>{{ historyData.summary.criticalCount || 0 }}</strong></span>
            <span class="text-warning">异常报告 <strong>{{ historyData.summary.abnormalCount || 0 }}</strong></span>
            <span>最近检验 {{ historyData.summary.latestReportTime || '-' }}</span>
          </div>
        </div>

        <div class="history-scope-bar">
          <el-radio-group v-model="historyScope" size="small">
            <el-radio-button label="all">全部记录</el-radio-button>
            <el-radio-button label="current">本次就诊</el-radio-button>
            <el-radio-button label="history">历次就诊</el-radio-button>
            <el-radio-button label="external">外院就诊</el-radio-button>
          </el-radio-group>
          <span>当前筛选 {{ filteredHistoryReports.length }} 份报告</span>
        </div>

        <section class="history-section">
          <div class="history-section-title">
            <span>历次报告</span>
            <em>共 {{ filteredHistoryReports.length }} 条</em>
          </div>
          <el-table
            :data="filteredHistoryReports"
            border
            stripe
            max-height="240"
            empty-text="暂无历史报告"
          >
            <el-table-column prop="institution" label="机构" min-width="130" fixed="left" show-overflow-tooltip />
            <el-table-column prop="patientNo" label="住院号 / 患者ID" min-width="128" show-overflow-tooltip />
            <el-table-column prop="projectName" label="项目名称" min-width="210" show-overflow-tooltip />
            <el-table-column label="检验时间" min-width="158">
              <template #default="{ row }">
                <span>{{ row.testTime || row.reportTime || '-' }}</span>
                <el-tag v-if="row.currentReport" type="primary" size="small" effect="plain" class="history-current-tag">本次</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="patientType" label="就诊类别" width="86" />
            <el-table-column prop="instrumentName" label="仪器" min-width="145" show-overflow-tooltip />
            <el-table-column prop="sampleNo" label="标本号" min-width="128" show-overflow-tooltip />
            <el-table-column prop="barcode" label="条码号" min-width="135" show-overflow-tooltip />
            <el-table-column prop="sampleType" label="标本类型" min-width="96" show-overflow-tooltip />
            <el-table-column prop="resultCount" label="项目数" width="76" align="center" />
            <el-table-column label="状态" width="86" align="center">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.statusCode)" size="small">{{ row.status || '未知' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="historyData.trends.length" class="history-section">
          <div class="history-section-title">
            <span>检验结果趋势图</span>
            <em>按最近 6 次有结果报告横向对比</em>
          </div>
          <el-table :data="pagedHistoryTrends" border stripe max-height="300" empty-text="暂无可对比检验结果">
            <el-table-column prop="name" label="检验项目" min-width="165" fixed="left" show-overflow-tooltip />
            <el-table-column prop="shortName" label="简称" width="86" fixed="left" show-overflow-tooltip />
            <el-table-column prop="unit" label="单位" width="90" show-overflow-tooltip />
            <el-table-column
              v-for="report in historyData.trendReports.slice(0, 6)"
              :key="report.id"
              min-width="112"
              align="center"
            >
              <template #header>
                <div>{{ formatHistoryDate(report.testTime || report.reportTime) }}</div>
                <small v-if="report.currentReport" class="history-current-label">本次</small>
              </template>
              <template #default="{ row }">
                <span
                  v-if="historyValue(row, report.id)"
                  :class="{
                    'critical-result': historyValue(row, report.id).critical,
                    'history-abnormal': historyValue(row, report.id).abnormal && !historyValue(row, report.id).critical
                  }"
                >
                  {{ historyValue(row, report.id).result || '-' }}
                  <b :class="flagClass(historyValue(row, report.id))" class="result-flag">
                    {{ flagText(historyValue(row, report.id)) }}
                  </b>
                </span>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="refRange" label="参考范围" min-width="130" fixed="right" show-overflow-tooltip />
          </el-table>
          <div class="tab-pagination history-trend-pagination">
            <el-pagination
              v-model:current-page="historyTrendPage"
              v-model:page-size="historyTrendPageSize"
              :page-sizes="[20, 50, 100]"
              :total="historyData.trends.length"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="historyTrendPage = 1"
            />
          </div>
        </section>
      </div>
      <template #footer>
        <el-button @click="historyDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="aiDialogVisible" title="AI 结果归纳" width="760px">
      <div v-loading="aiLoading">
        <el-alert :title="aiResult.summary || '正在生成解读'" :type="aiResult.criticalCount ? 'error' : aiResult.abnormalCount ? 'warning' : 'success'" :closable="false" show-icon />
        <el-table v-if="aiResult.highlights?.length" :data="aiResult.highlights" border stripe class="ai-table">
          <el-table-column prop="name" label="项目" min-width="160" />
          <el-table-column prop="result" label="结果" width="100" />
          <el-table-column prop="unit" label="单位" width="90" />
          <el-table-column prop="refRange" label="参考范围" min-width="130" />
          <el-table-column prop="level" label="程度" width="86" />
        </el-table>
        <p class="ai-disclaimer">{{ aiResult.disclaimer || '该内容仅用于辅助审核，不能替代医师诊断。' }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  Clock,
  Document,
  Download,
  Lock,
  MagicStick,
  MoreFilled,
  Printer,
  Refresh,
  RefreshLeft,
  Search,
  Setting
} from '@element-plus/icons-vue'
import { saveAs } from 'file-saver'
import { fetchReportHtml, fetchReportInstruments } from '@/api/sample'
import {
  checkPrintControl,
  fetchReportPdfForControl,
  getPrintControlConfig,
  getPrintControlSettings,
  printPdfViaControl
} from '@/utils/printControl'
import ReviewerSwitchDialog from '@/components/dialogs/ReviewerSwitchDialog.vue'
import { useReviewerStore } from '@/utils/reviewerStore'
import { useInstrumentStore } from '@/utils/instrumentStore'
import {
  createReportPdf,
  fetchAiInterpretation,
  fetchPatientHistory,
  fetchReportReviewDetail,
  fetchReportReviewList,
  fetchReportReviewOptions,
  fetchReportReviewProcess,
  fetchReportReviewResults,
  submitReportReview
} from '@/api/reportReview'

const sampleTableRef = ref(null)
const reviewerStore = useReviewerStore()
const loading = ref(false)
const detailLoading = ref(false)
const resultsLoading = ref(false)
const processLoading = ref(false)
const historyLoading = ref(false)
const reviewLoading = ref(false)
const aiLoading = ref(false)
const rows = ref([])
const selected = ref(null)
const detail = ref(null)
const resultRows = ref([])
const processRows = ref([])
const historyData = ref({ patient: {}, summary: {}, reports: [], trends: [], trendReports: [] })
const historyScope = ref('all')
const historyTrendPage = ref(1)
const historyTrendPageSize = ref(20)
const chargeItems = ref([])
const page = ref(1)
const pageSize = ref(50)
const total = ref(0)
const resultsPage = ref(1)
const resultsPageSize = ref(20)
const resultsTotal = ref(0)
const activeTab = ref('results')
const reportHtml = ref('')
const instrumentStore = useInstrumentStore()
const reviewDialogVisible = ref(false)
const historyDialogVisible = ref(false)
const aiDialogVisible = ref(false)
const reviewStage = ref('FIRST')
const reviewRemark = ref('')
const reviewConfirmedEmpty = ref(false)
const reviewerSwitchVisible = ref(false)
const aiResult = ref({})

const statusOptions = ref([
  { value: 'pending', label: '待初审' },
  { value: 'first', label: '初审' },
  { value: 'final', label: '已复审' }
])
const statistics = reactive({ total: 0, criticalCount: 0, abnormalCount: 0, pageExternalCount: 0 })
const query = reactive({
  dateRange: [],
  patientId: '',
  keyword: '',
  chargeItem: '',
  status: '',
  urgentOnly: false,
  externalOnly: false,
  criticalOnly: false,
  abnormalOnly: false
})

const columnOptions = [
  { key: 'instrumentName', label: '设备名称' },
  { key: 'sampleNo', label: '标本号' },
  { key: 'patientId', label: '患者 ID' },
  { key: 'runTime', label: '上机时间' },
  { key: 'testPurpose', label: '检验目的' },
  { key: 'firstReviewer', label: '初审人' },
  { key: 'finalReviewer', label: '复审人' },
  { key: 'finalReviewDate', label: '复审日期' }
]
const columnVisible = reactive(Object.fromEntries(columnOptions.map(item => [item.key, true])))

const canFirstReview = computed(() => [1, 4].includes(Number(detail.value?.statusCode)))
const canFinalReview = computed(() => Number(detail.value?.statusCode) === 5)
const isLocked = computed(() => [3, 6].includes(Number(detail.value?.statusCode)))
const criticalResultCount = computed(() => resultRows.value.filter(row => Number(row.critical) === 1).length)
const filteredHistoryReports = computed(() => {
  const reports = historyData.value.reports || []
  if (historyScope.value === 'current') return reports.filter(item => Number(item.currentReport) === 1)
  if (historyScope.value === 'history') return reports.filter(item => Number(item.currentReport) !== 1)
  if (historyScope.value === 'external') return reports.filter(item => Number(item.externalFlag) === 1)
  return reports
})
const pagedHistoryTrends = computed(() => {
  const start = (historyTrendPage.value - 1) * historyTrendPageSize.value
  return (historyData.value.trends || []).slice(start, start + historyTrendPageSize.value)
})
const moreFilterLabel = computed(() => {
  if (query.criticalOnly) return '仅危急值'
  if (query.abnormalOnly) return '仅异常'
  return '更多'
})

const setDefaultDateRange = () => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 7)
  query.dateRange = [formatDateOnly(start), formatDateOnly(end)]
}

const loadOptions = async () => {
  try {
    const { data } = await fetchReportReviewOptions()
    if (Array.isArray(data?.statuses) && data.statuses.length) statusOptions.value = data.statuses
    chargeItems.value = Array.isArray(data?.chargeItems) ? data.chargeItems : []
  } catch (error) {
    chargeItems.value = []
  }
}

const loadList = async () => {
  loading.value = true
  try {
    const { data } = await fetchReportReviewList({
      ...query,
      startDate: query.dateRange?.[0] || '',
      endDate: query.dateRange?.[1] || '',
      page: page.value,
      pageSize: pageSize.value
    })
    rows.value = Array.isArray(data?.records) ? data.records : []
    total.value = Number(data?.total || 0)
    Object.assign(statistics, data?.statistics || {})
    if (!rows.value.length) {
      selected.value = null
      detail.value = null
      resultRows.value = []
      return
    }
    const currentId = selected.value?.id
    const nextSelected = rows.value.find(row => row.id === currentId) || rows.value[0]
    await selectSample(nextSelected)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '加载报告审核列表失败')
  } finally {
    loading.value = false
  }
}

const selectSample = async (row) => {
  if (!row?.id) return
  selected.value = row
  activeTab.value = 'results'
  reportHtml.value = ''
  processRows.value = []
  resultsPage.value = 1
  await nextTick()
  sampleTableRef.value?.setCurrentRow(row)
  detailLoading.value = true
  try {
    const [detailResponse, resultResponse] = await Promise.all([
      fetchReportReviewDetail(row.id),
      fetchReportReviewResults(row.id, { page: 1, pageSize: resultsPageSize.value })
    ])
    detail.value = detailResponse.data || null
    resultRows.value = Array.isArray(resultResponse.data?.records) ? resultResponse.data.records : []
    resultsTotal.value = Number(resultResponse.data?.total || 0)
  } catch (error) {
    detail.value = null
    ElMessage.error(error.response?.data?.message || error.message || '加载报告详情失败')
  } finally {
    detailLoading.value = false
  }
}

const loadResults = async () => {
  if (!selected.value?.id) return
  resultsLoading.value = true
  try {
    const { data } = await fetchReportReviewResults(selected.value.id, {
      page: resultsPage.value,
      pageSize: resultsPageSize.value
    })
    resultRows.value = Array.isArray(data?.records) ? data.records : []
    resultsTotal.value = Number(data?.total || 0)
  } catch (error) {
    ElMessage.error('加载检验结果失败')
  } finally {
    resultsLoading.value = false
  }
}

const loadProcess = async () => {
  if (!selected.value?.id) return
  processLoading.value = true
  try {
    const { data } = await fetchReportReviewProcess(selected.value.id)
    processRows.value = Array.isArray(data) ? data : []
  } catch (error) {
    processRows.value = []
  } finally {
    processLoading.value = false
  }
}

const selectReportUnitsForCurrentInstrument = (rows) => {
  const allRows = Array.isArray(rows) ? rows : []
  const currentSbDjid = Number(instrumentStore.state.sbDjid || 0)
  if (!currentSbDjid) return allRows
  const matched = allRows.filter(row => Number(row?.sbDjid || row?.sb_djid) === currentSbDjid)
  return matched.length ? matched : allRows
}

const loadPreview = async () => {
  if (!selected.value?.id || reportHtml.value) return
  try {
    const { data: instrumentRows } = await fetchReportInstruments(selected.value.id)
    const reportUnits = selectReportUnitsForCurrentInstrument(instrumentRows)
    const sbDjid = reportUnits.length
      ? reportUnits[0].sbDjid
      : null
    const { data } = await fetchReportHtml(selected.value.id, sbDjid)
    reportHtml.value = String(data || '')
  } catch (error) {
    ElMessage.error('加载报告预览失败')
  }
}

const handleTabChange = (name) => {
  if (name === 'preview') loadPreview()
  if (name === 'process' && !processRows.value.length) loadProcess()
}

const handleQuery = () => {
  page.value = 1
  loadList()
}

const handleReset = () => {
  Object.assign(query, {
    dateRange: [],
    patientId: '',
    keyword: '',
    chargeItem: '',
    status: '',
    urgentOnly: false,
    externalOnly: false,
    criticalOnly: false,
    abnormalOnly: false
  })
  page.value = 1
  loadList()
}

const handleMoreFilter = (command) => {
  query.criticalOnly = command === 'critical'
  query.abnormalOnly = command === 'abnormal'
  handleQuery()
}

const handleSizeChange = () => {
  page.value = 1
  loadList()
}

const handleResultSizeChange = () => {
  resultsPage.value = 1
  loadResults()
}

const refreshAll = async () => {
  await loadOptions()
  await loadList()
}

const openReviewerSwitch = (stage) => {
  reviewerStage.value = stage === 'FINAL' ? 'FINAL' : 'FIRST'
  reviewerSwitchVisible.value = true
}

const handleReviewerConfirmed = ({ stage, reviewer, remember }) => {
  reviewerStore.applyReviewer(stage, reviewer, remember)
}

const openReviewDialog = async (stage) => {
  if (!selected.value?.id || reviewLoading.value) return
  reviewLoading.value = true
  const stageLabel = stage === 'FINAL' ? '复审' : '初审'
  try {
    const { data } = await fetchReportReviewResults(selected.value.id, { page: 1, pageSize: 1 })
    const total = Number(data?.total || 0)
    const emptyTotal = Number(data?.emptyTotal || 0)
    const allEmpty = Boolean(data?.allEmpty) || total === 0 || emptyTotal >= total
    if (allEmpty) {
      ElMessage.warning(`全部检验结果为空，不能提交${stageLabel}`)
      return
    }
    if (emptyTotal > 0) {
      try {
        await ElMessageBox.confirm(
          `当前有 ${emptyTotal} 项检验结果为空，确认继续提交${stageLabel}吗？`,
          `${stageLabel}空结果确认`,
          {
            type: 'warning',
            confirmButtonText: '确认提交',
            cancelButtonText: '取消'
          }
        )
      } catch (action) {
        if (action === 'cancel' || action === 'close') return
        throw action
      }
    }
    reviewStage.value = stage
    reviewRemark.value = ''
    reviewConfirmedEmpty.value = emptyTotal > 0
    reviewDialogVisible.value = true
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '审核前校验失败')
  } finally {
    reviewLoading.value = false
  }
}

const confirmReview = async () => {
  if (!selected.value?.id) return
  reviewLoading.value = true
  try {
    const { data } = await submitReportReview(selected.value.id, {
      stage: reviewStage.value,
      operatorCode: (reviewStage.value === 'FINAL'
        ? reviewerStore.secondReviewer.code
        : reviewerStore.firstReviewer.code) || 'admin',
      operatorName: (reviewStage.value === 'FINAL'
        ? reviewerStore.secondReviewer.name
        : reviewerStore.firstReviewer.name) || '当前操作人',
      remark: reviewRemark.value,
      confirmEmpty: reviewConfirmedEmpty.value
    })
    if (!data?.success) {
      ElMessage.warning(data?.message || '审核失败')
      return
    }
    ElMessage.success(data.message || '审核完成')
    reviewDialogVisible.value = false
    reviewConfirmedEmpty.value = false
    await loadList()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '审核失败')
  } finally {
    reviewLoading.value = false
  }
}

const openHistoryDialog = async () => {
  if (!selected.value?.id) return
  historyDialogVisible.value = true
  historyLoading.value = true
  historyScope.value = 'all'
  historyTrendPage.value = 1
  historyData.value = { patient: {}, summary: {}, reports: [], trends: [], trendReports: [] }
  try {
    const { data } = await fetchPatientHistory(selected.value.id)
    historyData.value = {
      patient: data?.patient || {},
      summary: data?.summary || {},
      reports: Array.isArray(data?.reports) ? data.reports : [],
      trends: Array.isArray(data?.trends) ? data.trends : [],
      trendReports: Array.isArray(data?.trendReports) ? data.trendReports : []
    }
  } catch (error) {
    historyData.value = { patient: {}, summary: {}, reports: [], trends: [], trendReports: [] }
    ElMessage.error(error.response?.data?.message || error.message || '加载患者历史报告失败')
  } finally {
    historyLoading.value = false
  }
}

const printHtmlByBrowser = async (reportId, sbDjid) => {
  const { data } = await fetchReportHtml(reportId, sbDjid)
  const frame = document.createElement('iframe')
  frame.style.position = 'fixed'
  frame.style.width = '0'
  frame.style.height = '0'
  frame.style.border = '0'
  document.body.appendChild(frame)
  frame.onload = () => {
    frame.contentWindow?.focus()
    frame.contentWindow?.print()
    setTimeout(() => document.body.removeChild(frame), 1000)
  }
  frame.srcdoc = String(data || '')
}

const printSelected = async () => {
  if (!selected.value?.id) return
  const { data: instrumentRows } = await fetchReportInstruments(selected.value.id)
  const matchedUnits = selectReportUnitsForCurrentInstrument(instrumentRows)
  const reportUnits = matchedUnits.length
    ? matchedUnits
    : [{ sbDjid: null }]
  try {
    const printSettings = getPrintControlSettings()
    let cancelPreview = false
    if (printSettings.enabled) {
      try {
        const controlConfig = await getPrintControlConfig(printSettings.controlUrl)
        cancelPreview = controlConfig.cancelPreview === true
      } catch (error) {
        console.warn('读取打印控件配置失败，使用浏览器打印预览', error)
      }
      if (cancelPreview) {
        try {
          await checkPrintControl(printSettings.controlUrl)
          for (const unit of reportUnits) {
            const printJob = await fetchReportPdfForControl(selected.value.id, unit.sbDjid)
            const result = await printPdfViaControl(printJob.pdf, printJob.templateId)
          if (result?.saved && result?.filePath) {
            ElMessage.success(`PDF 已保存：${result.filePath}`)
          }
          }
          return
        } catch (error) {
          ElMessage.error(`静默打印失败：${error.message || error}`)
          return
        }
      }
    }
    for (const unit of reportUnits) {
      await printHtmlByBrowser(selected.value.id, unit.sbDjid)
    }
  } catch (error) {
    ElMessage.error('打印报告失败')
  }
}

const exportSelected = async () => {
  if (!selected.value?.id) return
  try {
    const XLSX = await import('xlsx')
    const { data } = await fetchReportReviewResults(selected.value.id, { page: 1, pageSize: 500 })
    const summary = [
      ['患者姓名', detail.value?.patientName || ''],
      ['患者ID', detail.value?.patientId || ''],
      ['条码号', detail.value?.barcode || ''],
      ['标本号', detail.value?.sampleNo || ''],
      ['检验项目', detail.value?.projectName || ''],
      ['报告状态', detail.value?.status || '']
    ]
    const results = (data?.records || []).map((row, index) => ({
      序号: index + 1,
      项目名称: row.name,
      简称: row.shortName,
      结果: row.result,
      标记: row.critical ? '危急' : isAbnormal(row) ? '异常' : '',
      参考范围: row.refRange,
      单位: row.unit
    }))
    const workbook = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(workbook, XLSX.utils.aoa_to_sheet(summary), '报告信息')
    XLSX.utils.book_append_sheet(workbook, XLSX.utils.json_to_sheet(results), '检验结果')
    const output = XLSX.write(workbook, { bookType: 'xlsx', type: 'array' })
    saveAs(new Blob([output], { type: 'application/octet-stream' }), `报告审核_${detail.value?.barcode || selected.value.id}.xlsx`)
  } catch (error) {
    ElMessage.error('导出失败')
  }
}

const downloadPdf = async () => {
  if (!selected.value?.id) return
  try {
    const { data } = await createReportPdf([selected.value.id])
    if (!data?.success || !data?.pdf) {
      ElMessage.warning(data?.message || 'PDF 生成失败')
      return
    }
    const binary = atob(data.pdf)
    const bytes = new Uint8Array(binary.length)
    for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i)
    saveAs(new Blob([bytes], { type: 'application/pdf' }), `检验报告_${detail.value?.barcode || selected.value.id}.pdf`)
  } catch (error) {
    ElMessage.error('PDF 生成失败')
  }
}

const openAiDialog = async () => {
  if (!selected.value?.id) return
  aiDialogVisible.value = true
  aiLoading.value = true
  aiResult.value = {}
  try {
    const { data } = await fetchAiInterpretation(selected.value.id)
    aiResult.value = data || {}
  } catch (error) {
    aiResult.value = { summary: 'AI 解读失败，请稍后重试。' }
  } finally {
    aiLoading.value = false
  }
}

const resultIndex = (index) => (resultsPage.value - 1) * resultsPageSize.value + index + 1

const statusTagType = (status) => {
  if ([3, 6].includes(Number(status))) return 'success'
  if ([2, 5].includes(Number(status))) return 'warning'
  if ([1, 4].includes(Number(status))) return 'primary'
  return 'info'
}

const formatHistoryDate = (value) => String(value || '').slice(0, 10)

const historyValue = (trend, reportId) => {
  if (!Array.isArray(trend?.values)) return null
  return trend.values.find(item => Number(item.reportId) === Number(reportId)) || null
}

const ageUnitLabel = (unit) => {
  const value = String(unit || '').toUpperCase()
  if (value === 'M' || value === '2') return '月'
  if (value === 'D' || value === '3') return '天'
  return '岁'
}

const parseFlag = (row) => {
  const raw = String(row?.flag || '').trim().toUpperCase()
  if (['H', 'HU', '↑', '高'].includes(raw)) return 'high'
  if (['L', 'LU', '↓', '低'].includes(raw)) return 'low'
  const value = Number.parseFloat(row?.result)
  const match = String(row?.refRange || '').match(/-?\d+(?:\.\d+)?\s*[-–—~]\s*-?\d+(?:\.\d+)?/)
  if (!Number.isFinite(value) || !match) return ''
  const [low, high] = match[0].split(/[-–—~]/).map(Number)
  if (Number.isFinite(low) && value < low) return 'low'
  if (Number.isFinite(high) && value > high) return 'high'
  return ''
}

const isAbnormal = (row) => Number(row?.critical) === 1 || Boolean(parseFlag(row))
const flagText = (row) => {
  const flag = parseFlag(row)
  if (flag === 'high') return '↑'
  if (flag === 'low') return '↓'
  return Number(row?.critical) === 1 ? '!' : ''
}
const flagClass = (row) => parseFlag(row) === 'low' ? 'flag-low' : 'flag-high'
const resultRowClass = ({ row }) => Number(row?.critical) === 1 ? 'critical-row' : ''

const formatDateOnly = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

onMounted(async () => {
  reviewerStore.initialize()
  setDefaultDateRange()
  await refreshAll()
})
</script>

<style scoped>
.report-review-page {
  height: 100%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 8px;
  overflow: hidden;
  background: #eef3f8;
  color: #2f4054;
}

.filter-band,
.sample-pane,
.detail-pane {
  background: #ffffff;
  border: 1px solid #d7e1eb;
}

.list-toolbar {
  flex: 0 0 auto;
  min-height: 42px;
  padding: 5px 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  background: #ffffff;
  border-bottom: 1px solid #dce5ee;
}

.toolbar-buttons,
.summary-strip {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.summary-strip {
  color: #5c7086;
  font-size: 12px;
  white-space: nowrap;
}

.summary-strip span {
  padding-left: 12px;
  border-left: 1px solid #dce5ee;
}

.summary-strip strong {
  margin-left: 4px;
  color: #1e5f9f;
  font-size: 15px;
}

.list-toolbar .toolbar-buttons {
  flex-wrap: nowrap;
  gap: 6px;
}

.list-toolbar .summary-strip {
  min-width: 0;
  overflow: hidden;
}

.list-toolbar :deep(.el-button) {
  padding: 7px 10px;
}

.text-danger { color: #d13438 !important; }
.text-warning { color: #d27b16 !important; }

.filter-band {
  flex: 0 0 auto;
  padding: 10px 12px;
}

.scope-checks {
  min-height: 32px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.workspace {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(760px, 1.65fr) minmax(620px, 1fr);
  gap: 8px;
}

.sample-pane,
.detail-pane {
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tab-toolbar,
.pagination-bar,
.tab-pagination {
  flex: 0 0 auto;
  min-height: 38px;
  padding: 0 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #52677d;
  font-size: 12px;
  background: #f7fafc;
  border-bottom: 1px solid #dce5ee;
}

.table-wrap {
  flex: 1;
  min-height: 180px;
  overflow: hidden;
}

.pagination-bar,
.tab-pagination {
  justify-content: flex-end;
  border-top: 1px solid #dce5ee;
  border-bottom: none;
}

.patient-header {
  flex: 0 0 auto;
  padding: 8px 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  background: #f8fbfe;
  border-bottom: 1px solid #d7e1eb;
}

.patient-main {
  min-width: 0;
  flex: 1;
}

.patient-title,
.patient-meta,
.review-meta,
.review-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.patient-title strong {
  color: #1f3550;
  font-size: 17px;
}

.patient-title span,
.patient-meta,
.review-meta {
  color: #657b91;
  font-size: 12px;
}

.reviewer-operators {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 6px;
  color: #657b91;
  font-size: 12px;
}

.reviewer-operators button {
  padding: 0;
  border: 0;
  background: transparent;
  color: inherit;
  font: inherit;
  cursor: pointer;
}

.reviewer-operators button:hover {
  color: #1a73e8;
}

.reviewer-operators button:hover strong {
  text-decoration: underline;
}

.reviewer-operators strong {
  color: #1f6fbf;
  font-weight: 600;
}

.review-actions {
  justify-content: flex-end;
}

.lock-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 32px;
}

.detail-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0 10px 10px;
}

.detail-tabs :deep(.el-tabs__header) {
  flex: 0 0 auto;
  margin: 0;
}

.detail-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}

.detail-tabs :deep(.el-tab-pane) {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.detail-tabs :deep(.el-table) {
  flex: 1;
  min-height: 0;
}

.preview-wrap {
  flex: 1;
  min-height: 0;
  padding: 8px 0;
}

.report-frame {
  width: 100%;
  height: 100%;
  min-height: 0;
  border: 1px solid #d7e1eb;
  background: #ffffff;
}

.critical-result {
  color: #ce2d2d;
  font-weight: 700;
}

.result-value {
  display: inline-block;
  max-width: calc(100% - 24px);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}

:global(.result-tooltip) {
  max-width: 520px;
  line-height: 1.5;
  word-break: break-all;
}

.result-flag {
  margin-left: 6px;
  font-size: 15px;
}

.flag-high { color: #d13438; }
.flag-low { color: #1b6fb5; }

.report-review-page :deep(.el-table) {
  font-size: 12px;
}

.report-review-page :deep(.el-table th.el-table__cell) {
  color: #42566c;
  font-weight: 600;
  background: #edf3f8;
}

.report-review-page :deep(.el-table .critical-row td.el-table__cell) {
  background: #fff1f0 !important;
}

.report-review-page :deep(.el-table__row) {
  cursor: pointer;
}

.report-review-page :deep(.el-tabs__item) {
  height: 38px;
  line-height: 38px;
  font-size: 13px;
}

.column-settings {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px 8px;
}

.history-container {
  min-height: 360px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.history-patient-bar {
  padding: 12px 14px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  background: #f7fafc;
  border: 1px solid #dce5ee;
}

.history-patient-main {
  min-width: 0;
  flex: 1;
}

.history-patient-title,
.history-patient-meta,
.history-summary {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.history-patient-title strong {
  color: #1f3550;
  font-size: 18px;
}

.history-patient-title span,
.history-patient-meta {
  color: #657b91;
  font-size: 12px;
}

.history-patient-meta {
  margin-top: 7px;
}

.history-scope-bar {
  min-height: 34px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: #708399;
  font-size: 12px;
}

.history-summary {
  justify-content: flex-end;
  color: #5c7086;
  font-size: 12px;
  white-space: nowrap;
}

.history-summary span {
  padding-left: 12px;
  border-left: 1px solid #dce5ee;
}

.history-summary strong {
  margin-left: 4px;
  color: #1e5f9f;
  font-size: 15px;
}

.history-section {
  min-height: 0;
}

.history-section-title {
  min-height: 30px;
  padding: 0 2px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #34495e;
  font-size: 14px;
  font-weight: 600;
}

.history-section-title em {
  color: #8293a6;
  font-size: 12px;
  font-style: normal;
  font-weight: 400;
}

.history-current-tag {
  margin-left: 6px;
}

.history-current-label {
  color: #409eff;
  font-size: 10px;
}

.history-abnormal {
  color: #d27b16;
  font-weight: 600;
}

.history-trend-pagination {
  border: 1px solid #dce5ee;
  border-top: none;
}

.ai-table {
  margin-top: 12px;
}

.ai-disclaimer {
  margin: 12px 0 0;
  color: #8293a6;
  font-size: 12px;
}

@media (max-width: 1500px) {
  .workspace {
    grid-template-columns: minmax(860px, 2.2fr) minmax(400px, 1fr);
  }
}

@media (max-width: 1180px) {
  .report-review-page {
    height: auto;
    min-height: 100%;
    overflow: auto;
  }
  .workspace {
    display: flex;
    flex-direction: column;
  }
  .sample-pane {
    min-height: 560px;
  }
  .detail-pane {
    min-height: 620px;
  }
}
</style>
