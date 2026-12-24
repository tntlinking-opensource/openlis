<template>
  <el-dialog
    v-model="dialogVisible"
    title="打印控件设置"
    width="880px"
    append-to-body
    :close-on-click-modal="false"
  >
    <div class="control-status-bar">
      <el-tag :type="controlOnline ? 'success' : 'danger'" effect="dark">
        {{ controlOnline ? '程序已连接' : '程序未连接' }}
      </el-tag>
      <el-input v-model="settings.controlUrl" size="small" style="width:280px;" />
      <el-button size="small" :loading="checking" @click="refreshControl">检查连接</el-button>
      <a href="/print-control/LISPrintControl.exe" download>
        <el-button size="small" type="primary" plain>下载打印控件 EXE</el-button>
      </a>
      <a href="/print-control/lis-print-control.zip" download>
        <el-button size="small" plain>下载压缩包</el-button>
      </a>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="打印控件为独立 EXE，打印机、份数、方向、边距和缩放比例按报告模板分别配置。"
      description="先在 EXE 中选择报告模板，再保存该模板的打印参数；本页面只负责下载和检查程序连接状态。"
      style="margin-bottom:16px;"
    />

    <el-descriptions v-if="controlOnline" :column="2" border>
      <el-descriptions-item label="运行状态">已连接</el-descriptions-item>
      <el-descriptions-item label="版本">{{ remoteConfig.version || '1.0.0' }}</el-descriptions-item>
      <el-descriptions-item label="当前打印机">{{ remoteConfig.printerName || '系统默认打印机' }}</el-descriptions-item>
      <el-descriptions-item label="报告模板">{{ remoteConfig.templateId || '服务器自动匹配' }}</el-descriptions-item>
      <el-descriptions-item label="打印份数">{{ remoteConfig.copies || 1 }}</el-descriptions-item>
      <el-descriptions-item label="纸张方向">{{ orientationText(remoteConfig.orientation) }}</el-descriptions-item>
      <el-descriptions-item label="打印方式">
        {{ remoteConfig.cancelPreview ? '取消预览，直接打印' : '浏览器打印预览' }}
      </el-descriptions-item>
      <el-descriptions-item label="PDF 保存">
        {{ remoteConfig.saveLocalPdf ? (remoteConfig.localPdfDirectory || '文档\\LIS PDF') : '不保存' }}
      </el-descriptions-item>
      <el-descriptions-item label="边距">
        上 {{ remoteConfig.marginTop || 0 }} / 右 {{ remoteConfig.marginRight || 0 }} /
        下 {{ remoteConfig.marginBottom || 0 }} / 左 {{ remoteConfig.marginLeft || 0 }} mm
      </el-descriptions-item>
      <el-descriptions-item label="缩放比例">{{ remoteConfig.scale || 100 }}%</el-descriptions-item>
    </el-descriptions>

    <el-empty v-else description="未检测到本机打印控件程序" :image-size="72" />

    <template #footer>
      <el-button @click="saveConnection">保存</el-button>
      <el-button @click="dialogVisible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  checkPrintControl,
  getPrintControlConfig,
  getPrintControlSettings,
  savePrintControlSettings
} from '@/utils/printControl'

const props = defineProps({
  modelValue: Boolean
})
const emit = defineEmits(['update:modelValue'])

const dialogVisible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const settings = ref(getPrintControlSettings())
const controlOnline = ref(false)
const checking = ref(false)
const remoteConfig = ref({})

watch(() => props.modelValue, async value => {
  if (value) {
    settings.value = getPrintControlSettings()
    await refreshControl()
  }
})

const refreshControl = async () => {
  checking.value = true
  try {
    const health = await checkPrintControl(settings.value.controlUrl)
    remoteConfig.value = {
      ...(await getPrintControlConfig(settings.value.controlUrl)),
      version: health.version
    }
    controlOnline.value = true
  } catch (error) {
    controlOnline.value = false
    remoteConfig.value = {}
  } finally {
    checking.value = false
  }
}

const saveConnection = () => {
  savePrintControlSettings({ enabled: true, controlUrl: settings.value.controlUrl })
  ElMessage.success('打印控件连接设置已保存')
}

const orientationText = (value) => {
  if (value === 'portrait') return '纵向'
  if (value === 'landscape') return '横向'
  return '自动'
}
</script>

<style scoped>
.control-status-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
}

.control-status-bar a {
  text-decoration: none;
}
</style>
