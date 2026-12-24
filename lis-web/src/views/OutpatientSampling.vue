<template>
  <div class="outpatient-page">
    <OrderSyncErrorNotice />
    <el-tabs v-model="activeTab" class="sampling-tabs" @tab-change="handleTabChange">
      <el-tab-pane label="扫码采样" name="scan">
        <section class="scan-layout">
          <div class="scan-panel">
            <div class="scan-title">
              <span>扫描标本条码</span>
              <el-button
                type="primary"
                :loading="syncingOutpatient"
                @click="handleOutpatientSync"
              >
                <el-icon><Refresh /></el-icon>
                同步申请单
              </el-button>
            </div>
            <el-input
              ref="scanInputRef"
              v-model="scanBarcode"
              size="large"
              clearable
              placeholder="扫码枪扫描后按回车，或手工输入条码"
              @keyup.enter="handleScanSample"
            >
              <template #append>
                <el-button :loading="scanLoading" @click="handleScanSample">识别并采样</el-button>
              </template>
            </el-input>

            <div class="scan-options">
              <div class="completion-mode">
                <span>扫码后</span>
                <el-radio-group v-model="scanCompletionMode" size="small">
                  <el-radio-button label="identify">仅识别</el-radio-button>
                  <el-radio-button label="register">直接完成采样登记</el-radio-button>
                  <el-radio-button label="send">自动送出</el-radio-button>
                  <el-radio-button label="sendReceive">自动送出并核收</el-radio-button>
                </el-radio-group>
              </div>
              <el-checkbox v-model="scanPrintReceipt">同时打印回执</el-checkbox>
            </div>

            <div v-if="currentScanSample" class="current-sample">
              <div class="sample-summary">
                <div>
                  <span>患者姓名</span>
                  <strong>{{ currentScanSample.patientName }}</strong>
                </div>
                <div>
                  <span>就诊号</span>
                  <strong>{{ currentScanSample.visitNo || '-' }}</strong>
                </div>
                <div>
                  <span>标本类型</span>
                  <strong>{{ currentScanSample.specimenType || '-' }}</strong>
                </div>
                <div>
                  <span>采样状态</span>
                  <strong>{{ statusText(currentScanSample.sampleStatus) }}</strong>
                </div>
              </div>
              <div class="sample-items">
                <span>送检项目</span>
                <p>{{ currentScanSample.testItems || '暂无项目信息' }}</p>
              </div>
              <div class="scan-actions">
                <el-button
                  type="success"
                  :disabled="currentScanSample.sampleStatus !== 0"
                  @click="registerSample(currentScanSample)"
                >
                  采样登记
                </el-button>
                <el-button @click="printBarcode(currentScanSample.id)">打印条码</el-button>
              </div>
            </div>

            <el-empty v-else description="请扫描门诊标本条码" />
          </div>

          <div class="recent-panel">
            <div class="panel-title">本次扫码记录</div>
            <el-table :data="scanRecords" height="100%" border stripe empty-text="暂无扫码记录">
              <el-table-column type="index" label="序号" width="60" />
              <el-table-column prop="patientName" label="患者姓名" min-width="90" />
              <el-table-column prop="barcode" label="条码号" min-width="150" />
              <el-table-column prop="sampleType" label="标本类型" min-width="100" />
              <el-table-column prop="samplingTime" label="采样时间" min-width="160" />
              <el-table-column label="结果" width="90">
                <template #default="{ row }">
                  <el-tag :type="row.success ? 'success' : 'danger'" effect="light">
                    {{ row.success ? '成功' : '失败' }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </section>
      </el-tab-pane>

      <el-tab-pane label="选择采样" name="select">
        <section class="filter-panel lis-search-panel">
          <div class="filter-grid lis-search-form">
            <div class="filter-row lis-search-row lis-search-row-primary">
              <div class="filter-field lis-search-field lis-search-date">
                <label>申请时间</label>
                <el-date-picker
                  v-model="selectFilter.dateRange"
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
                <el-select v-model="selectFilter.deptCode" filterable clearable placeholder="全部科室">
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
                <el-select v-model="selectFilter.doctorCode" filterable clearable placeholder="全部医生">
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
                <el-select v-model="selectFilter.specimenType" filterable clearable placeholder="全部类型">
                  <el-option
                    v-for="item in options.specimenTypes"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>
              <div class="filter-actions lis-search-actions">
                <el-button @click="resetSelectFilter">重置</el-button>
                <el-button type="primary" @click="loadSelectList">查询</el-button>
              </div>
            </div>
            <div class="filter-row lis-search-row lis-search-row-secondary">
              <div class="filter-field lis-search-field">
                <label>患者姓名/就诊号</label>
                <el-input
                  v-model="selectFilter.patientKeyword"
                  clearable
                  placeholder="患者姓名/就诊号"
                  @keyup.enter="loadSelectList"
                />
              </div>
              <div class="filter-field lis-search-field">
                <label>患者ID</label>
                <el-input
                  v-model="selectFilter.patientId"
                  clearable
                  placeholder="患者ID"
                  @keyup.enter="loadSelectList"
                />
              </div>
              <div class="filter-check lis-search-check">
                <el-checkbox v-model="selectFilter.includeInvalid">显示作废信息</el-checkbox>
              </div>
            </div>
          </div>
        </section>

        <section class="action-bar">
          <div>
            <span class="completion-label">采样完成后</span>
            <el-radio-group v-model="selectCompletionMode" size="small">
              <el-radio-button label="none">仅采样</el-radio-button>
              <el-radio-button label="send">自动送出</el-radio-button>
              <el-radio-button label="sendReceive">自动送出并核收</el-radio-button>
            </el-radio-group>
            <el-button
              type="success"
              :disabled="selectedRows.length === 0"
              @click="registerSelectedItems"
            >
              采样登记
            </el-button>
          </div>
          <span>已选择 {{ selectedRows.length }} 个项目</span>
        </section>

        <div class="table-shell">
          <el-table
            v-loading="selectLoading"
            :data="selectRows"
            height="100%"
            border
            stripe
            row-key="itemId"
            empty-text="暂无待采样门诊项目"
            @selection-change="selectedRows = $event"
          >
            <el-table-column type="selection" width="46" fixed="left" />
            <el-table-column type="index" label="序号" width="58" fixed="left" />
            <el-table-column prop="applicationNo" label="申请单号" min-width="150" />
            <el-table-column prop="patientName" label="患者姓名" min-width="90" />
            <el-table-column prop="gender" label="性别" width="64" />
            <el-table-column label="年龄" width="76">
              <template #default="{ row }">{{ row.age }}</template>
            </el-table-column>
            <el-table-column prop="patientId" label="患者ID" min-width="110" />
            <el-table-column prop="visitNo" label="就诊号" min-width="120" />
            <el-table-column prop="specimenType" label="标本类型" min-width="100" />
            <el-table-column prop="projectName" label="检验项目" min-width="220" show-overflow-tooltip />
            <el-table-column prop="category" label="项目分类" min-width="110" />
            <el-table-column prop="amount" label="金额" width="90" />
            <el-table-column prop="applicationTime" label="申请时间" min-width="165" />
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="采样查询" name="query">
        <section class="filter-panel lis-search-panel">
          <div class="filter-grid lis-search-form">
            <div class="filter-row lis-search-row lis-search-row-primary">
              <div class="filter-field lis-search-field lis-search-date">
                <label>申请时间</label>
                <el-date-picker
                  v-model="queryFilter.dateRange"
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
                <el-select v-model="queryFilter.deptCode" filterable clearable placeholder="全部科室">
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
                <el-select v-model="queryFilter.doctorCode" filterable clearable placeholder="全部医生">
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
                <el-select v-model="queryFilter.collectorCode" filterable clearable placeholder="全部执行人">
                  <el-option
                    v-for="item in options.collectors"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>
              <div class="filter-actions lis-search-actions">
                <el-button @click="resetQueryFilter">重置</el-button>
                <el-button type="primary" @click="loadQueryList">查询</el-button>
              </div>
            </div>
            <div class="filter-row lis-search-row lis-search-row-secondary">
              <div class="filter-field lis-search-field">
                <label>标本类型</label>
                <el-select v-model="queryFilter.specimenType" filterable clearable placeholder="全部类型">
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
                <el-select v-model="queryFilter.sampleStatus" clearable placeholder="全部状态">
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
                  v-model="queryFilter.patientKeyword"
                  clearable
                  placeholder="患者姓名/就诊号"
                  @keyup.enter="loadQueryList"
                />
              </div>
              <div class="filter-field lis-search-field">
                <label>患者ID</label>
                <el-input
                  v-model="queryFilter.patientId"
                  clearable
                  placeholder="患者ID"
                  @keyup.enter="loadQueryList"
                />
              </div>
            </div>
          </div>
        </section>

        <section class="action-bar">
          <div>
            <el-button
              type="primary"
              :loading="syncingOutpatient"
              @click="handleOutpatientSync"
            >
              <el-icon><Refresh /></el-icon>
              同步申请单
            </el-button>
            <el-button
              type="success"
              :disabled="!canRegisterQueryRows"
              :loading="querySampleLoading"
              @click="registerQueryRows"
            >
              采样登记
            </el-button>
            <el-button
              :disabled="querySelectedRows.length === 0"
              :loading="queryBarcodeLoading"
              @click="printQueryBarcodes"
            >
              打印条码
            </el-button>
            <el-button
              :disabled="querySelectedRows.length !== 1 || querySelectedRows[0].sampleStatus < 1"
              @click="openModifyDialog"
            >
              修改登记
            </el-button>
            <el-button
              type="primary"
              :disabled="!canDispatchQueryRows"
              :loading="queryDispatchLoading"
              @click="dispatchQueryRows"
            >
              标本送出
            </el-button>
            <el-button
              :disabled="!canPrintQueryReports"
              :loading="queryReportLoading"
              @click="printQueryReports"
            >
              打印报告
            </el-button>
          </div>
          <span>已选择 {{ querySelectedRows.length }} 条</span>
        </section>

        <div class="query-layout">
          <div class="query-table">
            <el-table
              v-loading="queryLoading"
              :data="queryRows"
              height="100%"
              border
              stripe
              row-key="id"
              highlight-current-row
              empty-text="暂无门诊采样记录"
              @selection-change="querySelectedRows = $event"
              @current-change="selectQueryRow"
            >
              <el-table-column type="selection" width="46" fixed="left" />
              <el-table-column type="index" label="序号" width="58" fixed="left" />
              <el-table-column label="状态" width="88">
                <template #default="{ row }">
                  <el-tag :type="statusTagType(row.sampleStatus)" effect="light">
                    {{ statusText(row.sampleStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="patientName" label="患者姓名" min-width="90" />
              <el-table-column prop="applicationNo" label="申请单号" min-width="150" show-overflow-tooltip />
              <el-table-column prop="sex" label="性别" width="64" />
              <el-table-column prop="deptName" label="申请科室" min-width="110" />
              <el-table-column prop="specimenType" label="标本类型" min-width="100" />
              <el-table-column prop="testItems" label="送检项目" min-width="200" show-overflow-tooltip />
              <el-table-column prop="barcode" label="条码号" min-width="150" />
              <el-table-column prop="collectorName" label="执行人" min-width="100" />
              <el-table-column prop="samplingTime" label="采样时间" min-width="160" />
            </el-table>
          </div>

          <aside class="detail-panel">
            <div class="panel-title">样本详情</div>
            <template v-if="selectedDetailSample">
              <div class="detail-meta">
                <div class="detail-meta-main">
                  <span>标本条码号</span>
                  <strong>{{ selectedDetailSample.barcode || '-' }}</strong>
                </div>
                <div class="detail-meta-grid">
                  <div>
                    <span>标本类型</span>
                    <strong>{{ selectedDetailSample.specimenType || '-' }}</strong>
                  </div>
                  <div>
                    <span>采集容器</span>
                    <strong>{{ selectedDetailSample.containerType || '-' }}</strong>
                  </div>
                  <div class="detail-meta-wide">
                    <span>申请单号</span>
                    <strong>{{ selectedDetailSample.applicationNo || '-' }}</strong>
                  </div>
                </div>
              </div>
              <el-tabs v-model="detailTab" class="detail-tabs">
                <el-tab-pane label="医嘱明细" name="orders">
                  <el-table
                    :data="detailData.orders || []"
                    size="small"
                    border
                    max-height="420"
                    show-summary
                    :summary-method="orderSummary"
                  >
                    <el-table-column prop="itemName" label="医嘱" min-width="150" show-overflow-tooltip />
                    <el-table-column prop="amount" label="金额" width="78" align="right">
                      <template #default="{ row }">{{ formatAmount(row.amount) }}</template>
                    </el-table-column>
                    <el-table-column prop="status" label="状态" width="88" align="center">
                      <template #default="{ row }">{{ row.status || '-' }}</template>
                    </el-table-column>
                  </el-table>
                </el-tab-pane>
                <el-tab-pane label="标本进程" name="process">
                  <div class="process-view">
                    <section
                      v-for="group in processGroups"
                      :key="group.date"
                      class="process-group"
                    >
                      <div class="process-date">{{ group.label }}</div>
                      <div class="process-timeline">
                        <div
                          v-for="(item, index) in group.items"
                          :key="`${group.date}-${index}`"
                          class="process-item"
                        >
                          <span class="process-dot"></span>
                          <span class="process-time">{{ processTime(item.operateTime) }}</span>
                          <span class="process-status">{{ processStatusText(item.processCode) }}</span>
                          <span class="process-operator">{{ item.operatorName || '-' }}</span>
                        </div>
                      </div>
                    </section>
                    <el-empty v-if="processGroups.length === 0" description="暂无标本进程" />
                  </div>
                </el-tab-pane>
              </el-tabs>
            </template>
            <el-empty v-else description="选择一条采样记录查看详情" />
          </aside>
        </div>

        <footer class="statistics-bar">
          <span>已打条码:<strong class="status-pending">{{ statistics.pending }}</strong></span>
          <span>已采集:<strong class="status-sampled">{{ statistics.collected }}</strong></span>
          <span>已送出:<strong>{{ statistics.sentOut }}</strong></span>
          <span>已核收:<strong>{{ statistics.received }}</strong></span>
          <span>检验中:<strong>{{ statistics.testing }}</strong></span>
          <span>已初审:<strong class="status-audited">{{ statistics.firstReviewed }}</strong></span>
          <span>已复审:<strong class="status-audited">{{ statistics.finalReviewed }}</strong></span>
          <span>已打印报告:<strong>{{ statistics.reportPrinted }}</strong></span>
        </footer>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="modifyDialogVisible" title="修改采样登记" width="500px">
      <el-form label-width="100px">
        <el-form-item label="执行人">
          <el-select v-model="modifyForm.collectorCode" filterable>
            <el-option
              v-for="item in options.collectors"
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
          />
        </el-form-item>
        <el-form-item label="采样部位">
          <el-input v-model="modifyForm.sampleSite" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="modifyForm.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modifyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveModifyRegistration">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import OrderSyncErrorNotice from '../components/OrderSyncErrorNotice.vue'
import {
  dispatchOutpatientSamples,
  fetchOutpatientDetails,
  fetchOutpatientOptions,
  fetchOutpatientSamplingItems,
  fetchOutpatientSamplingList,
  markOutpatientSampled,
  modifyOutpatientRegistration,
  printOutpatientReports,
  sampleOutpatientItems,
  scanOutpatientSample,
  syncOutpatientApplications
} from '../api/outpatientSampling'
import { printPdfUrlWithControlOrPreview } from '../utils/printControl'

const activeTab = ref('scan')
const scanBarcode = ref('')
const scanInputRef = ref(null)
const scanLoading = ref(false)
const syncingOutpatient = ref(false)
const scanPrintReceipt = ref(false)
const scanCompletionMode = ref('register')
const selectCompletionMode = ref('none')
const currentScanSample = ref(null)
const scanRecords = ref([])

const selectLoading = ref(false)
const selectRows = ref([])
const selectedRows = ref([])

const queryLoading = ref(false)
const queryRows = ref([])
const querySelectedRows = ref([])
const querySampleLoading = ref(false)
const queryDispatchLoading = ref(false)
const queryBarcodeLoading = ref(false)
const queryReportLoading = ref(false)
const selectedDetailSample = ref(null)
const detailTab = ref('orders')
const detailData = reactive({ orders: [], processes: [] })
const canRegisterQueryRows = computed(() => querySelectedRows.value.some(
  row => Number(row?.sampleStatus) === 0
))
const canDispatchQueryRows = computed(() => querySelectedRows.value.some(
  row => Number(row?.sampleStatus) === 1
))
const canPrintQueryReports = computed(() => querySelectedRows.value.some(
  row => [2, 3, 6].includes(Number(row?.sampleStatus))
))
const statistics = reactive({
  pending: 0,
  collected: 0,
  sentOut: 0,
  received: 0,
  testing: 0,
  firstReviewed: 0,
  finalReviewed: 0,
  reportPrinted: 0
})

const processStatusLabels = {
  0: '已打条码',
  1: '已采集',
  2: '已送出',
  3: '已核收',
  4: '检验中',
  5: '已初审',
  6: '已复审',
  7: '已打印报告',
  8: '取消审核',
  9: '已拒收'
}

const processDateLabel = (date) => {
  if (!date) return ''
  const value = new Date(`${date}T00:00:00`)
  const weekdays = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  return `${date}${weekdays[value.getDay()] || ''}`
}

const processTime = (value) => String(value || '').slice(11, 19) || '-'

const processStatusText = (status) => {
  const code = Number(status)
  if (code < 0) return '状态撤回'
  return processStatusLabels[code] || '状态更新'
}

const processGroups = computed(() => {
  const groups = []
  const groupMap = new Map()
  ;(detailData.processes || []).forEach(item => {
    const date = String(item.operateTime || '').slice(0, 10)
    const key = date || 'unknown'
    if (!groupMap.has(key)) {
      const group = { date: key, label: processDateLabel(date), items: [] }
      groupMap.set(key, group)
      groups.push(group)
    }
    groupMap.get(key).items.push(item)
  })
  return groups
})

const formatAmount = (value) => {
  const amount = Number(value)
  if (!Number.isFinite(amount)) return '0'
  return amount.toFixed(2).replace(/\.00$/, '')
}

const orderSummary = ({ columns, data }) => columns.map((column, index) => {
  if (index === 0) return '合计'
  if (column.property === 'amount') {
    const total = data.reduce((sum, row) => sum + (Number(row.amount) || 0), 0)
    return formatAmount(total)
  }
  return ''
})

const modifyDialogVisible = ref(false)
const modifyForm = reactive({
  collectorCode: '',
  samplingTime: '',
  sampleSite: '',
  remark: ''
})

const options = reactive({
  departments: [],
  doctors: [],
  collectors: [],
  specimenTypes: [],
  statuses: [
    { value: 0, label: '已打条码' },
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

const selectedInstrument = computed(() => {
  try {
    return JSON.parse(localStorage.getItem('selectedDevice') || 'null')
  } catch (error) {
    return null
  }
})

const formatDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const todayRange = () => {
  const today = formatDate(new Date())
  return [today, today]
}

const selectFilter = reactive({
  dateRange: todayRange(),
  deptCode: '',
  doctorCode: '',
  specimenType: '',
  patientKeyword: '',
  patientId: '',
  includeInvalid: false,
  sampleStatus: 0
})

const queryFilter = reactive({
  dateRange: todayRange(),
  deptCode: '',
  doctorCode: '',
  collectorCode: '',
  specimenType: '',
  sampleStatus: '',
  patientKeyword: '',
  patientId: ''
})

const currentOperator = computed(() => {
  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    return {
      code: user.czydm || 'admin',
      name: user.czyxm || user.czydm || '系统管理员'
    }
  } catch (error) {
    return { code: 'admin', name: '系统管理员' }
  }
})

const buildQuery = (filter) => {
  const [beginDate, endDate] = filter.dateRange || todayRange()
  return {
    beginDate,
    endDate,
    deptCode: filter.deptCode || '',
    doctorCode: filter.doctorCode || '',
    collectorCode: filter.collectorCode || '',
    specimenType: filter.specimenType || '',
    sampleStatus: filter.sampleStatus === '' ? '' : filter.sampleStatus,
    patientKeyword: filter.patientKeyword || '',
    patientId: filter.patientId || '',
    includeInvalid: filter.includeInvalid === true
  }
}

const loadOptions = async () => {
  const { data } = await fetchOutpatientOptions()
  options.departments = data.departments || []
  options.doctors = data.doctors || []
  options.collectors = data.collectors || []
  options.specimenTypes = data.specimenTypes || []
  options.statuses = data.statuses || options.statuses
}

const loadSelectList = async () => {
  selectLoading.value = true
  try {
    const { data } = await fetchOutpatientSamplingItems(buildQuery(selectFilter))
    selectRows.value = data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载选择采样列表失败')
  } finally {
    selectLoading.value = false
  }
}

const handleOutpatientSync = async () => {
  syncingOutpatient.value = true
  try {
    const { data } = await syncOutpatientApplications()
    ElMessage.success(data.message || '同步完成')
    await Promise.all([loadSelectList(), loadQueryList()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '同步失败')
  } finally {
    syncingOutpatient.value = false
  }
}

const registerSelectedItems = async () => {
  const itemIds = selectedRows.value.map(row => row.itemId).filter(Boolean)
  if (itemIds.length === 0) {
    ElMessage.warning('请选择需要采样的项目')
    return
  }
  try {
    const { data } = await sampleOutpatientItems({
      itemIds,
      collectorCode: currentOperator.value.code,
      collectorName: currentOperator.value.name,
      autoSend: selectCompletionMode.value !== 'none',
      autoReceive: selectCompletionMode.value === 'sendReceive',
      autoInstrument: selectCompletionMode.value === 'sendReceive'
    })
    ElMessage.success(data.message || `采样完成，共生成 ${data.tubeCount || 0} 管`)
    await Promise.all([loadSelectList(), loadQueryList()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '项目采样失败')
  }
}

const loadQueryList = async () => {
  queryLoading.value = true
  try {
    const { data } = await fetchOutpatientSamplingList(buildQuery(queryFilter))
    queryRows.value = data.data || []
    statistics.pending = data.statistics?.pending || 0
    statistics.collected = data.statistics?.collected || 0
    statistics.sentOut = data.statistics?.sentOut || 0
    statistics.received = data.statistics?.received || 0
    statistics.testing = data.statistics?.testing || 0
    statistics.firstReviewed = data.statistics?.firstReviewed || 0
    statistics.finalReviewed = data.statistics?.finalReviewed || 0
    statistics.reportPrinted = data.statistics?.reportPrinted || 0
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载采样查询列表失败')
  } finally {
    queryLoading.value = false
  }
}

const reloadQueryListAndDetail = async () => {
  const currentId = selectedDetailSample.value?.id
  await loadQueryList()
  if (currentId == null) return
  const currentRow = queryRows.value.find(row => String(row.id) === String(currentId))
  if (currentRow) {
    await selectQueryRow(currentRow)
  } else {
    selectedDetailSample.value = null
    detailData.orders = []
    detailData.processes = []
  }
}

const handleTabChange = (name) => {
  if (name === 'scan') {
    setTimeout(() => scanInputRef.value?.focus(), 50)
  } else if (name === 'select') {
    loadSelectList()
  } else {
    loadQueryList()
  }
}

const handleScanSample = async () => {
  const barcode = scanBarcode.value.trim()
  if (!barcode) {
    ElMessage.warning('请扫描或输入标本条码')
    return
  }
  scanLoading.value = true
  try {
    const { data } = await scanOutpatientSample(barcode)
    currentScanSample.value = data.sample
    if (scanCompletionMode.value !== 'identify' && currentScanSample.value.sampleStatus === 0) {
      await registerSample(currentScanSample.value, true)
    } else {
      ElMessage.success(data.message || '条码识别成功')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '扫码失败')
    scanRecords.value.unshift({
      patientName: '-',
      barcode,
      sampleType: '-',
      samplingTime: nowText(),
      success: false
    })
  } finally {
    scanLoading.value = false
    scanBarcode.value = ''
    setTimeout(() => scanInputRef.value?.focus(), 50)
  }
}

const registerSample = async (row, fromScan = false) => {
  if (!row?.id) return
  const autoSend = ['send', 'sendReceive'].includes(scanCompletionMode.value)
  const autoReceive = scanCompletionMode.value === 'sendReceive'
  try {
    const { data } = await markOutpatientSampled({
      sampleIds: [row.id],
      collectorCode: currentOperator.value.code,
      collectorName: currentOperator.value.name,
      samplingTime: nowText(),
      action: '采样登记',
      autoSend,
      autoReceive,
      autoInstrument: autoReceive
    })
    if (data.success) {
      ElMessage.success(data.message || '采样登记成功')
      row.sampleStatus = autoReceive ? 3 : (autoSend ? 2 : 1)
      row.collectorName = currentOperator.value.name
      row.samplingTime = nowText()
      scanRecords.value.unshift({
        patientName: row.patientName,
        barcode: row.barcode,
        sampleType: row.specimenType,
        samplingTime: row.samplingTime,
        success: true
      })
      if (!fromScan) {
        await Promise.all([loadSelectList(), loadQueryList()])
      }
      if (scanPrintReceipt.value) {
        printBarcode(row.id)
      }
    } else {
      ElMessage.error(data.message || '采样登记失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '采样登记失败')
  }
}

const showBatchOperationResult = (data, fallbackMessage) => {
  const errors = Array.isArray(data?.errors) ? data.errors : []
  const detail = errors.slice(0, 3).join('；')
  const message = `${data?.message || fallbackMessage}${detail ? `；${detail}` : ''}`
  if (data?.success) {
    if (errors.length > 0) {
      ElMessage.warning(message)
    } else {
      ElMessage.success(message)
    }
  } else {
    ElMessage.error(message)
  }
}

const registerQueryRows = async () => {
  const allRows = querySelectedRows.value.filter(row => row?.id)
  const rows = allRows.filter(row => Number(row.sampleStatus) === 0)
  if (rows.length === 0) {
    ElMessage.warning('所选标本中没有待采样记录')
    return
  }
  const skippedCount = allRows.length - rows.length
  if (skippedCount > 0) {
    ElMessage.warning(`已跳过 ${skippedCount} 条当前状态不能采样登记的记录`)
  }
  querySampleLoading.value = true
  try {
    const { data } = await markOutpatientSampled({
      sampleIds: rows.map(row => row.id),
      collectorCode: currentOperator.value.code,
      collectorName: currentOperator.value.name,
      samplingTime: nowText(),
      action: '批量采样登记',
      autoSend: false,
      autoReceive: false,
      autoInstrument: false
    })
    showBatchOperationResult(data, '采样登记完成')
    await Promise.all([loadSelectList(), reloadQueryListAndDetail()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '批量采样登记失败')
  } finally {
    querySampleLoading.value = false
  }
}

const printBarcode = async (sampleId, options = {}) => {
  if (!sampleId) return false
  const czydm = encodeURIComponent(currentOperator.value.code)
  try {
    const result = await printPdfUrlWithControlOrPreview(`/api/barcode/print-pdf/${sampleId}?czydm=${czydm}`)
    if (result.direct && !options.silent) {
      if (result.result?.saved && result.result?.filePath) {
        ElMessage.success(`标签 PDF 已保存：${result.result.filePath}`)
      } else {
        ElMessage.success('标签已发送到打印控件')
      }
    }
    return true
  } catch (error) {
    ElMessage.error(error.message || '标签打印失败')
    return false
  }
}

const printQueryBarcodes = async () => {
  const rows = querySelectedRows.value.filter(row => row?.id)
  if (rows.length === 0) {
    ElMessage.warning('请选择需要打印条码的标本')
    return
  }
  queryBarcodeLoading.value = true
  try {
    let successCount = 0
    for (const row of rows) {
      if (await printBarcode(row.id, { silent: true })) {
        successCount++
      }
    }
    if (successCount === rows.length) {
      ElMessage.success(`条码打印完成，共 ${successCount} 条`)
    } else {
      ElMessage.warning(`条码打印完成 ${successCount} 条，失败 ${rows.length - successCount} 条`)
    }
  } finally {
    queryBarcodeLoading.value = false
  }
}

const selectQueryRow = async (row) => {
  if (!row) {
    selectedDetailSample.value = null
    return
  }
  selectedDetailSample.value = row
  detailTab.value = 'orders'
  try {
    const { data } = await fetchOutpatientDetails(row.id)
    selectedDetailSample.value = data.sample || row
    detailData.orders = data.orders || []
    detailData.processes = data.processes || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载样本详情失败')
  }
}

const openModifyDialog = () => {
  const row = querySelectedRows.value[0]
  if (!row) return
  modifyForm.collectorCode = row.collectorCode || currentOperator.value.code
  modifyForm.samplingTime = row.samplingTime || nowText()
  modifyForm.sampleSite = row.sampleSite || ''
  modifyForm.remark = row.remark || ''
  modifyDialogVisible.value = true
}

const saveModifyRegistration = async () => {
  const row = querySelectedRows.value[0]
  if (!row) return
  const collector = options.collectors.find(item => item.value === modifyForm.collectorCode)
  try {
    const { data } = await modifyOutpatientRegistration(row.id, {
      ...modifyForm,
      collectorName: collector?.label || modifyForm.collectorCode
    })
    ElMessage.success(data.message || '修改成功')
    modifyDialogVisible.value = false
    await loadQueryList()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '修改失败')
  }
}

const dispatchQueryRows = async () => {
  const allRows = querySelectedRows.value.filter(row => row?.id)
  const rows = allRows.filter(row => Number(row.sampleStatus) === 1)
  if (rows.length === 0) {
    ElMessage.warning('所选标本中没有已采集、可送出的记录')
    return
  }
  const skippedCount = allRows.length - rows.length
  if (skippedCount > 0) {
    ElMessage.warning(`已跳过 ${skippedCount} 条当前状态不能送出的记录`)
  }
  queryDispatchLoading.value = true
  try {
    const { data } = await dispatchOutpatientSamples({
      sampleIds: rows.map(row => row.id),
      operatorCode: currentOperator.value.code,
      operatorName: currentOperator.value.name,
      dispatchTime: nowText()
    })
    showBatchOperationResult(data, '标本送出完成')
    await reloadQueryListAndDetail()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '标本送出失败')
  } finally {
    queryDispatchLoading.value = false
  }
}

const buildCombinedReportHtml = (reports) => {
  const parser = new DOMParser()
  const styles = new Set()
  const bodies = []
  reports.forEach(({ reportHtml }) => {
    const documentNode = parser.parseFromString(reportHtml, 'text/html')
    documentNode.head.querySelectorAll('style, link[rel="stylesheet"]').forEach(node => {
      styles.add(node.outerHTML)
    })
    bodies.push(`<section class="lis-batch-report-page">${documentNode.body.innerHTML}</section>`)
  })
  return `<!DOCTYPE html><html><head><meta charset="UTF-8">${[...styles].join('')}<style>
    body { margin: 0; }
    .lis-batch-report-page { break-after: page; page-break-after: always; }
    .lis-batch-report-page:last-child { break-after: auto; page-break-after: auto; }
  </style></head><body>${bodies.join('')}</body></html>`
}

const printQueryReports = async () => {
  const allRows = querySelectedRows.value.filter(row => row?.id)
  const rows = allRows.filter(row => [2, 3, 6].includes(Number(row.sampleStatus)))
  if (rows.length === 0) {
    ElMessage.warning('所选标本中没有可打印报告的记录')
    return
  }
  const skippedCount = allRows.length - rows.length
  if (skippedCount > 0) {
    ElMessage.warning(`已跳过 ${skippedCount} 条未复审或当前不能打印的记录`)
  }
  const reportWindow = window.open('', '_blank')
  if (!reportWindow) {
    ElMessage.warning('浏览器阻止了报告打印窗口，请允许弹出窗口后重试')
    return
  }
  queryReportLoading.value = true
  try {
    const { data } = await printOutpatientReports({
      brxxIds: rows.map(row => row.id),
      czydm: currentOperator.value.code,
      skipPrinted: false
    })
    const successfulReports = (data.results || []).filter(item => item.success && item.reportHtml)
    if (successfulReports.length === 0) {
      reportWindow?.close()
      ElMessage.error(data.message || '没有可打印的报告')
      return
    }
    reportWindow.document.open()
    reportWindow.document.write(buildCombinedReportHtml(successfulReports))
    reportWindow.document.close()
    reportWindow.focus()
    setTimeout(() => {
      try {
        reportWindow.print()
      } catch (error) {
        // Some built-in PDF viewers manage printing themselves.
      }
    }, 600)
    const failedCount = rows.length - successfulReports.length
    if (failedCount > 0) {
      ElMessage.warning(`报告打印完成 ${successfulReports.length} 份，失败 ${failedCount} 份`)
    } else {
      ElMessage.success(`报告打印完成，共 ${successfulReports.length} 份`)
    }
    await reloadQueryListAndDetail()
  } catch (error) {
    reportWindow?.close()
    ElMessage.error(error.response?.data?.message || '打印报告失败')
  } finally {
    queryReportLoading.value = false
  }
}

const resetSelectFilter = () => {
  Object.assign(selectFilter, {
    dateRange: todayRange(),
    deptCode: '',
    doctorCode: '',
    specimenType: '',
    patientKeyword: '',
    patientId: '',
    includeInvalid: false,
    sampleStatus: 0
  })
  loadSelectList()
}

const resetQueryFilter = () => {
  Object.assign(queryFilter, {
    dateRange: todayRange(),
    deptCode: '',
    doctorCode: '',
    collectorCode: '',
    specimenType: '',
    sampleStatus: '',
    patientKeyword: '',
    patientId: ''
  })
  loadQueryList()
}

const statusText = (status) => {
  return processStatusLabels[Number(status)] || '未知'
}

const statusTagType = (status) => {
  if (status === 0) return 'info'
  if (status === 1) return 'primary'
  if (status === 2) return 'warning'
  if (status === 3 || status === 5 || status === 6) return 'success'
  if (status === 4) return 'primary'
  if (status === 7) return 'info'
  return 'info'
}

const statusTransitionText = (oldStatus, newStatus) => {
  return `${statusText(oldStatus)} → ${statusText(newStatus)}`
}

const nowText = () => {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

onMounted(async () => {
  try {
    await loadOptions()
  } catch (error) {
    ElMessage.warning('门诊采样下拉选项加载失败')
  }
  await Promise.all([loadSelectList(), loadQueryList()])
  scanInputRef.value?.focus()
})
</script>

<style scoped>
.outpatient-page {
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

.operator-state {
  color: #66758a;
  font-size: 12px;
}

.operator-state strong {
  margin-left: 8px;
  color: #1f6fbf;
}

.sampling-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0 12px 10px;
}

.sampling-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 4px;
  background: #ffffff;
}

.sampling-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}

.sampling-tabs :deep(.el-tab-pane) {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-top: 8px;
}

.scan-layout {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(460px, 0.9fr) minmax(520px, 1.1fr);
  gap: 8px;
}

.scan-panel,
.recent-panel,
.detail-panel {
  min-height: 0;
  background: #ffffff;
  border: 1px solid #dbe4ee;
}

.scan-panel {
  padding: 18px;
}

.scan-title,
.panel-title {
  height: 38px;
  padding: 0 12px;
  display: flex;
  align-items: center;
  color: #3d4d61;
  font-size: 14px;
  font-weight: 600;
  background: #f5f8fb;
  border-bottom: 1px solid #dbe4ee;
}

.scan-panel .scan-title {
  height: auto;
  padding: 0 0 14px;
  justify-content: space-between;
  background: transparent;
  border-bottom: none;
}

.scan-options {
  margin: 12px 0 18px;
}

.completion-mode,
.action-bar .completion-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.completion-mode {
  margin: 0 18px 0 0;
}

.completion-mode > span,
.action-bar .completion-label {
  color: #66758a;
  font-size: 12px;
}

.action-bar .completion-label {
  margin-right: 6px;
}

.current-sample {
  border: 1px solid #dbe4ee;
}

.sample-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  border-bottom: 1px solid #dbe4ee;
}

.sample-summary > div {
  padding: 12px;
  border-right: 1px solid #dbe4ee;
}

.sample-summary > div:last-child {
  border-right: none;
}

.sample-summary span,
.sample-items > span {
  display: block;
  color: #7b8798;
  font-size: 12px;
}

.sample-summary strong {
  display: block;
  margin-top: 5px;
  color: #273548;
  font-size: 14px;
}

.sample-items {
  padding: 12px;
}

.sample-items p {
  margin: 6px 0 0;
  color: #354459;
  line-height: 22px;
}

.scan-actions {
  padding: 10px 12px;
  display: flex;
  gap: 8px;
  border-top: 1px solid #dbe4ee;
  background: #fafcfe;
}

.recent-panel {
  display: flex;
  flex-direction: column;
}

.recent-panel .el-table {
  flex: 1;
}

.filter-panel {
  flex: 0 0 auto;
  padding: 10px 12px;
  background: #ffffff;
  border: 1px solid #dbe4ee;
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
  color: #66758a;
  font-size: 12px;
  background: #f8fbfe;
  border: 1px solid #dbe4ee;
}

.action-bar :deep(.el-button + .el-button) {
  margin-left: 6px;
}

.action-bar > div {
  display: flex;
  align-items: center;
  gap: 6px;
}

.table-shell {
  flex: 1;
  min-height: 260px;
  background: #ffffff;
  border: 1px solid #dbe4ee;
  overflow: hidden;
}

.query-layout {
  flex: 1;
  min-height: 280px;
  display: grid;
  grid-template-columns: minmax(680px, 1fr) 380px;
  gap: 8px;
}

.query-table {
  min-width: 0;
  background: #ffffff;
  border: 1px solid #dbe4ee;
  overflow: hidden;
}

.detail-panel {
  display: flex;
  flex-direction: column;
}

.detail-meta {
  padding: 10px 12px;
  background: #ffffff;
  border-bottom: 1px solid #dbe4ee;
}

.detail-meta-main {
  padding-bottom: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px dashed #e3ebf3;
}

.detail-meta-main span,
.detail-meta-grid span {
  color: #7b8798;
  font-size: 12px;
}

.detail-meta-main strong {
  color: #1f6fbf;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  font-weight: 600;
  word-break: break-all;
}

.detail-meta-grid {
  padding-top: 8px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 12px;
}

.detail-meta-grid > div {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.detail-meta-grid strong {
  color: #273548;
  font-size: 12px;
  font-weight: 500;
  word-break: break-all;
}

.detail-meta-wide {
  grid-column: 1 / -1;
}

.detail-tabs {
  flex: 1;
  min-height: 0;
  padding: 0 8px;
}

.detail-tabs :deep(.el-tabs__content) {
  overflow: auto;
}

.detail-tabs :deep(.el-table__footer-wrapper td) {
  color: #273548;
  font-weight: 600;
  background: #f7fafc;
}

.process-view {
  padding: 4px 4px 12px;
}

.process-group + .process-group {
  margin-top: 16px;
}

.process-date {
  margin: 0 0 10px 20px;
  color: #1f6fbf;
  font-size: 13px;
  font-weight: 600;
}

.process-timeline {
  position: relative;
  padding-left: 20px;
}

.process-timeline::before {
  position: absolute;
  top: 4px;
  bottom: -4px;
  left: 5px;
  width: 1px;
  content: '';
  background: #dbe4ee;
}

.process-item {
  position: relative;
  min-height: 34px;
  display: grid;
  grid-template-columns: 70px minmax(80px, 1fr) auto;
  align-items: center;
  gap: 6px;
  color: #596a7d;
  font-size: 12px;
  border-bottom: 1px solid #eef3f8;
}

.process-dot {
  position: absolute;
  left: -19px;
  width: 9px;
  height: 9px;
  background: #ffffff;
  border: 2px solid #7fb1dd;
  border-radius: 50%;
}

.process-time {
  font-variant-numeric: tabular-nums;
}

.process-status {
  color: #31506f;
  font-weight: 600;
}

.process-operator {
  color: #728096;
  text-align: right;
}

.statistics-bar {
  flex: 0 0 auto;
  height: 38px;
  padding: 0 14px;
  display: flex;
  align-items: center;
  gap: 28px;
  color: #4d5c70;
  font-size: 13px;
  background: #ffffff;
  border: 1px solid #dbe4ee;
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

@media (max-width: 1450px) {
  .query-layout {
    grid-template-columns: minmax(580px, 1fr) 340px;
  }
}

@media (max-width: 1100px) {
  .scan-layout {
    grid-template-columns: 1fr;
  }

  .query-layout {
    grid-template-columns: 1fr;
  }

  .detail-panel {
    min-height: 340px;
  }
}
</style>
