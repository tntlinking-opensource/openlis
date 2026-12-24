<template>
  <el-dialog
    :model-value="visible"
    title="报告转移"
    width="480px"
    :close-on-click-modal="false"
    append-to-body
    @update:model-value="$emit('update:visible', $event)"
  >
    <div class="report-transfer-dialog">
      <el-descriptions v-if="sample" :column="2" border size="small">
        <el-descriptions-item label="姓名">{{ sample.name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="样本号">{{ sample.sampleNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="条码号">{{ sample.barcode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="当前日期">{{ currentDate || '-' }}</el-descriptions-item>
      </el-descriptions>

      <el-form :model="form" label-width="90px" style="margin-top: 18px;">
        <el-form-item label="转移日期" required>
          <el-date-picker
            v-model="form.targetDate"
            type="date"
            placeholder="请选择转移日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>

      <div class="transfer-tip">报告将移动到所选日期，检验结果和审核状态不会改变。</div>
    </div>

    <template #footer>
      <el-button @click="closeDialog">取消</el-button>
      <el-button type="primary" :loading="loading" @click="handleConfirm">确认转移</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { transferReportDate } from '@/api/sample'

const props = defineProps({
  visible: { type: Boolean, default: false },
  sample: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'confirm'])

const form = reactive({ targetDate: '' })
const loading = ref(false)
const currentDate = computed(() => String(props.sample?.submitDate || '').slice(0, 10))

watch(() => props.visible, (visible) => {
  if (visible) {
    form.targetDate = ''
    loading.value = false
  }
})

const closeDialog = () => {
  emit('update:visible', false)
}

const handleConfirm = async () => {
  if (!form.targetDate) {
    ElMessage.warning('请选择转移日期')
    return
  }
  const brxxId = props.sample?.brxx_id || props.sample?.id
  if (!brxxId) {
    ElMessage.error('未找到需要转移的报告')
    return
  }

  loading.value = true
  try {
    const { data } = await transferReportDate(brxxId, form.targetDate)
    if (!data?.success) {
      ElMessage.error(data?.message || '报告转移失败')
      return
    }
    ElMessage.success(data.message || `报告已转移至 ${form.targetDate}`)
    emit('confirm', { targetDate: form.targetDate })
    closeDialog()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '报告转移失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.transfer-tip {
  padding: 10px 12px;
  border: 1px solid #d9ecff;
  border-radius: 4px;
  background: #f4f8ff;
  color: #606266;
  font-size: 13px;
  line-height: 1.5;
}
</style>
