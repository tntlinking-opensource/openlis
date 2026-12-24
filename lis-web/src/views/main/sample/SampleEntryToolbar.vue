<template>
  <div class="toolbar workstation-toolbar" role="toolbar" aria-label="检验工作站工具栏">
    <div class="toolbar-context">
      <el-select
        :model-value="groupCode"
        size="small"
        filterable
        placeholder="生化组"
        class="context-select"
        @update:model-value="emit('update:groupCode', $event)"
      >
        <el-option
          v-for="item in groupOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>

      <el-select
        :model-value="instrumentId"
        size="small"
        filterable
        placeholder="选择仪器"
        class="context-select instrument-select"
        @update:model-value="emit('update:instrumentId', $event)"
      >
        <el-option
          v-for="item in instrumentOptions"
          :key="item.sb_djid"
          :label="item.sbmc || item.sbbm"
          :value="item.sb_djid"
        />
      </el-select>

      <el-input
        :model-value="barcode"
        size="small"
        clearable
        placeholder="扫描条码号"
        class="barcode-input"
        @update:model-value="emit('update:barcode', $event)"
        @keyup.enter="emit('scan-barcode', barcode)"
      />

      <el-date-picker
        :model-value="entryDate"
        type="date"
        size="small"
        value-format="YYYY-MM-DD"
        placeholder="录入日期"
        class="date-input"
        @update:model-value="emit('update:entryDate', $event)"
      />
    </div>

    <div class="toolbar-actions">
      <button class="tb-btn tb-primary" type="button" @click="emit('new')">
        <span class="tb-text">常规检验</span>
      </button>
      <button class="tb-btn tb-success" type="button" @click="emit('save')">
        <span class="tb-text">保存</span>
      </button>
      <button class="tb-btn" type="button" @click="emit('inspect')">
        <span class="tb-text">检验</span>
      </button>
      <button class="tb-btn" type="button" @click="emit('review')">
        <span class="tb-text">复审</span>
      </button>
      <button class="tb-btn" type="button" @click="emit('cancel-review')">
        <span class="tb-text">撤审</span>
      </button>
      <button class="tb-btn" type="button" @click="emit('print')">
        <span class="tb-text">打印</span>
      </button>
      <button class="tb-btn" type="button" @click="emit('batch')">
        <span class="tb-text">批处理</span>
      </button>
      <el-dropdown trigger="click" @command="emit('more', $event)">
        <button class="tb-btn" type="button">
          <span class="tb-text">更多</span>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="add-project">添加项目</el-dropdown-item>
            <el-dropdown-item command="find">查找</el-dropdown-item>
            <el-dropdown-item command="refresh">刷新</el-dropdown-item>
            <el-dropdown-item command="extract">提取</el-dropdown-item>
            <el-dropdown-item command="generate-qc-samples">生成质控品</el-dropdown-item>
            <el-dropdown-item command="lock">锁定</el-dropdown-item>
            <el-dropdown-item command="report-query">报告查询</el-dropdown-item>
            <el-dropdown-item command="close">关闭</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <div class="review-status">
      <button
        class="reviewer-trigger"
        type="button"
        title="设置初审人和复审人"
        @click="emit('change-reviewer')"
      >
        初审人：<strong>{{ firstReviewer?.name || firstReviewer?.code || '当前操作人' }}</strong>
      </button>
      <button
        class="reviewer-trigger"
        type="button"
        title="设置初审人和复审人"
        @click="emit('change-reviewer')"
      >
        复审人：<strong>{{ secondReviewer?.name || secondReviewer?.code || '当前操作人' }}</strong>
      </button>
    </div>
  </div>
</template>

<script setup>
defineProps({
  groupOptions: { type: Array, default: () => [] },
  instrumentOptions: { type: Array, default: () => [] },
  groupCode: { type: [String, Number], default: '' },
  instrumentId: { type: [String, Number], default: null },
  barcode: { type: String, default: '' },
  entryDate: { type: String, default: '' },
  firstReviewer: { type: Object, default: () => ({}) },
  secondReviewer: { type: Object, default: () => ({}) }
})

const emit = defineEmits([
  'update:groupCode',
  'update:instrumentId',
  'update:barcode',
  'update:entryDate',
  'scan-barcode',
  'new',
  'save',
  'inspect',
  'review',
  'cancel-review',
  'print',
  'batch',
  'more',
  'change-reviewer'
])
</script>

<style scoped>
.toolbar {
  border-bottom: 1px solid #e4e7ed;
  background: #fafafa;
}

.workstation-toolbar {
  min-height: 52px;
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 10px;
  background: #ffffff;
  border-bottom: 1px solid #dfe6ee;
}

.toolbar-context {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 650px;
}

.toolbar-context .context-select {
  width: 150px;
}

.toolbar-context .instrument-select {
  width: 210px;
}

.toolbar-context .barcode-input {
  width: 220px;
}

.toolbar-context .date-input {
  width: 150px;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.toolbar-actions .tb-btn {
  flex-direction: row;
}

.review-status {
  margin-left: auto;
  display: flex;
  gap: 18px;
  white-space: nowrap;
  color: #66758a;
  font-size: 12px;
}

.review-status strong {
  color: #1f6fbf;
  font-weight: 600;
}

.reviewer-trigger {
  padding: 2px 0;
  border: 0;
  background: transparent;
  color: #66758a;
  font: inherit;
  cursor: pointer;
}

.reviewer-trigger:hover {
  color: #1a73e8;
}

.reviewer-trigger:hover strong {
  text-decoration: underline;
}

.toolbar-legacy {
  height: 48px;
  flex: 0 0 48px;
  background: #ffffff;
  display: flex;
  align-items: stretch;
  padding: 4px 8px;
  gap: 4px;
  overflow: hidden;
  border-bottom: 1px solid #e4e7ed;
}

.tb-sep {
  width: 1px;
  margin: 4px 8px;
  background: #e4e7ed;
}

.tb-btn {
  padding: 4px 12px;
  height: 36px;
  border: 1px solid #e4e7ed;
  background: #ffffff;
  border-radius: 4px;
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  gap: 6px;
  cursor: pointer;
  font-size: 12px;
  color: #606266;
  transition: all 0.2s;
}

.tb-btn:hover {
  background: #f5f7fa;
  border-color: #1a73e8;
  color: #1a73e8;
}

.tb-btn:active {
  background: #ecf5ff;
}

.tb-btn.tb-disabled,
.tb-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  background: #f5f7fa;
}

.tb-btn.tb-disabled:hover,
.tb-btn:disabled:hover {
  border-color: #e4e7ed;
  color: #606266;
  background: #f5f7fa;
}

.tb-btn.tb-disabled:active,
.tb-btn:disabled:active {
  transform: none;
}

.tb-btn.tb-primary {
  background: linear-gradient(#d8ecff 0%, #c9e4ff 55%, #b7d7f0 100%);
}

.tb-btn.tb-success {
  background: linear-gradient(#dff6e5 0%, #cfeedd 55%, #bfe4cf 100%);
}

.tb-icon {
  width: 26px;
  height: 26px;
  display: inline-block;
  border-radius: 4px;
  background-color: #ffffff;
  border: 1px solid rgba(0, 0, 0, 0.1);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.9) inset,
    0 1px 2px rgba(0, 0, 0, 0.1);
  position: relative;
}

.tb-text {
  font-size: 11px;
  line-height: 12px;
  color: #0b1b2b;
  white-space: nowrap;
}

.tb-icon::before,
.tb-icon::after {
  content: "";
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
}

.i-find::before {
  width: 12px;
  height: 12px;
  border: 2px solid #2d6fb8;
  border-radius: 50%;
  transform: translate(-60%, -60%);
}

.i-find::after {
  width: 8px;
  height: 2px;
  background: #2d6fb8;
  transform: translate(4px, 6px) rotate(45deg);
  border-radius: 1px;
}

.i-refresh::before {
  width: 14px;
  height: 14px;
  border: 2px solid transparent;
  border-top-color: #2d6fb8;
  border-right-color: #2d6fb8;
  border-radius: 50%;
  transform: translate(-50%, -50%) rotate(20deg);
}

.i-refresh::after {
  width: 0;
  height: 0;
  border-left: 5px solid #2d6fb8;
  border-top: 4px solid transparent;
  border-bottom: 4px solid transparent;
  transform: translate(6px, -4px) rotate(20deg);
}

.i-add::before {
  width: 14px;
  height: 14px;
  background: linear-gradient(#3aa0ff, #1f6fd1);
  border-radius: 3px;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.08) inset;
}

.i-add::after {
  width: 10px;
  height: 10px;
  background:
    linear-gradient(#fff, #fff) center/2px 10px no-repeat,
    linear-gradient(#fff, #fff) center/10px 2px no-repeat;
}

.i-save::before {
  width: 16px;
  height: 14px;
  background: #2d6fb8;
  border-radius: 2px;
  transform: translate(-50%, -55%);
}

.i-save::after {
  width: 12px;
  height: 6px;
  background: #ffffff;
  border-radius: 1px;
  transform: translate(-50%, 2px);
}

.i-undo::before {
  width: 0;
  height: 0;
  border-right: 10px solid #2d6fb8;
  border-top: 7px solid transparent;
  border-bottom: 7px solid transparent;
  transform: translate(-2px, -2px);
}

.i-undo::after {
  width: 10px;
  height: 2px;
  background: #2d6fb8;
  transform: translate(4px, 6px);
  border-radius: 1px;
}

.i-test::before {
  width: 10px;
  height: 16px;
  border: 2px solid #2d6fb8;
  border-top: none;
  border-radius: 0 0 4px 4px;
  transform: translate(-50%, -45%);
}

.i-test::after {
  width: 10px;
  height: 6px;
  background: rgba(255, 87, 34, 0.75);
  transform: translate(-50%, 3px);
  border-radius: 0 0 3px 3px;
}

.i-check::before {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: #e9f3ff;
  border: 2px solid #2d6fb8;
}

.i-check::after {
  width: 8px;
  height: 4px;
  border-left: 2px solid #2d6fb8;
  border-bottom: 2px solid #2d6fb8;
  transform: translate(-40%, -10%) rotate(-45deg);
}

.i-review::before {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 2px solid #2d6fb8;
}

.i-review::after {
  width: 6px;
  height: 6px;
  border-left: 2px solid #2d6fb8;
  border-bottom: 2px solid #2d6fb8;
  transform: translate(-10%, -10%) rotate(45deg);
}

.i-extract::before {
  width: 14px;
  height: 2px;
  background: #2d6fb8;
  transform: translate(-50%, 6px);
  border-radius: 1px;
}

.i-extract::after {
  width: 0;
  height: 0;
  border-top: 10px solid #2d6fb8;
  border-left: 6px solid transparent;
  border-right: 6px solid transparent;
  transform: translate(-50%, -2px);
}

.i-lock::before {
  width: 14px;
  height: 10px;
  border: 2px solid #2d6fb8;
  border-radius: 2px;
  transform: translate(-50%, -20%);
}

.i-lock::after {
  width: 10px;
  height: 8px;
  border: 2px solid #2d6fb8;
  border-bottom: none;
  border-radius: 10px 10px 0 0;
  transform: translate(-50%, -10px);
}

.i-report-search::before {
  width: 12px;
  height: 16px;
  background: #ffffff;
  border: 1px solid rgba(45, 111, 184, 0.7);
  border-radius: 2px;
  box-shadow: 0 0 0 2px rgba(45, 111, 184, 0.12) inset;
  transform: translate(-55%, -45%);
}

.i-report-search::after {
  width: 8px;
  height: 8px;
  border: 2px solid #2d6fb8;
  border-radius: 50%;
  transform: translate(6px, 4px);
  box-shadow: 6px 6px 0 -5px #2d6fb8;
}

.i-print::before {
  width: 16px;
  height: 8px;
  background: #2d6fb8;
  border-radius: 2px;
  transform: translate(-50%, 0);
}

.i-print::after {
  width: 14px;
  height: 10px;
  background: #ffffff;
  border: 1px solid rgba(0, 0, 0, 0.12);
  border-radius: 2px;
  transform: translate(-50%, -10px);
}

.i-close::before {
  width: 14px;
  height: 14px;
  background:
    linear-gradient(#d12b2b, #d12b2b) center/2px 14px no-repeat,
    linear-gradient(#d12b2b, #d12b2b) center/14px 2px no-repeat;
  transform: translate(-50%, -50%) rotate(45deg);
}

.i-close::after {
  width: 16px;
  height: 16px;
  border-radius: 3px;
  border: 1px solid rgba(209, 43, 43, 0.35);
  background: rgba(255, 235, 238, 0.6);
  z-index: -1;
}

.i-360::before {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 3px solid #2d6fb8;
  border-right-color: transparent;
}

.i-360::after {
  width: 0;
  height: 0;
  border-left: 6px solid #2d6fb8;
  border-top: 4px solid transparent;
  border-bottom: 4px solid transparent;
  transform: translate(8px, -6px) rotate(20deg);
}

.i-calendar::before {
  width: 16px;
  height: 14px;
  background: #ffffff;
  border: 2px solid #2d6fb8;
  border-radius: 2px;
  transform: translate(-50%, -45%);
  box-shadow: 0 -6px 0 0 rgba(45, 111, 184, 0.25) inset;
}

.i-calendar::after {
  width: 14px;
  height: 2px;
  background: #2d6fb8;
  transform: translate(-50%, -12px);
  border-radius: 1px;
}
</style>
