<template>
  <div class="qc-chart-module">
    <div class="filter-bar lis-search-panel lis-search-row qcm-filter-bar">
      <div class="filter-group lis-search-field qcm-date-field">
        <label>时间</label>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          size="small"
          style="width: 250px"
          @change="refresh"
        />
      </div>
      <div class="filter-group lis-search-field">
        <label>组别</label>
        <el-select v-model="filterGroup" clearable filterable placeholder="全部组别" size="small" style="width: 150px" @change="applyFilters">
          <el-option v-for="group in groupOptions" :key="group" :label="group" :value="group" />
        </el-select>
      </div>
      <div class="filter-group lis-search-field">
        <label>仪器</label>
        <el-select v-model="filterInstrument" clearable filterable placeholder="全部仪器" size="small" style="width: 190px" @change="applyFilters">
          <el-option v-for="item in instruments" :key="item.sb_djid" :label="item.sbmc" :value="item.sb_djid" />
        </el-select>
      </div>
      <div class="filter-group lis-search-field">
        <label>质控批号</label>
        <el-select v-model="filterBatch" clearable filterable placeholder="全部批号" size="small" style="width: 150px" @change="refresh">
          <el-option v-for="item in bottleOptions" :key="item.bottle_id || item.qc_batch" :label="item.qc_batch" :value="item.qc_batch" />
        </el-select>
      </div>
      <div class="filter-group lis-search-field">
        <label>检索</label>
        <el-input v-model="keyword" clearable placeholder="质控品 / 项目" size="small" style="width: 170px" @keyup.enter="applyFilters" />
      </div>
      <div class="lis-search-actions">
        <el-button size="small" @click="resetFilters">重置</el-button>
        <el-button type="primary" size="small" @click="refresh">查询</el-button>
      </div>
    </div>

    <div class="qcm-layout">
      <aside class="qcm-sidebar">
        <section class="qcm-side-panel qcm-product-panel">
          <header class="qcm-panel-header">
            <span>质控品</span>
            <span class="qcm-count">{{ filteredProducts.length }}</span>
          </header>
          <div class="qcm-product-list">
            <button
              v-for="product in filteredProducts"
              :key="product.zkpid"
              type="button"
              class="qcm-product-item"
              :class="{ active: selectedProduct?.zkpid === product.zkpid }"
              @click="selectProduct(product)"
            >
              <span class="qcm-product-name">{{ product.zwmc || product.zkpmc || `质控品${product.zkpid}` }}</span>
              <span class="qcm-product-meta">{{ product.ph || '-' }} · {{ product.sp || '未设置组别' }}</span>
            </button>
            <div v-if="filteredProducts.length === 0" class="qcm-empty">暂无匹配质控品</div>
          </div>
        </section>

        <section class="qcm-side-panel qcm-item-panel">
          <header class="qcm-panel-header">
            <span>质控项目</span>
            <span class="qcm-count">{{ projectList.length }}</span>
          </header>
          <div class="qcm-project-list">
            <button
              v-for="project in projectList"
              :key="project.zkxmid"
              type="button"
              class="qcm-project-item"
              :class="{ active: selectedProject?.zkxmid === project.zkxmid }"
              @click="selectProject(project)"
            >
              <span class="qcm-project-name">{{ project.xmmc || project.xmzwmc || `项目${project.zkxmid}` }}</span>
              <span v-if="Number(project.dx_lx) === 1" class="qcm-project-meta">
                靶值 {{ project.bz || '-' }} / 范围 {{ project.zkdz || '-' }} ~ {{ project.zkgz || '-' }}
              </span>
              <span v-else class="qcm-project-meta">
                靶值 {{ project.bz || '-' }} / SD {{ project.bzc || '-' }} {{ project.xmdw || '' }}
              </span>
            </button>
            <div v-if="!selectedProduct" class="qcm-empty">请选择质控品</div>
            <div v-else-if="projectList.length === 0" class="qcm-empty">暂无质控项目</div>
          </div>
        </section>
      </aside>

      <main class="qcm-content">
        <section class="qcm-chart-panel">
          <header class="qcm-chart-header">
            <div class="qcm-selected-title">
              <strong>{{ selectedProject?.xmmc || '质控图' }}</strong>
              <span v-if="selectedProduct">{{ selectedProduct.zwmc }} · {{ selectedProduct.ph || '-' }}</span>
            </div>
            <div class="qcm-chart-actions">
              <div class="qcm-chart-tabs">
                <button :class="{ active: chartType === 'lj' }" @click="chartType = 'lj'">L-J 质控图</button>
                <button v-if="!isQualitativeProject" :class="{ active: chartType === 'zscore' }" @click="chartType = 'zscore'">Z 分数图</button>
                <button v-if="!isQualitativeProject" :class="{ active: chartType === 'bias' }" @click="chartType = 'bias'">偏差趋势</button>
                <button v-if="!isQualitativeProject" :class="{ active: chartType === 'youden' }" @click="chartType = 'youden'">YouDen 图</button>
                <button v-if="!isQualitativeProject" :class="{ active: chartType === 'cv' }" @click="chartType = 'cv'">CV 图</button>
                <button :class="{ active: chartType === 'list' }" @click="chartType = 'list'">质控列表</button>
              </div>
              <el-button type="primary" size="small" @click="openDialog()">新增质控数据</el-button>
              <el-button type="success" size="small" @click="openEvaluationDialog">新增评价</el-button>
            </div>
          </header>
          <div v-if="chartType !== 'list' && selectedProject" class="qcm-chart-wrap">
            <div v-show="chartRows.length > 0" ref="chartDom" class="qcm-chart-canvas"></div>
            <div v-if="chartRows.length === 0" class="qcm-empty qcm-chart-empty">当前条件下暂无质控数据</div>
          </div>
          <div v-else-if="chartType !== 'list'" class="qcm-empty qcm-chart-empty">请选择左侧质控项目</div>
          <div v-else class="qcm-list-wrap">
            <div class="qcm-list-summary">
              <span>质控数据 <strong>{{ tableRows.length }}</strong> 条</span>
              <div class="qcm-summary">
                <span>在控 <b class="success">{{ chartStats.valid }}</b></span>
                <span>失控 <b class="danger">{{ chartStats.invalid }}</b></span>
                <span>CV <b>{{ chartStats.cv }}%</b></span>
              </div>
            </div>
            <el-table :data="tableRows" border size="small" height="100%" style="width:100%">
              <el-table-column type="index" label="序号" width="55" />
              <el-table-column label="日期" width="105">
                <template #default="{ row }">{{ dateOnly(row.syrq || row.jssj) || '-' }}</template>
              </el-table-column>
              <el-table-column prop="instrument_name" label="仪器" min-width="125" show-overflow-tooltip>
                <template #default="{ row }">{{ row.instrument_name || '-' }}</template>
              </el-table-column>
              <el-table-column prop="qc_level" label="组别" width="85">
                <template #default="{ row }">{{ row.qc_level || '-' }}</template>
              </el-table-column>
              <el-table-column prop="qc_batch" label="质控批号" width="115">
                <template #default="{ row }">{{ row.qc_batch || '-' }}</template>
              </el-table-column>
              <el-table-column prop="xmmc" label="项目" min-width="140" show-overflow-tooltip />
              <el-table-column label="结果" width="85">
                <template #default="{ row }"><span class="qcm-result">{{ row.yhsj || row.yssj || '-' }}</span></template>
              </el-table-column>
              <el-table-column label="靶值" width="80"><template #default="{ row }">{{ row.target_bz || '-' }}</template></el-table-column>
              <el-table-column v-if="!isQualitativeProject" label="SD" width="70"><template #default="{ row }">{{ row.target_bzc || '-' }}</template></el-table-column>
              <el-table-column v-if="isQualitativeProject" label="在控范围" width="110"><template #default="{ row }">{{ row.zkdz || '-' }} ~ {{ row.zkgz || '-' }}</template></el-table-column>
              <el-table-column v-if="!isQualitativeProject" label="偏倚" width="80"><template #default="{ row }">{{ formatBias(row) }}</template></el-table-column>
              <el-table-column v-if="!isQualitativeProject" label="Z值" width="75"><template #default="{ row }">{{ formatZScore(row) }}</template></el-table-column>
              <el-table-column label="状态" width="80">
                <template #default="{ row }">
                  <el-tag :type="qcStatus(row).type" size="small">
                    {{ qcStatus(row).text }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="115" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="openDialog(row)">修改</el-button>
                  <el-button type="danger" link size="small" @click="removeRow(row)">删除</el-button>
                </template>
              </el-table-column>
              <template #empty><span>暂无质控数据</span></template>
            </el-table>
          </div>
        </section>
      </main>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingRow ? '修改质控数据' : '新增质控数据'" width="760px" top="8vh" destroy-on-close>
      <el-form :model="form" label-width="92px" size="small">
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="质控品" required>
              <el-select v-model="form.zkpid" filterable placeholder="请选择质控品" style="width:100%" @change="onFormProductChange">
                <el-option v-for="product in products" :key="product.zkpid" :label="productLabel(product)" :value="product.zkpid" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控项目" required>
              <el-select v-model="form.zkxmid" filterable placeholder="请选择质控项目" style="width:100%">
                <el-option v-for="project in formProjects" :key="project.zkxmid" :label="projectOptionLabel(project)" :value="project.zkxmid" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="检测日期" required>
              <el-date-picker v-model="form.resultDate" type="date" value-format="YYYY-MM-DD" placeholder="检测日期" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控批号">
              <el-input :value="formProduct?.ph || '-'" disabled />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="原始结果">
              <el-input v-model="form.yssj" placeholder="仪器原始结果" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="用户结果" required>
              <el-input v-model="form.yhsj" placeholder="参与判定的结果" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="是否有效">
              <el-switch v-model="form.sybz" active-text="有效" inactive-text="无效" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="仪器">
              <el-input :value="formInstrumentName" disabled />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveResult">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="evaluationDialogVisible" title="新增评价" width="680px" top="9vh" destroy-on-close>
      <el-form :model="evaluationForm" label-width="92px" size="small">
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="评价类型" required>
              <el-radio-group v-model="evaluationForm.pjlx">
                <el-radio-button label="质控评价" />
                <el-radio-button label="失控评价" />
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控品" required>
              <el-select v-model="evaluationForm.zkpid" filterable placeholder="请选择质控品" style="width:100%" @change="onEvaluationProductChange">
                <el-option v-for="product in products" :key="product.zkpid" :label="productLabel(product)" :value="product.zkpid" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="质控项目">
              <el-select v-model="evaluationForm.zkxmid" clearable filterable placeholder="请选择质控项目" style="width:100%">
                <el-option v-for="project in evaluationProjects" :key="project.zkxmid" :label="projectOptionLabel(project)" :value="project.zkxmid" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="参与人">
              <el-input v-model="evaluationForm.pjczy" placeholder="请输入参与人" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="评价目的">
          <el-input v-model="evaluationForm.pjmd" type="textarea" :rows="2" placeholder="请输入评价目的" />
        </el-form-item>
        <el-form-item label="评价结果">
          <el-input v-model="evaluationForm.pjjg" type="textarea" :rows="3" placeholder="请输入评价结果" />
        </el-form-item>
        <el-form-item label="技术依据">
          <el-input v-model="evaluationForm.pjjsyj" placeholder="请输入评价技术依据" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="evaluationDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="evaluationSaving" @click="saveEvaluation">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import {
  fetchQcProducts,
  fetchQcInstruments,
  fetchQcProjects,
  fetchQcAnalysis,
  fetchQcBottles,
  addDailyResult,
  updateDailyResult,
  deleteDailyResult,
  addEvaluation
} from '@/api/qc'

const props = defineProps({
  active: { type: Boolean, default: false }
})

const loading = ref(false)
const products = ref([])
const instruments = ref([])
const bottles = ref([])
const dataRows = ref([])
const projectList = ref([])
const selectedProduct = ref(null)
const selectedProject = ref(null)
const keyword = ref('')
const filterGroup = ref('')
const filterInstrument = ref(null)
const filterBatch = ref('')
const today = new Date()
const startDate = new Date(today.getFullYear(), today.getMonth(), today.getDate() - 29)
const dateRange = ref([formatDate(startDate), formatDate(today)])
const chartType = ref('lj')
const chartDom = ref(null)
let chartInstance = null
const isQualitativeProject = computed(() => Number(selectedProject.value?.dx_lx) === 1)

const qualitativeRank = (value) => {
  const normalized = String(value ?? '').trim().replace(/＋/g, '+').replace(/－|﹣/g, '-').toLowerCase()
  if (['-', '阴性', 'negative', 'neg'].includes(normalized)) return -100
  if (['+/-', '±', '弱阳性'].includes(normalized)) return -50
  if (['阳性', 'positive', 'pos'].includes(normalized)) return 1
  const match = normalized.match(/^(\\d+)\\s*\\+$/)
  return match ? Number(match[1]) : 1000
}

const buildQualitativeScale = (rows = []) => {
  const values = []
  const append = (value) => {
    String(value ?? '').split(/[|,，;；\\r\\n]+/).forEach(item => {
      const normalized = item.trim().replace(/＋/g, '+').replace(/－|﹣/g, '-')
      if (normalized && !values.includes(normalized)) values.push(normalized)
    })
  }
  append(selectedProject.value?.dx_fanwei)
  rows.forEach(row => {
    append(row.zkdz)
    append(row.target_bz)
    append(row.zkgz)
    append(row.yhsj || row.yssj)
  })
  return values.sort((a, b) => {
    const rankDiff = qualitativeRank(a) - qualitativeRank(b)
    return rankDiff || a.localeCompare(b, 'zh-CN')
  })
}

const dialogVisible = ref(false)
const saving = ref(false)
const editingRow = ref(null)
const formProjects = ref([])
const form = reactive({
  zkpid: null,
  zkxmid: null,
  resultDate: formatDate(new Date()),
  yssj: '',
  yhsj: '',
  sybz: true
})

const evaluationDialogVisible = ref(false)
const evaluationSaving = ref(false)
const evaluationProjects = ref([])
const evaluationForm = reactive({
  zkpid: null,
  pjlx: '质控评价',
  zkxmid: null,
  pjmd: '',
  pjjg: '',
  pjjsyj: '',
  pjczy: ''
})

function formatDate(value) {
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

const dateOnly = (value) => value ? String(value).replace('T', ' ').substring(0, 10) : ''
const productLabel = (product) => `${product.zwmc || product.zkpmc || `质控品${product.zkpid}`}${product.ph ? ` (${product.ph})` : ''}`
const projectOptionLabel = (project) => `${project.xmmc || project.xmzwmc || `项目${project.zkxmid}`}${project.xmdw ? ` (${project.xmdw})` : ''}`

const groupOptions = computed(() => {
  const values = new Set()
  products.value.forEach(product => {
    if (product.sp) values.add(product.sp)
  })
  dataRows.value.forEach(row => {
    if (row.qc_level) values.add(row.qc_level)
  })
  return Array.from(values)
})

const bottleOptions = computed(() => {
  const values = new Map()
  bottles.value.forEach(bottle => {
    if (bottle.qc_batch) values.set(bottle.qc_batch, bottle)
  })
  dataRows.value.forEach(row => {
    if (row.qc_batch && !values.has(row.qc_batch)) values.set(row.qc_batch, row)
  })
  return Array.from(values.values())
})

const filteredProducts = computed(() => {
  const search = keyword.value.trim().toLowerCase()
  return products.value.filter(product => {
    if (filterInstrument.value && Number(product.sb_djid) !== Number(filterInstrument.value)) return false
    if (filterGroup.value && product.sp !== filterGroup.value) return false
    if (!search) return true
    const label = `${product.zwmc || ''}${product.zkpmc || ''}${product.ph || ''}`.toLowerCase()
    return label.includes(search)
  })
})

const chartRows = computed(() => {
  let rows = dataRows.value.slice()
  if (selectedProduct.value) {
    rows = rows.filter(row => Number(row.zkpid) === Number(selectedProduct.value.zkpid))
  }
  if (selectedProject.value) {
    rows = rows.filter(row => Number(row.zkxmid) === Number(selectedProject.value.zkxmid))
  }
  if (filterGroup.value) {
    rows = rows.filter(row => row.qc_level === filterGroup.value)
  }
  if (filterInstrument.value) {
    rows = rows.filter(row => Number(row.sb_djid) === Number(filterInstrument.value))
  }
  if (filterBatch.value) {
    rows = rows.filter(row => row.qc_batch === filterBatch.value)
  }
  return rows.sort((a, b) => {
    const left = String(a.syrq || a.jssj || '')
    const right = String(b.syrq || b.jssj || '')
    return left.localeCompare(right)
  })
})

const tableRows = computed(() => chartRows.value.slice().reverse())

const numericRows = computed(() => chartRows.value.filter(row => Number.isFinite(Number(row.yhsj || row.yssj))))

const chartStats = computed(() => {
  const rows = numericRows.value
  const valid = rows.filter(row => !row.skbz && row.sybz).length
  const invalid = rows.filter(row => row.skbz).length
  const values = rows.map(row => Number(row.yhsj || row.yssj))
  const mean = values.length ? values.reduce((sum, value) => sum + value, 0) / values.length : 0
  const variance = values.length > 1 ? values.reduce((sum, value) => sum + Math.pow(value - mean, 2), 0) / (values.length - 1) : 0
  const sd = Math.sqrt(variance)
  const cv = mean ? (sd / Math.abs(mean) * 100).toFixed(1) : '0.0'
  return { valid, invalid, cv }
})

const formProduct = computed(() => products.value.find(product => Number(product.zkpid) === Number(form.zkpid)) || null)
const formInstrumentName = computed(() => {
  const product = formProduct.value
  if (!product) return '-'
  const instrument = instruments.value.find(item => Number(item.sb_djid) === Number(product.sb_djid))
  return instrument?.sbmc || '-'
})

const loadBaseData = async () => {
  loading.value = true
  try {
    const [productRes, instrumentRes] = await Promise.all([
      fetchQcProducts(),
      fetchQcInstruments()
    ])
    products.value = productRes.data || []
    instruments.value = instrumentRes.data || []
    if (!selectedProduct.value && products.value.length) {
      await selectProduct(products.value[0])
    }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '加载质控图基础数据失败')
  } finally {
    loading.value = false
  }
}

const selectProduct = async (product) => {
  selectedProduct.value = product
  selectedProject.value = null
  await Promise.all([loadProjects(product.zkpid), loadBottles(product.zkpid), loadData()])
}

const selectProject = (project) => {
  selectedProject.value = project
  nextTick(renderChart)
}

const loadProjects = async (zkpid) => {
  try {
    const res = await fetchQcProjects(zkpid)
    projectList.value = res.data || []
    if (projectList.value.length) {
      selectedProject.value = projectList.value[0]
    }
  } catch (e) {
    projectList.value = []
    selectedProject.value = null
  }
}

const loadBottles = async (zkpid) => {
  try {
    const res = await fetchQcBottles({ zkpid })
    bottles.value = res.data || []
  } catch (e) {
    bottles.value = []
  }
}

const loadData = async () => {
  if (!selectedProduct.value) return
  loading.value = true
  try {
    const params = { zkpid: selectedProduct.value.zkpid }
    if (dateRange.value?.[0]) params.begDate = dateRange.value[0]
    if (dateRange.value?.[1]) params.endDate = dateRange.value[1]
    if (!params.begDate && !params.endDate) params.days = 90
    const res = await fetchQcAnalysis(params)
    dataRows.value = res.data?.data || []
    await nextTick()
    renderChart()
  } catch (e) {
    dataRows.value = []
    ElMessage.error(e.response?.data?.message || '加载质控图数据失败')
  } finally {
    loading.value = false
  }
}

const applyFilters = async () => {
  if (selectedProduct.value && !filteredProducts.value.some(product => Number(product.zkpid) === Number(selectedProduct.value.zkpid))) {
    if (filteredProducts.value.length) {
      await selectProduct(filteredProducts.value[0])
      return
    }
  }
  await loadData()
  nextTick(renderChart)
}

const resetFilters = async () => {
  const end = new Date()
  const start = new Date(end.getFullYear(), end.getMonth(), end.getDate() - 29)
  dateRange.value = [formatDate(start), formatDate(end)]
  filterGroup.value = ''
  filterInstrument.value = null
  filterBatch.value = ''
  keyword.value = ''
  await applyFilters()
}

const refresh = async () => {
  await loadData()
  nextTick(renderChart)
}

const formatBias = (row) => {
  const result = Number(row.yhsj || row.yssj)
  const target = Number(row.target_bz)
  if (!Number.isFinite(result) || !Number.isFinite(target)) return '-'
  return (result - target).toFixed(2)
}

const formatZScore = (row) => {
  const result = Number(row.yhsj || row.yssj)
  const target = Number(row.target_bz)
  const sd = Number(row.target_bzc)
  if (!Number.isFinite(result) || !Number.isFinite(target) || !Number.isFinite(sd) || sd === 0) return '-'
  return ((result - target) / sd).toFixed(2)
}

const isOutOfControl = (row) => {
  if (!row) return false
  if (row.status) return row.status === '失控'
  if (row.sybz === false) return false
  return Boolean(row.isOutOfControl ?? row.skbz)
}

const qcStatus = (row) => {
  if (!row) return { text: '-', type: 'info' }
  const text = row.status || (row.sybz === false ? '无效' : (isOutOfControl(row) ? '失控' : '在控'))
  const type = text === '失控' ? 'danger' : (text === '在控' ? 'success' : 'info')
  return { text, type }
}

const renderChart = () => {
  if (!props.active || !chartDom.value || chartType.value === 'list') return
  const rows = chartRows.value
  if (!rows.length) {
    chartInstance?.clear()
    return
  }
  if (!chartInstance || chartInstance.getDom() !== chartDom.value) {
    chartInstance?.dispose()
    chartInstance = echarts.init(chartDom.value)
  }
  let labels = rows.map(row => dateOnly(row.syrq || row.jssj))
  const project = selectedProject.value || {}
  const latest = rows[rows.length - 1] || {}
  const target = Number(latest.target_bz ?? project.bz)
  const sd = Number(latest.target_bzc ?? project.bzc)
  let series = []
  let yAxis = { type: 'value', scale: true, name: project.xmdw || '' }
  let tooltip = {
    trigger: 'axis',
    formatter: params => {
      const row = rows[params[0]?.dataIndex]
      if (!row) return ''
      const lines = [
        `${dateOnly(row.syrq || row.jssj)}`,
        `项目: ${row.xmmc || project.xmmc || '-'}`,
        `结果: ${row.yhsj || row.yssj || '-'}`,
        `靶值: ${row.target_bz || '-'}`
      ]
      if (isQualitativeProject.value) {
        lines.push(`在控范围: ${row.zkdz || '-'} ~ ${row.zkgz || '-'}`)
      } else {
        lines.push(`SD: ${row.target_bzc || '-'}`, `Z值: ${formatZScore(row)}`)
      }
      lines.push(`状态: ${qcStatus(row).text}`)
      return lines.join('<br/>')
    }
  }

  if (isQualitativeProject.value) {
    const scale = buildQualitativeScale(rows)
    const indexOf = value => scale.indexOf(String(value ?? '').trim().replace(/＋/g, '+').replace(/－|﹣/g, '-'))
    yAxis = {
      type: 'category',
      data: scale,
      name: '定性结果',
      axisLabel: { fontSize: 11 }
    }
    const markLines = []
    if (project.zkdz) markLines.push({ yAxis: project.zkdz, name: '在控低值', lineStyle: { color: '#e6a23c', type: 'dashed' } })
    if (project.bz) markLines.push({ yAxis: project.bz, name: '靶值', lineStyle: { color: '#303133' } })
    if (project.zkgz) markLines.push({ yAxis: project.zkgz, name: '在控高值', lineStyle: { color: '#e6a23c', type: 'dashed' } })
    series = [{
      name: '检测结果',
      type: 'line',
      connectNulls: false,
      symbolSize: 8,
      data: rows.map((row, index) => ({
        value: indexOf(row.yhsj || row.yssj),
        itemStyle: {
          color: isOutOfControl(row) ? '#f56c6c' : (row.sybz === false ? '#c0c4cc' : '#409eff')
        }
      })),
      markLine: markLines.length ? { silent: true, symbol: 'none', data: markLines } : undefined
    }]
  } else if (chartType.value === 'youden') {
    const grouped = new Map()
    rows.forEach(row => {
      const key = dateOnly(row.syrq || row.jssj) || `row-${row.id}`
      if (!grouped.has(key)) grouped.set(key, [])
      grouped.get(key).push(row)
    })
    const levels = Array.from(new Set(rows.map(row => String(row.qc_level || '').trim()).filter(Boolean))).sort()
    const pairs = []
    if (levels.length >= 2) {
      const xLevel = levels[0]
      const yLevel = levels[1]
      grouped.forEach((groupRows, date) => {
        const xRow = groupRows.find(row => String(row.qc_level || '').trim() === xLevel)
        const yRow = groupRows.find(row => String(row.qc_level || '').trim() === yLevel)
        if (!xRow || !yRow) return
        const xValue = Number(xRow.yhsj || xRow.yssj)
        const yValue = Number(yRow.yhsj || yRow.yssj)
        if (!Number.isFinite(xValue) || !Number.isFinite(yValue)) return
        pairs.push({
          date,
          xValue,
          yValue,
          out: isOutOfControl(xRow) || isOutOfControl(yRow)
        })
      })
    }

    if (!pairs.length) {
      chartInstance.setOption({
        graphic: [{
          type: 'text',
          left: 'center',
          top: 'middle',
          style: {
            text: levels.length < 2
              ? 'YouDen 图需要同一项目两个不同组别的配对数据'
              : '当前条件下没有可配对的两个组别数据',
            fill: '#909399',
            fontSize: 13
          }
        }],
        xAxis: { show: false },
        yAxis: { show: false },
        series: []
      }, true)
      return
    }

    const xValues = pairs.map(item => item.xValue)
    const yValues = pairs.map(item => item.yValue)
    const minValue = Math.min(...xValues, ...yValues)
    const maxValue = Math.max(...xValues, ...yValues)
    const padding = Math.max((maxValue - minValue) * 0.12, Math.abs(maxValue || 1) * 0.03, 0.1)
    const axisMin = minValue - padding
    const axisMax = maxValue + padding
    const avgX = xValues.reduce((sum, value) => sum + value, 0) / xValues.length
    const avgY = yValues.reduce((sum, value) => sum + value, 0) / yValues.length
    const unit = project.xmdw ? ` (${project.xmdw})` : ''

    chartInstance.setOption({
      tooltip: {
        trigger: 'item',
        formatter: params => {
          const item = params.data?.meta
          if (!item) return ''
          return [
            item.date,
            `${levels[0]}: ${item.xValue}`,
            `${levels[1]}: ${item.yValue}`,
            `状态: ${item.out ? '失控' : '在控'}`
          ].join('<br/>')
        }
      },
      grid: { left: 64, right: 32, top: 48, bottom: 48 },
      xAxis: {
        type: 'value',
        min: axisMin,
        max: axisMax,
        name: `${levels[0]}${unit}`,
        nameLocation: 'middle',
        nameGap: 32,
        scale: true,
        splitLine: { lineStyle: { color: '#f0f2f5' } }
      },
      yAxis: {
        type: 'value',
        min: axisMin,
        max: axisMax,
        name: `${levels[1]}${unit}`,
        nameLocation: 'middle',
        nameGap: 48,
        scale: true,
        splitLine: { lineStyle: { color: '#f0f2f5' } }
      },
      series: [
        {
          name: 'YouDen 数据',
          type: 'scatter',
          symbolSize: 11,
          data: pairs.map(item => ({
            value: [item.xValue, item.yValue],
            meta: item,
            itemStyle: { color: item.out ? '#f56c6c' : '#409eff' }
          })),
          markLine: {
            silent: true,
            symbol: 'none',
            data: [
              { xAxis: avgX, name: `${levels[0]}均值`, lineStyle: { color: '#909399', type: 'dashed' } },
              { yAxis: avgY, name: `${levels[1]}均值`, lineStyle: { color: '#909399', type: 'dashed' } }
            ]
          }
        },
        {
          name: '参考线',
          type: 'line',
          silent: true,
          symbol: 'none',
          data: [[axisMin, axisMin], [axisMax, axisMax]],
          lineStyle: { color: '#c0c4cc', type: 'dashed' }
        }
      ]
    }, true)
    return
  }

  if (chartType.value === 'cv') {
    const grouped = new Map()
    rows.forEach(row => {
      const value = Number(row.yhsj || row.yssj)
      if (!Number.isFinite(value)) return
      const key = dateOnly(row.syrq || row.jssj) || `row-${row.id}`
      if (!grouped.has(key)) grouped.set(key, { date: key, values: [], out: false })
      const item = grouped.get(key)
      item.values.push(value)
        item.out = item.out || isOutOfControl(row)
    })
    const cvRows = Array.from(grouped.values()).map(item => {
      const mean = item.values.reduce((sum, value) => sum + value, 0) / item.values.length
      const variance = item.values.length > 1
        ? item.values.reduce((sum, value) => sum + Math.pow(value - mean, 2), 0) / (item.values.length - 1)
        : 0
      const standardDeviation = Math.sqrt(variance)
      return {
        ...item,
        mean,
        standardDeviation,
        cv: mean ? standardDeviation / Math.abs(mean) * 100 : 0
      }
    })
    labels = cvRows.map(item => item.date)
    const averageCv = cvRows.length
      ? cvRows.reduce((sum, item) => sum + item.cv, 0) / cvRows.length
      : 0
    series = [{
      name: 'CV',
      type: 'line',
      connectNulls: false,
      symbolSize: 7,
      data: cvRows.map(item => ({
        value: Number(item.cv.toFixed(2)),
        itemStyle: { color: item.out ? '#f56c6c' : '#409eff' }
      })),
      areaStyle: { opacity: 0.08 },
      markLine: {
        silent: true,
        symbol: 'none',
        data: [{
          yAxis: Number(averageCv.toFixed(2)),
          name: '平均CV',
          lineStyle: { color: '#e6a23c', type: 'dashed' }
        }]
      }
    }]
    yAxis = { type: 'value', min: 0, name: 'CV (%)', axisLabel: { formatter: '{value}%' } }
    tooltip = {
      trigger: 'axis',
      formatter: params => {
        const item = cvRows[params[0]?.dataIndex]
        if (!item) return ''
        return [
          item.date,
          `CV: ${item.cv.toFixed(2)}%`,
          `均值: ${item.mean.toFixed(2)}`,
          `SD: ${item.standardDeviation.toFixed(2)}`,
          `数据量: ${item.values.length}`,
          `状态: ${item.out ? '失控' : '在控'}`
        ].join('<br/>')
      }
    }
  } else if (chartType.value === 'zscore') {
    const values = rows.map(row => {
      const result = Number(row.yhsj || row.yssj)
      const rowTarget = Number(row.target_bz ?? project.bz)
      const rowSd = Number(row.target_bzc ?? project.bzc)
      return Number.isFinite(result) && Number.isFinite(rowTarget) && Number.isFinite(rowSd) && rowSd !== 0
        ? Number(((result - rowTarget) / rowSd).toFixed(3))
        : null
    })
    series = [{
      name: 'Z分数',
      type: 'line',
      connectNulls: false,
      symbolSize: 7,
      data: values.map((value, index) => ({
        value,
        itemStyle: {
          color: isOutOfControl(rows[index]) ? '#f56c6c' : (rows[index].sybz === false ? '#c0c4cc' : '#409eff')
        }
      })),
      markLine: {
        silent: true,
        symbol: 'none',
        label: { formatter: '{b}' },
        data: [
          { yAxis: 0, name: '均值', lineStyle: { color: '#303133' } },
          { yAxis: 2, name: '+2SD', lineStyle: { color: '#e6a23c', type: 'dashed' } },
          { yAxis: -2, name: '-2SD', lineStyle: { color: '#e6a23c', type: 'dashed' } },
          { yAxis: 3, name: '+3SD', lineStyle: { color: '#f56c6c', type: 'dashed' } },
          { yAxis: -3, name: '-3SD', lineStyle: { color: '#f56c6c', type: 'dashed' } }
        ]
      }
    }]
    yAxis = { type: 'value', min: -4, max: 4, name: 'Z' }
  } else if (chartType.value === 'bias') {
    const values = rows.map(row => {
      const result = Number(row.yhsj || row.yssj)
      const rowTarget = Number(row.target_bz ?? project.bz)
      return Number.isFinite(result) && Number.isFinite(rowTarget) ? Number((result - rowTarget).toFixed(3)) : null
    })
    series = [{
      name: '偏倚',
      type: 'line',
      connectNulls: false,
      symbolSize: 7,
      data: values.map((value, index) => ({
        value,
        itemStyle: {
          color: isOutOfControl(rows[index]) ? '#f56c6c' : (rows[index].sybz === false ? '#c0c4cc' : '#409eff')
        }
      })),
      areaStyle: { opacity: 0.08 },
      markLine: { silent: true, symbol: 'none', data: [{ yAxis: 0, name: '靶值' }] }
    }]
    yAxis = { type: 'value', scale: true, name: project.xmdw || '' }
  } else {
    const resultValues = rows.map(row => {
      const value = Number(row.yhsj || row.yssj)
      return Number.isFinite(value) ? value : null
    })
    const validTarget = Number.isFinite(target)
    const validSd = Number.isFinite(sd) && sd > 0
    series = [{
      name: '检测结果',
      type: 'line',
      connectNulls: false,
      symbolSize: 7,
      data: resultValues.map((value, index) => ({
        value,
        itemStyle: {
          color: isOutOfControl(rows[index]) ? '#f56c6c' : (rows[index].sybz === false ? '#c0c4cc' : '#409eff')
        }
      })),
      markLine: validTarget ? {
        silent: true,
        symbol: 'none',
        data: validSd ? [
          { yAxis: target, name: '靶值', lineStyle: { color: '#303133' } },
          { yAxis: target + sd, name: '+1SD', lineStyle: { color: '#909399', type: 'dashed' } },
          { yAxis: target - sd, name: '-1SD', lineStyle: { color: '#909399', type: 'dashed' } },
          { yAxis: target + 2 * sd, name: '+2SD', lineStyle: { color: '#e6a23c', type: 'dashed' } },
          { yAxis: target - 2 * sd, name: '-2SD', lineStyle: { color: '#e6a23c', type: 'dashed' } },
          { yAxis: target + 3 * sd, name: '+3SD', lineStyle: { color: '#f56c6c', type: 'dashed' } },
          { yAxis: target - 3 * sd, name: '-3SD', lineStyle: { color: '#f56c6c', type: 'dashed' } }
        ] : [{ yAxis: target, name: '靶值' }]
      } : undefined
    }]
  }

  chartInstance.setOption({
    tooltip,
    grid: { left: 58, right: 28, top: 42, bottom: labels.length > 24 ? 58 : 34 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: labels,
      axisLabel: { rotate: labels.length > 12 ? 35 : 0, fontSize: 10 }
    },
    yAxis,
    dataZoom: labels.length > 24 ? [
      { type: 'inside', start: 55, end: 100 },
      { type: 'slider', height: 16, bottom: 12, start: 55, end: 100 }
    ] : [],
    series
  }, true)
}

const openDialog = async (row = null) => {
  editingRow.value = row
  Object.assign(form, {
    zkpid: row?.zkpid || selectedProduct.value?.zkpid || null,
    zkxmid: row?.zkxmid || selectedProject.value?.zkxmid || null,
    resultDate: row ? dateOnly(row.syrq || row.jssj) : formatDate(new Date()),
    yssj: row?.yssj || '',
    yhsj: row?.yhsj || row?.yssj || '',
    sybz: row ? !!row.sybz : true
  })
  if (form.zkpid) await loadFormProjects(form.zkpid)
  dialogVisible.value = true
}

const loadFormProjects = async (zkpid) => {
  try {
    const res = await fetchQcProjects(zkpid)
    formProjects.value = res.data || []
  } catch (e) {
    formProjects.value = []
  }
}

const onFormProductChange = async () => {
  form.zkxmid = null
  await loadFormProjects(form.zkpid)
}

const saveResult = async () => {
  if (!form.zkpid || !form.zkxmid || !form.resultDate || !form.yhsj) {
    ElMessage.warning('请填写质控品、质控项目、检测日期和用户结果')
    return
  }
  saving.value = true
  try {
    const payload = { ...form }
    const res = editingRow.value
      ? await updateDailyResult(editingRow.value.id, payload)
      : await addDailyResult(payload)
    ElMessage.success(res.data?.message || '保存成功')
    dialogVisible.value = false
    await refresh()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '保存质控数据失败')
  } finally {
    saving.value = false
  }
}

const currentOperatorName = () => {
  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    return user.czyxm || user.czydm || user.username || 'admin'
  } catch (e) {
    return 'admin'
  }
}

const loadEvaluationProjects = async (zkpid) => {
  evaluationProjects.value = []
  if (!zkpid) return
  try {
    const res = await fetchQcProjects(zkpid)
    evaluationProjects.value = res.data || []
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '加载质控项目失败')
  }
}

const openEvaluationDialog = async () => {
  Object.assign(evaluationForm, {
    zkpid: selectedProduct.value?.zkpid || null,
    pjlx: '质控评价',
    zkxmid: selectedProject.value?.zkxmid || null,
    pjmd: '',
    pjjg: '',
    pjjsyj: '',
    pjczy: currentOperatorName()
  })
  await loadEvaluationProjects(evaluationForm.zkpid)
  evaluationDialogVisible.value = true
}

const onEvaluationProductChange = async () => {
  evaluationForm.zkxmid = null
  await loadEvaluationProjects(evaluationForm.zkpid)
}

const saveEvaluation = async () => {
  if (!evaluationForm.zkpid || !evaluationForm.pjlx) {
    ElMessage.warning('请选择质控品和评价类型')
    return
  }
  evaluationSaving.value = true
  try {
    const res = await addEvaluation({ ...evaluationForm })
    if (res.data?.success === false) {
      ElMessage.error(res.data?.message || '保存评价失败')
      return
    }
    ElMessage.success(res.data?.message || '评价保存成功')
    evaluationDialogVisible.value = false
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '保存评价失败')
  } finally {
    evaluationSaving.value = false
  }
}

const removeRow = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除这条质控数据？', '删除质控数据', { type: 'warning' })
    const res = await deleteDailyResult(row.id)
    ElMessage.success(res.data?.message || '删除成功')
    await refresh()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.response?.data?.message || '删除失败')
  }
}

const resizeChart = () => chartInstance?.resize()

watch(chartType, () => nextTick(renderChart))
watch(chartRows, () => nextTick(renderChart), { deep: true })
watch(() => props.active, active => {
  if (active) nextTick(renderChart)
})

onMounted(async () => {
  window.addEventListener('resize', resizeChart)
  await loadBaseData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeChart)
  chartInstance?.dispose()
})
</script>

<style scoped>
.qc-chart-module {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 12px;
  box-sizing: border-box;
}

.qcm-filter-bar {
  margin-bottom: 0;
  flex-shrink: 0;
}

.qcm-layout {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 245px minmax(0, 1fr);
  gap: 12px;
}

.qcm-sidebar {
  min-height: 0;
  display: grid;
  grid-template-rows: minmax(0, 1fr) minmax(0, 1fr);
  gap: 12px;
}

.qcm-side-panel,
.qcm-chart-panel,
.qcm-data-panel {
  min-height: 0;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  overflow: hidden;
}

.qcm-side-panel {
  display: flex;
  flex-direction: column;
}

.qcm-panel-header,
.qcm-chart-header,
.qcm-data-header {
  flex-shrink: 0;
  min-height: 42px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 10px;
  border-bottom: 1px solid #ebeef5;
  box-sizing: border-box;
  color: #303133;
  font-size: 13px;
}

.qcm-count {
  color: #909399;
  font-size: 12px;
}

.qcm-product-list,
.qcm-project-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 6px;
}

.qcm-product-item,
.qcm-project-item {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 9px 10px;
  border: 1px solid transparent;
  border-radius: 5px;
  background: transparent;
  cursor: pointer;
  text-align: left;
  color: #606266;
}

.qcm-product-item:hover,
.qcm-project-item:hover {
  border-color: #c6e2ff;
  background: #f5f9ff;
}

.qcm-product-item.active,
.qcm-project-item.active {
  border-color: #409eff;
  background: #ecf5ff;
}

.qcm-product-name,
.qcm-project-name {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #303133;
  font-weight: 500;
}

.qcm-product-meta,
.qcm-project-meta {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #909399;
  font-size: 12px;
}

.qcm-content {
  min-width: 0;
  min-height: 0;
  display: flex;
}

.qcm-chart-panel,
.qcm-data-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.qcm-selected-title {
  min-width: 0;
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.qcm-selected-title strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.qcm-selected-title span {
  color: #909399;
  font-size: 12px;
}

.qcm-chart-actions,
.qcm-chart-tabs,
.qcm-summary {
  display: flex;
  align-items: center;
  gap: 8px;
}

.qcm-chart-actions {
  flex-wrap: wrap;
  justify-content: flex-end;
}

.qcm-chart-tabs button {
  height: 28px;
  padding: 0 12px;
  border: 1px solid #dcdfe6;
  background: #fff;
  color: #606266;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
}

.qcm-chart-tabs button.active {
  border-color: #409eff;
  background: #ecf5ff;
  color: #409eff;
}

.qcm-chart-wrap {
  position: relative;
  flex: 1;
  min-height: 0;
}

.qcm-chart-canvas {
  width: 100%;
  height: 100%;
  min-height: 280px;
}

.qcm-list-wrap {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px;
  box-sizing: border-box;
}

.qcm-list-summary {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  color: #606266;
  font-size: 13px;
}

.qcm-list-summary strong {
  color: #409eff;
}

.qcm-list-wrap .el-table {
  flex: 1;
  min-height: 0;
}

.qcm-data-header > div:first-child {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.qcm-data-header span {
  color: #909399;
  font-size: 12px;
}

.qcm-summary b {
  color: #409eff;
}

.qcm-summary .success {
  color: #67c23a;
}

.qcm-summary .danger {
  color: #f56c6c;
}

.qcm-result {
  color: #409eff;
  font-weight: 600;
}

.qcm-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 70px;
  color: #909399;
  font-size: 13px;
}

.qcm-chart-empty {
  height: 100%;
  min-height: 260px;
}

@media (max-width: 1180px) {
  .qcm-layout {
    grid-template-columns: 210px minmax(0, 1fr);
  }

  .qcm-chart-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
