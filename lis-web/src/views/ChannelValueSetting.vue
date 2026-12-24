<template>
  <div class="channel-page" v-loading="pageLoading">
    <div class="channel-toolbar">
      <div class="toolbar-title">
        <el-icon><Connection /></el-icon>
        <span>通道值设置</span>
        <el-tag v-if="selectedInstrument" size="small" type="info">
          {{ selectedInstrument.sbmc }}
        </el-tag>
      </div>
      <div class="toolbar-actions">
        <el-button :icon="Refresh" @click="reloadAll">刷新</el-button>
        <el-button
          type="primary"
          :icon="Check"
          :disabled="!selectedInstrument || !configuredItems.length"
          :loading="saving"
          @click="saveAll"
        >
          保存
        </el-button>
      </div>
    </div>

    <div class="channel-body">
      <section class="instrument-panel">
        <div class="panel-head">
          <strong>仪器</strong>
          <span>{{ filteredInstruments.length }} 台</span>
        </div>
        <div class="panel-search">
          <el-input
            v-model="instrumentKeyword"
            placeholder="搜索仪器名称/代码"
            clearable
            :prefix-icon="Search"
          />
        </div>
        <el-table
          :data="filteredInstruments"
          height="100%"
          border
          stripe
          size="small"
          highlight-current-row
          :current-row-key="selectedInstrument?.sb_djid"
          row-key="sb_djid"
          @current-change="selectInstrument"
        >
          <el-table-column prop="sbdm" label="仪器代码" width="88" show-overflow-tooltip />
          <el-table-column prop="sbmc" label="仪器名称" min-width="130" show-overflow-tooltip />
          <el-table-column prop="tybz" label="停用" width="54" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.tybz" size="small" type="info">是</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="configured-panel">
        <div class="panel-head">
          <div>
            <strong>已选项目</strong>
            <span class="muted">解析通道用于接收匹配，下单通道用于仪器开单</span>
          </div>
          <div class="panel-tools">
            <el-input
              v-model="configuredKeyword"
              placeholder="过滤已选项目"
              clearable
              size="small"
              :prefix-icon="Search"
              class="small-search"
            />
            <el-button
              size="small"
              type="danger"
              plain
              :icon="Delete"
              :disabled="!selectedRows.length"
              @click="removeSelected"
            >
              移除
            </el-button>
          </div>
        </div>
        <el-table
          ref="configuredTableRef"
          :data="filteredConfiguredItems"
          height="100%"
          border
          stripe
          size="small"
          empty-text="请先选择仪器并添加项目"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="34" />
          <el-table-column prop="xmdm" label="项目代码" width="76" fixed="left" show-overflow-tooltip />
          <el-table-column prop="xmzwmc" label="项目名称" min-width="140" show-overflow-tooltip />
          <el-table-column label="解析通道值" width="118">
            <template #default="{ row }">
              <el-input v-model.trim="row.jstdz" size="small" placeholder="仪器上传值" />
            </template>
          </el-table-column>
          <el-table-column label="下单通道" width="108">
            <template #default="{ row }">
              <el-input v-model.trim="row.xdtd" size="small" placeholder="下发给仪器" />
            </template>
          </el-table-column>
          <el-table-column label="仪器单位" width="90">
            <template #default="{ row }">
              <el-input v-model.trim="row.yqxmdw" size="small" placeholder="原单位" />
            </template>
          </el-table-column>
          <el-table-column label="检验方法" width="96">
            <template #default="{ row }">
              <el-input v-model.trim="row.xmjc" size="small" placeholder="方法代码" />
            </template>
          </el-table-column>
          <el-table-column label="计算系数" width="88" align="center">
            <template #default="{ row }">
              <el-input-number
                v-model="row.xs"
                :min="0"
                :precision="4"
                :controls="false"
                size="small"
                style="width: 100%"
              />
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="available-panel">
        <div class="panel-head">
          <strong>可选项目</strong>
          <span>{{ availableItems.length }} 项</span>
        </div>
        <div class="panel-search">
          <el-input
            v-model="itemKeyword"
            placeholder="搜索项目名称/代码/拼音"
            clearable
            :prefix-icon="Search"
            @keyup.enter="loadAvailableItems"
            @clear="loadAvailableItems"
          />
        </div>
        <el-table
          :data="availableItems"
          height="100%"
          border
          stripe
          size="small"
          highlight-current-row
          @row-dblclick="addItem"
        >
          <el-table-column prop="xmdm" label="代码" width="68" show-overflow-tooltip />
          <el-table-column prop="xmzwmc" label="项目名称" width="150" show-overflow-tooltip />
          <el-table-column prop="xmdw" label="单位" min-width="100" show-overflow-tooltip />
          <el-table-column label="操作" width="110" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" :icon="Plus" @click="addItem(row)">加入</el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Check,
  Connection,
  Delete,
  Plus,
  Refresh,
  Search
} from '@element-plus/icons-vue'
import axios from 'axios'
import {
  fetchInstrumentCoefficients,
  fetchInstrumentComboItems,
  fetchInstrumentOptions,
  saveChannelValues
} from '../api/instrumentItem'

const pageLoading = ref(false)
const saving = ref(false)
const instruments = ref([])
const configuredItems = ref([])
const availableItems = ref([])
const selectedInstrument = ref(null)
const selectedRows = ref([])
const configuredTableRef = ref(null)
const instrumentKeyword = ref('')
const configuredKeyword = ref('')
const itemKeyword = ref('')

const filteredInstruments = computed(() => {
  const keyword = instrumentKeyword.value.trim().toLowerCase()
  if (!keyword) return instruments.value
  return instruments.value.filter(item =>
    String(item.sbmc || '').toLowerCase().includes(keyword) ||
    String(item.sbdm || '').toLowerCase().includes(keyword) ||
    String(item.pym || '').toLowerCase().includes(keyword)
  )
})

const filteredConfiguredItems = computed(() => {
  const keyword = configuredKeyword.value.trim().toLowerCase()
  if (!keyword) return configuredItems.value
  return configuredItems.value.filter(item =>
    String(item.xmzwmc || '').toLowerCase().includes(keyword) ||
    String(item.xmdm || '').toLowerCase().includes(keyword) ||
    String(item.jstdz || '').toLowerCase().includes(keyword) ||
    String(item.xdtd || '').toLowerCase().includes(keyword)
  )
})

const normalizeConfiguredItem = item => ({
  xmid: item.xmid,
  xmdm: item.xmdm || '',
  xmzwmc: item.xmzwmc || '',
  jstdz: item.jstdz || item.xmdm || '',
  xdtd: item.xdtd || item.xmdm || '',
  yqxmdw: item.yqxmdw || item.xmdw || '',
  xmjc: item.xmjc || '',
  xs: item.xs == null ? 1 : Number(item.xs),
  xmdw: item.xmdw || ''
})

const loadInstruments = async () => {
  const { data } = await fetchInstrumentOptions()
  instruments.value = Array.isArray(data) ? data : []
  if (!selectedInstrument.value && instruments.value.length) {
    await selectInstrument(instruments.value[0])
  }
}

const selectInstrument = async (row, force = false) => {
  if (!row || (!force && selectedInstrument.value?.sb_djid === row.sb_djid)) return
  selectedInstrument.value = row
  configuredKeyword.value = ''
  selectedRows.value = []
  pageLoading.value = true
  try {
    const { data } = await fetchInstrumentCoefficients(row.sb_djid)
    configuredItems.value = (Array.isArray(data) ? data : []).map(normalizeConfiguredItem)
    await loadAvailableItems()
  } catch (e) {
    configuredItems.value = []
    ElMessage.error(e.response?.data?.message || e.message || '加载仪器项目失败')
  } finally {
    pageLoading.value = false
  }
}

const loadAvailableItems = async () => {
  if (!selectedInstrument.value) {
    availableItems.value = []
    return
  }
  const { data } = await fetchInstrumentComboItems({
    sbDjid: selectedInstrument.value.sb_djid,
    keyword: itemKeyword.value.trim() || undefined
  })
  const configuredIds = new Set(configuredItems.value.map(item => Number(item.xmid)))
  availableItems.value = (Array.isArray(data) ? data : [])
    .filter(item => !configuredIds.has(Number(item.xmid)))
    .slice(0, 500)
}

const addItem = async row => {
  if (!selectedInstrument.value || !row?.xmid) return
  const exists = configuredItems.value.some(item => Number(item.xmid) === Number(row.xmid))
  if (exists) {
    ElMessage.info('该项目已加入')
    return
  }
  try {
    const { data } = await axios.post('/api/instrument-item/add-item', {
      sbDjid: selectedInstrument.value.sb_djid,
      xmid: row.xmid
    })
    if (!data.success) {
      ElMessage.error(data.message || '加入失败')
      return
    }
    const item = normalizeConfiguredItem({
      ...row,
      jstdz: row.xmdm,
      xdtd: row.xmdm,
      xs: 1
    })
    configuredItems.value.push(item)
    availableItems.value = availableItems.value.filter(item => Number(item.xmid) !== Number(row.xmid))
    ElMessage.success('已加入，保存后生效')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '加入失败')
  }
}

const handleSelectionChange = rows => {
  selectedRows.value = rows
}

const removeSelected = async () => {
  if (!selectedInstrument.value || !selectedRows.value.length) return
  try {
    await ElMessageBox.confirm(`确定从当前仪器移除 ${selectedRows.value.length} 个项目？`, '移除项目', {
      type: 'warning'
    })
    for (const row of selectedRows.value) {
      const { data } = await axios.delete(`/api/instrument-item/${selectedInstrument.value.sb_djid}/${row.xmid}`)
      if (!data.success) throw new Error(data.message || '移除失败')
    }
    selectedRows.value = []
    await selectInstrument(selectedInstrument.value, true)
    ElMessage.success('移除成功')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '移除失败')
  }
}

const validateChannelValues = () => {
  const parsingChannels = new Map()
  for (const row of configuredItems.value) {
    const channel = String(row.jstdz || '').trim().toUpperCase()
    if (!channel) continue
    const key = `${channel}`
    if (parsingChannels.has(key)) {
      return `解析通道值「${row.jstdz}」重复：${parsingChannels.get(key)} / ${row.xmzwmc}`
    }
    parsingChannels.set(key, row.xmzwmc)
  }
  return ''
}

const saveAll = async () => {
  const error = validateChannelValues()
  if (error) {
    ElMessage.error(error)
    return
  }
  saving.value = true
  try {
    const payload = configuredItems.value.map(item => ({
      xmid: item.xmid,
      xmbm: item.xmdm || '',
      jstdz: item.jstdz || item.xmdm || '',
      xdtd: item.xdtd || item.xmdm || '',
      yqxmdw: item.yqxmdw || '',
      xmjc: item.xmjc || '',
      xs: item.xs == null ? 1 : item.xs
    }))
    const { data } = await saveChannelValues({
      sbDjid: selectedInstrument.value.sb_djid,
      items: payload
    })
    if (!data.success) {
      ElMessage.error(data.message || '保存失败')
      return
    }
    ElMessage.success('通道值已保存')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const reloadAll = async () => {
  await loadInstruments()
  if (selectedInstrument.value) {
    await selectInstrument(selectedInstrument.value, true)
  }
}

onMounted(async () => {
  pageLoading.value = true
  try {
    await loadInstruments()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '加载仪器失败')
  } finally {
    pageLoading.value = false
  }
})
</script>

<style scoped>
.channel-page {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  background: #f5f7fa;
  color: #303133;
}

.channel-toolbar {
  height: 52px;
  flex: 0 0 52px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 14px;
  background: #ffffff;
  border-bottom: 1px solid #dcdfe6;
}

.toolbar-title,
.toolbar-actions,
.panel-head,
.panel-tools {
  display: flex;
  align-items: center;
}

.toolbar-title {
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
}

.toolbar-actions {
  gap: 8px;
}

.channel-body {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(280px, 21fr) minmax(560px, 46fr) minmax(360px, 33fr);
  gap: 8px;
  padding: 8px;
}

.instrument-panel,
.configured-panel,
.available-panel {
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #ffffff;
  border: 1px solid #dcdfe6;
}

.panel-head {
  flex: 0 0 38px;
  justify-content: space-between;
  gap: 8px;
  padding: 0 10px;
  border-bottom: 1px solid #ebeef5;
  font-size: 13px;
}

.panel-head > div:first-child {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.panel-head .muted {
  color: #909399;
  font-size: 12px;
  font-weight: 400;
  white-space: nowrap;
}

.panel-head > span {
  color: #909399;
  font-size: 12px;
}

.panel-search {
  flex: 0 0 42px;
  padding: 6px 8px;
  border-bottom: 1px solid #ebeef5;
}

.instrument-panel .el-table,
.configured-panel .el-table,
.available-panel .el-table {
  flex: 1;
  min-height: 0;
}

.panel-tools {
  gap: 6px;
}

.small-search {
  width: 180px;
}

.configured-panel .el-input-number {
  width: 100%;
}

@media (max-width: 1180px) {
  .channel-body {
    grid-template-columns: minmax(220px, 21fr) minmax(500px, 46fr) minmax(320px, 33fr);
  }

  .small-search {
    width: 130px;
  }
}
</style>
