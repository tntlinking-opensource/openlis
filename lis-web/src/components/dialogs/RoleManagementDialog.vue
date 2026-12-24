<template>
  <FloatingPanel
    v-model="visible"
    title="角色管理"
    :width="1180"
    :height="720"
    :min-width="980"
    :min-height="600"
    :embedded="embedded"
    class="role-management-panel"
  >
    <div class="role-workspace" v-loading="loading">
      <aside class="role-list-panel">
        <div class="panel-heading">
          <div>
            <strong>角色列表</strong>
            <span>共 {{ roleList.length }} 个角色</span>
          </div>
          <el-button link :icon="Refresh" title="刷新角色列表" @click="loadRoles" />
        </div>
        <div class="role-filters">
          <el-input
            v-model="keyword"
            clearable
            :prefix-icon="Search"
            placeholder="角色编码 / 名称"
            @keyup.enter="loadRoles"
            @clear="loadRoles"
          />
          <el-select v-model="statusFilter" style="width: 100px" @change="loadRoles">
            <el-option label="全部" :value="''" />
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
          <el-button type="primary" plain :icon="Plus" @click="startAdd">新增</el-button>
        </div>
        <div class="role-list-scroll">
          <button
            v-for="role in roleList"
            :key="role.roleId"
            type="button"
            class="role-item"
            :class="{ active: form.roleId === role.roleId }"
            @click="selectRole(role)"
          >
            <span class="role-item-main">
              <strong>{{ role.roleName || '-' }}</strong>
              <small>{{ role.roleCode || '-' }}</small>
            </span>
            <el-tag :type="Number(role.status) === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ Number(role.status) === 1 ? '启用' : '停用' }}
            </el-tag>
          </button>
          <el-empty v-if="!roleList.length" description="暂无角色" :image-size="54" />
        </div>
      </aside>

      <section class="role-editor-panel">
        <div class="editor-heading">
          <div>
            <strong>{{ formMode === 'add' ? '新增角色' : '角色权限分配' }}</strong>
            <span>{{ formMode === 'add' ? '创建新的业务角色' : (form.roleCode || '请选择角色') }}</span>
          </div>
          <el-tag v-if="formMode === 'edit'" :type="Number(form.status) === 1 ? 'success' : 'info'" effect="light">
            {{ Number(form.status) === 1 ? '启用中' : '已停用' }}
          </el-tag>
        </div>

        <el-form class="role-form" label-position="top" :model="form">
          <div class="form-grid">
            <el-form-item label="角色编码" required>
              <el-input v-model.trim="form.roleCode" :disabled="isSystemAdminRole" placeholder="如 LAB_TECH" />
            </el-form-item>
            <el-form-item label="角色名称" required>
              <el-input v-model.trim="form.roleName" placeholder="如 检验技师" />
            </el-form-item>
            <el-form-item label="启用状态">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" :disabled="isSystemAdminRole" />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model.trim="form.remark" placeholder="可选，填写角色说明" />
            </el-form-item>
          </div>
        </el-form>

        <div class="permission-panel" :class="{ 'permission-panel-readonly': isSystemAdminRole }">
          <div class="permission-filter-row">
            <el-input
              v-model="menuKeyword"
              clearable
              :prefix-icon="Search"
              placeholder="输入关键字进行过滤"
            >
              <template #prepend>菜单搜索</template>
            </el-input>
            <div class="permission-toolbar-actions">
              <span v-if="isSystemAdminRole" class="permission-count admin-all-permission">系统管理员拥有全部权限，无需配置</span>
              <span v-else class="permission-count">已选 {{ selectedPermissionCount }} 项</span>
              <el-checkbox
                v-model="allPermissionsChecked"
                :indeterminate="permissionIndeterminate"
              >
                全选/全不选
              </el-checkbox>
              <el-checkbox v-model="parentChildLinked">父子联动</el-checkbox>
              <el-button link type="primary" :icon="Refresh" @click="resetPermissionSelection">重置</el-button>
            </div>
          </div>

          <div class="permission-tree-wrap">
            <el-tree
              ref="permissionTreeRef"
              :data="permissionTree"
              node-key="key"
              :show-checkbox="!isSystemAdminRole"
              default-expand-all
              highlight-current
              :check-strictly="!parentChildLinked"
              :filter-node-method="filterPermissionNode"
              :props="{ label: 'label', children: 'children' }"
              @check="syncPermissionSelection"
            >
              <template #default="{ data }">
                <div class="permission-node">
                  <span class="permission-node-label">{{ data.label }}</span>
                  <span v-if="data.code" class="permission-node-code">{{ data.code }}</span>
                  <el-tag v-if="data.type === 'page'" size="small" type="primary" effect="plain">页面</el-tag>
                  <el-tag v-else-if="data.type === 'button'" size="small" type="success" effect="plain">按钮</el-tag>
                </div>
              </template>
            </el-tree>
            <el-empty v-if="!permissionTree.length" description="暂无权限数据" :image-size="54" />
          </div>
        </div>

        <div class="editor-actions">
          <el-button v-if="formMode === 'edit'" type="danger" plain :icon="Delete" @click="removeRole">删除</el-button>
          <el-button @click="resetForm">重置</el-button>
          <el-button :loading="savingRole" @click="saveRole">保存角色</el-button>
          <el-button v-if="!isSystemAdminRole" type="primary" :loading="savingPermissions" :disabled="!form.roleId" @click="savePermissions">
            保存权限
          </el-button>
        </div>
      </section>
    </div>
  </FloatingPanel>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus, Refresh, Search } from '@element-plus/icons-vue'
import FloatingPanel from '@/components/FloatingPanel.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  embedded: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const loading = ref(false)
const savingRole = ref(false)
const savingPermissions = ref(false)
const roleList = ref([])
const catalog = ref({ menus: [], buttons: [] })
const currentRole = ref(null)
const formMode = ref('edit')
const keyword = ref('')
const statusFilter = ref('')
const permissionTreeRef = ref(null)
const menuKeyword = ref('')
const parentChildLinked = ref(true)

const emptyForm = () => ({
  roleId: null,
  roleCode: '',
  roleName: '',
  status: 1,
  remark: ''
})
const form = reactive(emptyForm())
const isSystemAdminRole = computed(() => String(form.roleCode || '').toUpperCase() === 'SYS_ADMIN')
const menuSelection = reactive({})
const buttonSelection = reactive({})

const dedupeRows = (rows, key) => {
  const result = new Map()
  const textQuality = row => {
    const text = [row?.xlmc, row?.dlmc, row?.caption, row?.frm_caption]
      .filter(Boolean)
      .join(' ')
    return /鍖荤|鎶ュ|瀹℃|绠＄|鏌ヨ|�/.test(text) ? 0 : 1
  }
  ;(rows || []).forEach(row => {
    const value = String(row?.[key] ?? '')
    if (!value) return
    const existing = result.get(value)
    if (!existing || textQuality(row) > textQuality(existing)) result.set(value, row)
  })
  return Array.from(result.values())
}

const permissionTree = computed(() => {
  const categories = new Map()
  const menuEntries = new Map()

  const ensureCategory = row => {
    const systemId = String(row?.zxtid ?? row?.zxtjc ?? 'other')
    const categoryCode = String(row?.dldm || row?.mkfl || 'other')
    const categoryKey = `category:${systemId}:${categoryCode}`
    if (!categories.has(categoryKey)) {
      categories.set(categoryKey, {
        key: categoryKey,
        label: row?.dlmc || row?.mkfl || '未分类',
        type: 'category',
        children: [],
        menuNodes: []
      })
    }
    return categories.get(categoryKey)
  }

  const menuRows = dedupeRows(catalog.value.menus, 'xldm')
  menuRows.forEach(row => {
    const category = ensureCategory(row)
    const node = {
      key: `menu:${row.xldm}`,
      label: row.xlmc || row.xldm,
      code: row.xldm,
      type: (row.parent_xldm || row.parentXldm) ? 'page' : 'menu',
      children: []
    }
    const entry = {
      node,
      row,
      category,
      parentCode: row.parent_xldm || row.parentXldm || ''
    }
    menuEntries.set(String(row.xldm), entry)
    category.menuNodes.push(node)
  })

  menuRows.forEach(row => {
    const entry = menuEntries.get(String(row.xldm))
    if (!entry) return
    const parent = entry.parentCode ? menuEntries.get(String(entry.parentCode)) : null
    if (parent) parent.node.children.push(entry.node)
    else entry.category.children.push(entry.node)
  })

  dedupeRows(catalog.value.buttons, 'action_name')
    .filter(row => !String(row?.action_name || '').toLowerCase().startsWith('open'))
    .forEach(row => {
      const code = String(row?.action_name || '').trim()
      if (!code) return
      const node = {
        key: `button:${code}`,
        label: row?.caption || row?.frm_caption || code,
        code,
        type: 'button',
        children: []
      }
      const parent = row?.xldm ? menuEntries.get(String(row.xldm)) : null
      if (parent) parent.node.children.push(node)
      else ensureCategory(row).children.push(node)
    })

  const result = Array.from(categories.values())
  result.forEach(category => { delete category.menuNodes })
  return result
})

const permissionLeafKeys = computed(() => {
  const keys = []
  const walk = nodes => nodes.forEach(node => {
    if (node.type === 'menu' || node.type === 'page' || node.type === 'button') keys.push(node.key)
    if (node.children?.length) walk(node.children)
  })
  walk(permissionTree.value)
  return keys
})

const selectedPermissionKeys = computed(() => [
  ...Object.keys(menuSelection).filter(code => menuSelection[code]).map(code => `menu:${code}`),
  ...Object.keys(buttonSelection).filter(code => buttonSelection[code]).map(code => `button:${code}`)
])
const selectedPermissionCount = computed(() => selectedPermissionKeys.value.length)
const allPermissionsChecked = computed({
  get: () => permissionLeafKeys.value.length > 0 && selectedPermissionCount.value === permissionLeafKeys.value.length,
  set: checked => setAllPermissions(checked)
})
const permissionIndeterminate = computed(() => (
  selectedPermissionCount.value > 0 && selectedPermissionCount.value < permissionLeafKeys.value.length
))

const filterPermissionNode = (value, data) => {
  if (!value) return true
  if (data.type === 'system' || data.type === 'category') return true
  const searchText = `${data.label || ''} ${data.code || ''}`.toLowerCase()
  return searchText.includes(String(value).trim().toLowerCase())
}

const syncPermissionSelection = () => {
  clearSelection(menuSelection)
  clearSelection(buttonSelection)
  const checkedKeys = [
    ...(permissionTreeRef.value?.getCheckedKeys(false) || []),
    ...(permissionTreeRef.value?.getHalfCheckedKeys() || [])
  ]
  new Set(checkedKeys).forEach(key => {
    if (key.startsWith('menu:')) menuSelection[key.slice(5)] = true
    else if (key.startsWith('button:')) buttonSelection[key.slice(7)] = true
  })
}

const applyTreeSelection = async () => {
  await nextTick()
  permissionTreeRef.value?.setCheckedKeys(selectedPermissionKeys.value)
}

const setAllPermissions = checked => {
  if (!permissionTreeRef.value) return
  permissionTreeRef.value.setCheckedKeys(checked ? permissionLeafKeys.value : [])
  syncPermissionSelection()
}

const fillForm = row => {
  Object.assign(form, emptyForm(), row || {}, {
    status: Number(row?.status ?? 1)
  })
}

const clearSelection = selection => {
  Object.keys(selection).forEach(key => delete selection[key])
}

const loadCatalog = async () => {
  const response = await axios.get('/api/system/role/catalog')
  catalog.value = {
    menus: response.data?.menus || [],
    buttons: response.data?.buttons || []
  }
}

const loadPermissions = async roleId => {
  clearSelection(menuSelection)
  clearSelection(buttonSelection)
  if (!roleId) {
    await applyTreeSelection()
    return
  }
  const { data } = await axios.get(`/api/system/role/${roleId}/permissions`)
  ;(data.menuCodes || []).forEach(code => { menuSelection[code] = true })
  ;(data.buttonCodes || []).forEach(code => { buttonSelection[code] = true })
  await applyTreeSelection()
}

const selectRole = async row => {
  currentRole.value = row
  formMode.value = 'edit'
  fillForm(row)
  try {
    await loadPermissions(row.roleId)
  } catch (error) {
    ElMessage.error('读取角色权限失败：' + (error.response?.data?.message || error.message))
  }
}

const loadRoles = async (keepRoleId = null) => {
  loading.value = true
  try {
    const { data } = await axios.get('/api/system/role/list', {
      params: {
        keyword: keyword.value.trim() || undefined,
        status: statusFilter.value === '' ? undefined : statusFilter.value
      }
    })
    roleList.value = Array.isArray(data) ? data : []
    const targetId = keepRoleId ?? form.roleId
    const next = roleList.value.find(item => item.roleId === targetId) || roleList.value[0]
    if (next) await selectRole(next)
    else startAdd()
  } catch (error) {
    ElMessage.error('读取角色失败：' + (error.response?.data?.message || error.message))
  } finally {
    loading.value = false
  }
}

const startAdd = () => {
  currentRole.value = null
  formMode.value = 'add'
  fillForm(null)
  clearSelection(menuSelection)
  clearSelection(buttonSelection)
}

const resetForm = async () => {
  if (currentRole.value) {
    fillForm(currentRole.value)
    await loadPermissions(currentRole.value.roleId)
  } else {
    startAdd()
  }
}

const resetPermissionSelection = async () => {
  if (formMode.value === 'edit' && form.roleId) {
    await loadPermissions(form.roleId)
  } else {
    clearSelection(menuSelection)
    clearSelection(buttonSelection)
    await applyTreeSelection()
  }
}

const saveRole = async () => {
  if (!form.roleCode.trim()) return ElMessage.warning('角色编码不能为空')
  if (!form.roleName.trim()) return ElMessage.warning('角色名称不能为空')
  savingRole.value = true
  try {
    const { data } = await axios.post('/api/system/role/save', { ...form })
    if (!data.success) return ElMessage.warning(data.message || '保存角色失败')
    ElMessage.success(data.message || '角色保存成功')
    const roleId = data.data?.roleId || form.roleId
    await loadRoles(roleId)
  } catch (error) {
    ElMessage.error('保存角色失败：' + (error.response?.data?.message || error.message))
  } finally {
    savingRole.value = false
  }
}

const savePermissions = async () => {
  if (!form.roleId) return ElMessage.warning('请先保存角色')
  savingPermissions.value = true
  try {
    const menuCodes = Object.keys(menuSelection).filter(code => menuSelection[code])
    const buttonCodes = Object.keys(buttonSelection).filter(code => buttonSelection[code])
    const { data } = await axios.post(`/api/system/role/${form.roleId}/permissions`, {
      menuCodes,
      buttonCodes,
    })
    if (data.success) ElMessage.success(data.message || '权限保存成功')
    else ElMessage.warning(data.message || '权限保存失败')
  } catch (error) {
    ElMessage.error('保存权限失败：' + (error.response?.data?.message || error.message))
  } finally {
    savingPermissions.value = false
  }
}
const removeRole = async () => {
  if (!form.roleId) return
  try {
    await ElMessageBox.confirm(`确定删除角色“${form.roleName || form.roleCode}”吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    const { data } = await axios.delete(`/api/system/role/${form.roleId}`)
    if (!data.success) return ElMessage.warning(data.message || '删除失败')
    ElMessage.success(data.message || '删除成功')
    form.roleId = null
    await loadRoles()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('删除角色失败：' + (error.response?.data?.message || error.message))
  }
}

watch(menuKeyword, value => permissionTreeRef.value?.filter(value))

watch(visible, async value => {
  if (!value) return
  keyword.value = ''
  statusFilter.value = ''
  menuKeyword.value = ''
  parentChildLinked.value = true
  try {
    await loadCatalog()
    await nextTick()
    await loadRoles()
  } catch (error) {
    ElMessage.error('初始化角色管理失败：' + (error.response?.data?.message || error.message))
  }
}, { immediate: true })
</script>

<style scoped>
.role-management-panel :deep(.panel-content) {
  padding: 0;
  overflow: hidden;
  background: #f2f6fa;
}

.role-workspace {
  display: grid;
  grid-template-columns: 360px minmax(0, 1fr);
  height: 100%;
  min-height: 0;
  color: #303133;
}

.role-list-panel,
.role-editor-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  background: #fff;
}

.role-list-panel {
  border-right: 1px solid #dfe7f0;
}

.panel-heading,
.editor-heading {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  min-height: 58px;
  padding: 9px 14px;
  border-bottom: 1px solid #edf1f6;
  box-sizing: border-box;
}

.panel-heading > div,
.editor-heading > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.panel-heading strong,
.editor-heading strong {
  font-size: 14px;
}

.panel-heading span,
.editor-heading span {
  overflow: hidden;
  color: #8a94a6;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.role-filters {
  display: flex;
  flex-wrap: wrap;
  flex: none;
  gap: 6px;
  padding: 9px 10px;
  border-bottom: 1px solid #edf1f6;
}

.role-filters .el-input {
  flex: 1;
  min-width: 120px;
}

.role-list-scroll {
  flex: 1;
  min-height: 0;
  padding: 6px;
  overflow-y: auto;
}

.role-item {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 53px;
  padding: 8px 9px;
  color: #334155;
  text-align: left;
  background: transparent;
  border: 0;
  border-radius: 4px;
  cursor: pointer;
  box-sizing: border-box;
}

.role-item:hover {
  background: #f3f7fc;
}

.role-item.active {
  color: #1d63b5;
  background: #eaf3ff;
}

.role-item-main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.role-item-main strong,
.role-item-main small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.role-item-main strong {
  font-size: 13px;
  font-weight: 500;
}

.role-item-main small {
  color: #94a3b8;
  font-size: 11px;
}

.role-form {
  flex: none;
  padding: 8px 14px 6px;
}

.form-grid {
  display: grid;
  grid-template-columns: minmax(130px, 1fr) minmax(130px, 1fr) 110px minmax(180px, 1.6fr);
  gap: 0 12px;
}

.form-grid :deep(.el-form-item) {
  margin-bottom: 0;
}

.permission-panel {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;
  padding: 0 14px;
}

.permission-filter-row {
  display: flex;
  flex: none;
  align-items: center;
  gap: 10px;
  padding: 10px 0 8px;
}

.permission-filter-row .el-input {
  flex: 1;
  min-width: 220px;
}

.permission-toolbar-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.permission-count {
  color: #8a94a6;
  font-size: 12px;
  white-space: nowrap;
}

.permission-toolbar-actions :deep(.el-checkbox) {
  margin-right: 0;
}

.permission-panel-readonly .permission-tree-wrap {
  background: #f8fafc;
}

.admin-all-permission {
  color: #d97706;
  font-weight: 600;
}

.permission-panel-readonly .permission-tree-wrap :deep(.el-tree) {
  cursor: default;
}

.permission-tree-wrap {
  flex: 1;
  min-height: 0;
  padding: 2px 0 8px;
  overflow: auto;
  background: #fff;
  border: 1px solid #edf1f6;
  border-radius: 4px;
}

.permission-tree-wrap :deep(.el-tree) {
  padding: 6px 8px;
  background: transparent;
}

.permission-tree-wrap :deep(.el-tree-node__content) {
  min-height: 30px;
}

.permission-node {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  min-width: 0;
  padding-right: 10px;
}

.permission-node-label {
  overflow: hidden;
  color: #334155;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.permission-node-code {
  color: #9aa6b5;
  font-family: Consolas, monospace;
  font-size: 11px;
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
</style>
