<template>
  <div class="free-report-designer-page">
    <section class="welcome-panel">
      <div>
        <h2>网页报表设计器</h2>
        <p>使用系统内置的免费模板设计器，支持拖拽组件、A5 双列、图片、结果表格、模板保存和 PDF 预览。</p>
      </div>
      <el-button type="primary" @click="designerVisible = true">打开设计器</el-button>
    </section>

    <ReportSettingDialog v-model="designerVisible" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import ReportSettingDialog from '../components/dialogs/ReportSettingDialog.vue'

const designerVisible = ref(false)

onMounted(() => {
  designerVisible.value = true
})
</script>

<style scoped>
.free-report-designer-page {
  width: 100%;
  height: 100%;
  min-height: 600px;
  padding: 24px;
  box-sizing: border-box;
  background: #f5f7fa;
}

.welcome-panel {
  max-width: 760px;
  margin: 80px auto 0;
  padding: 28px 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  background: #fff;
}

.welcome-panel h2 {
  margin: 0 0 10px;
  color: #303133;
  font-size: 20px;
}

.welcome-panel p {
  margin: 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.8;
}
</style>
