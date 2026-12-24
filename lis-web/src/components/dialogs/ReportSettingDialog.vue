<template>
  <el-dialog
    :model-value="modelValue"
    @update:modelValue="$emit('update:modelValue', $event)"
    fullscreen
    class="report-designer-dialog"
    :close-on-click-modal="false"
    append-to-body
    destroy-on-close
  >
    <div style="display:flex;gap:12px;height:calc(100vh - 92px);min-height:600px;">
      <!-- 左侧：模板列表 -->
      <div v-show="templateListVisible" style="width:200px;flex:0 0 200px;border:1px solid #dcdfe6;border-radius:4px;padding:8px;display:flex;flex-direction:column;overflow-y:auto;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
          <span style="font-size:12px;color:#909399;font-weight:bold;">模板列表</span>
          <el-button
            v-if="selectedTemplateIds.length > 0"
            size="mini"
            type="danger"
            @click="batchDeleteTemplates"
          >删除({{ selectedTemplateIds.length }})</el-button>
        </div>
        <el-radio-group v-model="templateCategory" size="small" style="margin-bottom:8px;" @change="handleTemplateCategoryChange">
          <el-radio-button label="REPORT">检验报告</el-radio-button>
          <el-radio-button label="BARCODE">条码模板</el-radio-button>
        </el-radio-group>
        <el-button
          v-if="currentTemplateId && templateCategory === 'BARCODE'"
          size="small"
          type="success"
          plain
          style="margin-bottom:8px;"
          @click="enableCurrentTemplate"
        >启用为条码模板</el-button>
        <div style="flex:1;overflow-y:auto;border:1px solid #ebeef5;border-radius:4px;">
          <div
            v-for="t in templateList"
            :key="t.template_id"
            style="padding:8px 12px;cursor:pointer;border-bottom:1px solid #f5f7fa;font-size:12px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;display:flex;align-items:center;"
            :style="currentTemplateId === t.template_id ? 'background:#ecf5ff;color:#409eff;font-weight:bold;' : 'background:white;'"
          >
            <el-checkbox
              :model-value="selectedTemplateIds.includes(t.template_id)"
              @change="toggleTemplateSelect(t.template_id)"
              @click.stop
              style="margin-right:8px;"
            />
            <span @click="onTemplateChange(t.template_id)" style="flex:1;overflow:hidden;text-overflow:ellipsis;">
              {{ t.template_name }}
            </span>
          </div>
          <div v-if="templateList.length === 0" style="padding:20px;text-align:center;color:#909399;font-size:12px;">
            暂无模板
          </div>
        </div>
        <div v-if="currentTemplateId" style="margin-top:8px;border-top:1px solid #ebeef5;padding-top:8px;">
          <div style="font-size:12px;color:#909399;margin-bottom:4px;">关联仪器</div>
          <div style="font-size:11px;color:#c0c4cc;margin-bottom:4px;">可多选，一个模板可绑定多台仪器</div>
          <el-select v-model="templateSbDjidList" multiple collapse-tags placeholder="通用模板" clearable size="small" style="width:100%;" @change="handleTemplateInstrumentChange">
            <el-option v-for="d in deviceList" :key="d.sb_djid" :value="d.sb_djid" :label="d.sbmc" />
          </el-select>
        </div>
        <div v-if="currentTemplateId" style="margin-top:8px;border-top:1px solid #ebeef5;padding-top:8px;">
          <div style="font-size:12px;color:#909399;margin-bottom:4px;">报告编号</div>
          <el-input v-model="templateBgbh" placeholder="报告编号" size="small" style="width:100%;" />
        </div>
        <div v-if="currentTemplateId" style="margin-top:8px;border-top:1px solid #ebeef5;padding-top:8px;">
          <div style="font-size:12px;color:#909399;margin-bottom:4px;">报告名称</div>
          <el-input v-model="templateBgmc" placeholder="报告名称" size="small" style="width:100%;" />
        </div>
        <div style="margin-top:8px;border-top:1px solid #ebeef5;padding-top:8px;">
          <div style="font-size:12px;color:#909399;margin-bottom:4px;">纸张/版式</div>
          <el-select v-model="pageSize" size="small" style="width:100%;" @change="handlePageSizeChange">
            <el-option label="A4 纵向单列" value="A4" />
            <el-option label="A5 横向双列" value="A5_LANDSCAPE" />
            <el-option label="A5 纵向" value="A5" />
            <el-option v-if="templateCategory === 'BARCODE'" label="自定义纸张" value="CUSTOM" />
          </el-select>
          <div v-if="templateCategory === 'BARCODE' && pageSize === 'CUSTOM'" style="display:grid;grid-template-columns:64px 1fr;gap:6px;align-items:center;margin-top:6px;">
            <span style="font-size:12px;color:#606266;">宽度mm</span>
            <el-input-number v-model="paperWidthMm" :min="10" :max="300" :step="1" size="small" controls-position="right" style="width:100%;" />
            <span style="font-size:12px;color:#606266;">高度mm</span>
            <el-input-number v-model="paperHeightMm" :min="10" :max="300" :step="1" size="small" controls-position="right" style="width:100%;" />
          </div>
        </div>
        <div style="margin-top:8px;border-top:1px solid #ebeef5;padding-top:8px;">
          <div style="font-size:12px;color:#909399;margin-bottom:6px;">纸张边距（毫米）</div>
          <div style="display:grid;grid-template-columns:56px 1fr;gap:6px;align-items:center;">
            <span style="font-size:12px;color:#606266;">上边距</span>
            <el-input-number v-model="pageMargin.top" :min="0" :max="50" :step="1" size="small" controls-position="right" style="width:100%;" />
            <span style="font-size:12px;color:#606266;">下边距</span>
            <el-input-number v-model="pageMargin.bottom" :min="0" :max="50" :step="1" size="small" controls-position="right" style="width:100%;" />
            <span style="font-size:12px;color:#606266;">左边距</span>
            <el-input-number v-model="pageMargin.left" :min="0" :max="50" :step="1" size="small" controls-position="right" style="width:100%;" />
            <span style="font-size:12px;color:#606266;">右边距</span>
            <el-input-number v-model="pageMargin.right" :min="0" :max="50" :step="1" size="small" controls-position="right" style="width:100%;" />
          </div>
          <div style="display:flex;flex-wrap:wrap;gap:4px;margin-top:8px;">
            <el-button size="small" @click="resetMargin">无边距</el-button>
            <el-button size="small" @click="applyMarginPreset(5)">5mm</el-button>
            <el-button size="small" @click="applyMarginPreset(10)">10mm</el-button>
            <el-button size="small" @click="applyMarginPreset(15)">15mm</el-button>
          </div>
        </div>
      </div>

      <!-- 中间：组件面板 -->
      <div style="width:220px;border:1px solid #dcdfe6;border-radius:4px;padding:8px;overflow-y:auto;display:flex;flex-direction:column;">
        <el-button size="small" type="warning" icon="MagicStick" @click="autoFill" style="width:100%;margin-bottom:12px;">智能填充</el-button>
        <el-button size="small" type="success" @click="autoFillA5DoubleColumn" style="width:100%;margin-bottom:12px;">生成 A5 双列带图模板</el-button>
        <h4 style="margin:0 0 12px 0;font-size:14px;color:#303133;text-align:left;">组件库</h4>

        <!-- 基础组件 -->
        <div style="margin-bottom:12px;text-align:left;">
          <div style="font-size:12px;color:#909399;margin-bottom:6px;">基础组件</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;">
            <el-button size="small" type="primary" plain @click="addComponent('title')">标题</el-button>
            <el-button size="small" type="primary" plain @click="addComponent('subtitle')">副标题</el-button>
            <el-button size="small" type="primary" plain @click="addComponent('divider')">分隔线</el-button>
            <el-button size="small" type="primary" plain @click="addComponent('space')">间距</el-button>
          </div>
        </div>

        <!-- 信息组件 -->
        <div style="margin-bottom:12px;text-align:left;">
          <div style="font-size:12px;color:#909399;margin-bottom:6px;">信息字段</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;">
            <el-button size="small" @click="addComponent('field', {label:'患者姓名', field:'patientName'})">患者姓名</el-button>
            <el-button size="small" @click="addComponent('field', {label:'性别', field:'gender'})">性别</el-button>
            <el-button size="small" @click="addComponent('field', {label:'年龄', field:'age'})">年龄</el-button>
            <el-button size="small" @click="addComponent('field', {label:'科室', field:'department'})">科室</el-button>
            <el-button size="small" @click="addComponent('field', {label:'床号', field:'bedNo'})">床号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'住院号', field:'inpatientNo'})">住院号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'标本类型', field:'specimenType'})">标本类型</el-button>
            <el-button size="small" @click="addComponent('field', {label:'标本', field:'specimen'})">标本</el-button>
            <el-button size="small" @click="addComponent('field', {label:'病历号', field:'medicalRecordNo'})">病历号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'病区', field:'ward'})">病区</el-button>
            <el-button size="small" @click="addComponent('field', {label:'样本条码', field:'sampleBarcode'})">样本条码</el-button>
            <el-button size="small" @click="addComponent('field', {label:'检测号', field:'testNo'})">检测号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'采集时间', field:'collectTime'})">采集时间</el-button>
            <el-button size="small" @click="addComponent('field', {label:'接收时间', field:'receiveTime'})">接收时间</el-button>
            <el-button size="small" @click="addComponent('field', {label:'检验项目', field:'testItems'})">检验项目</el-button>
            <el-button size="small" @click="addComponent('field', {label:'临床诊断', field:'diagnosis'})">临床诊断</el-button>
            <el-button size="small" @click="addComponent('field', {label:'备注', field:'remarks'})">备注</el-button>
            <el-button size="small" @click="addComponent('field', {label:'申请医生', field:'requestDoctor'})">申请医生</el-button>
            <el-button size="small" @click="addComponent('field', {label:'检验者', field:'inspector'})">检验者</el-button>
            <el-button size="small" @click="addComponent('field', {label:'复核者', field:'reviewer'})">复核者</el-button>
            <el-button size="small" @click="addComponent('field', {label:'报告时间', field:'reportTime'})">报告时间</el-button>
          </div>
          <el-divider style="margin:8px 0;" />
          <div style="font-size:11px;color:#909399;margin-bottom:4px;">自定义字段</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;margin-bottom:4px;">
            <el-input v-model="customField.label" size="small" placeholder="显示名称" />
            <el-input v-model="customField.field" size="small" placeholder="字段名" />
          </div>
          <el-button size="small" type="primary" @click="addCustomField" style="width:100%;">添加自定义字段</el-button>
        </div>

        <!-- 表格组件 -->
        <div style="margin-bottom:12px;text-align:left;">
          <div style="font-size:12px;color:#909399;margin-bottom:6px;">检验结果表格</div>
          <el-button size="small" type="success" @click="addComponent('resultTable')" style="width:100%;margin-bottom:4px;">添加结果表格</el-button>
          <el-button size="small" type="success" @click="addComponent('doubleColumnResultTable')" style="width:100%;margin-bottom:4px;">添加双列结果表</el-button>
          <el-button size="small" type="info" @click="resultEditorVisible = true" style="width:100%;">编辑结果数据 ({{resultRows.length}}条)</el-button>
        </div>

        <!-- 页脚组件 -->
        <div style="margin-bottom:12px;text-align:left;">
          <div style="font-size:12px;color:#909399;margin-bottom:6px;">页脚组件</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;">
            <el-button size="small" type="warning" plain @click="addComponent('footerNote')">备注</el-button>
            <el-button size="small" type="warning" plain @click="addComponent('footerInfo')">医院信息</el-button>
            <el-button size="small" type="warning" plain @click="addComponent('signLinePair')">签名对</el-button>
          </div>
        </div>

        <!-- 图片组件 -->
        <div style="margin-bottom:12px;text-align:left;">
          <div style="font-size:12px;color:#909399;margin-bottom:6px;">图片组件</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;margin-bottom:4px;">
            <el-button size="small" @click="addComponent('image', {src:'hospitalLogo', label:'医院图标'})">医院图标</el-button>
            <el-button size="small" @click="addComponent('image', {src:'doctorSignature', label:'系统签名'})">系统签名</el-button>
            <el-button size="small" type="success" @click="addComponent('image', {srcType:'field', field:'firstAuditSignature', label:'初审电子签'})">初审电子签</el-button>
            <el-button size="small" type="success" @click="addComponent('image', {srcType:'field', field:'finalAuditSignature', label:'复审电子签'})">复审电子签</el-button>
            <el-button size="small" type="success" @click="addComponent('image', {srcType:'field', field:'chartWbc', label:'WBC 图形'})">WBC 图形</el-button>
            <el-button size="small" type="success" @click="addComponent('image', {srcType:'field', field:'chartRbc', label:'RBC 图形'})">RBC 图形</el-button>
            <el-button size="small" type="success" @click="addComponent('image', {srcType:'field', field:'chartPlt', label:'PLT 图形'})">PLT 图形</el-button>
            <el-button size="small" type="success" @click="addComponent('image', {srcType:'field', field:'chartImage', label:'检验图形'})">动态图形</el-button>
            <el-button size="small" @click="addComponent('image', {src:'hospitalSeal', label:'医院印章'})">医院印章</el-button>
          </div>
          <input type="file" ref="imageUpload" accept="image/*" style="display:none" @change="handleImageUpload" />
          <el-button size="small" type="primary" @click="$refs.imageUpload.click()" style="width:100%;">上传本地图片</el-button>
        </div>

        <div v-if="templateCategory === 'BARCODE'" style="margin-bottom:12px;text-align:left;">
          <div style="font-size:12px;color:#909399;margin-bottom:6px;">条码模板组件</div>
          <el-button size="small" type="success" @click="addComponent('barcode', {field:'barcode', label:'条形码', width:180, height:60})" style="width:100%;margin-bottom:6px;">条形码</el-button>
          <div style="font-size:11px;color:#909399;margin-bottom:6px;">使用“条码号”生成 Code128 条形码</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;">
            <el-button size="small" @click="addComponent('field', {label:'条码号', field:'barcode'})">条码号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'样本号', field:'sampleNo'})">样本号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'患者姓名', field:'patientName'})">患者姓名</el-button>
            <el-button size="small" @click="addComponent('field', {label:'性别', field:'gender'})">性别</el-button>
            <el-button size="small" @click="addComponent('field', {label:'年龄', field:'age'})">年龄</el-button>
            <el-button size="small" @click="addComponent('field', {label:'科室', field:'department'})">科室</el-button>
            <el-button size="small" @click="addComponent('field', {label:'床号', field:'bedNo'})">床号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'标本类型', field:'specimen'})">标本类型</el-button>
            <el-button size="small" @click="addComponent('field', {label:'申请时间', field:'applicationTime'})">申请时间</el-button>
            <el-button size="small" @click="addComponent('field', {label:'采样时间', field:'collectionTime'})">采样时间</el-button>
            <el-button size="small" @click="addComponent('field', {label:'住院号', field:'inpatientNo'})">住院号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'门诊号', field:'outpatientNo'})">门诊号</el-button>
            <el-button size="small" @click="addComponent('field', {label:'医嘱项目', field:'orderItems', width:300, height:60, wrapText:true})">医嘱项目</el-button>
          </div>
        </div>

        <!-- 保存等操作已移到画布顶部工具栏，隐藏模板列表后仍可操作 -->
      </div>

      <!-- 中间：设计画布 -->
      <div style="flex:1;border:1px solid #dcdfe6;border-radius:4px;display:flex;flex-direction:column;overflow:hidden;">
        <!-- 画布工具栏：固定单行，窗口过窄时横向滚动而不是换行 -->
        <div style="padding:8px 12px;background:#f5f7fa;border-bottom:1px solid #dcdfe6;display:flex;align-items:center;gap:8px;flex-wrap:nowrap;overflow-x:auto;">
          <el-button size="small" style="flex:0 0 auto;" @click="templateListVisible = !templateListVisible">{{ templateListVisible ? '隐藏模板列表' : '显示模板列表' }}</el-button>
          <el-divider direction="vertical" style="flex:0 0 auto;" />
          <el-button size="small" style="flex:0 0 auto;" type="success" @click="handleSave" :disabled="!currentTemplateId">保存模板</el-button>
          <el-button size="small" style="flex:0 0 auto;" type="primary" @click="handleSaveAsNew">另存为新模板</el-button>
          <el-button size="small" style="flex:0 0 auto;" type="warning" @click="clearAll">清空</el-button>
          <el-divider direction="vertical" style="flex:0 0 auto;" />
          <el-button size="small" style="flex:0 0 auto;" @click="zoomOut" :disabled="canvasZoom <= 0.5">缩小</el-button>
          <span style="font-size:12px;min-width:50px;text-align:center;flex:0 0 auto;">{{ Math.round(canvasZoom * 100) }}%</span>
          <el-button size="small" style="flex:0 0 auto;" @click="zoomIn" :disabled="canvasZoom >= 2">放大</el-button>
          <el-button size="small" style="flex:0 0 auto;" @click="canvasZoom = 1">100%</el-button>
          <el-divider direction="vertical" style="flex:0 0 auto;" />
          <el-button size="small" style="flex:0 0 auto;" type="primary" @click="handlePreview">预览PDF</el-button>
          <el-button size="small" style="flex:0 0 auto;" @click="selectAllComponents" :disabled="components.length === 0">全选</el-button>
          <el-button size="small" style="flex:0 0 auto;" @click="clearSelection" :disabled="selectedIndices.length === 0">取消选择</el-button>
          <template v-if="isSingleSelection && currentComponent?.type === 'image'">
            <el-divider direction="vertical" style="flex:0 0 auto;" />
            <span style="font-size:12px;color:#909399;flex:0 0 auto;">图片缩放：</span>
            <el-button size="small" style="flex:0 0 auto;" @click="zoomImageIn" icon="Plus">放大</el-button>
            <el-button size="small" style="flex:0 0 auto;" @click="zoomImageOut" icon="Minus">缩小</el-button>
            <span style="font-size:12px;min-width:50px;text-align:center;flex:0 0 auto;">{{ currentComponent?.width || 100 }}px</span>
          </template>
        </div>
        <div class="design-canvas-viewport" style="flex:1;padding:10px;overflow:auto;background:#e8e8e8;">
          <div class="design-canvas-scale" :style="canvasScaleStyle">
            <div
              :class="['design-canvas', { 'is-interacting': isCanvasInteracting }]"
              :style="canvasStyle"
              @click="handleCanvasClick"
              @mousedown="resetDragFlag"
            >
            <div class="canvas-content" :style="canvasContentStyle">
            <div v-if="components.length === 0" style="text-align:center;color:#c0c4cc;padding:100px 0;">
              <p style="font-size:16px;">点击左侧按钮添加组件</p>
              <p style="font-size:12px;margin-top:8px;">或使用"智能填充"自动生成模板</p>
            </div>

            <div v-for="(comp, index) in components" :key="index"
              :class="['canvas-item', {selected: selectedIndices.includes(index), primary: selectedComponent === index, 'image-component': comp.type === 'image'}]"
              :style="getCompStyle(comp)"
              @click.stop="selectComponent(index, $event)"
              @mousedown="startCompDrag($event, index)"
              @mouseenter="hoveredComponent = index"
              @mouseleave="hoveredComponent = -1"
              >
              <!-- 标题 -->
              <template v-if="comp.type === 'title'">
                <div :style="getTextStyle(comp, 20)">
                  {{ comp.text || '报告标题' }}
                </div>
              </template>

              <!-- 副标题 -->
              <template v-else-if="comp.type === 'subtitle'">
                <div :style="getTextStyle(comp, 14)">
                  {{ comp.text || '副标题' }}
                </div>
              </template>

              <!-- 分隔线 -->
              <template v-else-if="comp.type === 'divider'">
                <div v-if="(comp.orientation || 'horizontal') === 'horizontal'" style="width:100%;">
                  <hr style="border:none;border-top:1px solid #333;margin:0;"/>
                </div>
                <div v-else :style="{height:(comp.height || 80)+'px',display:'flex',justifyContent:'center'}">
                  <div style="height:100%;border-left:1px solid #333;"></div>
                </div>
              </template>

              <!-- 间距 -->
              <template v-else-if="comp.type === 'space'">
                <div :style="{height: (comp.height || 20) + 'px'}"></div>
              </template>

              <!-- 字段 -->
              <template v-else-if="comp.type === 'field'">
                <span :style="getTextStyle(comp, 12)">
                  <span v-if="comp.showLabel" :style="{ color: comp.labelColor || '#666' }">{{ comp.label }}：</span>
                  <span>【{{ comp.field }}】</span>
                </span>
              </template>

              <!-- 结果表格 -->
              <template v-else-if="comp.type === 'resultTable'">
                <div :style="{width:'100%',overflowX:'auto',overflowY:'hidden',maxHeight:resolveResultTableHeight(comp)+'px'}">
                  <table :style="{width:getTableDisplayWidth(comp)+'px',minWidth:getTableMinWidth(comp)+'px',tableLayout:'fixed',borderCollapse:'collapse',margin:'6px 0'}">
                    <thead>
                      <tr>
                        <th
                          v-for="(column, columnIndex) in getTableColumns(comp)"
                          :key="columnIndex"
                          :style="{...getTableCellStyle(column),...getResultTableFontObject(comp,10),borderBottom:'1px solid #333',padding:'3px 4px'}"
                        >
                          {{ column.label }}
                        </th>
                      </tr>
                    </thead>
                    <tbody>
                      <template v-for="ri in Math.max(getResultTablePreviewRows(comp).length, 1)" :key="ri">
                        <tr v-if="getTableComboHeader(ri - 1)">
                          <td :colspan="getTableColumns(comp).length" :style="{...getResultTableFontObject(comp,9,'bold'),background:'#f5f7fa',color:'#303133',padding:'3px 4px 3px 0',textAlign:'left'}">
                            {{ getTableComboHeader(ri - 1) }}
                          </td>
                        </tr>
                        <tr>
                          <td
                            v-for="(column, columnIndex) in getTableColumns(comp)"
                            :key="columnIndex"
                            :style="{...getTableCellStyle(column),...getResultTableFontObject(comp,9),padding:'2px 4px'}"
                          >
                            {{ getTableRowValue(getResultTablePreviewRows(comp)[ri - 1], column, ri - 1) }}
                          </td>
                        </tr>
                      </template>
                    </tbody>
                  </table>
                </div>
              </template>

              <!-- A5 双列结果表格 -->
              <template v-else-if="comp.type === 'doubleColumnResultTable'">
                <div :style="{width:getTableDisplayWidth(comp)+'px',minWidth:getTableMinWidth(comp)*2+'px',maxHeight:resolveResultTableHeight(comp)+'px',overflow:'hidden'}">
                  <div style="display:flex;gap:8px;align-items:flex-start;">
                    <div style="flex:1;min-width:0;overflow:hidden;">
                      <table :style="{width:'100%',tableLayout:'fixed',borderCollapse:'collapse',margin:'4px 0'}">
                        <thead>
                          <tr>
                            <th
                              v-for="(column, columnIndex) in getTableColumns(comp)"
                              :key="'left-header-' + columnIndex"
                              :style="{...getTableCellStyle(column),...getResultTableFontObject(comp,9),borderBottom:'1px solid #333',padding:'2px 3px'}"
                            >
                              {{ column.label }}
                            </th>
                          </tr>
                        </thead>
                        <tbody>
                          <template v-for="ri in Math.max(getDoubleColumnLeftRows(comp).length, 1)" :key="'left-row-' + ri">
                            <tr v-if="getTableComboHeaderForRows(getDoubleColumnLeftRows(comp), ri - 1)">
                              <td :colspan="getTableColumns(comp).length" :style="{...getResultTableFontObject(comp,8,'bold'),background:'#f5f7fa',color:'#303133',padding:'2px 3px 2px 0',textAlign:'left'}">
                                {{ getTableComboHeaderForRows(getDoubleColumnLeftRows(comp), ri - 1) }}
                              </td>
                            </tr>
                            <tr>
                              <td
                                v-for="(column, columnIndex) in getTableColumns(comp)"
                                :key="'left-cell-' + columnIndex"
                                :style="{...getTableCellStyle(column),...getResultTableFontObject(comp,8),padding:'2px 3px'}"
                              >
                                {{ getTableRowValue(getDoubleColumnLeftRows(comp)[ri - 1], column, ri - 1) }}
                              </td>
                            </tr>
                          </template>
                        </tbody>
                      </table>
                    </div>
                    <div style="flex:1;min-width:0;overflow:hidden;">
                      <table :style="{width:'100%',tableLayout:'fixed',borderCollapse:'collapse',margin:'4px 0'}">
                        <thead>
                          <tr>
                            <th
                              v-for="(column, columnIndex) in getTableColumns(comp)"
                              :key="'right-header-' + columnIndex"
                              :style="{...getTableCellStyle(column),...getResultTableFontObject(comp,9),borderBottom:'1px solid #333',padding:'2px 3px'}"
                            >
                              {{ column.label }}
                            </th>
                          </tr>
                        </thead>
                        <tbody>
                          <template v-for="ri in Math.max(getDoubleColumnRightRows(comp).length, 1)" :key="'right-row-' + ri">
                            <tr v-if="getTableComboHeaderForRows(getDoubleColumnRightRows(comp), ri - 1, getLastResultComboName(getDoubleColumnLeftRows(comp)))">
                              <td :colspan="getTableColumns(comp).length" :style="{...getResultTableFontObject(comp,8,'bold'),background:'#f5f7fa',color:'#303133',padding:'2px 3px 2px 0',textAlign:'left'}">
                                {{ getTableComboHeaderForRows(getDoubleColumnRightRows(comp), ri - 1, getLastResultComboName(getDoubleColumnLeftRows(comp))) }}
                              </td>
                            </tr>
                            <tr>
                              <td
                                v-for="(column, columnIndex) in getTableColumns(comp)"
                                :key="'right-cell-' + columnIndex"
                                :style="{...getTableCellStyle(column),...getResultTableFontObject(comp,8),padding:'2px 3px'}"
                              >
                                {{ getTableRowValue(getDoubleColumnRightRows(comp)[ri - 1], column, getDoubleColumnLeftRows(comp).length + ri - 1) }}
                              </td>
                            </tr>
                          </template>
                        </tbody>
                      </table>
                    </div>
                  </div>
                </div>
              </template>

              <!-- 医院信息标题 -->
              <template v-else-if="comp.type === 'hospitalHeader'">
                <div :style="getTextStyle(comp, 20)">
                  {{ comp.text || 'XX医院检验报告' }}
                </div>
              </template>

              <!-- 医院信息 -->
              <template v-else-if="comp.type === 'hospitalInfo'">
                <div :style="getTextStyle(comp, 10)">
                  {{ comp.text || '地址、电话等信息' }}
                </div>
              </template>

              <!-- 患者信息区块标题 -->
              <template v-else-if="comp.type === 'patientInfo'">
                <div :style="{ ...getTextStyle(comp, 13), borderBottom: '1px solid #ddd', paddingBottom: '4px' }">
                  {{ comp.label || '患者信息' }}
                </div>
              </template>

              <!-- 签名区 -->
              <template v-else-if="comp.type === 'signatureBlock'">
                <div style="display:flex;justify-content:space-between;margin-top:20px;padding:0 20px;">
                  <div style="text-align:center;">
                    <div style="margin-bottom:16px;">采样人：________</div>
                    <div>时间：________</div>
                  </div>
                  <div style="text-align:center;">
                    <div style="margin-bottom:16px;">检验人：________</div>
                    <div>时间：________</div>
                  </div>
                  <div style="text-align:center;">
                    <div style="margin-bottom:16px;">审核人：________</div>
                    <div>时间：________</div>
                  </div>
                </div>
              </template>

              <!-- 签名横线组件 -->
              <template v-else-if="comp.type === 'signLine'">
                <div style="display:flex;flex-direction:column;align-items:center;">
                  <div :style="{width:(comp.width||100)+'px',borderBottom:'1px solid #333',marginBottom:'4px'}"></div>
                  <div :style="getTextStyle(comp, 11)">{{ comp.label || '签名' }}</div>
                </div>
              </template>

              <!-- 签名对（一左一右） -->
              <template v-else-if="comp.type === 'signLinePair'">
                <div style="display:flex;justify-content:space-between;padding:0 20px;">
                  <div style="display:flex;flex-direction:column;align-items:center;">
                    <div style="width:120px;border-bottom:1px solid #333;margin-bottom:2px;"></div>
                    <span style="font-size:10px;color:#666;">{{ comp.leftLabel || '检验者签名' }}</span>
                  </div>
                  <div style="display:flex;flex-direction:column;align-items:center;">
                    <div style="width:120px;border-bottom:1px solid #333;margin-bottom:2px;"></div>
                    <span style="font-size:10px;color:#666;">{{ comp.rightLabel || '审核者签名' }}</span>
                  </div>
                </div>
              </template>

              <!-- 备注组件 -->
              <template v-else-if="comp.type === 'footerNote'">
                <div :style="{ ...getTextStyle(comp, 11), padding: '4px 0' }">
                  {{ comp.text || '备注：本检测结果仅对所送检标本负责，如有疑问请在收到报告后3日内提出。' }}
                </div>
              </template>

              <!-- 医院信息页脚 -->
              <template v-else-if="comp.type === 'footerInfo'">
                <div :style="{ ...getTextStyle(comp, 10), padding: '2px 0' }">
                  {{ comp.text || '地址：XX省XX市XX路XX号  电话：XXXX-XXXXXXXX  邮编：XXXXXX' }}
                </div>
              </template>

              <!-- 条码组件 -->
              <template v-else-if="comp.type === 'barcode'">
                <div style="width:100%;height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;border:1px dashed #c0c4cc;background:#fff;box-sizing:border-box;">
                  <div style="height:28px;width:90%;background:repeating-linear-gradient(90deg,#111 0,#111 2px,#fff 2px,#fff 4px,#111 4px,#111 5px,#fff 5px,#fff 8px);"></div>
                  <span style="font-size:11px;color:#606266;margin-top:4px;">{{ comp.label || '条形码' }}：{{ comp.field || 'barcode' }}</span>
                  <span v-if="comp.showBarcodeValue" :style="{fontSize:(comp.barcodeValueFontSize || 10)+'px',color:'#333',marginTop:'2px'}">{{ comp.previewValue || '1234567890' }}</span>
                </div>
              </template>

              <!-- 图片组件 -->
              <template v-else-if="comp.type === 'image'">
                <img v-if="comp.srcType === 'field' && getFieldPreviewSrc(comp)" :src="getFieldPreviewSrc(comp)" :style="{width:(comp.width||220)+'px', height:(comp.height||110)+'px', objectFit:comp.imageFit || 'contain', background:'transparent', filter:comp.signatureBold ? 'drop-shadow(0 0 0.5px rgba(0,0,0,0.95)) contrast(1.15)' : undefined}" draggable="false" />
                <div v-else-if="comp.srcType === 'field'" style="display:flex;flex-direction:column;align-items:center;justify-content:center;border:1px dashed #c0c4cc;background:#fafafa;color:#909399;box-sizing:border-box;" :style="{width:(comp.width||220)+'px', height:(comp.height||110)+'px'}">
                  <span style="font-size:11px;">动态图片：{{ comp.field || 'chartImage' }}</span>
                </div>
                <img v-else-if="comp.src === 'hospitalLogo'" :src="imageStore.hospitalLogo" :style="{width:(comp.width||80)+'px', height:(comp.height||'auto'), objectFit:comp.imageFit || 'contain', background:'transparent', filter:comp.signatureBold ? 'drop-shadow(0 0 0.5px rgba(0,0,0,0.95)) contrast(1.15)' : undefined}" draggable="false" />
                <img v-else-if="comp.src === 'hospitalSeal'" :src="imageStore.hospitalSeal" :style="{width:(comp.width||80)+'px', height:(comp.height||'auto'), objectFit:comp.imageFit || 'contain', background:'transparent', filter:comp.signatureBold ? 'drop-shadow(0 0 0.5px rgba(0,0,0,0.95)) contrast(1.15)' : undefined}" draggable="false" />
                <div v-else style="display:flex;flex-direction:column;align-items:center;">
                  <img :src="uploadedImages[comp.src] || ''" :style="{width:(comp.width||100)+'px', height:(comp.height||'auto'), objectFit:comp.imageFit || 'contain', background:'transparent', filter:comp.signatureBold ? 'drop-shadow(0 0 0.5px rgba(0,0,0,0.95)) contrast(1.15)' : undefined}" draggable="false" />
                  <div v-if="comp.showLabel" style="font-size:11px;color:#999;margin-top:4px;">{{ comp.label }}</div>
                </div>
              </template>

              <!-- 图片缩放手柄 -->
              <template v-if="showImageHandles(index, comp)">
                <span
                  v-for="dir in RESIZE_DIRECTIONS"
                  :key="dir"
                  :class="['resize-handle', 'resize-handle-' + dir]"
                  @mousedown.stop.prevent="startImageResize($event, index, dir)"
                ></span>
              </template>

              <!-- 删除按钮 -->
              <div v-if="hoveredComponent === index" class="delete-btn" @click.stop="deleteComponent(index)">×</div>
            </div>
            </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：组件属性 -->
      <aside class="component-property-panel">
        <div class="property-panel-header">
          <span>组件属性</span>
          <el-tag v-if="multiSelected" size="small" type="warning">已选 {{ selectedComponents.length }} 个</el-tag>
          <el-tag v-else-if="currentComponent" size="small" type="info">{{ selectedComponentLabel }}</el-tag>
        </div>

        <div v-if="!currentComponent" class="property-empty">
          在画布中选中组件后，可设置位置、大小、字体和图片来源；按住 Ctrl 或 Shift 点击可多选，多选后修改会同时应用到所选组件。
        </div>

        <div v-else class="property-panel-body">
          <div v-if="multiSelected" class="property-multi-tip">
            已选 {{ selectedComponents.length }} 个组件，以下修改将同时应用；拖动任一组件可整体移动。
          </div>

          <section class="property-section">
            <div class="property-section-title">位置和大小</div>
            <div class="position-pad">
              <el-button size="small" @click="nudgeComponent(0, -5)">上</el-button>
              <div class="position-pad-middle">
                <el-button size="small" @click="nudgeComponent(-5, 0)">左</el-button>
                <el-button size="small" @click="nudgeComponent(5, 0)">右</el-button>
              </div>
              <el-button size="small" @click="nudgeComponent(0, 5)">下</el-button>
            </div>
            <div class="property-grid">
              <label>左边距</label>
              <el-input-number v-model="editForm.left" :min="0" :step="1" size="small" controls-position="right" placeholder="混合" />
              <label>上边距</label>
              <el-input-number v-model="editForm.top" :min="0" :step="1" size="small" controls-position="right" placeholder="混合" />
              <label>显示宽度</label>
              <el-input-number v-model="editForm.width" :min="0" :step="5" size="small" controls-position="right" placeholder="混合" />
              <label v-if="!isResultTableComponent">显示高度</label>
              <el-input-number v-if="!isResultTableComponent" v-model="editForm.height" :min="0" :step="5" size="small" controls-position="right" placeholder="混合" />
              <label>层级/深度</label>
              <el-input-number v-model="editForm.zIndex" :min="0" :max="99" :step="1" size="small" controls-position="right" placeholder="混合" />
            </div>
          </section>

          <section v-if="isDividerComponent" class="property-section">
            <div class="property-section-title">分割线设置</div>
            <div class="property-grid">
              <label>方向</label>
              <el-radio-group v-model="editForm.orientation" size="small">
                <el-radio-button label="horizontal">横向</el-radio-button>
                <el-radio-button label="vertical">纵向</el-radio-button>
              </el-radio-group>
            </div>
          </section>

          <section v-if="isTextComponent" class="property-section">
            <div v-if="isEditableTextComponent && isSingleSelection" class="property-section">
              <div class="property-section-title">文本内容</div>
              <el-input
                v-model="editForm.text"
                type="textarea"
                :rows="2"
                size="small"
                placeholder="请输入组件显示文本"
              />
            </div>
            <div class="property-section-title">字体设置</div>
            <div class="property-grid">
              <label>字体</label>
              <el-select v-model="editForm.fontFamily" size="small" placeholder="混合">
                <el-option v-for="item in fontFamilyOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <label>字号</label>
              <el-input-number v-model="editForm.fontSize" :min="6" :max="72" :step="1" size="small" controls-position="right" placeholder="混合" />
              <label>字重/深度</label>
              <el-select v-model="editForm.fontWeight" size="small" placeholder="混合">
                <el-option v-for="item in fontWeightOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <label>文字颜色</label>
              <el-color-picker v-model="editForm.color" size="small" />
              <label>对齐方式</label>
              <el-select v-model="editForm.textAlign" size="small" placeholder="混合">
                <el-option label="左对齐" value="left" />
                <el-option label="居中" value="center" />
                <el-option label="右对齐" value="right" />
              </el-select>
              <label>自动换行</label>
              <el-switch v-model="editForm.wrapText" />
            </div>
          </section>

          <section v-if="isFieldComponent" class="property-section">
            <div class="property-section-title">字段设置</div>
            <div class="property-grid">
              <template v-if="isSingleSelection">
                <label>显示名称</label>
                <el-input v-model="editForm.label" size="small" />
                <label>字段代码</label>
                <el-select
                  v-model="editForm.field"
                  size="small"
                  filterable
                  allow-create
                  default-first-option
                  placeholder="选择报告字段"
                >
                  <el-option
                    v-for="item in reportFieldOptions"
                    :key="item.code"
                    :label="`${item.label}（${item.code}）`"
                    :value="item.code"
                  >
                    <div style="display:flex;justify-content:space-between;gap:12px;align-items:center;">
                      <span>{{ item.label }}<small style="color:#909399;margin-left:6px;">{{ item.code }}</small></span>
                      <small style="color:#a8abb2;">{{ item.description }}</small>
                    </div>
                  </el-option>
                </el-select>
              </template>
              <label>显示标签</label>
              <el-switch v-model="editForm.showLabel" />
            </div>
            <div v-if="multiSelected" class="property-tip">
              多选时不显示名称与字段代码，避免覆盖各自的字段绑定。
            </div>
          </section>

          <section v-if="isBarcodeComponent" class="property-section">
            <div class="property-section-title">条形码设置</div>
            <div class="property-grid">
              <label>条码数据源</label>
              <el-select
                v-model="editForm.field"
                size="small"
                filterable
                allow-create
                default-first-option
                placeholder="选择条码数据源"
              >
                <el-option
                  v-for="item in reportFieldOptions"
                  :key="item.code"
                  :label="`${item.label}（${item.code}）`"
                  :value="item.code"
                />
              </el-select>
              <label>条码类型</label>
              <el-input model-value="Code128" disabled size="small" />
              <label>显示号码</label>
              <el-switch v-model="editForm.showBarcodeValue" />
              <label>号码字号</label>
              <el-input-number v-model="editForm.barcodeValueFontSize" :min="6" :max="24" :step="1" size="small" controls-position="right" />
            </div>
            <div class="property-tip">条形码会使用所选数据源的值生成 Code128 条码。</div>
          </section>

          <section v-if="isImageComponent" class="property-section">
            <div class="property-section-title">图片来源</div>
            <el-select
              :model-value="imageSourceValue"
              size="small"
              style="width:100%;"
              placeholder="混合来源"
              @change="handleImageSourceChange"
            >
              <el-option
                v-for="item in imageSourceOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
            <div v-if="isSingleSelection && currentComponent.srcType === 'field'" class="property-tip">
              数据字段：{{ currentComponent.field || 'chartImage' }}
            </div>
            <div v-else-if="multiSelected" class="property-tip">
              选择来源后会同时应用到所选 {{ selectedComponents.length }} 个图片组件。
            </div>
            <div class="property-grid" style="margin-top:8px;">
              <label>图片说明</label>
              <el-input v-model="editForm.label" size="small" />
              <label>显示说明</label>
              <el-switch v-model="editForm.showLabel" />
              <label>锁定纵横比</label>
              <el-switch v-model="editForm.lockRatio" />
              <label>填充方式</label>
              <el-select v-model="editForm.imageFit" size="small" placeholder="自适应">
                <el-option label="自适应" value="contain" />
                <el-option label="拉伸铺满" value="fill" />
                <el-option label="裁剪铺满" value="cover" />
                <el-option label="原始尺寸" value="none" />
              </el-select>
              <label>签名加粗</label>
              <el-switch v-model="editForm.signatureBold" />
              <label>对齐方式</label>
              <el-select v-model="editForm.align" size="small" placeholder="混合">
                <el-option label="左对齐" value="left" />
                <el-option label="居中" value="center" />
                <el-option label="右对齐" value="right" />
              </el-select>
            </div>
          </section>

          <section v-if="isResultTableComponent" class="property-section">
            <div class="property-section-title">结果表设置</div>
            <div class="property-grid">
              <label>表格长度</label>
              <el-input-number v-model="editForm.height" :min="40" :max="1200" :step="10" size="small" controls-position="right" style="width:100%;" />
            </div>
            <div class="property-section-title" style="margin-top:12px;">表格字体</div>
            <div class="property-grid">
              <label>字体</label>
              <el-select v-model="editForm.fontFamily" size="small" placeholder="混合">
                <el-option v-for="item in fontFamilyOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <label>字号</label>
              <el-input-number v-model="editForm.fontSize" :min="6" :max="72" :step="1" size="small" controls-position="right" placeholder="混合" />
              <label>字重</label>
              <el-select v-model="editForm.fontWeight" size="small" placeholder="混合">
                <el-option v-for="item in fontWeightOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </div>
            <div class="property-section-title" style="margin-top:12px;">表格字段</div>
            <div v-if="multiSelected" class="property-tip">
              多选表格时不显示字段编辑，避免覆盖不同表格的字段配置。
            </div>
            <div v-else style="min-height:240px;max-height:480px;overflow-y:auto;border:1px solid #ebeef5;border-radius:4px;padding:8px;">
              <div
                v-for="(column, index) in tableColumns"
                :key="index"
                style="min-height:112px;border:1px solid #ebeef5;border-radius:4px;padding:10px;margin-bottom:10px;background:#fafafa;"
              >
                <div style="display:grid;grid-template-columns:1fr 1fr auto;gap:6px;align-items:center;">
                  <el-input v-model="column.label" size="small" placeholder="字段名称" />
                  <el-select
                    v-model="column.key"
                    size="small"
                    filterable
                    allow-create
                    default-first-option
                    placeholder="选择数据字段"
                  >
                    <el-option
                      v-for="option in tableColumnKeyOptions"
                      :key="option.value"
                      :label="option.label"
                      :value="option.value"
                    />
                  </el-select>
                  <el-button size="small" type="danger" link @click="removeTableColumn(index)">删除</el-button>
                </div>
                <div style="display:grid;grid-template-columns:44px 1fr;gap:6px;align-items:center;margin-top:6px;">
                  <label style="font-size:12px;color:#606266;">宽度</label>
                  <el-input-number v-model="column.width" :min="1" :max="500" :step="10" size="small" controls-position="right" style="width:100%;" />
                  <label style="font-size:12px;color:#606266;">对齐</label>
                  <el-select v-model="column.align" size="small" style="width:100%;">
                    <el-option label="左对齐" value="left" />
                    <el-option label="居中" value="center" />
                    <el-option label="右对齐" value="right" />
                  </el-select>
                  <label style="font-size:12px;color:#606266;">换行</label>
                  <el-switch v-model="column.wrap" />
                </div>
                <div style="display:flex;justify-content:flex-end;gap:6px;margin-top:6px;">
                  <el-button size="small" :disabled="index === 0" @click="moveTableColumn(index, -1)">上移</el-button>
                  <el-button size="small" :disabled="index === tableColumns.length - 1" @click="moveTableColumn(index, 1)">下移</el-button>
                </div>
              </div>
              <el-button size="small" type="primary" plain style="width:100%;" @click="addTableColumn">添加字段</el-button>
            </div>
          </section>

          <el-button type="danger" plain style="width:100%;" @click="deleteSelectedComponents">{{ multiSelected ? ('删除选中的 ' + selectedComponents.length + ' 个组件') : '删除组件' }}</el-button>
        </div>
      </aside>
      </div>

    <!-- 结果数据编辑对话框 -->
    <el-dialog v-model="resultEditorVisible" title="检验结果数据" width="900px" append-to-body>
      <div style="max-height:500px;overflow:auto;">
        <table style="width:100%;border-collapse:collapse;font-size:12px;">
          <thead>
            <tr style="background:#f5f7fa;">
              <th style="border:1px solid #ddd;padding:6px;text-align:center;width:30px;">序号</th>
              <th style="border:1px solid #ddd;padding:6px;text-align:left;">项目名称</th>
              <th style="border:1px solid #ddd;padding:6px;text-align:center;width:80px;">测定结果</th>
              <th style="border:1px solid #ddd;padding:6px;text-align:center;width:50px;">标志</th>
              <th style="border:1px solid #ddd;padding:6px;text-align:center;width:80px;">单位</th>
              <th style="border:1px solid #ddd;padding:6px;text-align:center;width:100px;">参考区间</th>
              <th style="border:1px solid #ddd;padding:6px;text-align:center;width:100px;">检测方法</th>
              <th style="border:1px solid #ddd;padding:6px;text-align:center;width:50px;">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(row, ri) in resultRows" :key="ri">
              <td style="border:1px solid #ddd;padding:4px;text-align:center;">{{ri+1}}</td>
              <td style="border:1px solid #ddd;padding:2px;"><el-input v-model="row.name" size="small" /></td>
              <td style="border:1px solid #ddd;padding:2px;"><el-input v-model="row.result" size="small" /></td>
              <td style="border:1px solid #ddd;padding:2px;"><el-input v-model="row.flag" size="small" placeholder="" /></td>
              <td style="border:1px solid #ddd;padding:2px;"><el-input v-model="row.unit" size="small" /></td>
              <td style="border:1px solid #ddd;padding:2px;"><el-input v-model="row.reference" size="small" /></td>
              <td style="border:1px solid #ddd;padding:2px;"><el-input v-model="row.method" size="small" /></td>
              <td style="border:1px solid #ddd;padding:4px;text-align:center;"><el-button size="small" type="danger" @click="resultRows.splice(ri,1)" link>删</el-button></td>
            </tr>
          </tbody>
        </table>
      </div>
      <div style="margin-top:12px;text-align:center;">
        <el-button size="small" type="primary" @click="resultRows.push({name:'',result:'',unit:'',reference:'',method:'',flag:''})">添加行</el-button>
      </div>
      <template #footer>
        <el-button @click="resultEditorVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewVisible" title="模板预览" width="800px" append-to-body>
      <div v-if="previewLoading" style="text-align:center;padding:40px;">
        <el-icon class="is-loading" size="32"><Loading /></el-icon>
        <p>正在生成PDF...</p>
      </div>
      <iframe v-else-if="previewUrl" :src="previewUrl" style="width:100%;height:600px;border:none;" />
      <div v-else style="text-align:center;padding:40px;color:#f56c6c;">预览生成失败</div>
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading, MagicStick } from '@element-plus/icons-vue'
import axios from 'axios'
import { onMounted } from 'vue'

const props = defineProps({
  modelValue: Boolean,
  templateId: { type: Number, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const templateList = ref([])
const reportFieldOptions = ref([])
const selectedIndices = ref([])
const hoveredComponent = ref(-1)
const components = ref([])
const dragMoved = ref(false)
const selectedComponent = computed({
  get: () => (selectedIndices.value.length ? selectedIndices.value[selectedIndices.value.length - 1] : null),
  set: (value) => {
    if (value === null || value === undefined) selectedIndices.value = []
    else selectedIndices.value = [value]
  }
})
const selectedComponents = computed(() =>
  selectedIndices.value.map(i => components.value[i]).filter(Boolean)
)
const multiSelected = computed(() => selectedComponents.value.length > 1)
const isSingleSelection = computed(() => selectedComponents.value.length === 1)
const previewVisible = ref(false)
const previewUrl = ref('')
const previewLoading = ref(false)
const currentTemplateId = ref(null)
const selectedTemplateIds = ref([])
const imageUpload = ref(null)
const uploadedImages = ref({})
const draggingIndex = ref(-1)
const dragOffset = ref({ x: 0, y: 0 })
const customField = ref({ label: '', field: '' })
const canvasZoom = ref(1)
const isCanvasInteracting = ref(false)
let interactionFrameId = null

const scheduleInteractionFrame = (callback) => {
  if (interactionFrameId !== null) {
    cancelAnimationFrame(interactionFrameId)
  }
  interactionFrameId = requestAnimationFrame(() => {
    interactionFrameId = null
    callback()
  })
}

const templateListVisible = ref(true)
const resultEditorVisible = ref(false)
const templateSbDjidList = ref([])
const templateBgbh = ref('')
const templateBgmc = ref('')
const templateCategory = ref('REPORT')
const pageSize = ref('A4')
const paperWidthMm = ref(60)
const paperHeightMm = ref(40)
const createDefaultPageMargin = () => ({ top: 10, right: 10, bottom: 10, left: 10 })
const pageMargin = ref(createDefaultPageMargin())
const deviceList = ref([])
const resultRows = ref([
  { category: '常规', comboName: '血常规五分类', name: '*白细胞数目(WBC)', result: '7.76', unit: 'x10^9/L', reference: '3.5---9.5', method: '荧光染色法', flag: '' },
  { category: '常规', comboName: '血常规五分类', name: '中性粒细胞百分比(Neu%)', result: '82.80', unit: '%', reference: '40---75', method: '荧光染色法', flag: '↑' },
  { category: '常规', comboName: '血常规五分类', name: '淋巴细胞百分比(Lym%)', result: '9.60', unit: '%', reference: '20---50', method: '荧光染色法', flag: '↓' },
  { category: '常规', comboName: '血常规五分类', name: '*红细胞数目(RBC)', result: '2.58', unit: 'x10^12/L', reference: '3.80---5.80', method: '鞘流阻抗法', flag: '↓' },
  { category: '常规', comboName: '血常规五分类', name: '*血红蛋白浓度(HGB)', result: '90', unit: 'g/L', reference: '115---175', method: '比色法', flag: '↓' },
  { category: '常规', comboName: '血常规五分类', name: '*血小板数目(PLT)', result: '115', unit: 'x10^9/L', reference: '125---350', method: '鞘流阻抗法', flag: '↓' },
])

const imageStore = {
  hospitalLogo: '/images/hospital_red_cross.png',
  hospitalSeal: '/images/seal.png',
  doctorSignature: '/images/doctor.png'
}

const pageSizeOptions = {
  A4: { width: 793, height: 1123 },
  A5_LANDSCAPE: { width: 794, height: 559 },
  A5: { width: 559, height: 794 },
  CUSTOM: { width: 227, height: 151 }
}

const RESULT_TABLE_LINE_HEIGHT_RATIO = 1.2
const RESULT_TABLE_CELL_VERTICAL_PADDING = 4
const RESULT_TABLE_HEADER_BORDER = 1

const currentPageSize = computed(() => {
  if (pageSize.value === 'CUSTOM') {
    return {
      width: Math.round((Number(paperWidthMm.value) || 60) * 3.779527559),
      height: Math.round((Number(paperHeightMm.value) || 40) * 3.779527559)
    }
  }
  return pageSizeOptions[pageSize.value] || pageSizeOptions.A4
})

const currentComponent = computed(() => {
  if (selectedComponent.value === null) return null
  return components.value[selectedComponent.value] || null
})

const selectedComponentLabel = computed(() => {
  const labels = {
    title: '标题',
    subtitle: '副标题',
    field: '信息字段',
    image: '图片',
    barcode: '条码',
    resultTable: '结果表格',
    doubleColumnResultTable: '双列结果表',
    footerNote: '备注',
    footerInfo: '医院信息',
    signLine: '签名线',
    signLinePair: '签名对',
    signatureBlock: '签名区'
  }
  return labels[currentComponent.value?.type] || '组件'
})

const TEXT_COMPONENT_TYPES = [
  'title',
  'subtitle',
  'hospitalHeader',
  'hospitalInfo',
  'patientInfo',
  'field',
  'signLine',
  'signLinePair',
  'signatureBlock',
  'footerNote',
  'footerInfo'
]

const isTextComponent = computed(() => {
  const list = selectedComponents.value
  return list.length > 0 && list.every(item => TEXT_COMPONENT_TYPES.includes(item.type))
})

const EDITABLE_TEXT_COMPONENT_TYPES = [
  'title',
  'subtitle',
  'hospitalHeader',
  'hospitalInfo',
  'footerNote',
  'footerInfo'
]

const isEditableTextComponent = computed(() => {
  const list = selectedComponents.value
  return list.length > 0 && list.every(item => EDITABLE_TEXT_COMPONENT_TYPES.includes(item.type))
})

const isFieldComponent = computed(() => {
  const list = selectedComponents.value
  return list.length > 0 && list.every(item => item.type === 'field')
})

const isBarcodeComponent = computed(() => {
  const list = selectedComponents.value
  return list.length > 0 && list.every(item => item.type === 'barcode')
})

const isImageComponent = computed(() => {
  const list = selectedComponents.value
  return list.length > 0 && list.every(item => item.type === 'image')
})

const isDividerComponent = computed(() => {
  const list = selectedComponents.value
  return list.length > 0 && list.every(item => item.type === 'divider')
})

const isResultTableComponent = computed(() => {
  const list = selectedComponents.value
  return list.length > 0 && list.every(item => item.type === 'resultTable' || item.type === 'doubleColumnResultTable')
})

// 结果行的英文简称：只取项目维护的英文简称，不以项目代码代替。
const resultRowCode = (row) => {
  if (!row) return ''
  return String(row.xmywmc || row.shortName || '')
}

const isResultTableType = (comp) =>
  comp?.type === 'resultTable' || comp?.type === 'doubleColumnResultTable'

const tableColumnKeyOptions = [
  { value: 'name', label: '项目名称' },
  { value: 'code', label: '英文简称' },
  { value: 'result', label: '测定结果' },
  { value: 'unit', label: '单位' },
  { value: 'reference', label: '参考区间' },
  { value: 'method', label: '检测方法' },
  { value: 'flag', label: '异常标志' }
]

const createDefaultTableColumns = (comp = {}) => {
  const columns = [
    { key: 'name', label: '项目名称', width: 220, align: 'left', wrap: false },
    { key: 'result', label: '测定结果', width: 100, align: 'center', wrap: false },
    { key: 'unit', label: '单位', width: 80, align: 'center', wrap: false },
    { key: 'reference', label: '参考区间', width: 120, align: 'center', wrap: false },
    { key: 'method', label: '检测方法', width: 120, align: 'center', wrap: false },
    { key: 'flag', label: '标志', width: 60, align: 'center', wrap: false }
  ]
  if (comp.showEnglish === true) {
    const nameIndex = columns.findIndex(item => item.key === 'name')
    columns.splice(nameIndex + 1, 0, { key: 'code', label: '英文简称', width: 90, align: 'left', wrap: false })
  }
  return columns
}

const getTableColumns = (comp) => {
  if (!comp) return []
  if (!Array.isArray(comp.columns)) {
    return createDefaultTableColumns(comp)
  }
  return comp.columns.filter(column => column?.key !== 'index')
}

const tableColumns = computed(() => {
  const comp = currentComponent.value
  if (!isResultTableType(comp)) return []
  return getTableColumns(comp)
})

const addTableColumn = () => {
  const comp = currentComponent.value
  if (!isResultTableType(comp)) return
  const columns = getTableColumns(comp)
  comp.columns = [...columns, {
    key: 'customField',
    label: '新字段',
    width: 100,
    align: 'center',
    wrap: false
  }]
}

const removeTableColumn = (index) => {
  const comp = currentComponent.value
  if (!isResultTableType(comp)) return
  const columns = getTableColumns(comp)
  if (index < 0 || index >= columns.length) return
  comp.columns = columns.filter((_, columnIndex) => columnIndex !== index)
}

const moveTableColumn = (index, offset) => {
  const comp = currentComponent.value
  if (!isResultTableType(comp)) return
  const columns = getTableColumns(comp)
  const target = index + offset
  if (target < 0 || target >= columns.length) return
  const nextColumns = [...columns]
  const [column] = nextColumns.splice(index, 1)
  nextColumns.splice(target, 0, column)
  comp.columns = nextColumns
}

const getTableRowValue = (row, column, index) => {
  if (!column) return ''
  if (!row) return ''
  if (column.key === 'name') {
    const name = row.name || row.xmzwmc || ''
    return name ? `${index + 1}. ${name}` : ''
  }
  if (column.key === 'code') return resultRowCode(row)
  const value = row[column.key]
  return value === undefined || value === null ? '' : value
}

const getLastResultComboName = (rows, fallback = '') => {
  for (let index = rows.length - 1; index >= 0; index--) {
    if (rows[index]?.comboName) return rows[index].comboName
  }
  return fallback
}

const getTableComboHeaderForRows = (rows, index, previousComboName = '') => {
  const current = rows?.[index]
  if (!current?.comboName) return ''
  if (index === 0) return current.comboName === previousComboName ? '' : current.comboName
  const previous = rows[index - 1]
  return previous?.comboName === current.comboName ? '' : current.comboName
}

const getTableComboHeader = (index) => getTableComboHeaderForRows(resultRows.value, index)

const getTableCellStyle = (column) => ({
  width: `${Number(column.width) || 100}px`,
  minWidth: `${Number(column.width) || 100}px`,
  maxWidth: `${Number(column.width) || 100}px`,
  textAlign: column.align || 'left',
  whiteSpace: column.wrap ? 'normal' : 'nowrap',
  wordBreak: column.wrap ? 'break-word' : 'normal',
  overflow: 'hidden',
  verticalAlign: 'top'
})

const resolveResultTableFontSize = (comp, defaultSize = 10) =>
  Math.max(6, Number(comp?.fontSize) || defaultSize)

const resolveResultTableLineHeight = (comp, defaultSize = 10) =>
  resolveResultTableFontSize(comp, defaultSize) * RESULT_TABLE_LINE_HEIGHT_RATIO

const getResultTableFontObject = (comp, defaultSize = 10, defaultWeight = 'normal') => ({
  fontFamily: comp?.fontFamily || 'SimSun,serif',
  fontSize: `${resolveResultTableFontSize(comp, defaultSize)}px`,
  lineHeight: `${resolveResultTableLineHeight(comp, defaultSize)}px`,
  fontWeight: comp?.fontWeight || defaultWeight
})

const getResultTableFontStyle = (comp, defaultSize = 10, defaultWeight = 'normal') =>
  `font-family:${comp?.fontFamily || 'SimSun,serif'};font-size:${resolveResultTableFontSize(comp, defaultSize)}px;line-height:${resolveResultTableLineHeight(comp, defaultSize)}px;font-weight:${comp?.fontWeight || defaultWeight};`

const getTableMinWidth = (comp) =>
  getTableColumns(comp).reduce((total, column) => total + (Number(column.width) || 100), 0)

const getTableDisplayWidth = (comp) =>
  Math.max(
    Number(comp?.width) || 0,
    getTableMinWidth(comp) * (comp?.type === 'doubleColumnResultTable' ? 2 : 1)
  )

const fontFamilyOptions = [
  { label: '宋体', value: 'SimSun,serif' },
  { label: '微软雅黑', value: 'Microsoft YaHei,sans-serif' },
  { label: '黑体', value: 'SimHei,sans-serif' },
  { label: '楷体', value: 'KaiTi,serif' },
  { label: '仿宋', value: 'FangSong,serif' },
  { label: 'Arial', value: 'Arial,sans-serif' }
]

const fontWeightOptions = [
  { label: '常规', value: 'normal' },
  { label: '中等', value: '500' },
  { label: '加粗', value: 'bold' }
]

const toOptionalNumber = (value) => {
  const number = Number(value)
  return Number.isFinite(number) && number > 0 ? number : undefined
}

const readCommonValue = (key, fallback) => {
  const list = selectedComponents.value
  if (!list.length) return fallback
  const first = list[0][key]
  if (first === undefined || first === null) return fallback
  return list.every(item => item[key] === first) ? first : fallback
}

const writeAllComponents = (key, value) => {
  selectedComponents.value.forEach((item) => {
    item[key] = value
  })
}

const isBlankValue = (value) => value === null || value === undefined || value === ''

const editForm = computed(() => ({
  get left() { return readCommonValue('left') },
  set left(value) {
    if (isBlankValue(value)) return
    const nextLeft = Number(value)
    selectedComponents.value.forEach((item) => {
      const maxLeft = Math.max(0, contentSize.value.width - (Number(item.width) || 0))
      item.left = Math.round(clampValue(nextLeft, 0, maxLeft))
    })
  },
  get top() { return readCommonValue('top') },
  set top(value) {
    if (isBlankValue(value)) return
    const nextTop = Number(value)
    selectedComponents.value.forEach((item) => {
      const maxTop = Math.max(0, contentSize.value.height - (Number(item.height) || 0))
      item.top = Math.round(clampValue(nextTop, 0, maxTop))
    })
  },
  get width() { return toOptionalNumber(readCommonValue('width')) },
  set width(value) {
    if (isBlankValue(value)) return
    const nextWidth = toOptionalNumber(value)
    selectedComponents.value.forEach((item) => {
      const maxWidth = Math.max(16, contentSize.value.width - (Number(item.left) || 0))
      const applied = nextWidth ? Math.min(nextWidth, maxWidth) : nextWidth
      if (item.lockRatio && item.type === 'image' && applied) {
        const prevWidth = Number(item.width)
        const prevHeight = Number(item.height)
        if (Number.isFinite(prevWidth) && prevWidth > 0 && Number.isFinite(prevHeight) && prevHeight > 0) {
          const maxHeight = Math.max(12, contentSize.value.height - (Number(item.top) || 0))
          item.height = Math.round(Math.min(prevHeight * (applied / prevWidth), maxHeight))
        }
      }
      item.width = applied
    })
  },
  get height() { return toOptionalNumber(readCommonValue('height')) },
  set height(value) {
    if (isBlankValue(value)) return
    const nextHeight = toOptionalNumber(value)
    selectedComponents.value.forEach((item) => {
      const maxHeight = Math.max(12, contentSize.value.height - (Number(item.top) || 0))
      const applied = nextHeight ? Math.min(nextHeight, maxHeight) : nextHeight
      if (item.lockRatio && item.type === 'image' && applied) {
        const prevWidth = Number(item.width)
        const prevHeight = Number(item.height)
        if (Number.isFinite(prevWidth) && prevWidth > 0 && Number.isFinite(prevHeight) && prevHeight > 0) {
          const maxWidth = Math.max(16, contentSize.value.width - (Number(item.left) || 0))
          item.width = Math.round(Math.min(prevWidth * (applied / prevHeight), maxWidth))
        }
      }
      item.height = applied
    })
  },
  get zIndex() { return readCommonValue('zIndex') },
  set zIndex(value) { if (!isBlankValue(value)) writeAllComponents('zIndex', value) },
  get fontFamily() { return readCommonValue('fontFamily') },
  set fontFamily(value) { if (!isBlankValue(value)) writeAllComponents('fontFamily', value) },
  get text() { return readCommonValue('text', '') },
  set text(value) { writeAllComponents('text', value ?? '') },
  get fontSize() { return readCommonValue('fontSize') },
  set fontSize(value) { if (!isBlankValue(value)) writeAllComponents('fontSize', value) },
  get fontWeight() { return readCommonValue('fontWeight') },
  set fontWeight(value) { if (!isBlankValue(value)) writeAllComponents('fontWeight', value) },
  get color() { return readCommonValue('color') },
  set color(value) { if (!isBlankValue(value)) writeAllComponents('color', value) },
  get textAlign() { return readCommonValue('textAlign') },
  set textAlign(value) { if (!isBlankValue(value)) writeAllComponents('textAlign', value) },
  get wrapText() { return readCommonValue('wrapText') },
  set wrapText(value) { writeAllComponents('wrapText', value === true) },
  get showLabel() { return readCommonValue('showLabel') },
  set showLabel(value) { writeAllComponents('showLabel', value === true) },
  get showBarcodeValue() { return readCommonValue('showBarcodeValue', false) === true },
  set showBarcodeValue(value) { writeAllComponents('showBarcodeValue', value === true) },
  get barcodeValueFontSize() { return toOptionalNumber(readCommonValue('barcodeValueFontSize', 10)) || 10 },
  set barcodeValueFontSize(value) { if (!isBlankValue(value)) writeAllComponents('barcodeValueFontSize', Number(value)) },
  get align() { return readCommonValue('align') },
  set align(value) { if (!isBlankValue(value)) writeAllComponents('align', value) },
  get label() { return readCommonValue('label') },
  set label(value) { writeAllComponents('label', value) },
  get field() { return readCommonValue('field') },
  set field(value) { writeAllComponents('field', value) },
  get lockRatio() { return readCommonValue('lockRatio') },
  set lockRatio(value) { writeAllComponents('lockRatio', value === true) },
  get imageFit() { return readCommonValue('imageFit', 'contain') },
  set imageFit(value) { if (!isBlankValue(value)) writeAllComponents('imageFit', value) },
  get signatureBold() { return readCommonValue('signatureBold', false) === true },
  set signatureBold(value) { writeAllComponents('signatureBold', value === true) },
  get showEnglish() { return readCommonValue('showEnglish') },
  set showEnglish(value) { writeAllComponents('showEnglish', value === true) },
  get rows() { return toOptionalNumber(readCommonValue('rows')) },
  set rows(value) { if (!isBlankValue(value)) writeAllComponents('rows', Number(value)) },
  get orientation() { return readCommonValue('orientation', 'horizontal') },
  set orientation(value) {
    if (isBlankValue(value)) return
    selectedComponents.value.forEach((item) => {
      item.orientation = value
      if (value === 'vertical' && !item.height) item.height = 80
    })
  }
}))

const imageSourceOptions = computed(() => {
  const options = [
    { label: '医院图标', value: 'asset:hospitalLogo' },
    { label: '初审电子签', value: 'field:firstAuditSignature' },
    { label: '复审电子签', value: 'field:finalAuditSignature' },
    { label: 'WBC 图形', value: 'field:chartWbc' },
    { label: 'RBC 图形', value: 'field:chartRbc' },
    { label: 'PLT 图形', value: 'field:chartPlt' },
    { label: '动态检验图形', value: 'field:chartImage' },
    { label: '系统签名图片', value: 'asset:doctorSignature' },
    { label: '医院印章', value: 'asset:hospitalSeal' }
  ]
  Object.keys(uploadedImages.value).forEach((key, index) => {
    options.push({ label: `本地上传图片 ${index + 1}`, value: `upload:${key}` })
  })
  return options
})

const imageSourceValue = computed(() => {
  const list = selectedComponents.value
  if (!list.length || !list.every(item => item.type === 'image')) return ''
  const srcType = readCommonValue('srcType')
  const field = readCommonValue('field')
  const src = readCommonValue('src')
  if (srcType === 'field') return `field:${field || 'chartImage'}`
  if (!src) return ''
  if (uploadedImages.value[src]) return `upload:${src}`
  return `asset:${src}`
})

const loadReportFieldOptions = async () => {
  try {
    const { data } = await axios.get('/api/report-template/fields')
    const map = new Map()
    ;(Array.isArray(data) ? data : []).forEach((item) => {
      if (item?.code) map.set(item.code, item)
    })
    reportFieldOptions.value = Array.from(map.values())
  } catch (error) {
    reportFieldOptions.value = []
    console.warn('加载报告字段选项失败', error)
  }
}

const getDefaultFontSize = (type) => {
  if (type === 'title' || type === 'hospitalHeader') return 20
  if (type === 'subtitle') return 14
  if (type === 'patientInfo') return 13
  if (type === 'footerNote' || type === 'footerInfo') return 10
  if (type === 'signLine' || type === 'signLinePair') return 10
  return 12
}

const getDefaultFontWeight = (type) => {
  if (type === 'title' || type === 'hospitalHeader' || type === 'patientInfo') return 'bold'
  return 'normal'
}

const getDefaultTextColor = (type) => {
  if (type === 'subtitle' || type === 'hospitalInfo' || type === 'footerInfo') return '#666666'
  return '#333333'
}

const ensureComponentDefaults = (comp) => {
  if (!comp) return
  if (!comp.fontFamily) comp.fontFamily = 'SimSun,serif'
  if (comp.fontSize === undefined || comp.fontSize === null) comp.fontSize = getDefaultFontSize(comp.type)
  if (!comp.fontWeight) comp.fontWeight = getDefaultFontWeight(comp.type)
  if (!comp.color) comp.color = getDefaultTextColor(comp.type)
  if (!comp.textAlign) comp.textAlign = comp.align || 'left'
  if (comp.type === 'field' && comp.showLabel === undefined) comp.showLabel = true
  if (comp.type === 'image' && comp.lockRatio === undefined) comp.lockRatio = true
  if (comp.type === 'image' && !comp.imageFit) comp.imageFit = 'contain'
  if (comp.type === 'image' && comp.signatureBold === undefined) comp.signatureBold = false
  if (comp.type === 'barcode') {
    if (!comp.field) comp.field = 'barcode'
    if (!comp.label) comp.label = '条形码'
    if (!comp.width) comp.width = 180
    if (!comp.height) comp.height = 60
    if (comp.showBarcodeValue === undefined) comp.showBarcodeValue = false
    if (!comp.barcodeValueFontSize) comp.barcodeValueFontSize = 10
  }
  if (comp.type === 'divider' && !comp.orientation) comp.orientation = 'horizontal'
  if (isResultTableType(comp)) {
    if (!Array.isArray(comp.columns)) {
      comp.columns = createDefaultTableColumns(comp)
    } else if (comp.columns.some(column => column?.key === 'index')) {
      comp.columns = comp.columns.filter(column => column?.key !== 'index')
    }
  }
}

const getTextStyle = (comp, defaultFontSize = 12) => ({
  fontFamily: comp?.fontFamily || 'SimSun,serif',
  fontSize: `${comp?.fontSize || defaultFontSize}px`,
  fontWeight: comp?.fontWeight || 'normal',
  color: comp?.color || getDefaultTextColor(comp?.type),
  textAlign: comp?.textAlign || comp?.align || 'left',
  display: comp?.type === 'field' ? 'inline-block' : 'block',
  width: comp?.width ? `${comp.width}px` : undefined,
  height: toOptionalNumber(comp?.height) ? `${comp.height}px` : undefined,
  overflow: 'hidden',
  whiteSpace: comp?.wrapText ? 'normal' : 'nowrap',
  boxSizing: 'border-box'
})

const getGeneratedTextStyle = (comp, defaultFontSize = 12) => {
  const styles = [
    `font-family:${comp?.fontFamily || 'SimSun,serif'}`,
    `font-size:${comp?.fontSize || defaultFontSize}px`,
    `font-weight:${comp?.fontWeight || 'normal'}`,
    `color:${comp?.color || getDefaultTextColor(comp?.type)}`,
    `text-align:${comp?.textAlign || comp?.align || 'left'}`
  ]
  if (comp?.width) styles.push(`display:inline-block;width:${comp.width}px;box-sizing:border-box`)
  if (toOptionalNumber(comp?.height)) styles.push(`height:${comp.height}px;overflow:hidden`)
  styles.push(comp?.wrapText ? 'white-space:normal' : 'white-space:nowrap')
  return styles.join(';')
}

const nudgeComponent = (offsetX, offsetY) => {
  selectedComponents.value.forEach((comp) => {
    const width = Number(comp.width) || 0
    const height = Number(comp.height) || 0
    comp.left = Math.round(clampValue((Number(comp.left) || 0) + offsetX, 0, contentSize.value.width - width))
    comp.top = Math.round(clampValue((Number(comp.top) || 0) + offsetY, 0, contentSize.value.height - height))
  })
}

const handleImageSourceChange = (value) => {
  const targets = selectedComponents.value.filter(item => item.type === 'image')
  if (!targets.length) return

  targets.forEach((comp) => {
    if (value.startsWith('field:')) {
      comp.srcType = 'field'
      comp.field = value.slice(6) || 'chartImage'
      comp.src = undefined
      if (!comp.width) comp.width = 260
      if (!comp.height) comp.height = 110
    } else if (value.startsWith('upload:')) {
      comp.srcType = 'asset'
      comp.src = value.slice(7)
      comp.field = undefined
    } else {
      comp.srcType = 'asset'
      comp.src = value.slice(6) || 'hospitalLogo'
      comp.field = undefined
    }
  })
}

const getFieldPreviewSrc = (comp) => {
  if (!comp || comp.srcType !== 'field') return ''
  const field = comp.field || 'chartImage'
  if (field === 'firstAuditSignature' || field === 'finalAuditSignature') return imageStore.doctorSignature
  if (field === 'electronicSignature') return imageStore.doctorSignature
  if (field === 'hospitalLogo') return imageStore.hospitalLogo
  if (field === 'hospitalSeal') return imageStore.hospitalSeal
  if (field === 'doctorSignature') return imageStore.doctorSignature
  return ''
}

const toggleComponentSelection = (index) => {
  const list = [...selectedIndices.value]
  const pos = list.indexOf(index)
  if (pos >= 0) list.splice(pos, 1)
  else list.push(index)
  selectedIndices.value = list.sort((a, b) => a - b)
}

const selectComponent = (index, event) => {
  if (event && (event.ctrlKey || event.metaKey || event.shiftKey)) {
    dragMoved.value = false
    toggleComponentSelection(index)
    return
  }
  if (!dragMoved.value) selectedIndices.value = [index]
  dragMoved.value = false
}

const selectAllComponents = () => {
  selectedIndices.value = components.value.map((item, i) => i)
}

const clearSelection = () => {
  selectedIndices.value = []
}

const handleCanvasClick = () => {
  if (dragMoved.value) {
    dragMoved.value = false
    return
  }
  clearSelection()
}

const resetDragFlag = () => {
  dragMoved.value = false
}

watch(selectedIndices, () => {
  selectedComponents.value.forEach(ensureComponentDefaults)
})

const canvasStyle = computed(() => ({
  width: currentPageSize.value.width + 'px',
  minHeight: currentPageSize.value.height + 'px',
  background: 'white',
  fontFamily: 'SimSun,serif',
  fontSize: '12px',
  transform: `scale(${canvasZoom.value})`,
  transformOrigin: 'top left'
}))

const canvasScaleStyle = computed(() => ({
  width: (currentPageSize.value.width * canvasZoom.value) + 'px',
  height: (currentPageSize.value.height * canvasZoom.value) + 'px',
  position: 'relative',
  margin: '0 auto',
  flex: '0 0 auto'
}))

const MM_TO_PX = 96 / 25.4

const marginPx = computed(() => ({
  top: Math.round((Number(pageMargin.value.top) || 0) * MM_TO_PX),
  right: Math.round((Number(pageMargin.value.right) || 0) * MM_TO_PX),
  bottom: Math.round((Number(pageMargin.value.bottom) || 0) * MM_TO_PX),
  left: Math.round((Number(pageMargin.value.left) || 0) * MM_TO_PX)
}))

const canvasContentStyle = computed(() => ({
  position: 'absolute',
  top: marginPx.value.top + 'px',
  left: marginPx.value.left + 'px',
  right: marginPx.value.right + 'px',
  bottom: marginPx.value.bottom + 'px',
  outline: '1px dashed #f56c6c',
  outlineOffset: '-1px'
}))

const contentSize = computed(() => ({
  width: Math.max(0, currentPageSize.value.width - marginPx.value.left - marginPx.value.right),
  height: Math.max(0, currentPageSize.value.height - marginPx.value.top - marginPx.value.bottom)
}))

const clampValue = (value, min, max) => Math.min(Math.max(value, min), Math.max(min, max))

const clampComponentPosition = (comp) => {
  if (!comp) return
  const maxWidth = contentSize.value.width
  const maxHeight = contentSize.value.height
  const width = Number(comp.width)
  const height = Number(comp.height)
  if (Number.isFinite(width) && width > maxWidth) comp.width = Math.round(maxWidth)
  if (Number.isFinite(height) && height > maxHeight) comp.height = Math.round(maxHeight)
  const usedWidth = Number(comp.width) || 0
  const usedHeight = Number(comp.height) || 0
  comp.left = Math.round(clampValue(Number(comp.left) || 0, 0, maxWidth - usedWidth))
  comp.top = Math.round(clampValue(Number(comp.top) || 0, 0, maxHeight - usedHeight))
}

const clampAllComponents = () => {
  components.value.forEach(clampComponentPosition)
}

// 把内置模板按当前纸张可打印区域等比缩放，保证生成后不超出边距
const fitComponentsToContent = (designWidth, designHeight) => {
  const size = contentSize.value
  if (!designWidth || !designHeight || size.width <= 0 || size.height <= 0) return
  const scaleX = size.width / designWidth
  const scaleY = size.height / designHeight
  components.value.forEach((comp) => {
    if (Number.isFinite(Number(comp.left))) {
      comp.left = Math.round((Number(comp.left) || 0) * scaleX)
    }
    if (Number.isFinite(Number(comp.width)) && Number(comp.width) > 0) {
      comp.width = Math.round(Number(comp.width) * scaleX)
    }
    if (Number.isFinite(Number(comp.top))) {
      comp.top = Math.round((Number(comp.top) || 0) * scaleY)
    }
    const height = Number(comp.height)
    if (Number.isFinite(height) && height > 0) {
      comp.height = Math.round(height * scaleY)
    }
  })
  clampAllComponents()
}

watch([pageMargin, pageSize], () => {
  clampAllComponents()
}, { deep: true })

const applyMarginPreset = (value) => {
  pageMargin.value = { top: value, right: value, bottom: value, left: value }
}

const resetMargin = () => {
  applyMarginPreset(0)
}

const getDoubleColumnLeftRows = (comp) => {
  return getDoubleColumnPreviewRows(comp).leftRows
}

const getDoubleColumnRightRows = (comp) => {
  return getDoubleColumnPreviewRows(comp).rightRows
}

onMounted(async () => {
  try {
    await loadReportFieldOptions()
    const { data } = await axios.get('/api/report-template/list', { params: { category: templateCategory.value } })
    templateList.value = data || []
    if (templateList.value.length > 0 && !currentTemplateId.value) {
      const firstTemplateId = templateList.value[0].template_id
      currentTemplateId.value = firstTemplateId
      const { data: template } = await axios.get(`/api/report-template/${firstTemplateId}`)
      templateCategory.value = template.template_category === 'BARCODE' ? 'BARCODE' : 'REPORT'
      templateSbDjidList.value = Array.isArray(template.sbDjidList)
        ? template.sbDjidList
        : (template.sb_djid ? [template.sb_djid] : [])
      pageSize.value = templateCategory.value === 'BARCODE' ? 'CUSTOM' : 'A4'
      pageMargin.value = createDefaultPageMargin()
      if (template.html_content) {
        try {
          const parsed = JSON.parse(template.html_content)
          if (Array.isArray(parsed.components)) {
            components.value = parsed.components
          }
          pageSize.value = pageSizeOptions[parsed.pageSize] ? parsed.pageSize : pageSize.value
          if (parsed.paperWidthMm) paperWidthMm.value = Number(parsed.paperWidthMm)
          if (parsed.paperHeightMm) paperHeightMm.value = Number(parsed.paperHeightMm)
          pageMargin.value = parsed.pageMargin
            ? {
                top: Number(parsed.pageMargin.top) || 0,
                right: Number(parsed.pageMargin.right) || 0,
                bottom: Number(parsed.pageMargin.bottom) || 0,
                left: Number(parsed.pageMargin.left) || 0
              }
            : createDefaultPageMargin()
        } catch (e) {}
      }
    }
  } catch (e) {
    templateList.value = []
  }
  try {
    const { data } = await axios.get('/api/basic/instrument/list')
    deviceList.value = Array.isArray(data) ? data : (data.data || [])
  } catch (e) {
    deviceList.value = []
  }
})

const loadTemplateList = async () => {
  try {
    const { data } = await axios.get('/api/report-template/list', { params: { category: templateCategory.value } })
    templateList.value = data || []
  } catch (e) {
    templateList.value = []
  }
}

const handleTemplateCategoryChange = async () => {
  currentTemplateId.value = null
  selectedTemplateIds.value = []
  components.value = []
  if (templateCategory.value === 'BARCODE') {
    pageSize.value = 'CUSTOM'
    paperWidthMm.value = 60
    paperHeightMm.value = 40
  } else {
    pageSize.value = 'A4'
  }
  await loadTemplateList()
  if (templateList.value.length > 0) {
    await loadTemplate(templateList.value[0].template_id)
  }
}

const enableCurrentTemplate = async () => {
  if (!currentTemplateId.value) return
  try {
    const { data } = await axios.post(`/api/report-template/set-default/${currentTemplateId.value}`)
    if (data?.success) {
      ElMessage.success('已启用，条码打印将使用此模板')
      await loadTemplateList()
    } else {
      ElMessage.error(data?.message || '启用失败')
    }
  } catch (e) {
    ElMessage.error('启用失败')
  }
}

const onTemplateChange = (templateId) => {
  loadTemplate(templateId)
}

const zoomIn = () => {
  if (canvasZoom.value < 2) {
    canvasZoom.value = Math.min(2, canvasZoom.value + 0.1)
  }
}

const zoomOut = () => {
  if (canvasZoom.value > 0.5) {
    canvasZoom.value = Math.max(0.5, canvasZoom.value - 0.1)
  }
}

const scaleSelectedImage = (delta) => {
  if (selectedComponent.value === null) return
  const comp = components.value[selectedComponent.value]
  if (!comp || comp.type !== 'image') return

  const width = Number(comp.width) || 100
  const height = Number(comp.height)
  const nextWidth = Math.max(16, width + delta)

  comp.width = Math.round(nextWidth)
  if (Number.isFinite(height) && height > 0 && width > 0) {
    comp.height = Math.round(height * (nextWidth / width))
  }
}

const zoomImageIn = () => scaleSelectedImage(20)

const zoomImageOut = () => scaleSelectedImage(-20)

const addCustomField = () => {
  if (!customField.value.label || !customField.value.field) {
    ElMessage.warning('请输入显示名称和字段名')
    return
  }
  addComponent('field', {
    label: customField.value.label,
    field: customField.value.field
  })
  customField.value = { label: '', field: '' }
}

const handleImageUpload = (event) => {
  const file = event.target.files[0]
  if (!file) return

  if (!file.type.startsWith('image/')) {
    ElMessage.error('请选择图片文件')
    return
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    const base64 = e.target.result
    const imageId = 'img_' + Date.now()
    uploadedImages.value[imageId] = base64

    const comp = {
      type: 'image',
      src: imageId,
      label: file.name,
      width: 100,
      align: 'center',
      showLabel: true,
      marginTop: 8,
      marginBottom: 0
    }
    components.value.push(comp)
    selectedComponent.value = components.value.length - 1
  }
  reader.readAsDataURL(file)

  event.target.value = ''
}

const startDrag = (event, index) => {
  event.preventDefault()
  event.stopPropagation()

  selectedComponent.value = index

  const comp = components.value[index]
  if (!comp.dragOffset) {
    comp.dragOffset = { x: 0, y: 0 }
  }

  const startMouseX = event.clientX
  const startMouseY = event.clientY
  const startOffsetX = comp.dragOffset.x
  const startOffsetY = comp.dragOffset.y

  isCanvasInteracting.value = true
  draggingIndex.value = index

  const onMouseMove = (moveEvent) => {
    scheduleInteractionFrame(() => {
      const dx = moveEvent.clientX - startMouseX
      const dy = moveEvent.clientY - startMouseY
      comp.dragOffset = {
        x: startOffsetX + dx,
        y: startOffsetY + dy
      }
    })
  }

  const onMouseUp = () => {
    isCanvasInteracting.value = false
    draggingIndex.value = -1
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
}

const onCompMouseDown = (event, index) => {
  event.preventDefault()
  event.stopPropagation()

  selectedComponent.value = index

  const comp = components.value[index]
  if (!comp.dragOffset) {
    comp.dragOffset = { x: 0, y: 0 }
  }

  const startX = event.clientX
  const startY = event.clientY
  const startOffsetX = comp.dragOffset.x
  const startOffsetY = comp.dragOffset.y

  isCanvasInteracting.value = true
  const onMouseMove = (e) => {
    scheduleInteractionFrame(() => {
      const dx = e.clientX - startX
      const dy = e.clientY - startY
      comp.dragOffset = { x: startOffsetX + dx, y: startOffsetY + dy }
    })
  }

  const onMouseUp = () => {
    isCanvasInteracting.value = false
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
}

const onFieldMouseDown = (event, compIndex, fieldIndex) => {
  event.preventDefault()
  event.stopPropagation()

  const comp = components.value[compIndex]
  const field = comp.fields[fieldIndex]

  if (!field.dragOffset) {
    field.dragOffset = { x: 0, y: 0 }
  }

  const startX = event.clientX
  const startY = event.clientY
  const startOffsetX = field.dragOffset.x
  const startOffsetY = field.dragOffset.y

  isCanvasInteracting.value = true
  const onMouseMove = (e) => {
    scheduleInteractionFrame(() => {
      const dx = (e.clientX - startX) / canvasZoom.value
      const dy = (e.clientY - startY) / canvasZoom.value
      field.dragOffset = { x: startOffsetX + dx, y: startOffsetY + dy }
    })
  }

  const onMouseUp = () => {
    isCanvasInteracting.value = false
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
}

const canvasRows = computed(() => {
  const rows = []
  const indexMap = new Map(components.value.map((comp, index) => [comp, index]))
  const sorted = [...components.value].sort((a, b) => (a.top || 0) - (b.top || 0))
  let i = 0
  while (i < sorted.length) {
    const comp = sorted[i]
    const origIndex = indexMap.get(comp)
    if (comp.type === 'field') {
      const currentTop = comp.top
      const fields = []
      while (i < sorted.length && sorted[i].type === 'field' && sorted[i].top === currentTop) {
        fields.push({ comp: sorted[i], index: indexMap.get(sorted[i]) })
        i++
      }
      if (fields.length > 1) {
        rows.push({ type: 'fieldRow', fields })
      } else {
        rows.push({ type: 'single', comp, index: origIndex })
      }
    } else {
      rows.push({ type: 'single', comp, index: origIndex })
      i++
    }
  }
  return rows
})

const getCompStyle = (comp) => {
  const style = {}
  if (comp.top !== undefined && comp.top !== null) {
    style.position = 'absolute'
    style.top = comp.top + 'px'
    style.left = (comp.left || 0) + 'px'
    if (comp.width) {
      style.width = comp.width + 'px'
    }
  }
  if (comp.height && comp.type === 'space') {
    style.height = comp.height + 'px'
  }
  if (toOptionalNumber(comp.height)) {
    style.height = comp.height + 'px'
  }
  if (comp.zIndex !== undefined && comp.zIndex !== null) {
    style.zIndex = comp.zIndex
  }
  style.boxSizing = 'border-box'
  if (comp.dragOffset && (comp.dragOffset.x !== 0 || comp.dragOffset.y !== 0)) {
    style.transform = `translate(${comp.dragOffset.x}px, ${comp.dragOffset.y}px)`
  }
  return style
}

const startCompDrag = (event, index) => {
  event.preventDefault()
  event.stopPropagation()

  const withModifier = event.ctrlKey || event.metaKey || event.shiftKey
  if (!withModifier && !selectedIndices.value.includes(index)) {
    selectedIndices.value = [index]
  }
  dragMoved.value = false

  const group = (withModifier && !selectedIndices.value.includes(index))
    ? [components.value[index]]
    : selectedIndices.value.map(i => components.value[i]).filter(Boolean)
  if (!group.length) return

  const startX = event.clientX
  const startY = event.clientY
  const startOffsets = group.map((item) => {
    if (!item.dragOffset) item.dragOffset = { x: 0, y: 0 }
    return { item, x: item.dragOffset.x, y: item.dragOffset.y }
  })

  // 计算整组组件在可打印区域内允许的位移范围
  const cw = contentSize.value.width
  const chh = contentSize.value.height
  let dxMin = -Infinity
  let dxMax = Infinity
  let dyMin = -Infinity
  let dyMax = Infinity
  startOffsets.forEach((entry) => {
    const w = Number(entry.item.width) || 0
    const h = Number(entry.item.height) || 0
    const baseLeft = (Number(entry.item.left) || 0) + entry.x
    const baseTop = (Number(entry.item.top) || 0) + entry.y
    dxMin = Math.max(dxMin, -baseLeft)
    dxMax = Math.min(dxMax, (cw - w) - baseLeft)
    dyMin = Math.max(dyMin, -baseTop)
    dyMax = Math.min(dyMax, (chh - h) - baseTop)
  })
  if (dxMin > dxMax) {
    const mid = (dxMin + dxMax) / 2
    dxMin = mid
    dxMax = mid
  }
  if (dyMin > dyMax) {
    const mid = (dyMin + dyMax) / 2
    dyMin = mid
    dyMax = mid
  }

  draggingIndex.value = index
  isCanvasInteracting.value = true

  const onMouseMove = (e) => {
    const rawDx = (e.clientX - startX) / canvasZoom.value
    const rawDy = (e.clientY - startY) / canvasZoom.value
    const dx = clampValue(rawDx, dxMin, dxMax)
    const dy = clampValue(rawDy, dyMin, dyMax)
    if (Math.abs(dx) > 2 || Math.abs(dy) > 2) dragMoved.value = true
    scheduleInteractionFrame(() => {
      startOffsets.forEach((entry) => {
        entry.item.dragOffset = { x: entry.x + dx, y: entry.y + dy }
      })
    })
  }

  const onMouseUp = () => {
    startOffsets.forEach((entry) => {
      if (entry.item.dragOffset) {
        entry.item.top = Math.round(((entry.item.top || 0) + entry.item.dragOffset.y) / 5) * 5
        entry.item.left = Math.round(((entry.item.left || 0) + entry.item.dragOffset.x) / 5) * 5
        entry.item.dragOffset = { x: 0, y: 0 }
      }
    })
    isCanvasInteracting.value = false
    draggingIndex.value = -1
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
}

const RESIZE_DIRECTIONS = ['n', 's', 'e', 'w', 'ne', 'nw', 'se', 'sw']

const showImageHandles = (index, comp) => {
  return selectedIndices.value.length === 1
    && selectedComponent.value === index
    && !!comp
    && comp.type === 'image'
}

const startImageResize = (event, index, direction) => {
  event.preventDefault()
  event.stopPropagation()

  if (direction === 'move') {
    startCompDrag(event, index)
    return
  }

  selectedIndices.value = [index]
  const comp = components.value[index]
  if (!comp) return

  const itemEl = event.currentTarget ? event.currentTarget.closest('.canvas-item') : null
  const rect = itemEl ? itemEl.getBoundingClientRect() : null
  const zoom = canvasZoom.value || 1
  const startWidth = rect ? rect.width / zoom : (Number(comp.width) || 80)
  const startHeight = rect ? rect.height / zoom : (Number(comp.height) || 80)
  const startLeft = Number(comp.left) || 0
  const startTop = Number(comp.top) || 0

  const startX = event.clientX
  const startY = event.clientY
  isCanvasInteracting.value = true

  const onMouseMove = (e) => {
    dragMoved.value = true
    const dx = (e.clientX - startX) / zoom
    const dy = (e.clientY - startY) / zoom

    const hasE = direction.includes('e')
    const hasW = direction.includes('w')
    const hasN = direction.includes('n')
    const hasS = direction.includes('s')

    let width = startWidth
    let height = startHeight

    if (hasE) width = startWidth + dx
    if (hasW) width = startWidth - dx
    if (hasS) height = startHeight + dy
    if (hasN) height = startHeight - dy

    const keepRatio = comp.lockRatio === true || e.shiftKey
    if (keepRatio && startWidth > 0 && startHeight > 0) {
      const ratio = startHeight / startWidth
      if (hasE || hasW) {
        height = width * ratio
      } else if (hasN || hasS) {
        width = height * ratio
      }
    }

    width = Math.max(16, width)
    height = Math.max(12, height)

    let left = startLeft
    let top = startTop
    if (hasW) {
      left = startLeft + (startWidth - width)
    } else if (keepRatio && !hasE && !hasW) {
      left = startLeft + (startWidth - width) / 2
    }
    if (hasN) {
      top = startTop + (startHeight - height)
    }

    // 限制在可打印区域内，不允许超出纸张边距
    width = Math.min(width, Math.max(16, contentSize.value.width - Math.max(0, left)))
    height = Math.min(height, Math.max(12, contentSize.value.height - Math.max(0, top)))
    left = clampValue(left, 0, Math.max(0, contentSize.value.width - width))
    top = clampValue(top, 0, Math.max(0, contentSize.value.height - height))

    scheduleInteractionFrame(() => {
      comp.width = Math.round(width)
      comp.height = Math.round(height)
      comp.left = Math.round(left)
      comp.top = Math.round(top)
    })
  }

  const onMouseUp = () => {
    isCanvasInteracting.value = false
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
}

const getTransformBoxStyle = (comp) => {
  const style = {
    position: 'absolute',
    top: '0',
    left: '0',
    right: '0',
    bottom: '0',
    pointerEvents: 'none'
  }
  return style
}

const startTransformMove = (event, index) => {
  startCompDrag(event, index)
}

const startTransform = (event, index, direction) => {
  event.preventDefault()
  event.stopPropagation()

  selectedComponent.value = index
  const comp = components.value[index]

  const el = event.currentTarget.closest('.canvas-item')
  const rect = el.getBoundingClientRect()

  const startX = event.clientX
  const startY = event.clientY

  const startWidth = rect.width
  const startHeight = rect.height
  const startLeft = rect.left
  const startTop = rect.top
  isCanvasInteracting.value = true

  const onMouseMove = (e) => {
    scheduleInteractionFrame(() => {
      const dx = (e.clientX - startX) / canvasZoom.value
      const dy = (e.clientY - startY) / canvasZoom.value

      if (direction === 'e') {
        comp.transformWidth = Math.max(1, startWidth + dx)
      } else if (direction === 'w') {
        comp.transformWidth = Math.max(1, startWidth - dx)
        comp.transformOffsetX = dx
      } else if (direction === 's') {
        comp.transformHeight = Math.max(20, startHeight + dy)
      } else if (direction === 'n') {
        comp.transformHeight = Math.max(20, startHeight - dy)
        comp.transformOffsetY = dy
      } else if (direction === 'se') {
        comp.transformWidth = Math.max(1, startWidth + dx)
        comp.transformHeight = Math.max(20, startHeight + dy)
      } else if (direction === 'sw') {
        comp.transformWidth = Math.max(1, startWidth - dx)
        comp.transformHeight = Math.max(20, startHeight + dy)
        comp.transformOffsetX = dx
      } else if (direction === 'ne') {
        comp.transformWidth = Math.max(1, startWidth + dx)
        comp.transformHeight = Math.max(20, startHeight - dy)
        comp.transformOffsetY = dy
      } else if (direction === 'nw') {
        comp.transformWidth = Math.max(1, startWidth - dx)
        comp.transformHeight = Math.max(20, startHeight - dy)
        comp.transformOffsetX = dx
        comp.transformOffsetY = dy
      }
    })
  }

  const onMouseUp = () => {
    isCanvasInteracting.value = false
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
}

const autoFill = () => {
  components.value = [
    { type: 'hospitalHeader', text: '苍溪县中医医院检验报告', fontSize: 20, align: 'center', top: 10, left: 0, width: 793 },
    { type: 'hospitalInfo', text: '地址：苍溪县陵江镇解放路西段49号  电话：0839-5220000', fontSize: 9, align: 'center', top: 45, left: 0, width: 793 },
    { type: 'divider', top: 62, left: 0, width: 793 },
    { type: 'field', label: '患者姓名', field: 'patientName', showLabel: true, top: 72, left: 0, width: 120 },
    { type: 'field', label: '性别', field: 'gender', showLabel: true, top: 72, left: 160, width: 60 },
    { type: 'field', label: '年龄', field: 'age', showLabel: true, top: 72, left: 250, width: 60 },
    { type: 'field', label: '病历号', field: 'medicalRecordNo', showLabel: true, top: 72, left: 340, width: 140 },
    { type: 'field', label: '病区', field: 'ward', showLabel: true, top: 72, left: 520, width: 120 },
    { type: 'field', label: '床号', field: 'bedNo', showLabel: true, top: 72, left: 670, width: 70 },
    { type: 'field', label: '科室', field: 'department', showLabel: true, top: 100, left: 0, width: 120 },
    { type: 'field', label: '样本条码', field: 'sampleBarcode', showLabel: true, top: 100, left: 160, width: 160 },
    { type: 'field', label: '检测号', field: 'testNo', showLabel: true, top: 100, left: 360, width: 130 },
    { type: 'field', label: '标本', field: 'specimen', showLabel: true, top: 100, left: 520, width: 80 },
    { type: 'field', label: '采集时间', field: 'collectTime', showLabel: true, top: 100, left: 630, width: 140 },
    { type: 'field', label: '临床诊断', field: 'diagnosis', showLabel: true, top: 128, left: 0, width: 300 },
    { type: 'field', label: '检验项目', field: 'testItems', showLabel: true, top: 128, left: 340, width: 200 },
    { type: 'field', label: '申请医生', field: 'requestDoctor', showLabel: true, top: 128, left: 580, width: 100 },
    { type: 'divider', top: 155, left: 0, width: 793 },
    { type: 'resultTable', title: '', rows: 10, height: 690, top: 165, left: 0, width: 793 },
    { type: 'divider', top: 870, left: 0, width: 793 },
    { type: 'signLinePair', leftLabel: '检验者签名', rightLabel: '审核者签名', top: 875, left: 0, width: 793 },
    { type: 'footerNote', text: '备注：本检测结果仅对所送检标本负责，如有疑问请在收到报告后3日内提出。', top: 905, left: 0, width: 793 },
    { type: 'field', label: '申请医生', field: 'requestDoctor', showLabel: true, top: 925, left: 0, width: 100 },
    { type: 'field', label: '采样时间', field: 'sampleTime', showLabel: true, top: 925, left: 130, width: 160 },
    { type: 'field', label: '接收时间', field: 'receiveTime', showLabel: true, top: 925, left: 330, width: 160 },
    { type: 'field', label: '报告时间', field: 'reportTime', showLabel: true, top: 925, left: 530, width: 160 },
    { type: 'field', label: '检验者', field: 'inspector', showLabel: true, top: 945, left: 0, width: 100 },
    { type: 'field', label: '审核者', field: 'reviewer', showLabel: true, top: 945, left: 200, width: 100 },
    { type: 'footerInfo', text: '地址：苍溪县陵江镇解放路西段49号  电话：0839-5220000  邮编：628400', top: 965, left: 0, width: 793 },
  ]
  fitComponentsToContent(793, 1123)
  selectedComponent.value = null
}

const autoFillA5DoubleColumn = () => {
  pageSize.value = 'A5_LANDSCAPE'
  components.value = [
    // 抬头：医院名称（左）+ 检验报告单（中）+ 报告类型（右）
    { type: 'field', label: '', field: 'yymc', showLabel: false, fontSize: 12, fontWeight: 'bold', top: 4, left: 4, width: 250 },
    { type: 'hospitalHeader', text: '检验报告单', fontSize: 16, align: 'center', top: 0, left: 0, width: 794 },
    { type: 'field', label: '', field: 'bgmc', showLabel: false, fontSize: 11, fontWeight: 'bold', textAlign: 'right', top: 6, left: 544, width: 246 },
    { type: 'subtitle', text: 'The Laboratory Report Of The Hospital', fontSize: 6, align: 'center', top: 24, left: 0, width: 794 },
    { type: 'divider', top: 38, left: 0, width: 794 },
    // 患者信息：三列三行，与纸质报告单一致
    { type: 'field', label: '姓名', field: 'patientName', showLabel: true, top: 44, left: 6, width: 150 },
    { type: 'field', label: '标本种类', field: 'specimen', showLabel: true, top: 44, left: 560, width: 228 },
    { type: 'field', label: '性别', field: 'gender', showLabel: true, top: 60, left: 6, width: 150 },
    { type: 'field', label: '条码号', field: 'sampleBarcode', showLabel: true, top: 60, left: 560, width: 228 },
    { type: 'field', label: '年龄', field: 'age', showLabel: true, top: 76, left: 6, width: 150 },
    { type: 'field', label: '病历号', field: 'medicalRecordNo', showLabel: true, top: 76, left: 270, width: 270 },
    { type: 'field', label: '诊断', field: 'diagnosis', showLabel: true, top: 76, left: 560, width: 228 },
    { type: 'divider', top: 94, left: 0, width: 794 },
    // 双列结果表：项目 / 英文 / 结果 / 生物参考区间 / 单位
    { type: 'doubleColumnResultTable', title: '', rows: 18, height: 310, showEnglish: true, top: 100, left: 2, width: 790 },
    // 页脚
    { type: 'field', label: '采样时间', field: 'sampleTime', showLabel: true, top: 420, left: 4, width: 196 },
    { type: 'field', label: '接收时间', field: 'receiveTime', showLabel: true, top: 420, left: 200, width: 196 },
    { type: 'field', label: '检验时间', field: 'collectTime', showLabel: true, top: 420, left: 396, width: 196 },
    { type: 'field', label: '报告时间', field: 'reportTime', showLabel: true, top: 420, left: 592, width: 198 },
    { type: 'field', label: '申请医生', field: 'requestDoctor', showLabel: true, top: 438, left: 4, width: 196 },
    { type: 'field', label: '检验者', field: 'inspector', showLabel: true, top: 438, left: 200, width: 196 },
    { type: 'field', label: '审核者', field: 'reviewer', showLabel: true, top: 438, left: 396, width: 196 },
    { type: 'image', srcType: 'field', field: 'chartImage', label: '检验图形', top: 452, left: 592, width: 198, height: 58, align: 'center' },
    { type: 'footerNote', text: '注：此结果仅对本次送检标本负责，如有疑问请及时联系检验科。', top: 462, left: 4, width: 570 },
    { type: 'footerInfo', text: '地址：XX省XX市XX路XX号  电话：XXXX-XXXXXXXX  邮编：XXXXXX', top: 522, left: 4, width: 790 }
  ]
  fitComponentsToContent(794, 559)
  selectedComponent.value = null
}

const addComponent = (type, options = {}) => {
  const lastTop = components.value.length > 0
    ? Math.max(...components.value.map(c => c.top || 0)) + 40
    : 20
  let comp = { type, top: lastTop, left: 0, marginTop: 0, marginBottom: 0 }

  switch (type) {
    case 'title':
    case 'hospitalHeader':
      comp = { ...comp, text: '检验报告单', fontSize: 20, align: 'center', left: 0, width: 793 }
      break
    case 'subtitle':
      comp = { ...comp, text: 'Laboratory Report', fontSize: 14, align: 'center', left: 0, width: 793 }
      break
    case 'hospitalInfo':
      comp = { ...comp, text: '地址：XX市XX路XX号  电话：XXXX-XXXXXXXX', fontSize: 10, align: 'center', left: 0, width: 793 }
      break
    case 'patientInfo':
      comp = { ...comp, label: '患者信息', left: 0, width: 793 }
      break
    case 'divider':
      comp = { ...comp, style: 'solid', orientation: 'horizontal', margin: '12px 0', left: 0, width: 793 }
      break
    case 'space':
      comp = { ...comp, height: 20, left: 0, width: 793 }
      break
    case 'field':
      comp = {
        ...comp,
        label: options.label || '字段',
        field: options.field || 'fieldName',
        showLabel: true,
        labelWidth: 80,
        fontSize: 12,
        left: 0,
        width: 200
      }
      break
    case 'fieldRow':
      comp = { ...comp, fields: options.fields || [], left: 0, width: 793 }
      break
    case 'resultTable':
      comp = { ...comp, title: '检验结果', rows: 5, height: 300, left: 0, width: 793, columns: createDefaultTableColumns({ showEnglish: false }) }
      break
    case 'doubleColumnResultTable':
      comp = { ...comp, title: '', rows: 18, height: 300, left: 0, width: 786, columns: createDefaultTableColumns({ showEnglish: true }) }
      break
    case 'signatureBlock':
      comp = { ...comp, left: 0, width: 793 }
      break
    case 'doctorSignLine':
      comp = { ...comp, width: 120, left: 0 }
      break
    case 'signLine':
      comp = { ...comp, width: 100, label: '签名', left: 0 }
      break
    case 'signLinePair':
      comp = { ...comp, leftLabel: '检验者签名', rightLabel: '审核者签名', left: 0, width: 793 }
      break
    case 'footerNote':
      comp = { ...comp, text: '备注：本检测结果仅对所送检标本负责，如有疑问请在收到报告后3日内提出。', left: 0, width: 793 }
      break
    case 'footerInfo':
      comp = { ...comp, text: '地址：XX省XX市XX路XX号  电话：XXXX-XXXXXXXX  邮编：XXXXXX', left: 0, width: 793 }
      break
    case 'image':
      comp = {
        ...comp,
        src: options.srcType === 'field' ? undefined : (options.src || 'hospitalLogo'),
        srcType: options.srcType || 'asset',
        field: options.field || '',
        label: options.label || '图片',
        width: options.srcType === 'field' ? 260 : (options.src === 'doctorSignature' ? 120 : 80),
        height: options.srcType === 'field' ? 110 : 'auto',
        align: 'center',
        showLabel: false,
        imageFit: 'contain',
        signatureBold: false,
        left: 0
      }
      break
  }

  ensureComponentDefaults(comp)
  clampComponentPosition(comp)
  components.value.push(comp)
  selectedComponent.value = components.value.length - 1
}

const deleteComponent = (index) => {
  components.value.splice(index, 1)
  selectedIndices.value = selectedIndices.value
    .filter(i => i !== index)
    .map(i => (i > index ? i - 1 : i))
}

const deleteSelectedComponents = () => {
  const targets = [...selectedIndices.value].sort((a, b) => b - a)
  targets.forEach(i => components.value.splice(i, 1))
  selectedIndices.value = []
}

const clearAll = () => {
  components.value = []
  selectedIndices.value = []
}

const deleteTemplate = async () => {
  if (!currentTemplateId.value) return
  try {
    await axios.delete(`/api/report-template/${currentTemplateId.value}`)
    ElMessage.success('删除成功')
    currentTemplateId.value = null
    components.value = []
    await loadTemplateList()
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

const toggleTemplateSelect = (templateId) => {
  const index = selectedTemplateIds.value.indexOf(templateId)
  if (index > -1) {
    selectedTemplateIds.value.splice(index, 1)
  } else {
    selectedTemplateIds.value.push(templateId)
  }
}

const batchDeleteTemplates = async () => {
  if (selectedTemplateIds.value.length === 0) return
  try {
    await Promise.all(selectedTemplateIds.value.map(id =>
      axios.delete(`/api/report-template/${id}`)
    ))
    ElMessage.success('批量删除成功')
    selectedTemplateIds.value = []
    currentTemplateId.value = null
    components.value = []
    await loadTemplateList()
  } catch (e) {
    ElMessage.error('批量删除失败')
  }
}

const loadTemplate = async (templateId) => {
  if (!templateId) return
  try {
    const { data: template } = await axios.get(`/api/report-template/${templateId}`)
    currentTemplateId.value = templateId
    templateSbDjidList.value = Array.isArray(template.sbDjidList)
      ? template.sbDjidList
      : (template.sb_djid ? [template.sb_djid] : [])
    templateCategory.value = template.template_category === 'BARCODE' ? 'BARCODE' : 'REPORT'
    templateBgbh.value = template.bgbh || ''
    templateBgmc.value = template.bgmc || ''
    pageSize.value = templateCategory.value === 'BARCODE' ? 'CUSTOM' : 'A4'
    paperWidthMm.value = Number(template.paper_width_mm || 60)
    paperHeightMm.value = Number(template.paper_height_mm || 40)
    pageMargin.value = createDefaultPageMargin()

    if (template.html_content) {
      try {
        const parsed = JSON.parse(template.html_content)
        if (Array.isArray(parsed.components)) {
          components.value = parsed.components
          // 旧模板的单一电子签图片统一迁移为初审电子签
          components.value.forEach((comp) => {
            if (comp && comp.type === 'image' && comp.srcType === 'field' && comp.field === 'electronicSignature') {
              comp.field = 'firstAuditSignature'
              if (!comp.label || comp.label === '电子签图片') comp.label = '初审电子签'
            }
          })
          pageSize.value = pageSizeOptions[parsed.pageSize] ? parsed.pageSize : pageSize.value
          if (parsed.paperWidthMm) paperWidthMm.value = Number(parsed.paperWidthMm)
          if (parsed.paperHeightMm) paperHeightMm.value = Number(parsed.paperHeightMm)
          pageMargin.value = parsed.pageMargin
            ? {
                top: Number(parsed.pageMargin.top) || 0,
                right: Number(parsed.pageMargin.right) || 0,
                bottom: Number(parsed.pageMargin.bottom) || 0,
                left: Number(parsed.pageMargin.left) || 0
              }
            : createDefaultPageMargin()
          clampAllComponents()
          return
        }
      } catch (e) {}
    }

    components.value = []
  } catch (e) {
    components.value = []
  }
}

const estimateResultTextUnits = (value) => {
  let units = 0
  for (const char of String(value ?? '')) {
    units += char.codePointAt(0) > 127 ? 1 : 0.55
  }
  return units
}

const estimateWrappedLineCount = (value, unitsPerLine) => {
  return String(value ?? '').split(/\r?\n/).reduce((total, line) => {
    return total + Math.max(1, Math.ceil(estimateResultTextUnits(line) / unitsPerLine))
  }, 0)
}

const estimateResultRowHeight = (comp, row, columns, displayIndex, doubleColumn) => {
  const fontSize = resolveResultTableFontSize(comp, doubleColumn ? 8 : 10)
  const lineHeight = resolveResultTableLineHeight(comp, doubleColumn ? 8 : 10)
  let lineCount = 1
  columns.forEach((column) => {
    if (!column?.wrap) return
    const text = getTableRowValue(row, column, displayIndex)
    const columnWidth = Math.max(1, (Number(column.width) || 100) - 12)
    const unitsPerLine = Math.max(1, columnWidth / fontSize)
    lineCount = Math.max(lineCount, estimateWrappedLineCount(text, unitsPerLine))
  })
  return lineCount * lineHeight + RESULT_TABLE_CELL_VERTICAL_PADDING
}

const estimateComboHeaderHeight = (comp, comboName, columns, doubleColumn) => {
  if (!comboName) return 0
  const fontSize = resolveResultTableFontSize(comp, doubleColumn ? 8 : 10)
  const lineHeight = resolveResultTableLineHeight(comp, doubleColumn ? 8 : 10)
  const columnWidth = columns.reduce((total, column) => total + Math.max(1, Number(column.width) || 100), 0)
  const componentWidth = Math.max(1, Number(comp?.width) || columnWidth * (doubleColumn ? 2 : 1))
  const headerWidth = doubleColumn ? Math.max(1, (componentWidth - 8) / 2) : componentWidth
  const unitsPerLine = Math.max(1, (headerWidth - 8) / fontSize)
  return estimateWrappedLineCount(comboName, unitsPerLine) * lineHeight + RESULT_TABLE_CELL_VERTICAL_PADDING
}

const takeRowsWithinHeight = (rows, start, comp, columns, maxHeight, doubleColumn, forceFirstCombo) => {
  if (start >= rows.length) return 0
  const lineHeight = resolveResultTableLineHeight(comp, doubleColumn ? 8 : 10)
  const tableHeaderHeight = lineHeight + RESULT_TABLE_CELL_VERTICAL_PADDING + RESULT_TABLE_HEADER_BORDER
  const availableHeight = Math.max(1, maxHeight - tableHeaderHeight)
  let usedHeight = 0
  let count = 0
  let lastCombo = ''

  while (start + count < rows.length) {
    const row = rows[start + count]
    const comboName = row?.comboName || ''
    let rowHeight = estimateResultRowHeight(comp, row, columns, start + count, doubleColumn)
    const startsNewCombo = comboName && (comboName !== lastCombo || (forceFirstCombo && count === 0))
    if (startsNewCombo) {
      rowHeight += estimateComboHeaderHeight(comp, comboName, columns, doubleColumn)
    }
    if (count > 0 && usedHeight + rowHeight > availableHeight) break
    usedHeight += rowHeight
    count++
    if (comboName) lastCombo = comboName
  }

  return Math.max(1, count)
}

const normalizeResultComboNames = (rows) => {
  let currentComboName = ''
  return rows.map((row) => {
    const comboName = row?.comboName || ''
    if (comboName) {
      currentComboName = comboName
      return row
    }
    return currentComboName ? { ...row, comboName: currentComboName } : row
  })
}

const paginateResultRowsByHeight = (comp, rows, columns, maxHeight, doubleColumn) => {
  if (!rows.length) return [{ start: 0, leftRows: [], rightRows: [] }]
  rows = normalizeResultComboNames(rows)
  const pages = []
  let cursor = 0
  while (cursor < rows.length) {
    if (doubleColumn) {
      const leftCount = takeRowsWithinHeight(rows, cursor, comp, columns, maxHeight, true, true)
      const rightStart = cursor + leftCount
      const rightCount = takeRowsWithinHeight(rows, rightStart, comp, columns, maxHeight, true, true)
      pages.push({
        start: cursor,
        leftRows: rows.slice(cursor, rightStart),
        rightRows: rows.slice(rightStart, rightStart + rightCount)
      })
      cursor = rightStart + rightCount
    } else {
      const count = takeRowsWithinHeight(rows, cursor, comp, columns, maxHeight, false, true)
      pages.push({ start: cursor, leftRows: rows.slice(cursor, cursor + count), rightRows: [] })
      cursor += count
    }
  }
  return pages
}

const getResultTablePreviewRows = (comp) => {
  const rows = resultRows.value
  if (!rows.length) return []
  const pages = paginateResultRowsByHeight(
    comp,
    rows,
    getTableColumns(comp),
    resolveResultTableHeight(comp),
    false
  )
  return pages[0]?.leftRows || []
}

const getDoubleColumnPreviewRows = (comp) => {
  const rows = resultRows.value
  if (!rows.length) return { leftRows: [], rightRows: [] }
  const pages = paginateResultRowsByHeight(
    comp,
    rows,
    getTableColumns(comp),
    resolveResultTableHeight(comp),
    true
  )
  return pages[0] || { leftRows: [], rightRows: [] }
}

const resolveResultTableHeight = (comp) => {
  const paperHeightMm = pageSize.value === 'CUSTOM'
    ? (Number(paperHeightMm.value) || 40)
    : (pageSize.value === 'A5_LANDSCAPE' ? 148 : (pageSize.value === 'A5' ? 210 : 297))
  const contentHeightMm = Math.max(10, paperHeightMm - (Number(pageMargin.value.top) || 0) - (Number(pageMargin.value.bottom) || 0))
  const pageHeight = Math.max(40, contentHeightMm * 3.779527559)
  const top = Math.max(0, Number(comp?.top) || 0)
  const configured = Number(comp?.height)
  if (Number.isFinite(configured) && configured > 0) {
    return Math.min(configured, Math.max(40, pageHeight - top))
  }

  let nextTop = pageHeight
  components.value.forEach((candidate) => {
    if (!candidate || candidate === comp) return
    const candidateTop = Number(candidate.top)
    if (Number.isFinite(candidateTop) && candidateTop > top + 1) {
      nextTop = Math.min(nextTop, candidateTop - 4)
    }
  })
  return Math.max(40, nextTop - top)
}

const generateHtml = (data = null) => {
  const pageMarginCss = `${Number(pageMargin.value.top) || 0}mm ${Number(pageMargin.value.right) || 0}mm ${Number(pageMargin.value.bottom) || 0}mm ${Number(pageMargin.value.left) || 0}mm`
  const pageCssSize = pageSize.value === 'CUSTOM'
    ? `${Number(paperWidthMm.value) || 60}mm ${Number(paperHeightMm.value) || 40}mm`
    : (pageSize.value === 'A5_LANDSCAPE' ? 'A5 landscape' : (pageSize.value === 'A5' ? 'A5' : 'A4'))
  const paperHeightValueMm = pageSize.value === 'CUSTOM'
    ? (Number(paperHeightMm.value) || 40)
    : (pageSize.value === 'A5_LANDSCAPE' ? 148 : (pageSize.value === 'A5' ? 210 : 297))
  const pageContentHeightMm = Math.max(10, paperHeightValueMm - (Number(pageMargin.value.top) || 0) - (Number(pageMargin.value.bottom) || 0))
  let html = `<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8"/>
<meta name="page-size" content="${pageSize.value}"/>
<meta name="page-margin" content="${Number(pageMargin.value.top) || 0},${Number(pageMargin.value.right) || 0},${Number(pageMargin.value.bottom) || 0},${Number(pageMargin.value.left) || 0}"/>
<style>
@page{size:${pageCssSize};margin:${pageMarginCss};}
body{margin:0;font-family:SimSun,serif;}
.result-table-wrap{width:100%;overflow-x:auto;}
@media print{
  .result-table-wrap{overflow:visible !important;}
  .result-table{break-inside:auto;page-break-inside:auto;}
  .result-table thead{display:table-header-group;}
  .result-table tr,.result-table th,.result-table td{break-inside:avoid;page-break-inside:avoid;}
  .result-table-page{break-after:page;page-break-after:always;break-inside:avoid;page-break-inside:avoid;}
  .result-table-page .result-table-wrap{break-inside:avoid;page-break-inside:avoid;}
  .result-table-page:last-child{break-after:auto;page-break-after:auto;}
}
</style>
</head>
<body>`

  const comps = [...components.value].sort((a, b) => (a.top || 0) - (b.top || 0))

  let i = 0
  let resultTablePassed = false
  let pendingResultPageClose = false
  while (i < comps.length) {
    const comp = comps[i]

    if (resultTablePassed && comp.type !== 'resultTable') {
      if (!html.includes('class="footer-push"')) {
        html += `<div class="footer-push">`
      }
    }

    switch (comp.type) {
      case 'title':
      case 'hospitalHeader':
        html += `<h1 style="${getGeneratedTextStyle(comp, 16)};margin:4pt 0 2pt 0;">${comp.text || '报告标题'}</h1>`
        i++
        break
      case 'subtitle':
        html += `<p style="${getGeneratedTextStyle(comp, 8)};margin:2pt 0;">${comp.text || ''}</p>`
        i++
        break
      case 'hospitalInfo':
        html += `<p style="${getGeneratedTextStyle(comp, 8)};margin:2pt 0;">${comp.text || ''}</p>`
        i++
        break
      case 'divider':
        if ((comp.orientation || 'horizontal') === 'horizontal') {
          html += `<hr/>`
        } else {
          html += `<div style="height:${comp.height || 80}px;display:flex;justify-content:center;"><div style="height:100%;border-left:1px solid #333;"></div></div>`
        }
        i++
        break
      case 'space': {
        const h = Math.round((comp.height || 20) * 0.75)
        html += `<div style="height:${h}pt;"></div>`
        i++
        break
      }
      case 'patientInfo':
        html += `<p style="${getGeneratedTextStyle(comp, 10)};margin:4pt 0 2pt 0;">${comp.label || '患者信息'}</p>`
        i++
        break
      case 'field': {
        const currentTop = comp.top
        const rowFields = []
        while (i < comps.length && comps[i].type === 'field' && Math.abs((comps[i].top || 0) - (currentTop || 0)) <= 5) {
          rowFields.push(comps[i])
          i++
        }
        html += `<p style="margin:2pt 0;">`
        rowFields.forEach(f => {
          const lbl = f.showLabel ? `${f.label}：` : ''
          html += `<span style="${getGeneratedTextStyle(f, 9)};margin-right:8px;">${lbl}{{${f.field}}}</span>`
        })
        html += `</p>`
        break
      }
      case 'resultTable': {
        const title = comp.title || '检验结果'
        if (title) {
          html += `<p style="font-weight:bold;font-size:10pt;margin:4pt 0 2pt 0;">${title}</p>`
        }
        const bodyStart = html.indexOf('<body>')
        const pagePrefixHtml = bodyStart >= 0 ? html.slice(bodyStart + 6) : ''
        if (bodyStart >= 0) html = html.slice(0, bodyStart + 6)
        const columns = getTableColumns(comp)
        const tableWidth = getTableDisplayWidth(comp)
        const tableLimitPx = resolveResultTableHeight(comp)
        const rows = (data && data.resultRows && data.resultRows.length > 0) ? data.resultRows : []
        const pages = paginateResultRowsByHeight(comp, rows, columns, tableLimitPx, false)
        const headerStyle = (column) => `width:${Number(column.width) || 100}px;border:none;border-bottom:1px solid #333;padding:2px 4px;${getResultTableFontStyle(comp, 12)}text-align:${column.align || 'left'};white-space:${column.wrap ? 'normal' : 'nowrap'};word-break:${column.wrap ? 'break-word' : 'normal'};overflow:hidden;`
        const cellStyle = (column) => `width:${Number(column.width) || 100}px;border:none;padding:2px 4px;${getResultTableFontStyle(comp, 12)}text-align:${column.align || 'left'};white-space:${column.wrap ? 'normal' : 'nowrap'};word-break:${column.wrap ? 'break-word' : 'normal'};overflow:hidden;vertical-align:top;`
        const renderTable = (pageRows, pageStart) => {
          let table = `<div class="result-table-wrap" style="max-height:${tableLimitPx}px;overflow:hidden;"><table class="result-table" style="width:${tableWidth}px;min-width:${getTableMinWidth(comp)}px;table-layout:fixed;border-collapse:collapse;border:none;" cellspacing="0"><thead><tr>`
          columns.forEach(column => {
            table += `<th style="${headerStyle(column)}">${column.label || ''}</th>`
          })
          table += '</tr></thead><tbody>'
          const rowCount = pageRows.length > 0 ? pageRows.length : 1
          let lastCombo = ''
          for (let r = 0; r < rowCount; r++) {
            const row = pageRows[r] || {}
            const comboName = row.comboName || ''
            if (comboName && (comboName !== lastCombo || r === 0)) {
              table += `<tr><td colspan="${columns.length}" style="background:#f5f7fa;color:#303133;${getResultTableFontStyle(comp, 12, 'bold')}padding:2px 4px 2px 0;text-align:left;">${comboName}</td></tr>`
              lastCombo = comboName
            }
            table += '<tr>'
            columns.forEach((column) => {
              const value = getTableRowValue(row, column, pageStart + r)
              table += `<td style="${cellStyle(column)}">${value === '' ? '&nbsp;' : value}</td>`
            })
            table += '</tr>'
          }
          table += '</tbody></table></div>'
          return table
        }
        for (let pageIndex = 0; pageIndex < pages.length; pageIndex++) {
          const page = pages[pageIndex]
          html += `<div class="result-table-page" style="height:${pageContentHeightMm}mm;box-sizing:border-box;overflow:hidden;">${pagePrefixHtml}${renderTable(page.leftRows, page.start)}`
          if (pageIndex < pages.length - 1) {
            html += '</div>'
          } else {
            pendingResultPageClose = true
          }
        }
        resultTablePassed = true
        i++
        break
      }
      case 'doubleColumnResultTable': {
        const bodyStart = html.indexOf('<body>')
        const pagePrefixHtml = bodyStart >= 0 ? html.slice(bodyStart + 6) : ''
        if (bodyStart >= 0) html = html.slice(0, bodyStart + 6)
        const rows = (data && data.resultRows && data.resultRows.length > 0) ? data.resultRows : []
        const columns = getTableColumns(comp)
        const tableWidth = getTableDisplayWidth(comp)
        const tableLimitPx = resolveResultTableHeight(comp)
        const pages = paginateResultRowsByHeight(comp, rows, columns, tableLimitPx, true)
        const headerStyle = (column) => `width:${Number(column.width) || 100}px;border:none;border-bottom:1px solid #333;padding:2px 3px;${getResultTableFontStyle(comp, 8)}text-align:${column.align || 'left'};white-space:${column.wrap ? 'normal' : 'nowrap'};word-break:${column.wrap ? 'break-word' : 'normal'};overflow:hidden;`
        const cellStyle = (column) => `width:${Number(column.width) || 100}px;border:none;padding:2px 3px;${getResultTableFontStyle(comp, 8)}text-align:${column.align || 'left'};white-space:${column.wrap ? 'normal' : 'nowrap'};word-break:${column.wrap ? 'break-word' : 'normal'};overflow:hidden;vertical-align:top;`
        const renderRows = (halfRows, offset, previousComboName = '') => {
          let body = ''
          let lastCombo = previousComboName
          const halfRowCount = Math.max(halfRows.length, 1)
          for (let r = 0; r < halfRowCount; r++) {
            const row = halfRows[r] || {}
            const comboName = row.comboName || ''
            if (comboName && comboName !== lastCombo) {
              body += `<tr><td colspan="${columns.length}" style="background:#f5f7fa;color:#303133;${getResultTableFontStyle(comp, 8, 'bold')}padding:2px 3px 2px 0;text-align:left;">${comboName}</td></tr>`
              lastCombo = comboName
            }
            body += '<tr>'
            columns.forEach(column => {
              const value = getTableRowValue(row, column, offset + r)
              body += `<td style="${cellStyle(column)}">${value === '' ? '&nbsp;' : value}</td>`
            })
            body += '</tr>'
          }
          return body
        }
        const renderTable = (halfRows, offset, previousComboName = '') => {
          let table = `<table class="result-table double-result-table" style="width:100%;border-collapse:collapse;table-layout:fixed;" cellspacing="0"><thead><tr>`
          columns.forEach(column => {
            table += `<th style="${headerStyle(column)}">${column.label || ''}</th>`
          })
          table += `</tr></thead><tbody>${renderRows(halfRows, offset, previousComboName)}</tbody></table>`
          return table
        }
        let previousPageLastCombo = ''
        for (let pageIndex = 0; pageIndex < pages.length; pageIndex++) {
          const page = pages[pageIndex]
          const leftLastCombo = getLastResultComboName(page.leftRows, previousPageLastCombo)
          html += `<div class="result-table-page" style="height:${pageContentHeightMm}mm;box-sizing:border-box;overflow:hidden;">${pagePrefixHtml}<div class="result-table-wrap" style="max-height:${tableLimitPx}px;overflow:hidden;"><div style="width:${tableWidth}px;min-width:${getTableMinWidth(comp) * 2}px;display:flex;gap:8px;align-items:flex-start;">`
          html += `<div style="flex:1;min-width:0;">${renderTable(page.leftRows, page.start, previousPageLastCombo)}</div>`
          html += `<div style="flex:1;min-width:0;">${renderTable(page.rightRows, page.start + page.leftRows.length, leftLastCombo)}</div>`
          html += '</div></div>'
          previousPageLastCombo = getLastResultComboName(page.rightRows, leftLastCombo)
          if (pageIndex < pages.length - 1) {
            html += '</div>'
          } else {
            pendingResultPageClose = true
          }
        }
        resultTablePassed = true
        i++
        break
      }
      case 'signLine':
        html += `<span style="${getGeneratedTextStyle(comp, 9)}">${comp.label || '医生签名'}_________________________</span>`
        i++
        break
      case 'signLinePair':
        html += `<table style="width:100%;margin:0;" cellspacing="0"><tr><td style="border:none;padding:0;text-align:left;">_________________________</td><td style="border:none;padding:0;text-align:right;">_________________________</td></tr><tr><td style="border:none;padding:0;text-align:left;font-size:7pt;">${comp.leftLabel || '检验者签名'}</td><td style="border:none;padding:0;text-align:right;font-size:7pt;">${comp.rightLabel || '审核者签名'}</td></tr></table>`
        i++
        break
      case 'signatureBlock':
        html += `<table style="width:100%;" cellspacing="0"><tr>`
        html += `<td style="font-size:9pt;padding:3pt 4pt;border:none;">采样人：{{sampler}}</td>`
        html += `<td style="font-size:9pt;padding:3pt 4pt;border:none;">检验人：{{inspector}}</td>`
        html += `<td style="font-size:9pt;padding:3pt 4pt;border:none;">审核人：{{reviewer}}</td>`
        html += `</tr><tr>`
        html += `<td style="font-size:9pt;padding:3pt 4pt;border:none;">时间：{{sampleTime}}</td>`
        html += `<td style="font-size:9pt;padding:3pt 4pt;border:none;">时间：{{inspectTime}}</td>`
        html += `<td style="font-size:9pt;padding:3pt 4pt;border:none;">时间：{{reviewTime}}</td>`
        html += `</tr></table>`
        i++
        break
      case 'image': {
        if (comp.srcType === 'field') {
          const field = comp.field || 'chartImage'
          html += `<div style="text-align:${comp.align || 'center'};"><img src="{{${field}}}" style="width:${comp.width || 260}px;height:${comp.height || 110}px;object-fit:${comp.imageFit || 'contain'};background:transparent;${comp.signatureBold ? 'filter:drop-shadow(0 0 0.5px rgba(0,0,0,0.95)) contrast(1.15);' : ''}"/></div>`
          i++
          break
        }
        let imgSrc = ''
        if (comp.src === 'hospitalLogo') {
          imgSrc = imageStore.hospitalLogo
        } else if (comp.src === 'doctorSignature') {
          imgSrc = imageStore.doctorSignature
        } else if (comp.src === 'hospitalSeal') {
          imgSrc = imageStore.hospitalSeal
        } else {
          imgSrc = uploadedImages.value[comp.src] || ''
        }
        if (imgSrc) {
          html += `<div style="text-align:${comp.align || 'center'};"><img src="${imgSrc}" style="width:${comp.width || 80}px;height:${comp.height || 'auto'};object-fit:${comp.imageFit || 'contain'};background:transparent;${comp.signatureBold ? 'filter:drop-shadow(0 0 0.5px rgba(0,0,0,0.95)) contrast(1.15);' : ''}"/></div>`
        }
        i++
        break
      }
      case 'footerNote':
        html += `<p style="${getGeneratedTextStyle(comp, 8)};margin:2pt 0;">${comp.text || '备注：本检测结果仅对所送检标本负责，如有疑问请在收到报告后3日内提出。'}</p>`
        i++
        break
      case 'footerInfo':
        html += `<p style="${getGeneratedTextStyle(comp, 8)};margin:2pt 0;">${comp.text || ''}</p>`
        html += `<p style="font-size:1pt;margin:0;color:#fff;">&nbsp;</p>`
        i++
        break
      default:
        i++
        break
    }
  }

  if (html.includes('class="footer-push"')) {
    html += `</div>`
  }
  if (pendingResultPageClose) {
    html += `</div>`
  }

  html += `</body></html>`
  return html
}

const resolveAssetDataUrl = async (path) => {
  try {
    const resp = await fetch(path)
    if (!resp.ok) return ''
    const blob = await resp.blob()
    return await new Promise((resolve) => {
      const reader = new FileReader()
      reader.onload = () => resolve(reader.result || '')
      reader.onerror = () => resolve('')
      reader.readAsDataURL(blob)
    })
  } catch (e) {
    return ''
  }
}

const handlePreview = async () => {
  previewLoading.value = true
  previewVisible.value = true
  previewUrl.value = ''

  try {
    const previewData = {
      patientName: '张三', gender: '男', age: '45岁', bedNo: '003',
      department: '内科', specimenType: '血液', inpatientNo: '2024001234',
      specimen: '血清', medicalRecordNo: 'BL20240001', ward: '内科一病区',
      sampleBarcode: 'BC2024011500123', testNo: 'JC20240115001',
      diagnosis: '常规体检', requestDoctor: '王医生',
      collectTime: '2024-01-15 08:30', receiveTime: '2024-01-15 09:00',
      testTime: '2024-01-15 10:00', testItems: '血常规',
      sampler: '刘护士', sampleTime: '2024-01-15 08:30',
      inspector: '李医生', reviewer: '赵医生',
      reportTime: '2024-01-15 10:30', reviewTime: '2024-01-15 10:30',
      chartImage: 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAASwAAAB4CAIAAAB0jv7bAAAACXBIWXMAAAsTAAALEwEAmpwYAAAAWklEQVR4nO3QMQEAAAjDMMC/56EBHnWQS0m3ZgIAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAO8FZgAAAT8uHtQAAAAASUVORK5CYII='
    }
    previewData.chartWbc = previewData.chartImage
    previewData.chartRbc = previewData.chartImage
    previewData.chartPlt = previewData.chartImage
    const electronicSignature = await resolveAssetDataUrl(imageStore.doctorSignature)
    if (electronicSignature) {
      previewData.electronicSignature = electronicSignature
      previewData.firstAuditSignature = electronicSignature
      previewData.finalAuditSignature = electronicSignature
    }
    const html = generateHtml({ resultRows: resultRows.value, ...previewData })
    console.log('signLinePair HTML check:', html.includes('____________\u3000') ? 'NEW CODE OK' : 'OLD CODE - needs refresh')
    console.log('发送的data:', previewData)
    const { data: res } = await axios.post('/api/report/render', {
      html: html,
      data: previewData
    })
    console.log('后端返回:', res)
    if (res.success && res.pdf) {
      previewUrl.value = `data:application/pdf;base64,${res.pdf}`
    } else {
      ElMessage.error(res.message || '预览失败')
    }
  } catch (e) {
    console.error('预览错误:', e)
    ElMessage.error('预览失败: ' + (e.message || e))
  } finally {
    previewLoading.value = false
  }
}

const handleTemplateInstrumentChange = async (val) => {
  if (!currentTemplateId.value) return
  try {
    await axios.post('/api/report-template/save', {
      templateId: currentTemplateId.value,
      sbDjidList: Array.isArray(val) ? val : []
    })
    ElMessage.success(Array.isArray(val) && val.length ? '已关联仪器' : '已设为通用模板')
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

const handlePageSizeChange = () => {
  if (pageSize.value === 'CUSTOM') {
    ElMessage.success(`已切换为自定义纸张 ${paperWidthMm.value}mm × ${paperHeightMm.value}mm`)
    return
  }
  ElMessage.success('已切换为' + (pageSize.value === 'A5_LANDSCAPE' ? 'A5 横向双列' : pageSize.value))
}

const handleSave = async () => {
  if (!currentTemplateId.value) return
  try {
    const htmlContent = JSON.stringify({
      templateCategory: templateCategory.value,
      components: components.value,
      pageSize: pageSize.value,
      paperWidthMm: paperWidthMm.value,
      paperHeightMm: paperHeightMm.value,
      pageMargin: pageMargin.value
    })
    const currentTemplate = templateList.value.find(t => t.template_id === currentTemplateId.value)
    const defaultName = currentTemplate ? currentTemplate.template_name : ''

    ElMessageBox.prompt('修改模板名称', '保存修改', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValue: defaultName
    }).then(async ({ value }) => {
      const { data: res } = await axios.post('/api/report-template/save', {
        templateId: currentTemplateId.value,
        templateName: value,
        templateCategory: templateCategory.value,
        paperWidthMm: paperWidthMm.value,
        paperHeightMm: paperHeightMm.value,
        htmlContent: htmlContent,
        sbDjidList: templateSbDjidList.value,
        bgbh: templateBgbh.value,
        bgmc: templateBgmc.value
      })
      if (res.success) {
        ElMessage.success('保存成功')
        await loadTemplateList()
        emit('saved')
      } else {
        ElMessage.error(res.message || '保存失败')
      }
    }).catch(() => {})
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

const handleSaveAsNew = async () => {
  try {
    const htmlContent = JSON.stringify({
      templateCategory: templateCategory.value,
      components: components.value,
      pageSize: pageSize.value,
      paperWidthMm: paperWidthMm.value,
      paperHeightMm: paperHeightMm.value,
      pageMargin: pageMargin.value
    })

    ElMessageBox.prompt('请输入新模板名称', '保存为新模板', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValue: '新模板_' + new Date().toLocaleDateString()
    }).then(async ({ value }) => {
      const { data: res } = await axios.post('/api/report-template/save', {
        templateId: null,
        templateName: value,
        templateCategory: templateCategory.value,
        paperWidthMm: paperWidthMm.value,
        paperHeightMm: paperHeightMm.value,
        htmlContent: htmlContent,
        sbDjidList: templateSbDjidList.value,
        bgbh: templateBgbh.value,
        bgmc: templateBgmc.value
      })
      if (res.success) {
        ElMessage.success('保存成功')
        currentTemplateId.value = res.templateId
        await loadTemplateList()
        emit('saved')
      } else {
        ElMessage.error(res.message || '保存失败')
      }
    }).catch(() => {})
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

watch(() => props.modelValue, async (val) => {
  if (val) {
    await loadReportFieldOptions()
    if (props.templateId) {
      await loadTemplate(props.templateId)
    }
  }
})

watch(() => props.templateId, (val) => {
  if (val && props.modelValue) {
    loadTemplate(val)
  }
})
</script>

<style scoped>
.canvas-item {
  position: absolute;
  cursor: move;
  transition: background 0.2s;
}

.canvas-item:hover {
  background: #f0f9ff;
}

.canvas-item.selected {
  background: #e6f7ff;
  outline: 2px solid #1890ff;
}

.canvas-item.selected.primary {
  background: #d3ebff;
  outline: 2px dashed #1890ff;
  outline-offset: 1px;
}

.canvas-item.image-component,
.canvas-item.image-component:hover,
.canvas-item.image-component.selected,
.canvas-item.image-component.selected.primary {
  background: transparent;
}

.template-item:hover {
  background: #f5f7fa;
}

.canvas-item.dragging {
  cursor: move;
  opacity: 0.8;
  box-shadow: 0 4px 12px rgba(0,0,0,0.15);
}

.component-property-panel {
  width: 268px;
  flex: 0 0 268px;
  min-height: 0;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.property-panel-header {
  flex: 0 0 auto;
  min-height: 42px;
  padding: 0 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #ebeef5;
  color: #303133;
  font-size: 13px;
  font-weight: 600;
}

.property-empty {
  padding: 28px 18px;
  color: #909399;
  font-size: 12px;
  line-height: 1.7;
  text-align: center;
}

.property-panel-body {
  flex: 1;
  min-height: 0;
  padding: 10px;
  overflow: auto;
}

.property-section {
  padding-bottom: 12px;
  margin-bottom: 12px;
  border-bottom: 1px solid #f0f2f5;
}

.property-section-title {
  margin-bottom: 9px;
  color: #303133;
  font-size: 12px;
  font-weight: 600;
}

.property-grid {
  display: grid;
  grid-template-columns: 76px minmax(0, 1fr);
  align-items: center;
  gap: 8px;
}

.property-grid label {
  color: #606266;
  font-size: 12px;
}

.property-grid :deep(.el-input-number),
.property-grid :deep(.el-select) {
  width: 100%;
}

.position-pad {
  width: 126px;
  margin: 0 auto 10px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.position-pad-middle {
  display: flex;
  gap: 4px;
}

.position-pad :deep(.el-button) {
  width: 58px;
  margin: 0;
}

.property-tip {
  margin-top: 7px;
  padding: 6px 8px;
  border-radius: 4px;
  background: #f4f8ff;
  color: #606266;
  font-size: 11px;
  word-break: break-all;
}

.property-multi-tip {
  margin-bottom: 10px;
  padding: 8px 10px;
  border-radius: 4px;
  background: #fdf6ec;
  color: #b88230;
  font-size: 12px;
  line-height: 1.6;
}

.design-canvas {
  position: relative;
  width: 210mm;
  min-height: 297mm;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.08);
}

.design-canvas.is-interacting .canvas-item {
  will-change: transform, width, height;
  transition: none;
}

.design-canvas-scale {
  overflow: visible;
}

.report-designer-dialog :deep(.el-dialog__body) {
  padding: 12px 16px;
  overflow: hidden;
}

.delete-btn {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 20px;
  height: 20px;
  background: #ff4d4f;
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
  z-index: 10;
}

.delete-btn:hover {
  background: #ff7875;
}

.resize-handle {
  position: absolute;
  background: #1890ff;
  border: 1px solid #fff;
  z-index: 10;
}

.resize-handle-n,
.resize-handle-s {
  height: 6px;
  width: 30px;
  left: 50%;
  transform: translateX(-50%);
  cursor: ns-resize;
}

.resize-handle-n { top: -3px; }
.resize-handle-s { bottom: -3px; }

.resize-handle-e,
.resize-handle-w {
  width: 6px;
  height: 30px;
  top: 50%;
  transform: translateY(-50%);
  cursor: ew-resize;
}

.resize-handle-e { right: -3px; }
.resize-handle-w { left: -3px; }

.resize-handle-ne,
.resize-handle-nw,
.resize-handle-se,
.resize-handle-sw {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.resize-handle-ne { top: -3px; right: -3px; cursor: nesw-resize; }
.resize-handle-nw { top: -3px; left: -3px; cursor: nesw-resize; }
.resize-handle-se { bottom: -3px; right: -3px; cursor: nesw-resize; }
.resize-handle-sw { bottom: -3px; left: -3px; cursor: nesw-resize; }

.transform-box {
  position: absolute;
  top: -4px;
  left: -4px;
  right: -4px;
  bottom: -4px;
  border: 2px solid #1890ff;
  pointer-events: all;
  z-index: 100;
}

.transform-handle {
  position: absolute;
  background: #fff;
  border: 2px solid #1890ff;
  z-index: 101;
}

.transform-handle-n,
.transform-handle-s {
  height: 8px;
  width: 20px;
  left: 50%;
  transform: translateX(-50%);
  cursor: ns-resize;
}

.transform-handle-n { top: -5px; }
.transform-handle-s { bottom: -5px; }

.transform-handle-e,
.transform-handle-w {
  width: 8px;
  height: 20px;
  top: 50%;
  transform: translateY(-50%);
  cursor: ew-resize;
}

.transform-handle-e { right: -5px; }
.transform-handle-w { left: -5px; }

.transform-handle-ne,
.transform-handle-nw,
.transform-handle-se,
.transform-handle-sw {
  width: 12px;
  height: 12px;
  border-radius: 2px;
}

.transform-handle-ne { top: -6px; right: -6px; cursor: nesw-resize; }
.transform-handle-nw { top: -6px; left: -6px; cursor: nesw-resize; }
.transform-handle-se { bottom: -6px; right: -6px; cursor: nesw-resize; }
.transform-handle-sw { bottom: -6px; left: -6px; cursor: nesw-resize; }
</style>
