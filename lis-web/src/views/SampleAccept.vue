<template>
  <div class="sample-acceptance-page">
    <el-tabs v-model="activeTab" class="acceptance-tabs">
      <el-tab-pane label="样本接收" name="receive">
        <section class="operation-panel">
          <div class="receive-options">
            <el-checkbox v-model="autoInstrument">自动上机</el-checkbox>
            <el-checkbox v-model="autoReceive">自动接收</el-checkbox>
          </div>
          <div class="barcode-row">
            <el-input
              ref="receiveBarcodeRef"
              v-model="receiveBarcode"
              size="large"
              clearable
              placeholder="扫描或输入标本条码"
              @keyup.enter="handleReceiveScan"
            >
              <template #append>
                <el-button :loading="receiving" @click="handleReceiveScan">
                  {{ autoReceive ? '扫码并接收' : '读取信息' }}
                </el-button>
              </template>
            </el-input>
            <el-button
              ref="receiveButtonRef"
              type="success"
              size="large"
              :loading="receiving"
              @click="submitReceive"
            >
              接收
            </el-button>
          </div>
          <div v-if="currentReceiveSample" class="current-sample-bar">
            <span>{{ currentReceiveSample.patientName }}</span>
            <span>{{ currentReceiveSample.barcode }}</span>
            <span>{{ currentReceiveSample.sampleType }}</span>
            <span>{{ currentReceiveSample.projectName }}</span>
            <span class="sample-state" :class="{ ready: currentReceiveSample.canReceive }">
              状态：{{ currentReceiveSample.sampleStatusText || '-' }}
            </span>
          </div>
        </section>

        <section class="action-bar">
          <div>
            <el-popover placement="bottom-start" width="180" trigger="click">
              <template #reference>
                <el-button>列设置</el-button>
              </template>
              <div class="column-settings">
                <el-checkbox v-model="acceptedColumnVisible.barcode">条码号</el-checkbox>
                <el-checkbox v-model="acceptedColumnVisible.sampleNo">标本编号</el-checkbox>
                <el-checkbox v-model="acceptedColumnVisible.instrumentName">仪器名称</el-checkbox>
                <el-checkbox v-model="acceptedColumnVisible.price">价格</el-checkbox>
                <el-checkbox v-model="acceptedColumnVisible.idNumber">证件号</el-checkbox>
                <el-checkbox v-model="acceptedColumnVisible.phone">电话号</el-checkbox>
              </div>
            </el-popover>
            <el-button type="primary" @click="loadAcceptedList">查询</el-button>
            <el-button @click="loadAcceptedList">刷新</el-button>
          </div>
          <span>今日已核收 {{ acceptedRows.length }} 条</span>
        </section>

        <div class="table-panel">
          <el-table
            v-loading="acceptedLoading"
            :data="acceptedRows"
            height="100%"
            border
            stripe
            row-key="id"
            empty-text="暂无已核收样本"
          >
            <el-table-column type="index" label="序号" width="58" />
            <el-table-column label="急/外" width="76" align="center">
              <template #default="{ row }">
                <span :class="{ danger: row.urgency >= 2 }">
                  {{ row.urgency >= 2 ? '急' : row.externalFlag === 1 ? '外' : '-' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="patientType" label="就诊类型" width="90" />
            <el-table-column prop="applicationNo" label="申请单号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="patientId" label="患者ID" min-width="110" />
            <el-table-column prop="patientName" label="姓名" min-width="90" />
            <el-table-column prop="sex" label="性别" width="64" />
            <el-table-column prop="age" label="年龄" width="70" />
            <el-table-column v-if="acceptedColumnVisible.barcode" prop="barcode" label="条码号" min-width="150" />
            <el-table-column prop="projectName" label="项目名称" min-width="220" show-overflow-tooltip />
            <el-table-column v-if="acceptedColumnVisible.sampleNo" prop="sampleNo" label="标本编号" min-width="110" />
            <el-table-column v-if="acceptedColumnVisible.instrumentName" prop="instrumentName" label="仪器名称" min-width="120" />
            <el-table-column v-if="acceptedColumnVisible.price" prop="price" label="价格" width="90" />
            <el-table-column prop="sampleType" label="标本类型" min-width="110" />
            <el-table-column v-if="acceptedColumnVisible.idNumber" prop="idNumber" label="证件号" min-width="160" />
            <el-table-column v-if="acceptedColumnVisible.phone" prop="phone" label="电话号" min-width="120" />
            <el-table-column prop="department" label="申请科室" min-width="110" />
            <el-table-column prop="bedNumber" label="床号" width="80" />
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="选择核收" name="selectReceive">
        <section class="filter-panel lis-search-panel">
          <div class="filter-grid lis-search-form">
            <div class="filter-row lis-search-row lis-search-row-primary">
              <div class="filter-field lis-search-field lis-search-date">
                <label>送出时间</label>
                <el-date-picker
                  v-model="sentOutFilter.dateRange"
                  type="daterange"
                  value-format="YYYY-MM-DD"
                  range-separator="~"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  :clearable="false"
                  class="date-range"
                />
              </div>
              <div class="filter-field lis-search-field">
                <label>开单科室</label>
                <el-select v-model="sentOutFilter.deptCode" clearable filterable>
                  <el-option
                    v-for="item in options.departments"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>
              <div class="filter-field lis-search-field">
                <label>搜索</label>
                <el-input
                  v-model="sentOutFilter.keyword"
                  clearable
                  placeholder="患者姓名/患者ID/条码"
                  @keyup.enter="loadSentOutList"
                />
              </div>
              <div class="filter-actions lis-search-actions">
                <el-button type="primary" @click="loadSentOutList">查询</el-button>
                <el-button @click="resetSentOutFilter">重置</el-button>
              </div>
            </div>
          </div>
        </section>

        <section class="action-bar">
          <div class="receive-options">
            <el-checkbox v-model="autoInstrument">核收后自动上机</el-checkbox>
            <el-button
              type="success"
              :disabled="selectedSentOutRows.length === 0"
              :loading="sentOutReceiving"
              @click="receiveSelectedSentOut"
            >
              核收选中{{ selectedSentOutRows.length ? `（${selectedSentOutRows.length}）` : '' }}
            </el-button>
            <el-button @click="loadSentOutList">刷新</el-button>
          </div>
          <span>已选择 {{ selectedSentOutRows.length }} 条，共 {{ sentOutRows.length }} 条已送出样本</span>
        </section>

        <div class="table-panel list-table">
          <el-table
            ref="sentOutTableRef"
            v-loading="sentOutLoading"
            :data="pagedSentOutRows"
            height="100%"
            border
            stripe
            row-key="sampleId"
            empty-text="暂无已送出的待核收样本"
            @selection-change="handleSentOutSelectionChange"
          >
            <el-table-column type="selection" width="46" :reserve-selection="true" />
            <el-table-column type="index" label="序号" width="58" />
            <el-table-column label="急/外" width="76" align="center">
              <template #default="{ row }">
                {{ row.urgency >= 2 ? '急' : row.externalFlag === 1 ? '外' : '-' }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="96">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" type="warning">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="patientType" label="就诊类型" width="90" />
            <el-table-column prop="applicationNo" label="申请单号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="patientId" label="患者ID" min-width="110" />
            <el-table-column prop="patientName" label="姓名" min-width="90" />
            <el-table-column prop="sex" label="性别" width="64" />
            <el-table-column prop="age" label="年龄" width="70" />
            <el-table-column prop="barcode" label="条码号" min-width="150" />
            <el-table-column prop="projectName" label="项目名称" min-width="220" show-overflow-tooltip />
            <el-table-column prop="sampleNo" label="标本编号" min-width="110" />
            <el-table-column prop="instrumentName" label="仪器名称" min-width="120" />
            <el-table-column prop="sampleType" label="样本类型" min-width="100" />
            <el-table-column prop="department" label="申请科室" min-width="110" />
            <el-table-column prop="sentOutTime" label="送出时间" min-width="160" />
            <el-table-column prop="sentOutOperator" label="送检人" min-width="90" />
          </el-table>
        </div>

        <footer class="pagination-bar">
          <span>总条数：{{ sentOutRows.length }}</span>
          <el-pagination
            v-model:current-page="sentOutPage"
            v-model:page-size="sentOutPageSize"
            :page-sizes="[20, 50, 100]"
            :total="sentOutRows.length"
            layout="sizes, prev, pager, next"
            background
          />
        </footer>
      </el-tab-pane>

      <el-tab-pane label="样本拒收" name="reject">
        <section class="reject-form-panel">
          <el-form :model="rejectForm" label-width="100px" size="small">
            <div class="reject-form-grid">
              <el-form-item label="条形码" required>
                <el-input
                  v-model="rejectForm.barcode"
                  clearable
                  placeholder="扫描或输入标本条码"
                  @blur="loadRejectSample"
                  @keyup.enter="loadRejectSample"
                />
              </el-form-item>
              <el-form-item label="不合格大类" required>
                <el-select v-model="rejectForm.unqualifiedCategory" style="width:100%">
                  <el-option
                    v-for="item in options.unqualifiedCategories"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="不合格类型" required>
                <el-select v-model="rejectForm.unqualifiedType" style="width:100%">
                  <el-option
                    v-for="item in options.unqualifiedTypes"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="具体原因" required>
                <el-input v-model="rejectForm.specificReason" />
              </el-form-item>
              <el-form-item label="临床通知人">
                <el-input v-model="rejectForm.clinicalNotifier" />
              </el-form-item>
              <el-form-item label="所属组别">
                <el-select v-model="rejectForm.groupName" style="width:100%">
                  <el-option
                    v-for="item in options.groups"
                    :key="item.value"
                    :label="item.label"
                    :value="item.label"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="拒收人">
                <el-input v-model="rejectForm.collectorName" />
              </el-form-item>
              <el-form-item label="处理措施" required>
                <el-select v-model="rejectForm.handlingMeasures" style="width:100%">
                  <el-option
                    v-for="item in options.handlingMeasures"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="实验室原因">
                <el-checkbox v-model="rejectForm.labReason">属于实验室原因</el-checkbox>
              </el-form-item>
              <el-form-item label="采集照片">
                <el-upload
                  :auto-upload="false"
                  :show-file-list="false"
                  accept="image/*"
                  :on-change="handleRejectPhoto"
                >
                  <el-button>采集照片</el-button>
                </el-upload>
                <span v-if="rejectForm.photoName" class="photo-name">{{ rejectForm.photoName }}</span>
              </el-form-item>
            </div>
            <div class="reject-actions">
              <el-button type="danger" :loading="rejecting" @click="submitReject">拒收</el-button>
              <el-button @click="resetRejectForm">清空</el-button>
            </div>
          </el-form>
        </section>

        <section class="action-bar">
          <div class="reject-filter">
            <el-date-picker
              v-model="rejectDateRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              range-separator="~"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              :clearable="false"
            />
            <el-input
              v-model="rejectKeyword"
              clearable
              placeholder="姓名/患者ID/条码号"
              style="width: 220px"
              @keyup.enter="loadRejectedList"
            />
            <el-button type="primary" @click="loadRejectedList">查询</el-button>
            <el-button @click="exportRejectedList">导出</el-button>
          </div>
          <span>共 {{ rejectedRows.length }} 条</span>
        </section>

        <div class="table-panel">
          <el-table
            v-loading="rejectedLoading"
            :data="rejectedRows"
            height="100%"
            border
            stripe
            empty-text="暂无拒收记录"
          >
            <el-table-column type="index" label="序号" width="58" />
            <el-table-column label="加急" width="64" align="center">
              <template #default="{ row }">{{ row.urgency >= 2 ? '急' : '-' }}</template>
            </el-table-column>
            <el-table-column prop="patientType" label="就诊类型" width="90" />
            <el-table-column prop="applicationNo" label="申请单号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="patientId" label="患者ID" min-width="110" />
            <el-table-column prop="patientName" label="姓名" min-width="90" />
            <el-table-column prop="sex" label="性别" width="64" />
            <el-table-column prop="age" label="年龄" width="70" />
            <el-table-column prop="barcode" label="条码号" min-width="150" />
            <el-table-column prop="sampleId" label="样本ID" width="88" />
            <el-table-column prop="sampleNo" label="样本号" min-width="110" />
            <el-table-column prop="projectName" label="项目名称" min-width="200" show-overflow-tooltip />
            <el-table-column prop="sampleType" label="样本类型" min-width="100" />
            <el-table-column prop="collectorName" label="拒收人" min-width="90" />
            <el-table-column prop="rejectTime" label="拒收时间" min-width="160" />
            <el-table-column prop="unqualifiedType" label="不合格类型" min-width="110" />
            <el-table-column prop="specificReason" label="具体原因" min-width="150" show-overflow-tooltip />
            <el-table-column prop="clinicalNotifier" label="临床通知人" min-width="110" />
            <el-table-column prop="groupName" label="组别" min-width="100" />
            <el-table-column label="采集照片" width="90">
              <template #default="{ row }">
                <el-button
                  v-if="row.hasPhoto"
                  link
                  type="primary"
                  @click="viewRejectPhoto(row.rejectId)"
                >
                  查看
                </el-button>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="接收清单" name="list">
        <section class="filter-panel lis-search-panel">
          <div class="filter-grid lis-search-form">
            <div class="filter-row lis-search-row lis-search-row-primary">
              <div class="filter-field lis-search-field lis-search-date">
                <label>接收时间</label>
                <el-date-picker
                  v-model="listFilter.dateRange"
                  type="daterange"
                  value-format="YYYY-MM-DD"
                  range-separator="~"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  :clearable="false"
                  class="date-range"
                />
              </div>
              <div class="filter-field lis-search-field">
                <label>开单科室</label>
                <el-select v-model="listFilter.deptCode" clearable filterable>
                  <el-option
                    v-for="item in options.departments"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>
              <div class="filter-field lis-search-field">
                <label>工作组</label>
                <el-select v-model="listFilter.groupName" clearable filterable>
                  <el-option
                    v-for="item in options.groups"
                    :key="item.value"
                    :label="item.label"
                    :value="item.label"
                  />
                </el-select>
              </div>
              <div class="filter-field lis-search-field">
                <label>收费项目</label>
                <el-input v-model="listFilter.chargeItem" clearable />
              </div>
              <div class="filter-actions lis-search-actions">
                <el-button type="primary" @click="loadReceiveList">查询</el-button>
                <el-button @click="printSelectedReceive">打印</el-button>
                <el-button
                  type="danger"
                  :disabled="selectedReceiveRows.length === 0"
                  @click="openBatchReject"
                >
                  批量拒收{{ selectedReceiveRows.length ? '（' + selectedReceiveRows.length + '）' : '' }}
                </el-button>
                <el-button @click="exportReceiveList">导出</el-button>
              </div>
            </div>
            <div class="filter-row lis-search-row lis-search-row-secondary">
              <div class="filter-field lis-search-field">
                <label>状态</label>
                <el-select
                  v-model="listFilter.statuses"
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  clearable
                  placeholder="全部状态"
                  style="width: 220px"
                >
                  <el-option
                    v-for="item in sampleStatusOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>
              <div class="filter-field lis-search-field">
                <label>搜索</label>
                <el-input
                  v-model="listFilter.keyword"
                  clearable
                  placeholder="患者姓名/患者ID/条码"
                  @keyup.enter="loadReceiveList"
                />
              </div>
              <div class="filter-check lis-search-check">
                <el-checkbox v-model="listFilter.externalOnly">仅查外检</el-checkbox>
              </div>
            </div>
          </div>
        </section>

        <div class="table-panel list-table">
          <el-table
            ref="receiveTableRef"
            v-loading="receiveListLoading"
            :data="pagedReceiveRows"
            height="100%"
            border
            stripe
            row-key="id"
            empty-text="暂无接收记录"
            @selection-change="handleReceiveSelectionChange"
          >
            <el-table-column type="selection" width="46" :reserve-selection="true" />
            <el-table-column type="index" label="序号" width="58" />
            <el-table-column label="急/外" width="76" align="center">
              <template #default="{ row }">
                {{ row.urgency >= 2 ? '急' : row.externalFlag === 1 ? '外' : '-' }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="statusTagType(row.sampleStatus)">
                  {{ row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="patientType" label="就诊类型" width="90" />
            <el-table-column prop="applicationNo" label="申请单号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="patientId" label="患者ID" min-width="110" />
            <el-table-column prop="patientName" label="姓名" min-width="90" />
            <el-table-column prop="sex" label="性别" width="64" />
            <el-table-column prop="age" label="年龄" width="70" />
            <el-table-column prop="barcode" label="条码号" min-width="150" />
            <el-table-column prop="projectName" label="项目名称" min-width="220" show-overflow-tooltip />
            <el-table-column prop="sampleNo" label="标本编号" min-width="110" />
            <el-table-column label="上机状态" width="104" align="center">
              <template #default="{ row }">
                <el-tag
                  size="small"
                  effect="plain"
                  :type="routeSummaryTagType(row.uploadStatusText)"
                >
                  {{ row.uploadStatusText || '未上机' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="仪器名称" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">
                {{ row.routeInstrumentNames || row.instrumentName || '-' }}
              </template>
            </el-table-column>
            <el-table-column prop="receiveTime" label="接收时间" min-width="160" />
            <el-table-column prop="sampleType" label="样本类型" min-width="100" />
            <el-table-column label="操作" width="150" fixed="right" class-name="compact-action-column">
              <template #default="{ row }">
                <el-tooltip content="查看项目上机信息" placement="top">
                  <el-button circle plain type="success" size="small" @click="viewInstrumentRoutes(row)">
                    <el-icon><View /></el-icon>
                  </el-button>
                </el-tooltip>
                <el-tooltip content="补打条码" placement="top">
                  <el-button circle plain type="primary" size="small" @click="printBarcode(row.sampleId)">
                    <el-icon><Printer /></el-icon>
                  </el-button>
                </el-tooltip>
                <el-tooltip content="取消签收" placement="top">
                  <el-button
                    circle
                    plain
                    type="warning"
                    size="small"
                    :disabled="row.canceled === 1 || row.receiveStatus !== '已接收'"
                    @click="cancelSelectedReceive(row)"
                  >
                    <el-icon><RefreshLeft /></el-icon>
                  </el-button>
                </el-tooltip>
                <el-tooltip v-if="selectedReceiveRows.length <= 1" content="单条拒收" placement="top">
                  <el-button circle plain type="danger" size="small" @click="openRejectFromRow(row)">
                    <el-icon><CircleClose /></el-icon>
                  </el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <footer class="pagination-bar">
          <span>总条数：{{ receiveRows.length }}</span>
          <el-pagination
            v-model:current-page="receivePage"
            v-model:page-size="receivePageSize"
            :page-sizes="[20, 50, 100]"
            :total="receiveRows.length"
            layout="sizes, prev, pager, next"
            background
          />
        </footer>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="batchRejectVisible" title="批量拒收" width="720px" append-to-body>
      <el-form :model="batchRejectForm" label-width="100px" size="small">
        <div class="reject-form-grid">
          <el-form-item label="不合格大类" required>
            <el-select v-model="batchRejectForm.unqualifiedCategory" style="width:100%">
              <el-option
                v-for="item in options.unqualifiedCategories"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="不合格类型" required>
            <el-select v-model="batchRejectForm.unqualifiedType" style="width:100%">
              <el-option
                v-for="item in options.unqualifiedTypes"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="具体原因" required>
            <el-input v-model="batchRejectForm.specificReason" />
          </el-form-item>
          <el-form-item label="临床通知人">
            <el-input v-model="batchRejectForm.clinicalNotifier" />
          </el-form-item>
          <el-form-item label="所属组别">
            <el-select v-model="batchRejectForm.groupName" style="width:100%">
              <el-option
                v-for="item in options.groups"
                :key="item.value"
                :label="item.label"
                :value="item.label"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="处理措施" required>
            <el-select v-model="batchRejectForm.handlingMeasures" style="width:100%">
              <el-option
                v-for="item in options.handlingMeasures"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="实验室原因">
            <el-checkbox v-model="batchRejectForm.labReason">属于实验室原因</el-checkbox>
          </el-form-item>
          <el-form-item label="拒收人">
            <el-input v-model="batchRejectForm.collectorName" />
          </el-form-item>
        </div>
        <div class="batch-reject-samples">
          <div class="batch-reject-samples-title">
            已勾选 {{ batchRejectRows.length }} 条，按样本ID逐条拒收
          </div>
          <el-table :data="batchRejectRows" max-height="210" size="small" border>
            <el-table-column prop="sampleId" label="样本ID" width="88" />
            <el-table-column prop="sampleNo" label="样本号" width="120" />
            <el-table-column prop="barcode" label="条码号" min-width="150" />
            <el-table-column prop="patientName" label="姓名" width="90" />
            <el-table-column prop="instrumentName" label="仪器" min-width="130" />
          </el-table>
        </div>
        <div class="batch-reject-tip">
          将套用同一份拒收信息，具体原因会写入每条拒收记录
        </div>
      </el-form>
      <template #footer>
        <el-button @click="batchRejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="batchRejecting" @click="submitBatchReject">确认拒收</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="photoDialogVisible" title="拒收采集照片" width="720px" append-to-body>
      <img v-if="photoPreview" :src="photoPreview" class="photo-preview" alt="拒收照片" />
    </el-dialog>

    <el-dialog v-model="routeDialogVisible" title="项目上机信息" width="980px" append-to-body>
      <div class="route-dialog-summary">
        <span>条码号：{{ routeDialogSample?.barcode || '-' }}</span>
        <span>姓名：{{ routeDialogSample?.patientName || '-' }}</span>
        <span>申请单号：{{ routeDialogSample?.applicationNo || '-' }}</span>
        <span>样本状态：{{ routeDialogSample?.status || '-' }}</span>
        <span>接收状态：{{ routeDialogSample?.receiveStatus || '-' }}</span>
        <span>接收时间：{{ routeDialogSample?.receiveTime || '-' }}</span>
      </div>
      <el-table
        v-loading="routeDialogLoading"
        :data="routeRows"
        border
        stripe
        max-height="480"
        empty-text="暂无项目上机信息"
      >
        <el-table-column type="index" label="序号" width="58" />
        <el-table-column label="项目类型" width="86" align="center">
          <template #default="{ row }">{{ row.projectType === 'COMBO' ? '组合' : '细项' }}</template>
        </el-table-column>
        <el-table-column prop="projectName" label="项目名称" min-width="190" show-overflow-tooltip />
        <el-table-column prop="instrumentName" label="目标仪器" min-width="150" show-overflow-tooltip />
        <el-table-column prop="instrumentSampleNo" label="仪器样本号" width="110" />
        <el-table-column label="上机状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="routeStatusTagType(row.routeStatus)">
              {{ row.routeStatusText || row.routeStatus }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="失败原因/说明" min-width="200" show-overflow-tooltip />
        <el-table-column prop="loadTime" label="上机时间" width="160" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CircleClose, Printer, RefreshLeft, View } from '@element-plus/icons-vue'
import {
  cancelReceiveSamples,
  fetchAcceptedSamples,
  fetchAcceptanceOptions,
  fetchReceiveList,
  fetchRejectedSamples,
  fetchRejectPhoto,
  fetchSampleInstrumentRoutes,
  fetchSentOutSamples,
  receiveSample,
  rejectAcceptanceSample,
  rejectAcceptanceSamples,
  scanAcceptanceSample
} from '../api/sampleAcceptance'
import { printPdfUrlWithControlOrPreview } from '../utils/printControl'

// 与采样/核收清单一致的状态流程口径
const sampleStatusOptions = [
  { value: 0, label: '待采样' },
  { value: 1, label: '已采集' },
  { value: 2, label: '已送出' },
  { value: 3, label: '已核收' },
  { value: 4, label: '检验中' },
  { value: 5, label: '已初审' },
  { value: 6, label: '已复审' },
  { value: 7, label: '已打印报告' },
  { value: 9, label: '已拒收' }
]

const statusTagType = (code) => {
  const value = Number(code)
  if (value === 4) return 'primary'
  if (value === 5 || value === 6) return 'warning'
  if (value === 7) return 'success'
  if (value === 9) return 'danger'
  return 'info'
}

const routeSummaryTagType = (status) => {
  if (status === '上机成功') return 'success'
  if (status === '部分成功') return 'warning'
  if (status === '上机失败') return 'danger'
  return 'info'
}

const routeStatusTagType = (status) => status === 'LOADED' ? 'success' : 'danger'

const activeTab = ref('receive')
const receiveBarcodeRef = ref(null)
const receiveButtonRef = ref(null)
const receiveBarcode = ref('')
const currentReceiveSample = ref(null)
const receiving = ref(false)
const autoInstrument = ref(true)
const autoReceive = ref(true)

const acceptedRows = ref([])
const acceptedLoading = ref(false)
const acceptedColumnVisible = reactive({
  barcode: true,
  sampleNo: true,
  instrumentName: true,
  price: true,
  idNumber: true,
  phone: true
})

const rejectForm = reactive(createEmptyReject())
const rejecting = ref(false)
const rejectedRows = ref([])
const rejectedLoading = ref(false)
const rejectDateRange = ref(todayRange())
const rejectKeyword = ref('')
const photoDialogVisible = ref(false)
const photoPreview = ref('')
const routeDialogVisible = ref(false)
const routeDialogLoading = ref(false)
const routeDialogSample = ref(null)
const routeRows = ref([])

const batchRejectVisible = ref(false)
const batchRejecting = ref(false)
const batchRejectForm = reactive(createEmptyBatchReject())

const receiveRows = ref([])
const receiveTableRef = ref()
const receiveListLoading = ref(false)
const selectedReceiveRows = ref([])
const receivePage = ref(1)
const receivePageSize = ref(20)
const listFilter = reactive({
  dateRange: todayRange(),
  deptCode: '',
  groupName: '',
  chargeItem: '',
  statuses: [],
  keyword: '',
  externalOnly: false
})

const sentOutRows = ref([])
const sentOutTableRef = ref()
const sentOutLoading = ref(false)
const sentOutReceiving = ref(false)
const selectedSentOutRows = ref([])
const sentOutPage = ref(1)
const sentOutPageSize = ref(20)
const sentOutFilter = reactive({
  dateRange: todayRange(),
  deptCode: '',
  keyword: ''
})

const options = reactive({
  instruments: [],
  departments: [],
  groups: [],
  unqualifiedCategories: [],
  unqualifiedTypes: [],
  handlingMeasures: []
})

const defaultRejectOptions = {
  unqualifiedCategories: [
    { value: '标本质量', label: '标本质量' },
    { value: '申请信息', label: '申请信息' },
    { value: '采集容器', label: '采集容器' },
    { value: '运输保存', label: '运输保存' },
    { value: '其他', label: '其他' }
  ],
  unqualifiedTypes: [
    { value: '标本量不足', label: '标本量不足' },
    { value: '标本溶血', label: '标本溶血' },
    { value: '标本脂血', label: '标本脂血' },
    { value: '标本凝集', label: '标本凝集' },
    { value: '容器错误', label: '容器错误' },
    { value: '信息不符', label: '信息不符' },
    { value: '条码错误', label: '条码错误' },
    { value: '超时送检', label: '超时送检' },
    { value: '其他', label: '其他' }
  ],
  handlingMeasures: [
    { value: '重新采样', label: '重新采样' },
    { value: '补做检测', label: '补做检测' },
    { value: '让步检验', label: '让步检验' },
    { value: '无需处理', label: '无需处理' },
    { value: '其他', label: '其他' }
  ]
}

const selectedInstrument = computed(() => {
  try {
    return JSON.parse(localStorage.getItem('selectedDevice') || 'null')
  } catch (error) {
    return null
  }
})

const currentOperator = computed(() => {
  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    return {
      code: user.czydm || 'admin',
      name: user.czyxm || user.czydm || '系统管理员'
    }
  } catch (error) {
    return { code: 'admin', name: '系统管理员' }
  }
})

const pagedReceiveRows = computed(() => {
  const start = (receivePage.value - 1) * receivePageSize.value
  return receiveRows.value.slice(start, start + receivePageSize.value)
})

const pagedSentOutRows = computed(() => {
  const start = (sentOutPage.value - 1) * sentOutPageSize.value
  return sentOutRows.value.slice(start, start + sentOutPageSize.value)
})

const batchRejectRows = ref([])

function todayRange() {
  const today = formatDate(new Date())
  return [today, today]
}

function formatDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function getReceiveBlockMessage(sample) {
  return sample?.receiveBlockReason
    || `样本状态为${sample?.sampleStatusText || '未知'}，无法接收`
}

function triggerReceiveButton() {
  const buttonElement = receiveButtonRef.value?.ref || receiveButtonRef.value?.$el
  if (buttonElement && typeof buttonElement.click === 'function') {
    buttonElement.click()
    return
  }
  submitReceive()
}

function createEmptyReject() {
  return {
    barcode: '',
    sampleId: null,
    unqualifiedCategory: '',
    unqualifiedType: '',
    specificReason: '',
    clinicalNotifier: '',
    labReason: false,
    groupName: '',
    collectorCode: '',
    collectorName: '',
    handlingMeasures: '',
    photoName: '',
    photoData: ''
  }
}

function createEmptyBatchReject() {
  return {
    unqualifiedCategory: '',
    unqualifiedType: '',
    specificReason: '',
    clinicalNotifier: '',
    labReason: false,
    groupName: '',
    collectorName: '',
    handlingMeasures: ''
  }
}

const loadOptions = async () => {
  const { data } = await fetchAcceptanceOptions()
  Object.assign(options, {
    instruments: data.instruments || [],
    departments: data.departments || [],
    groups: data.groups || [],
    unqualifiedCategories: data.unqualifiedCategories?.length
      ? data.unqualifiedCategories
      : defaultRejectOptions.unqualifiedCategories,
    unqualifiedTypes: data.unqualifiedTypes?.length
      ? data.unqualifiedTypes
      : defaultRejectOptions.unqualifiedTypes,
    handlingMeasures: data.handlingMeasures?.length
      ? data.handlingMeasures
      : defaultRejectOptions.handlingMeasures
  })
}

const loadAcceptedList = async () => {
  acceptedLoading.value = true
  try {
    const [beginDate, endDate] = todayRange()
    const { data } = await fetchAcceptedSamples({ beginDate, endDate })
    acceptedRows.value = data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载已核收列表失败')
  } finally {
    acceptedLoading.value = false
  }
}

const handleReceiveScan = async () => {
  const barcode = receiveBarcode.value.trim()
  if (!barcode) {
    ElMessage.warning('请扫描或输入标本条码')
    return
  }
  try {
    const { data } = await scanAcceptanceSample(barcode)
    currentReceiveSample.value = data.sample
    if (autoReceive.value) {
      if (data.sample?.canReceive === false) {
        ElMessage.warning(getReceiveBlockMessage(data.sample))
        return
      }
      triggerReceiveButton()
    } else {
      ElMessage.success(data.message || `条码识别成功，当前状态：${data.sample?.sampleStatusText || '-'}`)
    }
  } catch (error) {
    currentReceiveSample.value = null
    ElMessage.error(error.response?.data?.message || '条码识别失败')
  }
}

const submitReceive = async () => {
  if (receiving.value) return
  const barcode = receiveBarcode.value.trim() || currentReceiveSample.value?.barcode
  if (!barcode) {
    ElMessage.warning('请先读取标本条码')
    return
  }
  if (currentReceiveSample.value?.canReceive === false) {
    ElMessage.warning(getReceiveBlockMessage(currentReceiveSample.value))
    return
  }
  receiving.value = true
  try {
    const { data } = await receiveSample({
      barcode,
      autoInstrument: autoInstrument.value,
      receiverCode: currentOperator.value.code,
      receiverName: currentOperator.value.name
    })
    if (data.autoInstrumentPartial) {
      ElMessage.warning(data.autoInstrumentMessage || '部分项目自动上机失败，请查看项目上机信息')
    } else if (data.autoInstrumentSkipped) {
      ElMessage.warning(data.autoInstrumentMessage || '样本已接收，未执行自动上机')
    } else {
      ElMessage.success(data.message || '样本接收成功')
    }
    currentReceiveSample.value = null
    receiveBarcode.value = ''
    await Promise.all([loadAcceptedList(), loadReceiveList(), loadSentOutList()])
    receiveBarcodeRef.value?.focus()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '样本接收失败')
  } finally {
    receiving.value = false
  }
}

const loadRejectSample = async () => {
  const barcode = rejectForm.barcode.trim()
  if (!barcode || rejectForm.sampleId) return
  try {
    const { data } = await scanAcceptanceSample(barcode)
    rejectForm.sampleId = data.sample.sampleId
  } catch (error) {
    ElMessage.warning(error.response?.data?.message || '未找到标本')
  }
}

const handleRejectPhoto = (uploadFile) => {
  const file = uploadFile.raw
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    rejectForm.photoName = file.name
    rejectForm.photoData = reader.result
  }
  reader.readAsDataURL(file)
}

const submitReject = async () => {
  if (!rejectForm.barcode.trim()) {
    ElMessage.warning('请输入标本条码')
    return
  }
  if (!rejectForm.unqualifiedCategory || !rejectForm.unqualifiedType
      || !rejectForm.specificReason || !rejectForm.handlingMeasures) {
    ElMessage.warning('请填写拒收必填信息')
    return
  }
  rejecting.value = true
  try {
    const { data } = await rejectAcceptanceSample({
      ...rejectForm,
      collectorCode: currentOperator.value.code,
      collectorName: rejectForm.collectorName || currentOperator.value.name
    })
    ElMessage.success(data.message || '拒收成功')
    resetRejectForm()
    await Promise.all([loadRejectedList(), loadReceiveList(), loadAcceptedList(), loadSentOutList()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '拒收失败')
  } finally {
    rejecting.value = false
  }
}

const resetRejectForm = () => {
  Object.assign(rejectForm, createEmptyReject())
}

const loadRejectedList = async () => {
  rejectedLoading.value = true
  try {
    const [beginDate, endDate] = rejectDateRange.value || todayRange()
    const { data } = await fetchRejectedSamples({
      beginDate,
      endDate,
      keyword: rejectKeyword.value.trim()
    })
    rejectedRows.value = data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载拒收列表失败')
  } finally {
    rejectedLoading.value = false
  }
}

const viewRejectPhoto = async (rejectId) => {
  try {
    const { data } = await fetchRejectPhoto(rejectId)
    if (!data.photoData) {
      ElMessage.warning('该拒收记录没有照片')
      return
    }
    photoPreview.value = data.photoData
    photoDialogVisible.value = true
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载照片失败')
  }
}

const viewInstrumentRoutes = async (row) => {
  routeDialogSample.value = row
  routeRows.value = []
  routeDialogVisible.value = true
  routeDialogLoading.value = true
  try {
    const { data } = await fetchSampleInstrumentRoutes(row.sampleId)
    routeRows.value = data?.routes || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载项目上机信息失败')
  } finally {
    routeDialogLoading.value = false
  }
}

const loadReceiveList = async () => {
  receiveListLoading.value = true
  try {
    const [beginDate, endDate] = listFilter.dateRange || todayRange()
    const { data } = await fetchReceiveList({
      beginDate,
      endDate,
      deptCode: listFilter.deptCode,
      groupName: listFilter.groupName,
      chargeItem: listFilter.chargeItem,
      statuses: (listFilter.statuses || []).join(','),
      keyword: listFilter.keyword,
      externalOnly: listFilter.externalOnly
    })
    receiveRows.value = data || []
    receivePage.value = 1
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载接收清单失败')
  } finally {
    receiveListLoading.value = false
  }
}

const loadSentOutList = async () => {
  sentOutLoading.value = true
  try {
    const [beginDate, endDate] = sentOutFilter.dateRange || todayRange()
    const { data } = await fetchSentOutSamples({
      beginDate,
      endDate,
      deptCode: sentOutFilter.deptCode,
      keyword: sentOutFilter.keyword.trim()
    })
    sentOutRows.value = data || []
    sentOutPage.value = 1
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载已送出样本失败')
  } finally {
    sentOutLoading.value = false
  }
}

const resetSentOutFilter = () => {
  Object.assign(sentOutFilter, {
    dateRange: todayRange(),
    deptCode: '',
    keyword: ''
  })
  loadSentOutList()
}

const handleSentOutSelectionChange = (rows) => {
  selectedSentOutRows.value = Array.isArray(rows) ? rows : []
}

const receiveSelectedSentOut = async () => {
  const rows = selectedSentOutRows.value.filter(row => row.sampleId && row.barcode)
  if (rows.length === 0) {
    ElMessage.warning('请先勾选需要核收的已送出样本')
    return
  }
  sentOutReceiving.value = true
  let successCount = 0
  let autoInstrumentSkipped = 0
  const errors = []
  try {
    for (const row of rows) {
      try {
        const { data } = await receiveSample({
          barcode: row.barcode,
          autoInstrument: autoInstrument.value,
          receiverCode: currentOperator.value.code,
          receiverName: currentOperator.value.name
        })
        if (data.success) {
          successCount++
          if (data.autoInstrumentSkipped) {
            autoInstrumentSkipped++
          }
        } else {
          errors.push(`${row.patientName || row.barcode}：${data.message || '核收失败'}`)
        }
      } catch (error) {
        errors.push(`${row.patientName || row.barcode}：${error.response?.data?.message || '核收失败'}`)
      }
    }
    if (errors.length > 0) {
      const detail = errors.slice(0, 3).join('；')
      ElMessage.warning(`核收完成 ${successCount} 条，失败 ${errors.length} 条；${detail}`)
    } else if (autoInstrumentSkipped > 0) {
      ElMessage.warning(`核收完成 ${successCount} 条，其中 ${autoInstrumentSkipped} 条未执行自动上机`)
    } else {
      ElMessage.success(`核收完成，共 ${successCount} 条`)
    }
    sentOutTableRef.value?.clearSelection?.()
    selectedSentOutRows.value = []
    await Promise.all([loadSentOutList(), loadAcceptedList(), loadReceiveList()])
  } finally {
    sentOutReceiving.value = false
  }
}

const cancelSelectedReceive = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入取消签收原因', '取消签收', {
      inputPlaceholder: '取消原因',
      confirmButtonText: '确认取消',
      cancelButtonText: '关闭'
    })
    const { data } = await cancelReceiveSamples({
      ids: [row.id],
      reason: value,
      operatorCode: currentOperator.value.code
    })
    ElMessage.success(data.message || '取消签收成功')
    await Promise.all([loadReceiveList(), loadAcceptedList(), loadSentOutList()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.response?.data?.message || '取消签收失败')
    }
  }
}

const openRejectFromRow = (row) => {
  resetRejectForm()
  rejectForm.barcode = row.barcode
  rejectForm.sampleId = row.sampleId
  activeTab.value = 'reject'
}

const openBatchReject = () => {
  const tableRows = receiveTableRef.value?.getSelectionRows?.()
  const rows = (Array.isArray(tableRows) ? tableRows : selectedReceiveRows.value)
    .filter(row => row.sampleId)
  if (rows.length === 0) {
    ElMessage.warning('请先勾选需要拒收的标本')
    return
  }
  batchRejectRows.value = rows
  Object.assign(batchRejectForm, createEmptyBatchReject())
  batchRejectVisible.value = true
}

const submitBatchReject = async () => {
  const rows = batchRejectRows.value.filter(row => row.sampleId)
  if (rows.length === 0) {
    ElMessage.warning('请先勾选需要拒收的标本')
    return
  }
  if (!batchRejectForm.unqualifiedCategory || !batchRejectForm.unqualifiedType
      || !batchRejectForm.specificReason || !batchRejectForm.handlingMeasures) {
    ElMessage.warning('请填写拒收必填信息')
    return
  }
  batchRejecting.value = true
  try {
    const { data } = await rejectAcceptanceSamples({
      sampleIds: rows.map(row => row.sampleId),
      ...batchRejectForm,
      collectorCode: currentOperator.value.code,
      collectorName: batchRejectForm.collectorName || currentOperator.value.name
    })
    const message = data.message || '批量拒收完成'
    if (data.failCount > 0) {
      const detail = (data.errors || []).slice(0, 5).join('；')
      ElMessage.warning(detail ? `${message}（${detail}）` : message)
    } else {
      ElMessage.success(message)
    }
    batchRejectVisible.value = false
    Object.assign(batchRejectForm, createEmptyBatchReject())
    batchRejectRows.value = []
    selectedReceiveRows.value = []
    await Promise.all([loadReceiveList(), loadAcceptedList(), loadRejectedList(), loadSentOutList()])
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '批量拒收失败')
  } finally {
    batchRejecting.value = false
  }
}

const handleReceiveSelectionChange = (rows) => {
  selectedReceiveRows.value = Array.isArray(rows) ? rows : []
}

const printBarcode = async (sampleId) => {
  if (!sampleId) return
  try {
    const result = await printPdfUrlWithControlOrPreview(`/api/barcode/print-pdf/${sampleId}`)
    if (result.direct) {
      if (result.result?.saved && result.result?.filePath) {
        ElMessage.success(`条码 PDF 已保存：${result.result.filePath}`)
      } else {
        ElMessage.success('条码已发送到打印控件')
      }
    }
  } catch (error) {
    ElMessage.error(error.message || '条码打印失败')
  }
}

const printSelectedReceive = () => {
  if (selectedReceiveRows.value.length === 0) {
    ElMessage.warning('请选择需要打印的接收记录')
    return
  }
  selectedReceiveRows.value.forEach((row, index) => {
    setTimeout(() => printBarcode(row.sampleId), index * 250)
  })
}

const exportReceiveList = () => {
  exportCsv('样本接收清单', receiveRows.value, [
    ['barcode', '条码号'],
    ['patientId', '患者ID'],
    ['patientName', '姓名'],
    ['projectName', '项目名称'],
    ['uploadStatusText', '上机状态'],
    ['routeInstrumentNames', '仪器名称'],
    ['receiveTime', '接收时间'],
    ['sampleType', '样本类型'],
    ['status', '状态']
  ])
}

const exportRejectedList = () => {
  exportCsv('样本拒收清单', rejectedRows.value, [
    ['barcode', '条码号'],
    ['patientId', '患者ID'],
    ['patientName', '姓名'],
    ['projectName', '项目名称'],
    ['collectorName', '拒收人'],
    ['rejectTime', '拒收时间'],
    ['unqualifiedType', '不合格类型'],
    ['specificReason', '具体原因']
  ])
}

const exportCsv = (name, rows, columns) => {
  if (!rows.length) {
    ElMessage.warning('暂无可导出数据')
    return
  }
  const header = columns.map(item => `"${item[1]}"`).join(',')
  const body = rows.map(row => columns.map(item => {
    const value = row[item[0]] == null ? '' : String(row[item[0]]).replace(/"/g, '""')
    return `"${value}"`
  }).join(',')).join('\n')
  const blob = new Blob([`\uFEFF${header}\n${body}`], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `${name}_${formatDate(new Date())}.csv`
  link.click()
  URL.revokeObjectURL(url)
}

onMounted(async () => {
  try {
    await loadOptions()
  } catch (error) {
    ElMessage.warning('核收下拉选项加载失败')
  }
  await Promise.all([loadAcceptedList(), loadRejectedList(), loadReceiveList(), loadSentOutList()])
  receiveBarcodeRef.value?.focus()
})
</script>

<style scoped>
.sample-acceptance-page {
  height: 100%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 10px;
  background: #eef3f8;
  overflow: hidden;
}

.page-heading {
  height: 42px;
  padding: 0 14px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #273548;
  font-size: 16px;
  font-weight: 600;
  background: #ffffff;
  border: 1px solid #dbe4ee;
  border-bottom: none;
}

.device-info {
  color: #587089;
  font-size: 12px;
  font-weight: 400;
}

.acceptance-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #ffffff;
  border: 1px solid #dbe4ee;
  padding: 0 10px 10px;
}

.acceptance-tabs :deep(.el-tabs__header) {
  margin: 0;
}

.acceptance-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}

.acceptance-tabs :deep(.el-tab-pane) {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-top: 8px;
}

.sample-acceptance-page :deep(.compact-action-column .cell) {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  white-space: nowrap;
}

.sample-acceptance-page :deep(.compact-action-column .el-button) {
  width: 22px;
  height: 22px;
  min-height: 22px;
  padding: 0;
  font-size: 12px;
}

.sample-acceptance-page :deep(.compact-action-column .el-button + .el-button) {
  margin-left: 0;
}

.operation-panel,
.reject-form-panel,
.filter-panel {
  flex: 0 0 auto;
  padding: 10px 12px;
  background: #f9fbfd;
  border: 1px solid #dbe4ee;
}

.receive-options,
.reject-actions,
.filter-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.barcode-row {
  margin-top: 10px;
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 8px;
}

.current-sample-bar {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
  padding: 8px 10px;
  color: #40566e;
  font-size: 12px;
  background: #eef7ff;
  border: 1px solid #cfe4f8;
}

.current-sample-bar .sample-state {
  margin-left: auto;
  color: #b45309;
  font-weight: 600;
}

.current-sample-bar .sample-state.ready {
  color: #15803d;
}

.action-bar,
.pagination-bar {
  flex: 0 0 auto;
  min-height: 40px;
  padding: 4px 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #66758a;
  font-size: 12px;
  background: #f8fbfe;
  border: 1px solid #dbe4ee;
}

.table-panel {
  flex: 1;
  min-height: 220px;
  overflow: hidden;
  border: 1px solid #dbe4ee;
}

.list-table {
  min-height: 260px;
}

.column-settings {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.reject-form-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0 14px;
}

.reject-actions {
  justify-content: flex-end;
  margin-top: 4px;
}

.reject-filter {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.photo-name {
  margin-left: 8px;
  color: #1f6fbf;
  font-size: 12px;
}

.batch-reject-tip {
  margin-top: 4px;
  padding: 6px 10px;
  background: #f5f7fa;
  border-radius: 4px;
  color: #606266;
  font-size: 12px;
}

.batch-reject-samples {
  margin: 4px 0 8px;
}

.batch-reject-samples-title {
  margin-bottom: 6px;
  color: #303133;
  font-size: 12px;
  font-weight: 600;
}

.photo-preview {
  width: 100%;
  max-height: 620px;
  object-fit: contain;
}

.route-dialog-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 28px;
  margin-bottom: 12px;
  padding: 9px 12px;
  color: #40566e;
  font-size: 13px;
  background: #f4f8fc;
  border: 1px solid #dbe4ee;
  border-radius: 4px;
}

.filter-actions {
  justify-content: flex-end;
}

.danger {
  color: #d32f2f;
  font-weight: 700;
}

.pagination-bar {
  justify-content: space-between;
}

.sample-acceptance-page :deep(.el-table) {
  font-size: 12px;
}

.sample-acceptance-page :deep(.el-table th.el-table__cell) {
  color: #425166;
  font-weight: 600;
  background: #edf3f8;
}

@media (max-width: 1350px) {
  .reject-form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
