<template>
  <el-dialog
    :model-value="modelValue"
    title="添加项目"
    width="980px"
    append-to-body
    :close-on-click-modal="false"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div class="instrument-title">
      所属患者：{{ patientName || '未选择患者' }}
      <span class="title-separator">|</span>
      所属仪器：{{ instrumentName || '未选择仪器' }}
    </div>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="组合项目" name="combo">
        <div class="project-columns">
          <section class="project-panel">
            <div class="panel-header">
              <span>已有组合项目</span>
              <el-button
                size="small"
                type="danger"
                :disabled="selectedExistingCombos.length === 0"
                @click="removeCombos"
              >
                移除
              </el-button>
            </div>
            <el-input
              v-model="existingComboKeyword"
              size="small"
              clearable
              placeholder="按组合名称或拼音码搜索"
              class="search-input"
            />
            <el-table
              :data="filteredExistingCombos"
              height="380"
              border
              size="small"
              row-key="zhid"
              @selection-change="selectedExistingCombos = $event"
            >
              <el-table-column type="selection" width="45" />
              <el-table-column prop="zhmc" label="组合名称" min-width="180" />
              <el-table-column prop="pym" label="拼音码" width="120" />
            </el-table>
          </section>

          <section class="project-panel">
            <div class="panel-header">
              <span>未添加组合项目</span>
              <el-button
                size="small"
                type="primary"
                :disabled="selectedUnassignedCombos.length === 0"
                @click="addCombos"
              >
                添加
              </el-button>
            </div>
            <el-input
              v-model="unassignedComboKeyword"
              size="small"
              clearable
              placeholder="按组合名称或拼音码搜索"
              class="search-input"
            />
            <el-table
              :data="filteredUnassignedCombos"
              height="380"
              border
              size="small"
              row-key="zhid"
              @selection-change="selectedUnassignedCombos = $event"
            >
              <el-table-column type="selection" width="45" />
              <el-table-column prop="zhmc" label="组合名称" min-width="180" />
              <el-table-column prop="pym" label="拼音码" width="120" />
            </el-table>
          </section>
        </div>
      </el-tab-pane>

      <el-tab-pane label="检验项目" name="item">
        <div class="project-columns">
          <section class="project-panel">
            <div class="panel-header">
              <span>已有检验项目</span>
              <el-button
                size="small"
                type="danger"
                :disabled="selectedExistingItems.length === 0"
                @click="removeItems"
              >
                移除
              </el-button>
            </div>
            <el-input
              v-model="existingItemKeyword"
              size="small"
              clearable
              placeholder="按项目名称、代码或拼音码搜索"
              class="search-input"
            />
            <el-table
              :data="filteredExistingItems"
              height="380"
              border
              size="small"
              row-key="xmid"
              @selection-change="selectedExistingItems = $event"
            >
              <el-table-column type="selection" width="45" />
              <el-table-column prop="xmzwmc" label="项目名称" min-width="200" />
              <el-table-column prop="xmdm" label="项目代码" width="110" />
              <el-table-column prop="pym" label="拼音码" width="120" />
            </el-table>
          </section>

          <section class="project-panel">
            <div class="panel-header">
              <span>未添加检验项目</span>
              <el-button
                size="small"
                type="primary"
                :disabled="selectedUnassignedItems.length === 0"
                @click="addItems"
              >
                添加
              </el-button>
            </div>
            <el-input
              v-model="unassignedItemKeyword"
              size="small"
              clearable
              placeholder="按项目名称、代码或拼音码搜索"
              class="search-input"
            />
            <el-table
              :data="filteredUnassignedItems"
              height="380"
              border
              size="small"
              row-key="xmid"
              @selection-change="selectedUnassignedItems = $event"
            >
              <el-table-column type="selection" width="45" />
              <el-table-column prop="xmzwmc" label="项目名称" min-width="200" />
              <el-table-column prop="xmdm" label="项目代码" width="110" />
              <el-table-column prop="pym" label="拼音码" width="120" />
            </el-table>
          </section>
        </div>
      </el-tab-pane>
    </el-tabs>

    <template #footer>
      <el-button size="small" @click="close">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  brxxId: { type: [Number, String], default: null },
  patientName: { type: String, default: '' },
  instrumentId: { type: [Number, String], default: null },
  instrumentName: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue', 'changed'])

const activeTab = ref('combo')
const existingCombos = ref([])
const unassignedCombos = ref([])
const existingItems = ref([])
const unassignedItems = ref([])

const existingComboKeyword = ref('')
const unassignedComboKeyword = ref('')
const existingItemKeyword = ref('')
const unassignedItemKeyword = ref('')

const selectedExistingCombos = ref([])
const selectedUnassignedCombos = ref([])
const selectedExistingItems = ref([])
const selectedUnassignedItems = ref([])

const matchKeyword = (row, keyword, fields) => {
  const value = String(keyword || '').trim().toLowerCase()
  if (!value) return true
  return fields.some(field => String(row[field] || '').toLowerCase().includes(value))
}

const filteredExistingCombos = computed(() =>
  existingCombos.value.filter(row => matchKeyword(row, existingComboKeyword.value, ['zhmc', 'pym']))
)
const filteredUnassignedCombos = computed(() =>
  unassignedCombos.value.filter(row => matchKeyword(row, unassignedComboKeyword.value, ['zhmc', 'pym']))
)
const filteredExistingItems = computed(() =>
  existingItems.value.filter(row => matchKeyword(row, existingItemKeyword.value, ['xmzwmc', 'xmdm', 'pym']))
)
const filteredUnassignedItems = computed(() =>
  unassignedItems.value.filter(row => matchKeyword(row, unassignedItemKeyword.value, ['xmzwmc', 'xmdm', 'pym']))
)

const loadAll = async () => {
  if (!props.brxxId) {
    existingCombos.value = []
    unassignedCombos.value = []
    existingItems.value = []
    unassignedItems.value = []
    return
  }
  try {
    const { data } = await axios.get(`/api/sample/project-selector/${props.brxxId}`, {
      params: { sbDjid: props.instrumentId }
    })
    existingCombos.value = data.existingCombos || []
    unassignedCombos.value = data.availableCombos || []
    existingItems.value = data.existingItems || []
    unassignedItems.value = data.availableItems || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '加载仪器项目失败')
  }
}

const resetSelections = () => {
  selectedExistingCombos.value = []
  selectedUnassignedCombos.value = []
  selectedExistingItems.value = []
  selectedUnassignedItems.value = []
}

const getInstrumentId = () => {
  const id = Number(props.instrumentId)
  if (!Number.isFinite(id) || id <= 0) {
    ElMessage.warning('请先选择仪器后再添加项目')
    return null
  }
  return id
}

const getOperatorInfo = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return {
    czydm: user.czydm || 'admin',
    operatorName: user.czyxm || user.czymc || user.czydm || 'admin'
  }
}

const addCombos = async () => {
  const rows = [...selectedUnassignedCombos.value]
  if (rows.length === 0) return
  const sbDjid = getInstrumentId()
  if (!sbDjid) return
  const operator = getOperatorInfo()
  try {
    const failed = []
    for (const row of rows) {
      const { data } = await axios.post('/api/sample/patient-combo', {
        brxxId: props.brxxId,
        zhid: row.zhid,
        sbDjid,
        ...operator
      })
      if (!data.success) failed.push(`${row.zhmc}: ${data.message || '添加失败'}`)
    }
    if (failed.length === 0) {
      ElMessage.success(`已添加${rows.length}个组合项目`)
    } else {
      ElMessage.warning(`部分组合项目添加失败：${failed.join('；')}`)
    }
    await loadAll()
    resetSelections()
    emit('changed')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '添加组合项目失败')
  }
}

const removeCombos = async () => {
  const rows = [...selectedExistingCombos.value]
  if (rows.length === 0) return
  try {
    await ElMessageBox.confirm(`确定移除选中的${rows.length}个组合项目吗？`, '移除确认', {
      type: 'warning'
    })
    const failed = []
    for (const row of rows) {
      const { data } = await axios.delete('/api/sample/patient-combo', {
        params: { brxxId: props.brxxId, zhid: row.zhid }
      })
      if (!data.success) failed.push(`${row.zhmc}: ${data.message || '移除失败'}`)
    }
    if (failed.length === 0) {
      ElMessage.success(`已移除${rows.length}个组合项目`)
    } else {
      ElMessage.warning(`部分组合项目移除失败：${failed.join('；')}`)
    }
    await loadAll()
    resetSelections()
    emit('changed')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.response?.data?.message || error.message || '移除组合项目失败')
    }
  }
}

const addItems = async () => {
  const rows = [...selectedUnassignedItems.value]
  if (rows.length === 0) return
  const sbDjid = getInstrumentId()
  if (!sbDjid) return
  const operator = getOperatorInfo()
  try {
    const failed = []
    for (const row of rows) {
      const { data } = await axios.post('/api/sample/patient-item', {
        brxxId: props.brxxId,
        xmid: row.xmid,
        sbDjid,
        ...operator
      })
      if (!data.success) failed.push(`${row.xmzwmc}: ${data.message || '添加失败'}`)
    }
    if (failed.length === 0) {
      ElMessage.success(`已添加${rows.length}个检验项目`)
    } else {
      ElMessage.warning(`部分检验项目添加失败：${failed.join('；')}`)
    }
    await loadAll()
    resetSelections()
    emit('changed')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '添加检验项目失败')
  }
}

const removeItems = async () => {
  const rows = [...selectedExistingItems.value]
  if (rows.length === 0) return
  try {
    await ElMessageBox.confirm(`确定移除选中的${rows.length}个检验项目吗？`, '移除确认', {
      type: 'warning'
    })
    const failed = []
    for (const row of rows) {
      const { data } = await axios.delete('/api/sample/patient-item', {
        params: { brxxId: props.brxxId, xmid: row.xmid }
      })
      if (!data.success) failed.push(`${row.xmzwmc}: ${data.message || '移除失败'}`)
    }
    if (failed.length === 0) {
      ElMessage.success(`已移除${rows.length}个检验项目`)
    } else {
      ElMessage.warning(`部分检验项目移除失败：${failed.join('；')}`)
    }
    await loadAll()
    resetSelections()
    emit('changed')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.response?.data?.message || error.message || '移除检验项目失败')
    }
  }
}

const close = () => {
  emit('update:modelValue', false)
}

watch(
  () => props.modelValue,
  async (visible) => {
    if (visible) {
      activeTab.value = 'combo'
      existingComboKeyword.value = ''
      unassignedComboKeyword.value = ''
      existingItemKeyword.value = ''
      unassignedItemKeyword.value = ''
      resetSelections()
      await loadAll()
    }
  }
)

watch(
  () => `${props.brxxId || ''}-${props.instrumentId || ''}`,
  async () => {
    if (props.modelValue) {
      resetSelections()
      await loadAll()
    }
  }
)
</script>

<style scoped>
.instrument-title {
  padding: 8px 10px;
  margin-bottom: 8px;
  background: #f5f7fa;
  border: 1px solid #e4e7ed;
  color: #303133;
  font-size: 13px;
}

.title-separator {
  margin: 0 10px;
  color: #c0c4cc;
}

.project-columns {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.project-panel {
  min-width: 0;
  border: 1px solid #e4e7ed;
}

.panel-header {
  height: 38px;
  padding: 0 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
  font-size: 13px;
  font-weight: 600;
}

.search-input {
  margin: 8px;
  width: calc(100% - 16px);
}
</style>
