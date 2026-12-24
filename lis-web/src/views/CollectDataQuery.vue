<template>
  <div class="collect-query-page">
    <div class="query-panel">
      <div class="query-row">
        <div class="field instrument-field">
          <label>检验仪器</label>
          <el-select
            v-model="queryForm.groupId"
            class="group-select"
            placeholder="全部专业组"
            clearable
            @change="handleGroupChange"
          >
            <el-option
              v-for="group in groupOptions"
              :key="group.groupId"
              :label="group.groupName"
              :value="group.groupId"
            />
          </el-select>
          <el-select
            v-model="queryForm.instrumentId"
            class="instrument-select"
            placeholder="全部仪器"
            clearable
            filterable
          >
            <el-option
              v-for="instrument in filteredInstruments"
              :key="instrument.instrumentId"
              :label="instrument.instrumentName"
              :value="instrument.instrumentId"
            />
          </el-select>
        </div>

        <div class="field date-field">
          <label>采集日期</label>
          <el-date-picker
            v-model="queryForm.collectDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择采集日期"
          />
        </div>

        <div class="field sample-field">
          <label>标本编号</label>
          <el-input
            v-model="queryForm.sampleNo"
            placeholder="请输入标本号"
            clearable
            @keyup.enter="handleQuery"
          />
        </div>

        <div class="row-actions">
          <el-button type="primary" :loading="listLoading" @click="handleQuery">采集数据</el-button>
        </div>
      </div>

      <div class="query-row secondary-row">
        <div class="field channel-field">
          <label>通道值</label>
          <el-input
            v-model="queryForm.channelValue"
            placeholder="请输入通道值"
            clearable
            @keyup.enter="handleQuery"
          />
        </div>
        <div class="row-actions">
          <el-button @click="handleReset">重置</el-button>
          <el-button type="primary" :loading="listLoading" @click="handleQuery">查询</el-button>
        </div>
      </div>
    </div>

    <div class="table-panel">
      <el-table
        v-loading="listLoading"
        :data="tableData"
        border
        stripe
        height="100%"
        size="small"
        empty-text="暂无数据"
        highlight-current-row
        @row-dblclick="handleView"
      >
        <el-table-column prop="instrumentName" label="采集仪器" min-width="190" show-overflow-tooltip />
        <el-table-column prop="sampleNo" label="标本编号" width="120" />
        <el-table-column label="通道值" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="channel-cell">
              <span>{{ row.channelValue || '-' }}</span>
              <small v-if="row.channelName && row.channelName !== row.channelValue">{{ row.channelName }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="resultValue" label="结果值" min-width="130" show-overflow-tooltip />
        <el-table-column prop="collectorName" label="采集人" width="110" show-overflow-tooltip />
        <el-table-column label="采集时间" width="165">
          <template #default="{ row }">{{ formatDateTime(row.collectTime) }}</template>
        </el-table-column>
        <el-table-column label="修改人" width="100">
          <template #default>--</template>
        </el-table-column>
        <el-table-column label="修改时间" width="160">
          <template #default>--</template>
        </el-table-column>
        <el-table-column label="备注" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.patientName ? `患者：${row.patientName}` : (Number(row.qcFlag) === 1 ? '质控数据' : '--') }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="84" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleView(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <span class="total-text">共 {{ total }} 条</span>
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          @current-change="loadList"
          @size-change="handleSizeChange"
        />
      </div>
    </div>

    <el-dialog v-model="detailVisible" title="采集数据明细" width="960px" destroy-on-close>
      <div v-loading="detailLoading" class="detail-content">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="采集仪器">{{ detail.instrumentName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="标本编号">{{ detail.sampleNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="采集时间">{{ formatDateTime(detail.collectTime) || '-' }}</el-descriptions-item>
          <el-descriptions-item label="专业组">{{ detail.groupName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="患者姓名">{{ detail.patientName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="采集来源">{{ detail.collectorName || '-' }}</el-descriptions-item>
        </el-descriptions>

        <el-table :data="detail.channels || []" border stripe size="small" max-height="420">
          <el-table-column prop="channelValue" label="通道值" min-width="160" />
          <el-table-column prop="channelName" label="项目名称" min-width="180" />
          <el-table-column prop="resultValue" label="结果值" min-width="140" />
          <el-table-column prop="mgd" label="MGD" width="100" />
          <el-table-column prop="od" label="OD" width="100" />
          <el-table-column prop="cutOff" label="CutOff" width="110" />
        </el-table>

        <div v-if="detail.images?.length" class="image-section">
          <div class="image-section-title">仪器图像</div>
          <div class="image-grid">
            <a
              v-for="image in detail.images"
              :key="image.id"
              class="image-card"
              :href="collectorImageUrl(image.id)"
              target="_blank"
              rel="noopener"
            >
              <img :src="collectorImageUrl(image.id)" :alt="image.channelName || image.channelCode">
              <span>{{ image.channelName || image.channelCode }}</span>
            </a>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  fetchCollectDataDetail,
  fetchCollectDataList,
  fetchCollectDataOptions
} from '../api/collectData'

const today = () => {
  const now = new Date()
  const offset = now.getTimezoneOffset() * 60000
  return new Date(now.getTime() - offset).toISOString().slice(0, 10)
}

const queryForm = reactive({
  groupId: '',
  instrumentId: null,
  collectDate: today(),
  sampleNo: '',
  channelValue: ''
})

const groupOptions = ref([])
const instrumentOptions = ref([])
const tableData = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const listLoading = ref(false)
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref({ channels: [] })

const filteredInstruments = computed(() => {
  if (!queryForm.groupId) return instrumentOptions.value
  return instrumentOptions.value.filter(item => item.groupId === queryForm.groupId)
})

const handleGroupChange = () => {
  if (queryForm.instrumentId) {
    const selected = instrumentOptions.value.find(item => item.instrumentId === queryForm.instrumentId)
    if (selected && queryForm.groupId && selected.groupId !== queryForm.groupId) {
      queryForm.instrumentId = null
    }
  }
}

const loadOptions = async () => {
  try {
    const { data } = await fetchCollectDataOptions()
    groupOptions.value = data?.groups || []
    instrumentOptions.value = data?.instruments || []
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '加载采集选项失败')
  }
}

const loadList = async () => {
  listLoading.value = true
  try {
    const { data } = await fetchCollectDataList({
      instrumentId: queryForm.instrumentId || undefined,
      groupId: queryForm.groupId || undefined,
      collectDate: queryForm.collectDate || undefined,
      sampleNo: queryForm.sampleNo || undefined,
      channelValue: queryForm.channelValue || undefined,
      page: page.value,
      pageSize: pageSize.value
    })
    tableData.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    tableData.value = []
    total.value = 0
    ElMessage.error(e.response?.data?.message || e.message || '查询采集数据失败')
  } finally {
    listLoading.value = false
  }
}

const handleQuery = () => {
  page.value = 1
  loadList()
}

const handleReset = () => {
  queryForm.groupId = ''
  queryForm.instrumentId = null
  queryForm.collectDate = today()
  queryForm.sampleNo = ''
  queryForm.channelValue = ''
  page.value = 1
  loadList()
}

const handleSizeChange = () => {
  page.value = 1
  loadList()
}

const handleView = async (row) => {
  if (!row?.detailId) return
  detailVisible.value = true
  detailLoading.value = true
  detail.value = { channels: [] }
  try {
    const { data } = await fetchCollectDataDetail(row.detailId)
    detail.value = data || { channels: [] }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '加载采集明细失败')
  } finally {
    detailLoading.value = false
  }
}

const formatDateTime = (value) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const pad = number => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

const collectorImageUrl = imageId => `/api/collector/images/${imageId}`

onMounted(async () => {
  await loadOptions()
  await loadList()
})
</script>

<style scoped>
.collect-query-page {
  display: flex;
  flex-direction: column;
  gap: 8px;
  height: 100%;
  min-height: 0;
  padding: 8px;
  box-sizing: border-box;
  background: #eaf3fb;
}

.query-panel,
.table-panel {
  background: #fff;
  border: 1px solid #b9d4ea;
}

.query-panel {
  flex: none;
  padding: 10px 12px 8px;
}

.query-row {
  display: flex;
  align-items: center;
  gap: 18px;
  min-height: 34px;
}

.secondary-row {
  margin-top: 7px;
}

.field {
  display: flex;
  align-items: center;
  gap: 7px;
}

.field label {
  flex: none;
  color: #1f4e79;
  font-size: 13px;
  white-space: nowrap;
}

.instrument-field {
  flex: 1 1 560px;
}

.group-select {
  width: 150px;
}

.instrument-select {
  flex: 1;
  min-width: 260px;
  max-width: 520px;
}

.date-field {
  flex: none;
}

.date-field :deep(.el-date-editor) {
  width: 172px;
}

.sample-field {
  flex: 1 1 300px;
}

.sample-field :deep(.el-input) {
  width: 100%;
  max-width: 420px;
}

.channel-field {
  flex: 1;
  max-width: 620px;
}

.channel-field :deep(.el-input) {
  width: 100%;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  flex: none;
}

.table-panel {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  padding-top: 4px;
}

.table-panel :deep(.el-table) {
  flex: 1;
  min-height: 0;
}

.channel-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.channel-cell small {
  margin-top: 2px;
  color: #7b8794;
}

.pagination-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 42px;
  padding: 4px 8px;
  border-top: 1px solid #d8e6f2;
  background: #f7fbff;
}

.total-text {
  color: #315d84;
  font-size: 13px;
}

.detail-content {
  min-height: 240px;
}

.detail-content :deep(.el-descriptions) {
  margin-bottom: 12px;
}

.image-section {
  margin-top: 14px;
}

.image-section-title {
  margin-bottom: 8px;
  color: #1f4e79;
  font-size: 13px;
  font-weight: 600;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 10px;
}

.image-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 8px;
  border: 1px solid #d8e6f2;
  background: #f7fbff;
  color: #315d84;
  text-decoration: none;
}

.image-card img {
  width: 100%;
  height: 120px;
  object-fit: contain;
  background: #fff;
}

.image-card span {
  overflow: hidden;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 1180px) {
  .query-row {
    flex-wrap: wrap;
  }

  .instrument-field,
  .sample-field,
  .channel-field {
    flex-basis: 100%;
    max-width: none;
  }

  .instrument-select {
    max-width: none;
  }
}
</style>
