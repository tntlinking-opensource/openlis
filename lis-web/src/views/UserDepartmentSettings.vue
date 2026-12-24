<template>
  <div class="user-department-page">
    <el-tabs v-model="activeTab" class="settings-tabs">
      <el-tab-pane label="用户管理" name="staff" lazy>
        <StaffSettingDialog v-if="activeTab === 'staff'" embedded :model-value="true" />
      </el-tab-pane>
      <el-tab-pane label="科室管理" name="dept" lazy>
        <DeptSettingDialog v-if="activeTab === 'dept'" embedded :model-value="true" />
      </el-tab-pane>
      <el-tab-pane label="角色管理" name="role" lazy>
        <RoleManagementDialog v-if="activeTab === 'role'" embedded :model-value="true" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import StaffSettingDialog from '@/components/dialogs/StaffSettingDialog.vue'
import DeptSettingDialog from '@/components/dialogs/DeptSettingDialog.vue'
import RoleManagementDialog from '@/components/dialogs/RoleManagementDialog.vue'

const activeTab = ref('staff')
</script>

<style scoped>
.user-department-page {
  display: flex;
  width: 100%;
  height: 100%;
  min-height: 0;
  flex-direction: column;
  background: #f2f6fa;
}

.settings-tabs {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  padding: 0 10px 10px;
}

.settings-tabs :deep(.el-tabs__header) {
  flex: none;
  margin: 0 0 8px;
}

.settings-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}

.settings-tabs :deep(.el-tab-pane) {
  height: 100%;
  min-height: 0;
}

.settings-tabs :deep(.floating-panel-anchor) {
  height: 100%;
}
</style>
