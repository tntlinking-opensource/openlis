<template>
  <FloatingPanel
    v-model="visible"
    title="科室信息设置"
    :width="1160"
    :height="700"
    :min-width="860"
    :min-height="560"
    :embedded="embedded"
    class="dept-setting-panel"
  >
    <div class="dept-workspace" v-loading="loading">
      <section class="dept-toolbar">
        <div class="toolbar-title">
          <strong>科室资料</strong>
          <span>共 {{ list.length }} 个科室，{{ activeCount }} 个启用</span>
        </div>
        <div class="toolbar-filter">
          <el-input
            v-model="searchKeyword"
            clearable
            :prefix-icon="Search"
            placeholder="科室名称 / 代码 / 拼音码"
            style="width: 250px"
            @keyup.enter="applySearch"
            @clear="applySearch"
          />
          <el-select v-model="searchStatus" style="width: 130px" @change="applySearch">
            <el-option label="全部状态" value="ALL" />
            <el-option label="启用科室" value="ACTIVE" />
            <el-option label="停用科室" value="INACTIVE" />
          </el-select>
          <el-button type="primary" :icon="Search" @click="applySearch">查询</el-button>
          <el-button :icon="RefreshLeft" @click="resetSearch">重置</el-button>
          <el-button type="primary" plain :icon="Plus" @click="startAdd">新增科室</el-button>
        </div>
      </section>

      <section class="dept-stat-strip">
        <div class="stat-item">
          <span class="stat-icon total"><el-icon><OfficeBuilding /></el-icon></span>
          <div><strong>{{ list.length }}</strong><span>科室总数</span></div>
        </div>
        <div class="stat-item">
          <span class="stat-icon active"><el-icon><CircleCheck /></el-icon></span>
          <div><strong>{{ activeCount }}</strong><span>启用科室</span></div>
        </div>
        <div class="stat-item">
          <span class="stat-icon center"><el-icon><CollectionTag /></el-icon></span>
          <div><strong>{{ centerCount }}</strong><span>中心科室</span></div>
        </div>
        <div class="stat-item">
          <span class="stat-icon inactive"><el-icon><CircleClose /></el-icon></span>
          <div><strong>{{ list.length - activeCount }}</strong><span>停用科室</span></div>
        </div>
      </section>

      <section class="dept-workspace-grid">
        <div class="dept-list-panel">
          <div class="panel-heading">
            <div>
              <strong>科室列表</strong>
              <span>共 {{ filteredRows.length }} 条</span>
            </div>
            <el-button link :icon="Refresh" @click="loadList">刷新</el-button>
          </div>
          <el-table
            ref="tableRef"
            :data="pageRows"
            height="100%"
            border
            stripe
            size="small"
            row-key="ksdm"
            highlight-current-row
            empty-text="暂无科室数据"
            @current-change="onRowSelect"
          >
            <el-table-column type="index" label="序号" width="58" align="center" />
            <el-table-column prop="ksmc" label="科室名称" min-width="180" show-overflow-tooltip />
            <el-table-column prop="ksdm" label="科室代码" width="110" show-overflow-tooltip />
            <el-table-column prop="pym" label="拼音码" width="110" show-overflow-tooltip />
            <el-table-column prop="ksxz" label="科室性质" width="110" show-overflow-tooltip>
              <template #default="{ row }">{{ row.ksxz || '-' }}</template>
            </el-table-column>
            <el-table-column label="中心科室" width="90" align="center">
              <template #default="{ row }">
                <el-tag v-if="Number(row.zxbz ?? 1) === 1" type="warning" effect="light" size="small">是</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="86" align="center">
              <template #default="{ row }">
                <el-tag :type="Number(row.sybz ?? 1) === 1 ? 'success' : 'info'" effect="light" size="small">
                  {{ Number(row.sybz ?? 1) === 1 ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="84" align="center" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click.stop="onRowSelect(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-row">
            <el-pagination
              v-model:current-page="page"
              v-model:page-size="pageSize"
              :page-sizes="[20, 50, 100, 200]"
              :total="filteredRows.length"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="handlePageChange"
              @size-change="handlePageSizeChange"
            />
          </div>
        </div>

        <aside class="dept-editor-panel">
          <div class="panel-heading">
            <div>
              <strong>{{ formMode === 'add' ? '新增科室' : '科室详情' }}</strong>
              <span>{{ formMode === 'add' ? '创建新的科室资料' : (selectedRow?.ksdm || '请选择科室') }}</span>
            </div>
            <el-tag v-if="formMode === 'edit' && selectedRow" :type="Number(form.sybz) === 1 ? 'success' : 'info'" effect="light">
              {{ Number(form.sybz) === 1 ? '启用中' : '已停用' }}
            </el-tag>
          </div>

          <el-form class="dept-form" label-position="top" :model="form">
            <div class="form-grid">
              <el-form-item label="科室代码" required>
                <el-input v-model.trim="form.ksdm" :disabled="formMode === 'edit'" placeholder="请输入科室代码" />
              </el-form-item>
              <el-form-item label="科室名称" required>
                <el-input v-model.trim="form.ksmc" placeholder="请输入科室名称" @keyup.enter="form.pym = generatePinyinCode(form.ksmc)" />
              </el-form-item>
              <el-form-item label="拼音码">
                <el-input v-model.trim="form.pym" placeholder="如：JYK" />
              </el-form-item>
              <el-form-item label="科室性质">
                <el-select v-model="form.ksxz" allow-create filterable clearable placeholder="请选择或输入" style="width: 100%">
                  <el-option v-for="item in deptNatureOptions" :key="item" :label="item" :value="item" />
                </el-select>
              </el-form-item>
            </div>

            <div class="form-section">
              <div class="form-section-title">标识与状态</div>
              <div class="switch-row">
                <div>
                  <strong>中心科室</strong>
                  <span>用于标识中心或重点科室</span>
                </div>
                <el-switch v-model="form.zxbz" :active-value="1" :inactive-value="0" />
              </div>
              <div class="switch-row">
                <div>
                  <strong>启用科室</strong>
                  <span>{{ Number(form.sybz) === 1 ? '当前科室已启用' : '当前科室已停用' }}</span>
                </div>
                <el-switch v-model="form.sybz" :active-value="1" :inactive-value="0" />
              </div>
            </div>
          </el-form>

          <div class="editor-actions">
            <el-button @click="cancelEdit">取消</el-button>
            <el-button type="primary" :loading="saving" @click="saveForm">保存科室</el-button>
          </div>
        </aside>
      </section>
    </div>
  </FloatingPanel>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import {
  CircleCheck,
  CircleClose,
  CollectionTag,
  OfficeBuilding,
  Plus,
  Refresh,
  RefreshLeft,
  Search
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

const deptNatureOptions = ['临床科室', '检验科室', '医技科室', '护理单元', '职能部门', '其他']
const list = ref([])
const loading = ref(false)
const saving = ref(false)
const tableRef = ref(null)
const selectedRow = ref(null)
const formMode = ref('edit')
const searchKeyword = ref('')
const queryKeyword = ref('')
const searchStatus = ref('ALL')
const queryStatus = ref('ALL')
const page = ref(1)
const pageSize = ref(20)

const emptyForm = () => ({
  ksid: null,
  ksdm: '',
  ksmc: '',
  pym: '',
  ksxz: '',
  zxbz: 1,
  sybz: 1
})
const form = reactive(emptyForm())

const activeCount = computed(() => list.value.filter(item => Number(item.sybz ?? 1) === 1).length)
const centerCount = computed(() => list.value.filter(item => Number(item.zxbz ?? 1) === 1).length)
const filteredRows = computed(() => {
  const keyword = queryKeyword.value.trim().toLowerCase()
  return list.value.filter(item => {
    if (queryStatus.value === 'ACTIVE' && Number(item.sybz ?? 1) !== 1) return false
    if (queryStatus.value === 'INACTIVE' && Number(item.sybz ?? 1) === 1) return false
    if (!keyword) return true
    return [item.ksdm, item.ksmc, item.pym]
      .some(value => String(value || '').toLowerCase().includes(keyword))
  })
})
const pageRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})

const fillForm = row => {
  Object.assign(form, emptyForm(), row || {}, {
    zxbz: Number(row?.zxbz ?? 1),
    sybz: Number(row?.sybz ?? 1)
  })
}

const resetForm = () => fillForm(null)

const selectRow = row => {
  selectedRow.value = row || null
  formMode.value = 'edit'
  fillForm(row)
  nextTick(() => tableRef.value?.setCurrentRow(row || null))
}

const onRowSelect = row => {
  if (!row) return
  selectRow(row)
}

const loadList = async (keepSelection = false) => {
  loading.value = true
  try {
    const response = await axios.get('/api/basic/dept/list')
    list.value = Array.isArray(response.data) ? response.data : []
    if (page.value > 1 && pageRows.value.length === 0) page.value = 1
    const currentCode = keepSelection ? selectedRow.value?.ksdm : ''
    const nextRow = currentCode ? list.value.find(item => item.ksdm === currentCode) : pageRows.value[0]
    if (nextRow) selectRow(nextRow)
    else if (formMode.value !== 'add') resetForm()
  } catch (error) {
    ElMessage.error('读取科室信息失败：' + (error.response?.data?.message || error.message))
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
    if (first) selectRow(first)
    else {
      selectedRow.value = null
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
    if (first) selectRow(first)
  })
}

const startAdd = () => {
  formMode.value = 'add'
  selectedRow.value = null
  resetForm()
  tableRef.value?.setCurrentRow(null)
}

const cancelEdit = () => {
  if (selectedRow.value) fillForm(selectedRow.value)
  else resetForm()
  formMode.value = selectedRow.value ? 'edit' : 'add'
}

const handlePageChange = () => {
  const first = pageRows.value[0]
  if (first) selectRow(first)
}

const handlePageSizeChange = () => {
  page.value = 1
  const first = pageRows.value[0]
  if (first) selectRow(first)
}

const saveForm = async () => {
  if (!form.ksdm.trim()) return ElMessage.warning('科室代码不能为空')
  if (!form.ksmc.trim()) return ElMessage.warning('科室名称不能为空')
  saving.value = true
  try {
    const response = await axios.post('/api/basic/dept/save', { ...form })
    if (response.data?.success) {
      ElMessage.success(response.data.message || '保存成功')
      await loadList(true)
    } else {
      ElMessage.warning(response.data?.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error('保存失败：' + (error.response?.data?.message || error.message))
  } finally {
    saving.value = false
  }
}

watch(visible, async value => {
  if (!value) return
  page.value = 1
  searchKeyword.value = ''
  queryKeyword.value = ''
  searchStatus.value = 'ALL'
  queryStatus.value = 'ALL'
  selectedRow.value = null
  formMode.value = 'edit'
  resetForm()
  await loadList()
}, { immediate: true })
</script>

<style scoped>
.dept-setting-panel :deep(.panel-content) {
  padding: 0;
  overflow: hidden;
  background: #f2f6fa;
}

.dept-workspace {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  color: #303133;
}

.dept-toolbar {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 64px;
  padding: 10px 14px;
  background: #fff;
  border-bottom: 1px solid #dfe7f0;
  box-sizing: border-box;
}

.toolbar-title {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 180px;
}

.toolbar-title strong {
  font-size: 16px;
}

.toolbar-title span,
.panel-heading span,
.switch-row span {
  color: #8a94a6;
  font-size: 12px;
}

.toolbar-filter {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

.dept-stat-strip {
  display: grid;
  flex: none;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin: 10px 12px 0;
  background: #fff;
  border: 1px solid #dfe7f0;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 64px;
  padding: 10px 16px;
  border-right: 1px solid #edf1f6;
  box-sizing: border-box;
}

.stat-item:last-child {
  border-right: 0;
}

.stat-item > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.stat-item strong {
  font-size: 22px;
  line-height: 1;
  color: #24354d;
}

.stat-item span {
  color: #7c8799;
  font-size: 12px;
}

.stat-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 6px;
  font-size: 18px;
}

.stat-icon.total { color: #337ecc; background: #ecf5ff; }
.stat-icon.active { color: #529b2e; background: #f0f9eb; }
.stat-icon.center { color: #b88230; background: #fdf6ec; }
.stat-icon.inactive { color: #909399; background: #f4f4f5; }

.dept-workspace-grid {
  display: grid;
  flex: 1;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 10px;
  min-height: 0;
  padding: 10px 12px 12px;
  box-sizing: border-box;
}

.dept-list-panel,
.dept-editor-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  background: #fff;
  border: 1px solid #dfe7f0;
}

.panel-heading {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 52px;
  padding: 9px 12px;
  border-bottom: 1px solid #edf1f6;
  box-sizing: border-box;
}

.panel-heading > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.panel-heading strong {
  font-size: 14px;
}

.dept-list-panel :deep(.el-table) {
  flex: 1;
  min-height: 0;
}

.pagination-row {
  display: flex;
  flex: none;
  justify-content: flex-end;
  padding: 9px 12px;
  border-top: 1px solid #edf1f6;
}

.dept-form {
  flex: 1;
  min-height: 0;
  padding: 14px;
  overflow-y: auto;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 0 10px;
}

.form-section {
  margin-top: 4px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e8eef5;
}

.form-section-title {
  margin-bottom: 8px;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px dashed #e2e8f0;
}

.switch-row:last-child {
  border-bottom: 0;
}

.switch-row > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.switch-row strong {
  font-size: 13px;
  color: #334155;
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

@media (max-width: 980px) {
  .dept-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .toolbar-filter {
    justify-content: flex-start;
  }

  .dept-workspace-grid {
    grid-template-columns: 1fr;
    overflow-y: auto;
  }

  .dept-list-panel {
    min-height: 420px;
  }

  .dept-editor-panel {
    min-height: 420px;
  }
}
</style>
