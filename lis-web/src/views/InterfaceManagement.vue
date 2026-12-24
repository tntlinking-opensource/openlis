<template>
  <div class="interface-page" v-loading="pageLoading">
    <div class="page-tabs">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="接口信息来源" name="datasources">
          <div class="source-workspace">
            <section class="source-list-panel">
              <div class="source-panel-header">
                <div>
                  <strong>接口来源</strong>
                  <span>共 {{ dataSourceTotal }} 条</span>
                </div>
                <div class="source-panel-actions">
                  <el-input
                    v-model="dataSourceQuery.keyword"
                    placeholder="接口来源名称 / 地址 / 用户"
                    clearable
                    size="small"
                    style="width:220px"
                    @keyup.enter="queryDataSources"
                    @clear="queryDataSources"
                  />
                  <el-button size="small" :icon="Search" @click="queryDataSources">查询</el-button>
                  <el-button size="small" :icon="RefreshLeft" @click="resetDataSourceQuery">重置</el-button>
                  <el-button v-if="hasButtonPermission('addInterfaceSource')" type="primary" size="small" :icon="Plus" @click="openDataSourceDialog()">新增接口来源</el-button>
                </div>
              </div>
              <el-table
                class="source-table"
                :data="dataSources"
                border
                stripe
                size="small"
                height="calc(100% - 48px)"
                highlight-current-row
                :current-row-key="selectedDataSource?.id"
                row-key="id"
                @current-change="selectDataSource"
              >
                <el-table-column prop="sourceName" label="接口来源名称" min-width="150" show-overflow-tooltip />
                <el-table-column label="接口地址" min-width="170" show-overflow-tooltip>
                  <template #default="{ row }">{{ formatAddress(row) }}{{ row.databaseName ? ` / ${row.databaseName}` : '' }}</template>
                </el-table-column>
                <el-table-column prop="dbType" label="数据库类型" width="105" align="center" />
                <el-table-column prop="username" label="接口用户" width="110" show-overflow-tooltip />
                <el-table-column label="连接状态" width="100" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.lastTestStatus === 'SUCCESS'" type="success" size="small">正常</el-tag>
                    <el-tag v-else-if="row.lastTestStatus === 'FAILED'" type="danger" size="small">失败</el-tag>
                    <el-tag v-else type="info" size="small">未测试</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="启用" width="70" align="center">
                  <template #default="{ row }"><el-tag :type="row.enabled == 1 ? 'success' : 'info'" size="small">{{ row.enabled == 1 ? '是' : '否' }}</el-tag></template>
                </el-table-column>
              </el-table>
              <div class="pagination-row source-pagination">
                <el-pagination
                  v-model:current-page="dataSourceQuery.page"
                  v-model:page-size="dataSourceQuery.pageSize"
                  :page-sizes="[20, 50, 100, 200]"
                  :total="dataSourceTotal"
                  layout="total, sizes, prev, pager, next, jumper"
                  @current-change="loadDataSources"
                  @size-change="handleDataSourceSizeChange"
                />
              </div>
            </section>

            <section class="source-detail-panel">
              <template v-if="selectedDataSource">
                <div class="source-detail-header">
                  <div>
                    <strong>来源信息</strong>
                    <span>{{ selectedDataSource.sourceName }}</span>
                  </div>
                  <div class="source-detail-actions">
                    <el-button v-if="hasButtonPermission('editInterfaceSource')" size="small" @click="openDataSourceDialog(selectedDataSource)">编辑</el-button>
                    <el-button v-if="hasButtonPermission('testInterfaceSource')" size="small" type="primary" plain @click="testDataSource(selectedDataSource)">测试连接</el-button>
                    <el-button v-if="hasButtonPermission('deleteInterfaceSource')" size="small" type="danger" plain @click="removeDataSource(selectedDataSource)">删除</el-button>
                  </div>
                </div>

                <el-descriptions :column="1" border size="small" class="source-descriptions">
                  <el-descriptions-item label="业务机器名称">{{ selectedDataSource.instanceName || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="数据库连接地址">{{ formatAddress(selectedDataSource) }}</el-descriptions-item>
                  <el-descriptions-item label="数据库名称">{{ selectedDataSource.databaseName || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="数据库类型">{{ selectedDataSource.dbType || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="接口用户">{{ selectedDataSource.username || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="连接超时">{{ selectedDataSource.timeoutSeconds }} 秒</el-descriptions-item>
                  <el-descriptions-item label="最近测试">{{ selectedDataSource.lastTestTime || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="申请单状态回写">
                    <el-tag :type="selectedDataSource.orderStatusCallbackEnabled == 1 ? 'success' : 'info'" size="small">
                      {{ selectedDataSource.orderStatusCallbackEnabled == 1 ? '启用' : '停用' }}
                    </el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="机构ID">{{ selectedDataSource.organizeId || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="门诊状态存储过程">{{ selectedDataSource.outpatientStatusProcedure || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="住院状态存储过程">{{ selectedDataSource.inpatientStatusProcedure || '-' }}</el-descriptions-item>
                </el-descriptions>

                <div class="view-list-header">
                  <div>
                    <strong>HIS 视图接口信息</strong>
                    <span>共 {{ sourceViewRows.length }} 项</span>
                  </div>
                  <span class="toolbar-tip">数据量为当前 LIS 本地镜像条数</span>
                </div>
                <el-table :data="sourceViewRows" border stripe size="small" height="250">
                  <el-table-column prop="label" label="视图分类" min-width="130" />
                  <el-table-column prop="viewName" label="视图名称" min-width="190" show-overflow-tooltip />
                  <el-table-column label="同步数据量" width="105" align="right">
                    <template #default="{ row }"><el-tag type="info" size="small">{{ row.count }}</el-tag></template>
                  </el-table-column>
                </el-table>
              </template>
              <div v-else class="source-empty">请选择左侧接口来源查看 HIS 视图信息</div>
            </section>
          </div>
        </el-tab-pane>

        <el-tab-pane
          v-for="meta in mirrorTabs"
          :key="meta.type"
          :label="meta.label"
          :name="meta.type"
        >
          <div class="section-toolbar filter-toolbar">
            <div class="filter-fields">
              <el-select v-model="mirrorQuery.sourceId" clearable placeholder="全部数据源" style="width: 210px">
                <el-option v-for="source in dataSourceOptions" :key="source.id" :label="source.sourceName" :value="source.id" />
              </el-select>
              <el-input
                v-model="mirrorQuery.keyword"
                :placeholder="meta.searchPlaceholder"
                clearable
                style="width: 260px"
                @keyup.enter="queryMirror"
              />
              <el-date-picker
                v-model="mirrorQuery.timeRange"
                type="datetimerange"
                value-format="YYYY-MM-DD HH:mm:ss"
                range-separator="至"
                start-placeholder="同步开始时间"
                end-placeholder="同步结束时间"
                :default-time="defaultPickerTime"
                clearable
                style="width: 360px"
              />
              <el-button type="primary" :icon="Search" @click="queryMirror">查询</el-button>
              <el-button :icon="RefreshLeft" @click="resetMirrorQuery">重置</el-button>
            </div>
            <div class="toolbar-actions">
              <span class="toolbar-tip">LIS 镜像表共 {{ mirrorTotal }} 条</span>
              <el-button v-if="hasButtonPermission('interfaceMirrorSync')" :icon="Refresh" @click="openSyncDialog">手动同步</el-button>
              <el-button v-if="hasButtonPermission('interfaceMirrorAdd')" type="primary" :icon="Plus" @click="openMirrorEdit()">新增</el-button>
            </div>
          </div>
          <el-table :data="mirrorRows" border stripe size="small" height="calc(100vh - 285px)">
            <el-table-column type="index" label="序号" width="60" align="center" />
            <el-table-column label="数据源" min-width="150" show-overflow-tooltip>
              <template #default="{ row }">{{ row.sourceName || sourceName(row.sourceId) }}</template>
            </el-table-column>
            <el-table-column
              v-for="column in meta.columns"
              :key="column.prop"
              :prop="column.prop"
              :label="column.label"
              :min-width="column.width || 140"
              show-overflow-tooltip
            >
              <template #default="{ row }">{{ formatColumnValue(column, row) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="132" align="center" fixed="right">
              <template #default="{ row }">
                <div class="table-action-buttons">
                  <el-button v-if="hasButtonPermission('interfaceMirrorEdit')" link type="primary" size="small" @click="openMirrorEdit(row)">编辑</el-button>
                  <el-button v-if="hasButtonPermission('interfaceMirrorDelete')" link type="danger" size="small" @click="removeMirrorData(row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-row">
            <el-pagination
              v-model:current-page="mirrorQuery.page"
              v-model:page-size="mirrorQuery.pageSize"
              :page-sizes="[20, 50, 100, 200]"
              :total="mirrorTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadMirrorData"
              @size-change="handleMirrorSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="定时任务管理" name="tasks">
          <div class="section-toolbar">
            <div class="toolbar-tip">按 Cron 表达式定时拉取 HIS 视图数据，患者资料也作为独立同步类型维护</div>
            <el-button v-if="hasButtonPermission('interfaceTaskAdd')" type="primary" :icon="Plus" @click="openTaskDialog()">新增任务</el-button>
          </div>
          <el-table :data="tasks" border stripe size="small" height="calc(100vh - 245px)">
            <el-table-column prop="taskName" label="任务名称" min-width="170" show-overflow-tooltip />
            <el-table-column prop="sourceName" label="数据源" min-width="150" show-overflow-tooltip />
            <el-table-column label="同步类型" width="110" align="center">
              <template #default="{ row }">{{ syncTypeLabel(row.syncType) }}</template>
            </el-table-column>
            <el-table-column label="同步计划" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ taskScheduleLabel(row.cronExpression) }}</template>
            </el-table-column>
            <el-table-column prop="timeoutSeconds" label="超时(秒)" width="90" align="center" />
            <el-table-column label="启用" width="80" align="center">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.enabled == 1"
                  :loading="togglingTaskId === row.id"
                  @change="toggleTask(row, $event)"
                />
              </template>
            </el-table-column>
            <el-table-column label="最近执行" width="160" show-overflow-tooltip>
              <template #default="{ row }">{{ row.lastRunTime || '-' }}</template>
            </el-table-column>
            <el-table-column label="执行结果" width="100" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.lastStatus" :type="taskStatusType(row.lastStatus)" size="small">{{ row.lastStatus }}</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="下次执行" width="160" show-overflow-tooltip>
              <template #default="{ row }">{{ row.nextRunTime || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="230" align="center" fixed="right">
              <template #default="{ row }">
                <div class="table-action-buttons">
                  <el-button v-if="hasButtonPermission('interfaceTaskRun')" link type="primary" size="small" :loading="runningTaskId === row.id" @click="runTask(row)">立即执行</el-button>
                  <el-button v-if="hasButtonPermission('interfaceTaskEdit')" link type="primary" size="small" @click="openTaskDialog(row)">编辑</el-button>
                  <el-button v-if="hasButtonPermission('interfaceTaskDelete')" link type="danger" size="small" @click="removeTask(row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-row">
            <el-pagination
              v-model:current-page="taskQuery.page"
              v-model:page-size="taskQuery.pageSize"
              :page-sizes="[20, 50, 100, 200]"
              :total="taskTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadTasks"
              @size-change="handleTaskSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="接口定时任务日志" name="taskLogs">
          <div class="section-toolbar filter-toolbar">
            <div class="filter-fields">
              <el-date-picker
                v-model="taskLogQuery.timeRange"
                type="datetimerange"
                value-format="YYYY-MM-DD HH:mm:ss"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                :default-time="defaultPickerTime"
                style="width: 360px"
              />
              <el-select v-model="taskLogQuery.status" clearable placeholder="执行状态" style="width: 130px">
                <el-option label="成功" value="SUCCESS" />
                <el-option label="部分成功" value="PARTIAL" />
                <el-option label="失败" value="FAILED" />
              </el-select>
              <el-select v-model="taskLogQuery.syncType" clearable placeholder="同步类型" style="width: 140px">
                <el-option v-for="item in logSyncTypes" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-button type="primary" :icon="Search" @click="queryTaskLogs">查询</el-button>
              <el-button :icon="RefreshLeft" @click="resetTaskLogQuery">重置</el-button>
            </div>
          </div>
          <el-table :data="taskLogs" border stripe size="small" height="calc(100vh - 285px)">
            <el-table-column prop="taskName" label="任务名称" min-width="150" show-overflow-tooltip />
            <el-table-column prop="sourceName" label="数据源" min-width="150" show-overflow-tooltip />
            <el-table-column label="同步类型" width="100" align="center">
              <template #default="{ row }">{{ syncTypeLabel(row.syncType) }}</template>
            </el-table-column>
            <el-table-column prop="triggerType" label="触发方式" width="95" align="center" />
            <el-table-column prop="startTime" label="开始时间" width="160" />
            <el-table-column prop="endTime" label="结束时间" width="160" />
            <el-table-column prop="durationMs" label="耗时(ms)" width="90" align="right" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }"><el-tag :type="taskStatusType(row.status)" size="small">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="totalCount" label="总数" width="70" align="right" />
            <el-table-column prop="insertCount" label="新增" width="70" align="right" />
            <el-table-column prop="updateCount" label="修改" width="70" align="right" />
            <el-table-column prop="skipCount" label="跳过" width="70" align="right" />
            <el-table-column prop="failCount" label="失败" width="70" align="right" />
            <el-table-column prop="message" label="结果信息" min-width="180" show-overflow-tooltip />
          </el-table>
          <div class="pagination-row">
            <el-pagination
              v-model:current-page="taskLogQuery.page"
              v-model:page-size="taskLogQuery.pageSize"
              :page-sizes="[20, 50, 100, 200]"
              :total="taskLogTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadTaskLogs"
              @size-change="handleTaskLogSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="接口日志查询" name="syncLogs">
          <div class="section-toolbar filter-toolbar">
            <div class="filter-fields">
              <el-date-picker
                v-model="syncLogQuery.timeRange"
                type="datetimerange"
                value-format="YYYY-MM-DD HH:mm:ss"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                :default-time="defaultPickerTime"
                style="width: 360px"
              />
              <el-select v-model="syncLogQuery.syncType" clearable placeholder="同步类型" style="width: 140px">
                <el-option v-for="item in logSyncTypes" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-select v-model="syncLogQuery.status" clearable placeholder="状态" style="width: 120px">
                <el-option label="成功" value="SUCCESS" />
                <el-option label="失败" value="FAILED" />
              </el-select>
              <el-input v-model="syncLogQuery.keyword" placeholder="数据标识或说明" clearable style="width: 210px" @keyup.enter="querySyncLogs" />
              <el-button type="primary" :icon="Search" @click="querySyncLogs">查询</el-button>
              <el-button :icon="RefreshLeft" @click="resetSyncLogQuery">重置</el-button>
            </div>
          </div>
          <el-table :data="syncLogs" border stripe size="small" height="calc(100vh - 285px)">
            <el-table-column prop="createdAt" label="记录时间" width="160" />
            <el-table-column prop="sourceName" label="数据源" min-width="150" show-overflow-tooltip />
            <el-table-column label="同步类型" width="100" align="center">
              <template #default="{ row }">{{ syncTypeLabel(row.syncType) }}</template>
            </el-table-column>
            <el-table-column prop="dataKey" label="数据标识" min-width="150" show-overflow-tooltip />
            <el-table-column prop="operationType" label="操作" width="85" align="center" />
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }"><el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'" size="small">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="message" label="说明" min-width="220" show-overflow-tooltip />
          </el-table>
          <div class="pagination-row">
            <el-pagination
              v-model:current-page="syncLogQuery.page"
              v-model:page-size="syncLogQuery.pageSize"
              :page-sizes="[20, 50, 100, 200]"
              :total="syncLogTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadSyncLogs"
              @size-change="handleSyncLogSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="同步参数配置" name="syncConfigs">
          <div class="config-workspace">
            <div class="section-toolbar filter-toolbar">
              <div class="filter-fields">
                <el-select v-model="syncConfigQuery.sourceId" clearable placeholder="数据源" style="width: 220px">
                  <el-option v-for="source in dataSourceOptions" :key="source.id" :label="source.sourceName" :value="source.id" />
                </el-select>
                <el-select v-model="syncConfigQuery.syncType" clearable placeholder="同步类型" style="width: 160px">
                  <el-option v-for="item in syncTypes" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
                <el-button type="primary" :icon="Search" @click="querySyncConfigs">查询</el-button>
                <el-button :icon="RefreshLeft" @click="resetSyncConfigQuery">重置</el-button>
              </div>
              <div class="toolbar-actions">
                <el-button v-if="hasButtonPermission('interfaceSyncConfigAdd')" type="primary" :icon="Setting" @click="openSyncConfigDialog()">新增配置</el-button>
              </div>
            </div>
            <el-table :data="syncConfigs" border stripe size="small" height="calc(100vh - 285px)">
              <el-table-column prop="sourceName" label="数据源" min-width="170" show-overflow-tooltip />
              <el-table-column label="同步类型" width="110" align="center">
                <template #default="{ row }">{{ syncTypeLabel(row.syncType) }}</template>
              </el-table-column>
              <el-table-column label="增量同步" width="90" align="center">
                <template #default="{ row }"><el-tag :type="row.incrementalEnabled == 1 ? 'success' : 'info'" size="small">{{ row.incrementalEnabled == 1 ? '启用' : '停用' }}</el-tag></template>
              </el-table-column>
              <el-table-column prop="orderBatchSize" label="申请单批量" width="110" align="right" />
              <el-table-column prop="rowBatchSize" label="明细批量" width="100" align="right" />
              <el-table-column prop="queryTimeoutSeconds" label="查询超时(秒)" width="115" align="right" />
              <el-table-column prop="lockTimeoutSeconds" label="锁超时(秒)" width="105" align="right" />
              <el-table-column prop="overlapSeconds" label="回看(秒)" width="90" align="right" />
              <el-table-column prop="catchupHours" label="追补(小时)" width="100" align="right" />
              <el-table-column label="失败重试" width="95" align="center">
                <template #default="{ row }"><el-tag :type="row.retryEnabled == 1 ? 'success' : 'info'" size="small">{{ row.retryEnabled == 1 ? '启用' : '停用' }}</el-tag></template>
              </el-table-column>
              <el-table-column prop="retryIntervals" label="重试间隔(秒)" min-width="170" show-overflow-tooltip />
              <el-table-column prop="maxRetryCount" label="最大重试" width="90" align="right" />
              <el-table-column prop="stageRetentionHours" label="临时数据保留(小时)" width="145" align="right" />
              <el-table-column prop="updatedAt" label="更新时间" width="160" />
              <el-table-column label="操作" width="90" align="center" fixed="right">
                <template #default="{ row }"><el-button v-if="hasButtonPermission('interfaceSyncConfigEdit')" link type="primary" :icon="Setting" @click="openSyncConfigDialog(row)">编辑</el-button></template>
              </el-table-column>
            </el-table>
            <div class="pagination-row">
              <el-pagination
                v-model:current-page="syncConfigQuery.page"
                v-model:page-size="syncConfigQuery.pageSize"
                :page-sizes="[20, 50, 100, 200]"
                :total="syncConfigTotal"
                layout="total, sizes, prev, pager, next, jumper"
                @current-change="loadSyncConfigs"
                @size-change="handleSyncConfigSizeChange"
              />
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="失败重试" name="orderRetries">
          <div class="filter-toolbar">
            <div class="filter-fields">
              <el-select v-model="orderRetryQuery.sourceId" clearable placeholder="数据源" style="width: 220px">
                <el-option v-for="source in dataSourceOptions" :key="source.id" :label="source.sourceName" :value="source.id" />
              </el-select>
              <el-select v-model="orderRetryQuery.status" clearable placeholder="状态" style="width: 150px">
                <el-option label="等待重试" value="PENDING" />
                <el-option label="已耗尽" value="EXHAUSTED" />
                <el-option label="已解决" value="RESOLVED" />
                <el-option label="已忽略" value="IGNORED" />
              </el-select>
              <el-date-picker
                v-model="orderRetryQuery.timeRange"
                type="datetimerange"
                value-format="YYYY-MM-DD HH:mm:ss"
                range-separator="至"
                start-placeholder="发生开始时间"
                end-placeholder="发生结束时间"
                :default-time="defaultPickerTime"
                clearable
                style="width: 360px"
              />
              <el-button type="primary" :icon="Search" @click="queryOrderRetries">查询</el-button>
              <el-button :icon="RefreshLeft" @click="resetOrderRetryQuery">重置</el-button>
            </div>
          </div>
          <el-table :data="orderRetries" border stripe size="small" height="calc(100vh - 285px)">
            <el-table-column prop="sourceName" label="数据源" min-width="150" show-overflow-tooltip />
            <el-table-column prop="hisOrderNo" label="申请单号" width="170" show-overflow-tooltip />
            <el-table-column prop="errorCode" label="错误代码" width="150" show-overflow-tooltip />
            <el-table-column prop="missingCodes" label="缺失编码" min-width="170" show-overflow-tooltip />
            <el-table-column prop="errorMessage" label="错误信息" min-width="260" show-overflow-tooltip />
            <el-table-column prop="retryCount" label="重试次数" width="90" align="right" />
            <el-table-column prop="nextRetryTime" label="下次重试时间" width="165" />
            <el-table-column prop="lastRetryTime" label="最近重试时间" width="165" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }"><el-tag :type="retryStatusType(row.status)" size="small">{{ retryStatusLabel(row.status) }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="170" align="center" fixed="right">
              <template #default="{ row }">
                <el-button v-if="hasButtonPermission('interfaceOrderRetry')" link type="primary" :icon="RefreshRight" :loading="retryingOrderId === row.id" :disabled="row.status === 'RESOLVED' || row.status === 'IGNORED'" @click="retryOrder(row)">立即重试</el-button>
                <el-button v-if="hasButtonPermission('interfaceOrderIgnore')" link type="danger" :icon="CircleClose" :disabled="row.status === 'RESOLVED' || row.status === 'IGNORED'" @click="ignoreOrder(row)">忽略</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-row">
            <el-pagination
              v-model:current-page="orderRetryQuery.page"
              v-model:page-size="orderRetryQuery.pageSize"
              :page-sizes="[20, 50, 100, 200]"
              :total="orderRetryTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadOrderRetries"
              @size-change="handleOrderRetrySizeChange"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="syncConfigDialogVisible" title="同步参数配置" width="760px" append-to-body :close-on-click-modal="false">
      <el-form :model="syncConfigForm" label-width="170px">
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="数据源" required>
              <el-select v-model="syncConfigForm.sourceId" placeholder="请选择数据源" style="width: 100%">
                <el-option v-for="source in dataSourceOptions" :key="source.id" :label="source.sourceName" :value="source.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="同步类型" required>
              <el-select v-model="syncConfigForm.syncType" style="width: 100%">
                <el-option v-for="item in syncTypes" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-divider content-position="left">采集策略</el-divider>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="增量同步">
              <el-switch v-model="syncConfigForm.incrementalEnabled" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="申请单批量">
              <el-input-number v-model="syncConfigForm.orderBatchSize" :min="1" :max="1000" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="明细批量">
              <el-input-number v-model="syncConfigForm.rowBatchSize" :min="100" :max="20000" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="查询超时(秒)">
              <el-input-number v-model="syncConfigForm.queryTimeoutSeconds" :min="1" :max="600" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="任务锁超时(秒)">
              <el-input-number v-model="syncConfigForm.lockTimeoutSeconds" :min="30" :max="7200" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="增量回看(秒)">
              <el-input-number v-model="syncConfigForm.overlapSeconds" :min="0" :max="3600" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-divider content-position="left">失败重试</el-divider>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="启用失败重试">
              <el-switch v-model="syncConfigForm.retryEnabled" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最大重试次数">
              <el-input-number v-model="syncConfigForm.maxRetryCount" :min="0" :max="100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="重试间隔(秒)">
          <el-input v-model="syncConfigForm.retryIntervals" placeholder="例如：60,300,900,1800" />
        </el-form-item>
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="失败订单追补(小时)">
              <el-input-number v-model="syncConfigForm.catchupHours" :min="1" :max="720" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="临时数据保留(小时)">
              <el-input-number v-model="syncConfigForm.stageRetentionHours" :min="1" :max="720" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="syncConfigDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingSyncConfig" @click="saveSyncConfigForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="syncDialogVisible" :title="`手动同步 - ${syncMeta?.label || ''}`" width="1080px" append-to-body :close-on-click-modal="false">
      <div class="sync-dialog-toolbar">
        <el-select v-model="syncQuery.sourceId" placeholder="请选择HIS数据源" style="width:220px" @change="queryCandidates">
          <el-option v-for="source in dataSourceOptions" :key="source.id" :label="source.sourceName" :value="source.id" />
        </el-select>
        <el-date-picker
          v-model="syncQuery.timeRange"
          type="datetimerange"
          value-format="YYYY-MM-DD HH:mm:ss"
          range-separator="至"
          start-placeholder="更新开始时间"
          end-placeholder="更新结束时间"
          :default-time="defaultPickerTime"
          clearable
          style="width:360px"
        />
        <el-input
          v-model="syncQuery.keyword"
          :placeholder="syncMeta?.searchPlaceholder || '编码/名称'"
          clearable
          style="width:260px"
          @keyup.enter="queryCandidates"
        />
        <el-button type="primary" :icon="Search" @click="queryCandidates">查询HIS</el-button>
        <el-button :icon="RefreshLeft" @click="resetSyncQuery">重置</el-button>
        <span class="toolbar-tip">HIS 共 {{ candidateTotal }} 条，已勾选 {{ selectedCandidates.length }} 条</span>
      </div>
      <el-table
        :data="candidateRows"
        border
        stripe
        size="small"
        height="420"
        row-key="candidateKey"
        @selection-change="handleCandidateSelection"
      >
        <el-table-column type="selection" width="50" :selectable="candidateSelectable" />
        <el-table-column prop="sourceName" label="数据源" min-width="150" show-overflow-tooltip />
        <el-table-column label="同步状态" width="95" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.changed" type="warning" size="small">有更新</el-tag>
            <el-tag v-else-if="row.synced" type="success" size="small">已同步</el-tag>
            <el-tag v-else type="info" size="small">未同步</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="syncDialogType === 'ORDER_COMBO'" label="项目对照" width="110" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.mappingStatus === 'MATCHED'" type="success" size="small">已对照</el-tag>
            <el-tag v-else type="danger" size="small">未对照</el-tag>
          </template>
        </el-table-column>
        <el-table-column
          v-for="column in syncMeta?.columns || []"
          :key="column.prop"
          :prop="column.prop"
          :label="column.label"
          :min-width="column.width || 140"
          show-overflow-tooltip
        >
          <template #default="{ row }">{{ formatColumnValue(column, row) }}</template>
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <el-pagination
          v-model:current-page="syncQuery.page"
          v-model:page-size="syncQuery.pageSize"
          :page-sizes="[20, 50, 100, 200]"
          :total="candidateTotal"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadCandidates"
          @size-change="handleCandidateSizeChange"
        />
      </div>
      <template #footer>
        <el-button @click="syncDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="syncingCandidates" :disabled="!selectedCandidates.length" @click="syncCandidates">
          同步选中数据
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="mirrorDialogVisible" :title="mirrorForm.id ? '修改LIS镜像数据' : '新增LIS镜像数据'" width="620px" append-to-body :close-on-click-modal="false">
      <el-form :model="mirrorForm" label-width="130px" size="small">
        <el-form-item label="接口数据源" required>
          <el-select v-model="mirrorForm.sourceId" style="width:100%" placeholder="请选择数据源">
            <el-option v-for="source in dataSourceOptions" :key="source.id" :label="source.sourceName" :value="source.id" />
          </el-select>
        </el-form-item>

        <template v-if="mirrorDialogType === 'COMBO'">
          <el-form-item label="HIS组合编码" required><el-input v-model.trim="mirrorForm.hisComboCode" /></el-form-item>
          <el-form-item label="HIS组合名称" required><el-input v-model.trim="mirrorForm.hisComboName" /></el-form-item>
          <el-form-item label="金额"><el-input-number v-model="mirrorForm.amount" :precision="2" :step="0.01" :controls="false" style="width:100%" /></el-form-item>
        </template>

        <template v-else-if="mirrorDialogType === 'ITEM'">
          <el-form-item label="HIS细项编码" required><el-input v-model.trim="mirrorForm.hisItemCode" /></el-form-item>
          <el-form-item label="HIS细项名称" required><el-input v-model.trim="mirrorForm.hisItemName" /></el-form-item>
          <el-form-item label="所属HIS组合"><el-input v-model.trim="mirrorForm.hisComboCode" /></el-form-item>
          <el-form-item label="单位"><el-input v-model.trim="mirrorForm.unit" /></el-form-item>
        </template>

        <template v-else-if="mirrorDialogType === 'USER'">
          <el-form-item label="HIS用户编码" required><el-input v-model.trim="mirrorForm.hisUserCode" /></el-form-item>
          <el-form-item label="LIS登录账号"><el-input v-model.trim="mirrorForm.userAccount" placeholder="HIS 提供时自动同步" /></el-form-item>
          <el-form-item label="HIS用户姓名" required><el-input v-model.trim="mirrorForm.hisUserName" @keyup.enter="mirrorForm.pinyinCode = generatePinyinCode(mirrorForm.hisUserName)" /></el-form-item>
          <el-form-item label="HIS科室编码"><el-input v-model.trim="mirrorForm.hisDeptCode" /></el-form-item>
          <el-form-item label="HIS科室名称"><el-input v-model.trim="mirrorForm.hisDeptName" /></el-form-item>
          <el-form-item label="拼音码"><el-input v-model.trim="mirrorForm.pinyinCode" /></el-form-item>
          <el-form-item label="职称代码"><el-input v-model.trim="mirrorForm.titleCode" /></el-form-item>
          <el-form-item label="工作组"><el-input v-model.trim="mirrorForm.workgroupCode" /></el-form-item>
          <el-form-item label="身份证号"><el-input v-model.trim="mirrorForm.idCardNo" /></el-form-item>
          <el-form-item label="角色标识">
            <div class="inline-switch-row">
              <el-checkbox v-model="mirrorForm.doctorFlag" :true-value="1" :false-value="0">医生</el-checkbox>
              <el-checkbox v-model="mirrorForm.operatorFlag" :true-value="1" :false-value="0">操作员</el-checkbox>
            </div>
          </el-form-item>
          <el-form-item label="启用状态">
            <el-switch v-model="mirrorForm.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </template>

        <template v-else-if="mirrorDialogType === 'DEPT'">
          <el-form-item label="HIS科室编码" required><el-input v-model.trim="mirrorForm.hisDeptCode" /></el-form-item>
          <el-form-item label="HIS科室名称" required><el-input v-model.trim="mirrorForm.hisDeptName" @keyup.enter="mirrorForm.pinyinCode = generatePinyinCode(mirrorForm.hisDeptName)" /></el-form-item>
          <el-form-item label="拼音码"><el-input v-model.trim="mirrorForm.pinyinCode" /></el-form-item>
          <el-form-item label="科室性质编码"><el-input v-model.trim="mirrorForm.deptTypeCode" placeholder="如：LAB / CLINIC" /></el-form-item>
          <el-form-item label="科室性质名称"><el-input v-model.trim="mirrorForm.deptTypeName" placeholder="如：检验科室 / 临床科室" /></el-form-item>
          <el-form-item label="中心科室">
            <el-switch v-model="mirrorForm.centerFlag" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item label="启用状态">
            <el-switch v-model="mirrorForm.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </template>

        <template v-else-if="mirrorDialogType === 'PATIENT'">
          <el-form-item label="HIS患者ID" required><el-input v-model.trim="mirrorForm.hisPatientId" /></el-form-item>
          <el-form-item label="患者姓名" required><el-input v-model.trim="mirrorForm.patientName" /></el-form-item>
          <el-form-item label="性别"><el-input v-model.trim="mirrorForm.patientSex" /></el-form-item>
          <el-form-item label="年龄"><el-input v-model.trim="mirrorForm.patientAge" /></el-form-item>
        </template>

        <template v-else-if="mirrorDialogType === 'ORDER_COMBO'">
          <el-form-item label="HIS申请单号" required><el-input v-model.trim="mirrorForm.hisOrderNo" /></el-form-item>
          <el-form-item label="明细序号"><el-input v-model.trim="mirrorForm.hisOrderItemNo" /></el-form-item>
          <el-form-item label="HIS组合编码" required><el-input v-model.trim="mirrorForm.hisComboCode" /></el-form-item>
          <el-form-item label="HIS组合名称"><el-input v-model.trim="mirrorForm.hisComboName" /></el-form-item>
          <el-form-item label="患者ID"><el-input v-model.trim="mirrorForm.patientId" /></el-form-item>
          <el-form-item label="患者姓名" required><el-input v-model.trim="mirrorForm.patientName" /></el-form-item>
          <el-form-item label="性别"><el-input v-model.trim="mirrorForm.gender" /></el-form-item>
          <el-form-item label="年龄"><el-input v-model.trim="mirrorForm.age" /></el-form-item>
          <el-form-item label="就诊类型">
            <el-select v-model="mirrorForm.visitType" style="width:100%">
              <el-option label="门诊" value="门诊" />
              <el-option label="住院" value="住院" />
            </el-select>
          </el-form-item>
          <el-form-item label="就诊号"><el-input v-model.trim="mirrorForm.visitNo" /></el-form-item>
          <el-form-item label="门诊号"><el-input v-model.trim="mirrorForm.outpatientNo" /></el-form-item>
          <el-form-item label="住院号"><el-input v-model.trim="mirrorForm.inpatientNo" /></el-form-item>
          <el-form-item label="床位号"><el-input v-model.trim="mirrorForm.bedNo" /></el-form-item>
          <el-form-item label="科室编码"><el-input v-model.trim="mirrorForm.deptCode" /></el-form-item>
          <el-form-item label="科室名称"><el-input v-model.trim="mirrorForm.deptName" /></el-form-item>
          <el-form-item label="医生编码"><el-input v-model.trim="mirrorForm.doctorCode" /></el-form-item>
          <el-form-item label="医生姓名"><el-input v-model.trim="mirrorForm.doctorName" /></el-form-item>
          <el-form-item label="标本类型"><el-input v-model.trim="mirrorForm.specimenType" /></el-form-item>
          <el-form-item label="金额"><el-input-number v-model="mirrorForm.amount" :precision="2" :step="0.01" :controls="false" style="width:100%" /></el-form-item>
          <el-form-item label="收费状态" required>
            <el-select v-model="mirrorForm.chargeStatus" style="width:100%">
              <el-option label="已收费" value="1" />
              <el-option label="未收费" value="0" />
              <el-option label="已退费" value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="申请时间"><el-date-picker v-model="mirrorForm.applicationTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="mirrorDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingMirror" @click="saveMirrorForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dataSourceDialogVisible" :title="dataSourceForm.id ? '编辑接口数据源' : '新增接口数据源'" width="920px" append-to-body :close-on-click-modal="false">
      <el-form :model="dataSourceForm" label-width="120px" size="small">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="接口来源名称" required><el-input v-model.trim="dataSourceForm.sourceName" placeholder="如：门诊HIS" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="数据库类型"><el-select v-model="dataSourceForm.dbType" style="width:100%"><el-option label="SQL Server" value="SQLSERVER" /><el-option label="MySQL" value="MYSQL" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="数据库地址" required><el-input v-model.trim="dataSourceForm.host" placeholder="192.168.1.10" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="数据库端口"><el-input-number v-model="dataSourceForm.port" :min="1" :max="65535" :controls="false" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="业务机器名称"><el-input v-model.trim="dataSourceForm.instanceName" placeholder="SQL Server 实例或业务机器名称，可选" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="数据库名称" required><el-input v-model.trim="dataSourceForm.databaseName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="接口用户" required><el-input v-model.trim="dataSourceForm.username" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="接口密码"><el-input v-model="dataSourceForm.password" type="password" show-password :placeholder="dataSourceForm.id ? '留空则保持原密码' : ''" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="连接超时(秒)"><el-input-number v-model="dataSourceForm.timeoutSeconds" :min="1" :max="120" :controls="false" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="启用"><el-switch v-model="dataSourceForm.enabled" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
        </el-row>

        <div class="form-section-title">HIS 视图接口信息</div>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="组合项目视图"><el-input v-model.trim="dataSourceForm.comboViewName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="检验细项视图"><el-input v-model.trim="dataSourceForm.itemViewName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="用户视图"><el-input v-model.trim="dataSourceForm.userViewName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="科室视图"><el-input v-model.trim="dataSourceForm.deptViewName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="患者视图"><el-input v-model.trim="dataSourceForm.patientViewName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="组合项目单视图"><el-input v-model.trim="dataSourceForm.orderComboViewName" /></el-form-item></el-col>
        </el-row>

        <div class="form-section-title">HIS 申请单状态回写</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="机构ID" :required="dataSourceForm.orderStatusCallbackEnabled === 1">
              <el-input v-model.trim="dataSourceForm.organizeId" placeholder="HIS 存储过程要求的 organizeId" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="启用状态回写">
              <el-switch v-model="dataSourceForm.orderStatusCallbackEnabled" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="门诊状态存储过程"><el-input v-model.trim="dataSourceForm.outpatientStatusProcedure" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="住院状态存储过程"><el-input v-model.trim="dataSourceForm.inpatientStatusProcedure" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dataSourceDialogVisible = false">取消</el-button>
        <el-button :loading="testingDataSource" @click="testDataSourceForm">测试连接</el-button>
        <el-button type="primary" :loading="savingDataSource" @click="saveDataSourceForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="taskDialogVisible" :title="taskForm.id ? '编辑定时任务' : '新增定时任务'" width="720px" append-to-body :close-on-click-modal="false">
      <el-form :model="taskForm" label-width="110px" size="small">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="任务名称" required><el-input v-model.trim="taskForm.taskName" placeholder="如：每10分钟同步患者" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="接口数据源" required>
            <el-select v-model="taskForm.sourceId" style="width:100%" placeholder="请选择数据源">
              <el-option v-for="source in dataSourceOptions" :key="source.id" :label="source.sourceName" :value="source.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="同步类型" required>
            <el-select v-model="taskForm.syncType" style="width:100%">
              <el-option v-for="item in syncTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="同步频率" required>
            <el-select v-model="taskForm.scheduleType" style="width:100%" @change="updateTaskCron">
              <el-option v-for="item in taskScheduleTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item></el-col>
          <el-col v-if="taskForm.scheduleType === 'MINUTE' || taskForm.scheduleType === 'HOUR'" :span="12">
            <el-form-item :label="taskForm.scheduleType === 'MINUTE' ? '间隔分钟' : '间隔小时'" required>
              <el-input-number v-model="taskForm.intervalValue" :min="1" :max="taskForm.scheduleType === 'MINUTE' ? 1440 : 24" :controls="false" style="width:100%" @change="updateTaskCron" />
            </el-form-item>
          </el-col>
          <el-col v-if="taskForm.scheduleType === 'DAY' || taskForm.scheduleType === 'WEEK' || taskForm.scheduleType === 'MONTH'" :span="12">
            <el-form-item label="执行时间" required>
              <el-time-picker v-model="taskForm.executeTime" value-format="HH:mm:ss" format="HH:mm" placeholder="请选择时间" style="width:100%" @change="updateTaskCron" />
            </el-form-item>
          </el-col>
          <el-col v-if="taskForm.scheduleType === 'WEEK'" :span="12">
            <el-form-item label="执行星期" required>
              <el-select v-model="taskForm.weekDay" style="width:100%" @change="updateTaskCron">
                <el-option v-for="item in weekDayOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="taskForm.scheduleType === 'MONTH'" :span="12">
            <el-form-item label="执行日期" required>
              <el-input-number v-model="taskForm.monthDay" :min="1" :max="31" :controls="false" style="width:100%" @change="updateTaskCron" />
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="开始时间">
            <el-date-picker v-model="taskForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm:ss" placeholder="不设置则立即生效" clearable style="width:100%" />
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="结束时间">
            <el-date-picker v-model="taskForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm:ss" placeholder="不设置则长期有效" clearable style="width:100%" />
          </el-form-item></el-col>
          <el-col :span="24"><el-form-item label="Cron表达式" required>
            <el-input v-model.trim="taskForm.cronExpression" :readonly="taskForm.scheduleType !== 'CUSTOM'" placeholder="0 0/10 * * * ?">
              <template #append><el-button @click="updateTaskCron">生成表达式</el-button></template>
            </el-input>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="超时时间(秒)"><el-input-number v-model="taskForm.timeoutSeconds" :min="10" :max="3600" :controls="false" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="启用"><el-switch v-model="taskForm.enabled" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="taskDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingTask" @click="saveTaskForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, inject, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CircleClose, Plus, Refresh, RefreshLeft, RefreshRight, Search, Setting } from '@element-plus/icons-vue'
import { generatePinyinCode } from '@/utils/pinyin'
import {
  deleteInterfaceMirrorData,
  deleteInterfaceDataSource,
  deleteInterfaceTask,
  fetchInterfaceDataSources,
  fetchInterfaceCandidates,
  fetchInterfaceMirrorData,
  fetchInterfaceOrderRetries,
  fetchInterfaceSyncConfigs,
  fetchInterfaceSyncLogs,
  fetchInterfaceTaskLogs,
  fetchInterfaceTasks,
  runInterfaceTask,
  ignoreInterfaceOrder,
  retryInterfaceOrder,
  saveInterfaceDataSource,
  saveInterfaceMirrorData,
  saveInterfaceSyncConfig,
  saveInterfaceTask,
  syncInterfaceMirrorData,
  testInterfaceDataSource,
  testInterfaceDataSourceConfig,
  toggleInterfaceTask
} from '../api/interfaceManagement'

const currentUser = ref({})
const pagePermissions = ref(null)
const hasButtonPermission = inject('hasButton', () => false)
const activeTab = ref('datasources')
const pageLoading = ref(false)
const dataSources = ref([])
const dataSourceOptions = ref([])
const dataSourceTotal = ref(0)
const selectedDataSource = ref(null)
const sourceViewCounts = reactive({ COMBO: 0, ITEM: 0, USER: 0, DEPT: 0, PATIENT: 0, ORDER_COMBO: 0 })
const mirrorRows = ref([])
const mirrorTotal = ref(0)
const tasks = ref([])
const taskTotal = ref(0)
const taskLogs = ref([])
const taskLogTotal = ref(0)
const syncLogs = ref([])
const syncLogTotal = ref(0)
const runningTaskId = ref(null)
const togglingTaskId = ref(null)
const savingDataSource = ref(false)
const testingDataSource = ref(false)
const savingTask = ref(false)
const dataSourceDialogVisible = ref(false)
const taskDialogVisible = ref(false)
const syncDialogVisible = ref(false)
const syncDialogType = ref('')
const syncMeta = ref(null)
const candidateRows = ref([])
const candidateTotal = ref(0)
const selectedCandidates = ref([])
const syncingCandidates = ref(false)
const mirrorDialogVisible = ref(false)
const mirrorDialogType = ref('')
const savingMirror = ref(false)
const syncConfigs = ref([])
const syncConfigTotal = ref(0)
const orderRetries = ref([])
const orderRetryTotal = ref(0)
const syncConfigDialogVisible = ref(false)
const savingSyncConfig = ref(false)
const retryingOrderId = ref(null)

const emptyDataSource = () => ({
  id: null,
  sourceName: '',
  dbType: 'SQLSERVER',
  host: '',
  port: 1433,
  instanceName: '',
  databaseName: '',
  username: '',
  password: '',
  timeoutSeconds: 10,
  comboViewName: 'V_HIS_COMBO_PROJECT',
  itemViewName: 'V_HIS_ITEM_PROJECT',
  userViewName: 'V_HIS_USER',
  deptViewName: 'V_HIS_DEPT',
  patientViewName: 'V_HIS_PATIENT',
  orderComboViewName: 'V_HIS_COMBO_ORDER',
  organizeId: '',
  orderStatusCallbackEnabled: 0,
  outpatientStatusProcedure: 'listohis_Updatemzzt',
  inpatientStatusProcedure: 'listohis_Updatelsyzzt',
  enabled: 1
})

const emptyTask = () => ({
  id: null,
  taskName: '',
  sourceId: null,
  syncType: 'COMBO',
  scheduleType: 'MINUTE',
  intervalValue: 10,
  executeTime: '08:00:00',
  weekDay: 'MON',
  monthDay: 1,
  startTime: null,
  endTime: null,
  cronExpression: '0 0/10 * * * ?',
  timeoutSeconds: 60,
  enabled: 1
})

const emptySyncConfig = () => ({
  id: null,
  sourceId: null,
  syncType: 'ORDER_COMBO',
  incrementalEnabled: 1,
  orderBatchSize: 200,
  rowBatchSize: 2000,
  queryTimeoutSeconds: 30,
  lockTimeoutSeconds: 300,
  overlapSeconds: 60,
  catchupHours: 72,
  retryEnabled: 1,
  retryIntervals: '60,300,900,1800',
  maxRetryCount: 10,
  stageRetentionHours: 24
})

const emptyMirrorForm = () => ({
  id: null,
  sourceId: null,
  hisComboCode: '',
  hisComboName: '',
  amount: 0,
  chargeStatus: '0',
  hisItemCode: '',
  hisItemName: '',
  unit: '',
  hisUserCode: '',
  userAccount: '',
  hisUserName: '',
  hisDeptCode: '',
  hisDeptName: '',
  pinyinCode: '',
  titleCode: '',
  workgroupCode: '',
  idCardNo: '',
  doctorFlag: 0,
  operatorFlag: 0,
  enabled: 1,
  deptTypeCode: '',
  deptTypeName: '',
  centerFlag: 0,
  hisPatientId: '',
  patientName: '',
  patientSex: '',
  patientAge: '',
  hisOrderNo: '',
  hisOrderItemNo: '',
  patientId: '',
  visitType: '门诊',
  visitNo: '',
  outpatientNo: '',
  inpatientNo: '',
  bedNo: '',
  deptCode: '',
  deptName: '',
  doctorCode: '',
  doctorName: '',
  gender: '',
  age: '',
  ageUnit: '',
  specimenTypeCode: '',
  specimenType: '',
  containerType: '',
  urgency: 0,
  applicationTime: ''
})

const dataSourceForm = reactive(emptyDataSource())
const taskForm = reactive(emptyTask())
const syncConfigForm = reactive(emptySyncConfig())
const mirrorForm = reactive(emptyMirrorForm())
const formatDateTimeValue = date => {
  const pad = value => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}
const todayRange = () => {
  const start = new Date()
  start.setHours(0, 0, 0, 0)
  const end = new Date()
  end.setHours(23, 59, 59, 0)
  return [formatDateTimeValue(start), formatDateTimeValue(end)]
}
const defaultPickerTime = [
  new Date(2000, 0, 1, 0, 0, 0),
  new Date(2000, 0, 1, 23, 59, 59)
]
const dataSourceQuery = reactive({ keyword: '', page: 1, pageSize: 20 })
const taskQuery = reactive({ page: 1, pageSize: 20 })
const syncConfigQuery = reactive({ sourceId: null, syncType: '', page: 1, pageSize: 20 })
const orderRetryQuery = reactive({ sourceId: null, status: 'PENDING', timeRange: todayRange(), page: 1, pageSize: 20 })
const mirrorQuery = reactive({ sourceId: null, keyword: '', timeRange: todayRange(), page: 1, pageSize: 20 })
const syncQuery = reactive({ sourceId: null, keyword: '', timeRange: todayRange(), page: 1, pageSize: 20 })
const taskLogQuery = reactive({ timeRange: todayRange(), status: '', syncType: '', page: 1, pageSize: 20 })
const syncLogQuery = reactive({ timeRange: todayRange(), status: '', syncType: '', keyword: '', page: 1, pageSize: 20 })

const syncTypes = [
  { value: 'COMBO', label: '组合项目' },
  { value: 'ITEM', label: '检验项目' },
  { value: 'USER', label: '用户信息' },
  { value: 'DEPT', label: '科室信息' },
  { value: 'PATIENT', label: '患者信息' },
  { value: 'ORDER_COMBO', label: '组合项目单' }
]
const logSyncTypes = [...syncTypes, { value: 'ORDER_STATUS', label: '申请单状态回写' }]

const taskScheduleTypes = [
  { value: 'MINUTE', label: '每 N 分钟' },
  { value: 'HOUR', label: '每 N 小时' },
  { value: 'DAY', label: '每天固定时间' },
  { value: 'WEEK', label: '每周固定时间' },
  { value: 'MONTH', label: '每月固定时间' },
  { value: 'CUSTOM', label: '自定义 Cron' }
]

const weekDayOptions = [
  { value: 'MON', label: '周一' },
  { value: 'TUE', label: '周二' },
  { value: 'WED', label: '周三' },
  { value: 'THU', label: '周四' },
  { value: 'FRI', label: '周五' },
  { value: 'SAT', label: '周六' },
  { value: 'SUN', label: '周日' }
]

const mirrorTabs = [
  {
    type: 'COMBO',
    pagePermission: 'interface_combo',
    label: '接口组合项目信息',
    searchPlaceholder: 'HIS组合编码/名称',
    columns: [
      { prop: 'hisComboCode', label: 'HIS组合编码', width: 170 },
      { prop: 'hisComboName', label: 'HIS组合名称', width: 230 },
      { prop: 'amount', label: '金额', width: 110, align: 'right' },
      { prop: 'sourceUpdateTime', label: '源更新时间', width: 170 },
      { prop: 'syncTime', label: '同步时间', width: 170 }
    ]
  },
  {
    type: 'ITEM',
    pagePermission: 'interface_item',
    label: '接口检验信息',
    searchPlaceholder: 'HIS细项编码/名称',
    columns: [
      { prop: 'hisItemCode', label: 'HIS细项编码', width: 160 },
      { prop: 'hisItemName', label: 'HIS细项名称', width: 220 },
      { prop: 'hisComboCode', label: '所属HIS组合', width: 160 },
      { prop: 'unit', label: '单位', width: 100 },
      { prop: 'sourceUpdateTime', label: '源更新时间', width: 170 }
    ]
  },
  {
    type: 'USER',
    pagePermission: 'interface_user',
    label: '接口用户信息',
    searchPlaceholder: 'HIS用户编码/登录账号/姓名',
    columns: [
      { prop: 'hisUserCode', label: 'HIS用户编码', width: 160 },
      { prop: 'userAccount', label: 'LIS登录账号', width: 140 },
      { prop: 'hisUserName', label: 'HIS用户姓名', width: 180 },
      { prop: 'hisDeptCode', label: 'HIS科室编码', width: 160 },
      { prop: 'hisDeptName', label: 'HIS科室名称', width: 180 },
      { prop: 'pinyinCode', label: '拼音码', width: 110 },
      { prop: 'titleCode', label: '职称代码', width: 110 },
      { prop: 'workgroupCode', label: '工作组', width: 110 },
      { prop: 'idCardNo', label: '身份证号', width: 170 },
      { prop: 'doctorFlag', label: '医生', width: 80, align: 'center' },
      { prop: 'operatorFlag', label: '操作员', width: 90, align: 'center' },
      { prop: 'enabled', label: '启用状态', width: 100, align: 'center' },
      { prop: 'sourceUpdateTime', label: '源更新时间', width: 170 }
    ]
  },
  {
    type: 'DEPT',
    pagePermission: 'interface_dept',
    label: '接口科室信息',
    searchPlaceholder: 'HIS科室编码/名称',
    columns: [
      { prop: 'hisDeptCode', label: 'HIS科室编码', width: 170 },
      { prop: 'hisDeptName', label: 'HIS科室名称', width: 240 },
      { prop: 'pinyinCode', label: '拼音码', width: 110 },
      { prop: 'deptTypeCode', label: '科室性质编码', width: 140 },
      { prop: 'deptTypeName', label: '科室性质', width: 140 },
      { prop: 'centerFlag', label: '中心科室', width: 100, align: 'center' },
      { prop: 'enabled', label: '启用状态', width: 100, align: 'center' },
      { prop: 'sourceUpdateTime', label: '源更新时间', width: 170 },
      { prop: 'syncTime', label: '同步时间', width: 170 }
    ]
  },
  {
    type: 'PATIENT',
    pagePermission: 'interface_combo',
    label: '接口患者信息',
    searchPlaceholder: 'HIS患者ID/姓名',
    columns: [
      { prop: 'hisPatientId', label: 'HIS患者ID', width: 170 },
      { prop: 'patientName', label: '患者姓名', width: 140 },
      { prop: 'patientSex', label: '性别', width: 90 },
      { prop: 'patientAge', label: '年龄', width: 90 },
      { prop: 'sourceUpdateTime', label: '源更新时间', width: 170 },
      { prop: 'syncTime', label: '同步时间', width: 170 }
    ]
  },
  {
    type: 'ORDER_COMBO',
    pagePermission: 'interface_log',
    label: '接口组合项目单',
    searchPlaceholder: '申请单号/患者/组合编码/名称',
    columns: [
      { prop: 'hisOrderNo', label: '申请单号', width: 160 },
      { prop: 'hisOrderItemNo', label: '明细序号', width: 100 },
      { prop: 'patientName', label: '患者姓名', width: 110 },
      { prop: 'visitType', label: '就诊类型', width: 90, align: 'center' },
      { prop: 'hisComboCode', label: 'HIS组合编码', width: 160 },
      { prop: 'hisComboName', label: 'HIS组合名称', width: 180 },
      { prop: 'lisComboName', label: 'LIS对照组合', width: 180 },
      { prop: 'specimenType', label: '标本类型', width: 110 },
      { prop: 'amount', label: '金额', width: 90, align: 'right' },
      { prop: 'chargeStatus', label: '收费状态', width: 100, align: 'center' },
      { prop: 'applicationTime', label: '申请时间', width: 170 },
      { prop: 'sourceUpdateTime', label: '源更新时间', width: 170 },
      { prop: 'syncTime', label: '同步时间', width: 170 }
    ]
  }
]

const currentMirrorMeta = computed(() => mirrorTabs.find(item => item.type === activeTab.value))

const sourceViewRows = computed(() => {
  const source = selectedDataSource.value
  if (!source) return []
  return [
    { type: 'COMBO', label: '检验组合项目', viewName: source.comboViewName, count: sourceViewCounts.COMBO },
    { type: 'ITEM', label: '检验细项', viewName: source.itemViewName, count: sourceViewCounts.ITEM },
    { type: 'USER', label: '用户信息', viewName: source.userViewName, count: sourceViewCounts.USER },
    { type: 'DEPT', label: '科室信息', viewName: source.deptViewName, count: sourceViewCounts.DEPT },
    { type: 'PATIENT', label: '患者信息', viewName: source.patientViewName, count: sourceViewCounts.PATIENT },
    { type: 'ORDER_COMBO', label: '组合项目单', viewName: source.orderComboViewName, count: sourceViewCounts.ORDER_COMBO }
  ]
})

const applyDataSourceForm = data => {
  Object.assign(dataSourceForm, emptyDataSource(), data || {})
  if (data?.id) dataSourceForm.password = ''
}

const padNumber = value => String(value).padStart(2, '0')

const parseTaskSchedule = cron => {
  const expression = String(cron || '').trim()
  let match = expression.match(/^0 0\/(\d+) \* \* \* \?$/)
  if (match) return { scheduleType: 'MINUTE', intervalValue: Number(match[1]) }
  match = expression.match(/^0 0 0\/(\d+) \* \* \?$/)
  if (match) return { scheduleType: 'HOUR', intervalValue: Number(match[1]) }
  match = expression.match(/^0 (\d{1,2}) (\d{1,2}) \* \* \?$/)
  if (match) return { scheduleType: 'DAY', executeTime: `${padNumber(match[2])}:${padNumber(match[1])}:00` }
  match = expression.match(/^0 (\d{1,2}) (\d{1,2}) \? \* ([A-Z]{3})$/)
  if (match) return { scheduleType: 'WEEK', executeTime: `${padNumber(match[2])}:${padNumber(match[1])}:00`, weekDay: match[3] }
  match = expression.match(/^0 (\d{1,2}) (\d{1,2}) (\d{1,2}) \* \?$/)
  if (match) return { scheduleType: 'MONTH', executeTime: `${padNumber(match[2])}:${padNumber(match[1])}:00`, monthDay: Number(match[3]) }
  return { scheduleType: 'CUSTOM' }
}

const taskScheduleLabel = cron => {
  const schedule = parseTaskSchedule(cron)
  const time = String(schedule.executeTime || '08:00:00').slice(0, 5)
  switch (schedule.scheduleType) {
    case 'MINUTE': return `每 ${schedule.intervalValue} 分钟`
    case 'HOUR': return `每 ${schedule.intervalValue} 小时`
    case 'DAY': return `每天 ${time}`
    case 'WEEK': return `每周${weekDayOptions.find(item => item.value === schedule.weekDay)?.label?.replace('周', '') || ''} ${time}`
    case 'MONTH': return `每月 ${schedule.monthDay} 日 ${time}`
    default: return cron || '-'
  }
}

const updateTaskCron = () => {
  if (taskForm.scheduleType === 'CUSTOM') return
  const intervalValue = Math.max(1, Number(taskForm.intervalValue) || 1)
  const [hour = 8, minute = 0] = String(taskForm.executeTime || '08:00:00').split(':').map(Number)
  const safeHour = Math.min(23, Math.max(0, hour))
  const safeMinute = Math.min(59, Math.max(0, minute))
  const safeMonthDay = Math.min(31, Math.max(1, Number(taskForm.monthDay) || 1))
  switch (taskForm.scheduleType) {
    case 'MINUTE':
      taskForm.cronExpression = `0 0/${intervalValue} * * * ?`
      break
    case 'HOUR':
      taskForm.cronExpression = `0 0 0/${Math.min(24, intervalValue)} * * ?`
      break
    case 'DAY':
      taskForm.cronExpression = `0 ${safeMinute} ${safeHour} * * ?`
      break
    case 'WEEK':
      taskForm.cronExpression = `0 ${safeMinute} ${safeHour} ? * ${taskForm.weekDay || 'MON'}`
      break
    case 'MONTH':
      taskForm.cronExpression = `0 ${safeMinute} ${safeHour} ${safeMonthDay} * ?`
      break
  }
}

const applyTaskForm = data => {
  Object.assign(taskForm, emptyTask(), data || {})
  Object.assign(taskForm, parseTaskSchedule(taskForm.cronExpression))
}

const loadDataSources = async () => {
  const previousId = selectedDataSource.value?.id
  const { data } = await fetchInterfaceDataSources({
    keyword: dataSourceQuery.keyword || undefined,
    page: dataSourceQuery.page,
    pageSize: dataSourceQuery.pageSize
  })
  const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
  dataSourceTotal.value = Number(data?.total || rows.length)
  const maxPage = Math.max(1, Math.ceil(dataSourceTotal.value / dataSourceQuery.pageSize))
  if (!rows.length && dataSourceQuery.page > maxPage) {
    dataSourceQuery.page = maxPage
    return loadDataSources()
  }
  dataSources.value = rows
  selectedDataSource.value = dataSources.value.find(item => item.id === previousId) || dataSources.value[0] || null
  await loadSourceViewCounts()
}

const loadDataSourceOptions = async () => {
  const { data } = await fetchInterfaceDataSources({ page: 1, pageSize: 500 })
  const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
  dataSourceOptions.value = rows
}

const selectDataSource = async row => {
  selectedDataSource.value = row || null
  await loadSourceViewCounts()
}

const loadSourceViewCounts = async () => {
  const source = selectedDataSource.value
  const types = ['COMBO', 'ITEM', 'USER', 'DEPT', 'PATIENT', 'ORDER_COMBO']
  if (!source) {
    types.forEach(type => { sourceViewCounts[type] = 0 })
    return
  }
  const results = await Promise.allSettled(types.map(type => fetchInterfaceMirrorData(type, {
    sourceId: source.id,
    page: 1,
    pageSize: 1
  })))
  results.forEach((result, index) => {
    const type = types[index]
    sourceViewCounts[type] = result.status === 'fulfilled' ? Number(result.value.data?.total || 0) : 0
  })
}

const loadMirrorData = async () => {
  const meta = currentMirrorMeta.value
  if (!meta) return
  const { data } = await fetchInterfaceMirrorData(meta.type, {
    sourceId: mirrorQuery.sourceId || undefined,
    keyword: mirrorQuery.keyword || undefined,
    startTime: mirrorQuery.timeRange?.[0] || undefined,
    endTime: mirrorQuery.timeRange?.[1] || undefined,
    page: mirrorQuery.page,
    pageSize: mirrorQuery.pageSize
  })
  mirrorRows.value = Array.isArray(data?.list) ? data.list : []
  mirrorTotal.value = Number(data?.total || 0)
}

const sourceName = id => {
  const source = dataSourceOptions.value.find(item => item.id === id)
    || dataSources.value.find(item => item.id === id)
  return source?.sourceName || '-'
}

const chargeStatusLabel = value => {
  const status = String(value ?? '').trim().toUpperCase()
  if (['1', 'TRUE', 'YES', 'Y', 'ON', 'PAID', 'CHARGED', '已收费', '已支付', '已结算'].includes(status)
      || status.includes('已收费') || status.includes('已支付')) return '已收费'
  if (['2', 'REFUND', 'REFUNDED', '已退费', '已退款'].includes(status)
      || status.includes('退费') || status.includes('退款')) return '已退费'
  return '未收费'
}

const candidateSelectable = row => {
  if (syncDialogType.value !== 'ORDER_COMBO') return true
  if (typeof row?.orderChargePaid === 'boolean') return row.orderChargePaid
  return chargeStatusLabel(row?.chargeStatus) === '已收费'
}

const formatColumnValue = (column, row) => {
  const value = row?.[column.prop]
  if (value === null || value === undefined || value === '') return '-'
  if (column.prop === 'amount') return Number(value || 0).toFixed(2)
  if (column.prop === 'chargeStatus') return chargeStatusLabel(value)
  if (column.prop === 'enabled') return Number(value) === 1 ? '启用' : '停用'
  if (['doctorFlag', 'operatorFlag', 'centerFlag'].includes(column.prop)) {
    return Number(value) === 1 ? '是' : '否'
  }
  return value
}

const candidateKey = row => {
  switch (syncDialogType.value) {
    case 'COMBO': return row.hisComboCode
    case 'ITEM': return row.hisItemCode
    case 'USER': return row.hisUserCode
    case 'DEPT': return row.hisDeptCode
    case 'PATIENT': return row.hisPatientId
    case 'ORDER_COMBO': return row.candidateKey || row.dataKey || row.orderKey
    default: return ''
  }
}

const loadCandidates = async () => {
  if (!syncQuery.sourceId) {
    candidateRows.value = []
    candidateTotal.value = 0
    return
  }
  const { data } = await fetchInterfaceCandidates(syncDialogType.value, {
    sourceId: syncQuery.sourceId,
    keyword: syncQuery.keyword || undefined,
    startTime: syncQuery.timeRange?.[0] || undefined,
    endTime: syncQuery.timeRange?.[1] || undefined,
    page: syncQuery.page,
    pageSize: syncQuery.pageSize
  })
  if (data.success === false) {
    candidateRows.value = []
    candidateTotal.value = 0
    ElMessage.error(data.message || '查询HIS数据失败')
    return
  }
  candidateRows.value = (Array.isArray(data.list) ? data.list : []).map(row => ({
    ...row,
    candidateKey: candidateKey(row)
  }))
  candidateTotal.value = Number(data.total || 0)
  selectedCandidates.value = []
}

const openSyncDialog = () => {
  const meta = currentMirrorMeta.value
  if (!meta) return
  if (!dataSourceOptions.value.length) {
    ElMessage.warning('请先配置接口数据源')
    return
  }
  syncMeta.value = meta
  syncDialogType.value = meta.type
  syncQuery.sourceId = mirrorQuery.sourceId || selectedDataSource.value?.id || dataSourceOptions.value[0]?.id || null
  syncQuery.keyword = ''
  syncQuery.timeRange = todayRange()
  syncQuery.page = 1
  syncQuery.pageSize = 20
  selectedCandidates.value = []
  syncDialogVisible.value = true
  loadCandidates()
}

const queryCandidates = () => {
  syncQuery.page = 1
  loadCandidates()
}

const resetSyncQuery = () => {
  syncQuery.keyword = ''
  syncQuery.timeRange = todayRange()
  syncQuery.page = 1
  loadCandidates()
}

const handleCandidateSizeChange = () => {
  syncQuery.page = 1
  loadCandidates()
}

const handleCandidateSelection = rows => {
  selectedCandidates.value = Array.isArray(rows) ? rows : []
}

const syncCandidates = async () => {
  const keys = selectedCandidates.value.map(candidateKey).filter(Boolean)
  if (!keys.length) return ElMessage.warning('请选择需要同步的数据')
  syncingCandidates.value = true
  try {
    const { data } = await syncInterfaceMirrorData(syncDialogType.value, {
      sourceId: syncQuery.sourceId,
      keys
    })
    if (data.success) {
      ElMessage.success(data.message || '同步完成')
      await loadMirrorData()
      await loadSourceViewCounts()
      await loadCandidates()
    } else {
      ElMessage.error(data.message || '同步失败')
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '同步失败')
  } finally {
    syncingCandidates.value = false
  }
}

const openMirrorEdit = row => {
  mirrorDialogType.value = currentMirrorMeta.value?.type || ''
  Object.assign(mirrorForm, emptyMirrorForm(), row || {}, {
    sourceId: row?.sourceId || mirrorQuery.sourceId || dataSourceOptions.value[0]?.id || null
  })
  mirrorDialogVisible.value = true
}

const saveMirrorForm = async () => {
  if (!mirrorForm.sourceId) return ElMessage.warning('请选择接口数据源')
  savingMirror.value = true
  try {
    const { data } = await saveInterfaceMirrorData(mirrorDialogType.value, { ...mirrorForm })
    if (data.success) {
      ElMessage.success(data.message || '保存成功')
      mirrorDialogVisible.value = false
      await loadMirrorData()
      await loadSourceViewCounts()
    } else {
      ElMessage.error(data.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '保存失败')
  } finally {
    savingMirror.value = false
  }
}

const removeMirrorData = async row => {
  try {
    await ElMessageBox.confirm('确定删除这条 LIS 镜像数据吗？', '提示', { type: 'warning' })
    const { data } = await deleteInterfaceMirrorData(currentMirrorMeta.value?.type, row.id)
    if (data.success) {
      ElMessage.success('删除成功')
      await loadMirrorData()
      await loadSourceViewCounts()
    } else {
      ElMessage.error(data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除失败')
  }
}

const loadTasks = async () => {
  const { data } = await fetchInterfaceTasks({ page: taskQuery.page, pageSize: taskQuery.pageSize })
  const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
  taskTotal.value = Number(data?.total || rows.length)
  if (!rows.length && taskQuery.page > 1 && taskTotal.value > 0) {
    taskQuery.page = Math.max(1, Math.ceil(taskTotal.value / taskQuery.pageSize))
    return loadTasks()
  }
  tasks.value = rows
}

const loadSyncConfigs = async () => {
  const { data } = await fetchInterfaceSyncConfigs({
    sourceId: syncConfigQuery.sourceId || undefined,
    syncType: syncConfigQuery.syncType || undefined,
    page: syncConfigQuery.page,
    pageSize: syncConfigQuery.pageSize
  })
  const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
  syncConfigTotal.value = Number(data?.total || rows.length)
  if (!rows.length && syncConfigQuery.page > 1 && syncConfigTotal.value > 0) {
    syncConfigQuery.page = Math.max(1, Math.ceil(syncConfigTotal.value / syncConfigQuery.pageSize))
    return loadSyncConfigs()
  }
  syncConfigs.value = rows
}

const resetSyncConfigQuery = async () => {
  syncConfigQuery.sourceId = null
  syncConfigQuery.syncType = ''
  syncConfigQuery.page = 1
  await loadSyncConfigs()
}

const openSyncConfigDialog = row => {
  Object.assign(syncConfigForm, emptySyncConfig(), row || {})
  if (!syncConfigForm.sourceId) {
    syncConfigForm.sourceId = selectedDataSource.value?.id || dataSourceOptions.value[0]?.id || null
  }
  syncConfigDialogVisible.value = true
}

const saveSyncConfigForm = async () => {
  if (!syncConfigForm.sourceId) return ElMessage.warning('请选择数据源')
  if (!syncConfigForm.syncType) return ElMessage.warning('请选择同步类型')
  const intervals = String(syncConfigForm.retryIntervals || '')
    .split(',')
    .map(value => Number(String(value).trim()))
    .filter(value => Number.isFinite(value) && value > 0)
  if (!intervals.length) return ElMessage.warning('重试间隔至少配置一个正整数秒数')
  savingSyncConfig.value = true
  try {
    const { data } = await saveInterfaceSyncConfig({
      ...syncConfigForm,
      retryIntervals: intervals.join(',')
    })
    if (data.success) {
      ElMessage.success(data.message || '配置保存成功')
      syncConfigDialogVisible.value = false
      await loadSyncConfigs()
    } else {
      ElMessage.error(data.message || '配置保存失败')
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '配置保存失败')
  } finally {
    savingSyncConfig.value = false
  }
}

const loadOrderRetries = async () => {
  const { data } = await fetchInterfaceOrderRetries({
    sourceId: orderRetryQuery.sourceId || undefined,
    status: orderRetryQuery.status || undefined,
    syncType: 'ORDER_COMBO',
    startTime: orderRetryQuery.timeRange?.[0] || undefined,
    endTime: orderRetryQuery.timeRange?.[1] || undefined,
    page: orderRetryQuery.page,
    pageSize: orderRetryQuery.pageSize
  })
  const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
  orderRetryTotal.value = Number(data?.total || rows.length)
  if (!rows.length && orderRetryQuery.page > 1 && orderRetryTotal.value > 0) {
    orderRetryQuery.page = Math.max(1, Math.ceil(orderRetryTotal.value / orderRetryQuery.pageSize))
    return loadOrderRetries()
  }
  orderRetries.value = rows
}

const resetOrderRetryQuery = async () => {
  orderRetryQuery.sourceId = null
  orderRetryQuery.status = 'PENDING'
  orderRetryQuery.timeRange = todayRange()
  orderRetryQuery.page = 1
  await loadOrderRetries()
}

const retryOrder = async row => {
  retryingOrderId.value = row.id
  try {
    const { data } = await retryInterfaceOrder(row.id)
    if (data.success) ElMessage.success(data.message || '重试完成')
    else ElMessage.error(data.message || '重试失败')
    await loadOrderRetries()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '重试失败')
  } finally {
    retryingOrderId.value = null
  }
}

const ignoreOrder = async row => {
  try {
    await ElMessageBox.confirm(`确定忽略申请单“${row.hisOrderNo}”的失败记录吗？`, '提示', { type: 'warning' })
    const { data } = await ignoreInterfaceOrder(row.id)
    if (data.success) {
      ElMessage.success(data.message || '已忽略')
      await loadOrderRetries()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || '操作失败')
  }
}

const loadTaskLogs = async () => {
  const { data } = await fetchInterfaceTaskLogs(buildLogParams(taskLogQuery))
  const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
  taskLogTotal.value = Number(data?.total || rows.length)
  if (!rows.length && taskLogQuery.page > 1 && taskLogTotal.value > 0) {
    taskLogQuery.page = Math.max(1, Math.ceil(taskLogTotal.value / taskLogQuery.pageSize))
    return loadTaskLogs()
  }
  taskLogs.value = rows
}

const loadSyncLogs = async () => {
  const { data } = await fetchInterfaceSyncLogs({ ...buildLogParams(syncLogQuery), keyword: syncLogQuery.keyword || undefined })
  const rows = Array.isArray(data?.list) ? data.list : Array.isArray(data) ? data : []
  syncLogTotal.value = Number(data?.total || rows.length)
  if (!rows.length && syncLogQuery.page > 1 && syncLogTotal.value > 0) {
    syncLogQuery.page = Math.max(1, Math.ceil(syncLogTotal.value / syncLogQuery.pageSize))
    return loadSyncLogs()
  }
  syncLogs.value = rows
}

const buildLogParams = query => ({
  startTime: query.timeRange?.[0] || undefined,
  endTime: query.timeRange?.[1] || undefined,
  status: query.status || undefined,
  syncType: query.syncType || undefined,
  page: query.page,
  pageSize: query.pageSize
})

const loadActiveTab = async () => {
  pageLoading.value = true
  try {
    if (activeTab.value === 'datasources') await loadDataSources()
    else if (currentMirrorMeta.value) await loadMirrorData()
    else if (activeTab.value === 'tasks') await loadTasks()
    else if (activeTab.value === 'syncConfigs') await loadSyncConfigs()
    else if (activeTab.value === 'orderRetries') await loadOrderRetries()
    else if (activeTab.value === 'taskLogs') await loadTaskLogs()
    else if (activeTab.value === 'syncLogs') await loadSyncLogs()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载失败')
  } finally {
    pageLoading.value = false
  }
}

const handleTabChange = async () => {
  if (currentMirrorMeta.value) {
    mirrorQuery.sourceId = null
    mirrorQuery.keyword = ''
    mirrorQuery.timeRange = todayRange()
    mirrorQuery.page = 1
  }
  await loadActiveTab()
}

const refreshCurrent = async () => {
  if (!dataSourceOptions.value.length && activeTab.value !== 'datasources') {
    await Promise.all([loadDataSources(), loadDataSourceOptions()])
  }
  await loadActiveTab()
}

const queryDataSources = () => {
  dataSourceQuery.page = 1
  loadDataSources()
}

const resetDataSourceQuery = () => {
  dataSourceQuery.keyword = ''
  dataSourceQuery.page = 1
  loadDataSources()
}

const handleDataSourceSizeChange = () => {
  dataSourceQuery.page = 1
  loadDataSources()
}

const handleTaskSizeChange = () => {
  taskQuery.page = 1
  loadTasks()
}

const querySyncConfigs = () => {
  syncConfigQuery.page = 1
  loadSyncConfigs()
}

const handleSyncConfigSizeChange = () => {
  syncConfigQuery.page = 1
  loadSyncConfigs()
}

const queryOrderRetries = () => {
  orderRetryQuery.page = 1
  loadOrderRetries()
}

const handleOrderRetrySizeChange = () => {
  orderRetryQuery.page = 1
  loadOrderRetries()
}

const queryTaskLogs = () => {
  taskLogQuery.page = 1
  loadTaskLogs()
}

const handleTaskLogSizeChange = () => {
  taskLogQuery.page = 1
  loadTaskLogs()
}

const querySyncLogs = () => {
  syncLogQuery.page = 1
  loadSyncLogs()
}

const handleSyncLogSizeChange = () => {
  syncLogQuery.page = 1
  loadSyncLogs()
}

const queryMirror = () => {
  mirrorQuery.page = 1
  loadMirrorData()
}

const resetMirrorQuery = () => {
  mirrorQuery.sourceId = null
  mirrorQuery.keyword = ''
  mirrorQuery.timeRange = todayRange()
  mirrorQuery.page = 1
  loadMirrorData()
}

const handleMirrorSizeChange = () => {
  mirrorQuery.page = 1
  loadMirrorData()
}

const resetTaskLogQuery = () => {
  taskLogQuery.timeRange = todayRange()
  taskLogQuery.status = ''
  taskLogQuery.syncType = ''
  taskLogQuery.page = 1
  loadTaskLogs()
}

const resetSyncLogQuery = () => {
  syncLogQuery.timeRange = todayRange()
  syncLogQuery.status = ''
  syncLogQuery.syncType = ''
  syncLogQuery.keyword = ''
  syncLogQuery.page = 1
  loadSyncLogs()
}

const openDataSourceDialog = data => {
  applyDataSourceForm(data)
  dataSourceDialogVisible.value = true
}

const validateDataSourceForm = () => {
  if (!dataSourceForm.sourceName) return '接口来源名称不能为空'
  if (!dataSourceForm.host) return '数据库地址不能为空'
  if (!dataSourceForm.databaseName) return '数据库名称不能为空'
  if (!dataSourceForm.username) return '接口用户不能为空'
  if (dataSourceForm.orderStatusCallbackEnabled === 1 && !dataSourceForm.organizeId) return '启用状态回写时，机构ID不能为空'
  return ''
}

const saveDataSourceForm = async () => {
  const message = validateDataSourceForm()
  if (message) {
    ElMessage.warning(message)
    return
  }
  savingDataSource.value = true
  try {
    const { data } = await saveInterfaceDataSource({ ...dataSourceForm })
    if (data.success) {
      ElMessage.success('保存成功')
      dataSourceDialogVisible.value = false
      await Promise.all([loadDataSources(), loadDataSourceOptions()])
      const saved = dataSourceOptions.value.find(item => item.id === data.id)
        || dataSources.value.find(item => item.id === data.id)
      if (saved) await selectDataSource(saved)
    } else {
      ElMessage.error(data.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '保存失败')
  } finally {
    savingDataSource.value = false
  }
}

const testDataSourceForm = async () => {
  const message = validateDataSourceForm()
  if (message) {
    ElMessage.warning(message)
    return
  }
  testingDataSource.value = true
  try {
    const { data } = await testInterfaceDataSourceConfig({ ...dataSourceForm })
    if (data.success) ElMessage.success(data.message || '连接成功')
    else ElMessage.error(data.message || '连接失败')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '连接失败')
  } finally {
    testingDataSource.value = false
  }
}

const testDataSource = async row => {
  try {
    const { data } = await testInterfaceDataSource(row.id)
    if (data.success) ElMessage.success(data.message || '连接成功')
    else ElMessage.error(data.message || '连接失败')
    await Promise.all([loadDataSources(), loadDataSourceOptions()])
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '连接失败')
  }
}

const removeDataSource = async row => {
  try {
    await ElMessageBox.confirm(`确定删除数据源“${row.sourceName}”及其关联任务吗？`, '提示', { type: 'warning' })
    const { data } = await deleteInterfaceDataSource(row.id)
    if (data.success) {
      ElMessage.success('删除成功')
      await Promise.all([loadDataSources(), loadDataSourceOptions()])
    } else {
      ElMessage.error(data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除失败')
  }
}

const openTaskDialog = data => {
  applyTaskForm(data)
  if (!taskForm.sourceId) {
    taskForm.sourceId = selectedDataSource.value?.id || dataSourceOptions.value[0]?.id || null
  }
  taskDialogVisible.value = true
}

const saveTaskForm = async () => {
  if (!taskForm.taskName) return ElMessage.warning('任务名称不能为空')
  if (!taskForm.sourceId) return ElMessage.warning('请选择数据源')
  if (taskForm.scheduleType !== 'CUSTOM') updateTaskCron()
  if (!taskForm.cronExpression) return ElMessage.warning('Cron表达式不能为空')
  if (taskForm.startTime && taskForm.endTime && taskForm.endTime <= taskForm.startTime) {
    return ElMessage.warning('结束时间必须晚于开始时间')
  }
  savingTask.value = true
  try {
    const { data } = await saveInterfaceTask({ ...taskForm })
    if (data.success) {
      ElMessage.success('保存成功')
      taskDialogVisible.value = false
      await loadTasks()
    } else {
      ElMessage.error(data.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '保存失败')
  } finally {
    savingTask.value = false
  }
}

const toggleTask = async (row, enabled) => {
  togglingTaskId.value = row.id
  try {
    const { data } = await toggleInterfaceTask(row.id, enabled)
    if (data.success) {
      ElMessage.success(data.message || '操作成功')
      await loadTasks()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '操作失败')
  } finally {
    togglingTaskId.value = null
  }
}

const runTask = async row => {
  runningTaskId.value = row.id
  try {
    const { data } = await runInterfaceTask(row.id)
    if (data.success) ElMessage.success(data.message || '同步完成')
    else ElMessage.error(data.message || '同步失败')
    await loadTasks()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '同步失败')
  } finally {
    runningTaskId.value = null
  }
}

const removeTask = async row => {
  try {
    await ElMessageBox.confirm(`确定删除任务“${row.taskName}”吗？`, '提示', { type: 'warning' })
    const { data } = await deleteInterfaceTask(row.id)
    if (data.success) {
      ElMessage.success('删除成功')
      await loadTasks()
    } else {
      ElMessage.error(data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除失败')
  }
}

const formatAddress = row => `${row.host || '-'}${row.port ? `:${row.port}` : ''}`
const syncTypeLabel = value => logSyncTypes.find(item => item.value === value)?.label || value || '-'
const taskStatusType = status => status === 'SUCCESS' ? 'success' : status === 'PARTIAL' ? 'warning' : 'danger'
const retryStatusLabel = status => ({
  PENDING: '等待重试',
  EXHAUSTED: '已耗尽',
  RESOLVED: '已解决',
  IGNORED: '已忽略'
}[status] || status || '-')
const retryStatusType = status => status === 'PENDING' ? 'warning' : status === 'RESOLVED' ? 'success' : status === 'EXHAUSTED' ? 'danger' : 'info'

const loadPagePermissions = async () => {
  try {
    currentUser.value = JSON.parse(localStorage.getItem('user') || '{}')
    if (!currentUser.value.czydm) {
      pagePermissions.value = []
      return
    }
    const { data } = await axios.get('/api/system/permission/my-menus', {
      params: { czydm: currentUser.value.czydm }
    })
    pagePermissions.value = Array.isArray(data) ? data : []
  } catch (error) {
    pagePermissions.value = null
  }
}

const hasPagePermission = code => {
  if (!code) return true
  if (!Array.isArray(pagePermissions.value)) return false
  return pagePermissions.value.includes(code)
}
onMounted(async () => {
  pageLoading.value = true
  try {
    await Promise.all([loadPagePermissions(), loadDataSources(), loadDataSourceOptions()])
  } catch (error) {
    ElMessage.error('接口数据源加载失败')
  } finally {
    pageLoading.value = false
  }
})
</script>

<style scoped>
.interface-page {
  height: 100%;
  min-height: 620px;
  padding: 14px 16px;
  background: #f5f7fa;
  color: #303133;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 54px;
  padding: 0 16px;
  margin-bottom: 10px;
  background: #fff;
  border: 1px solid #e4e7ed;
}

.page-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.page-subtitle {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}

.page-tabs {
  height: calc(100% - 64px);
  padding: 0 14px 12px;
  background: #fff;
  border: 1px solid #e4e7ed;
  overflow: hidden;
}

.source-workspace {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(400px, 1fr);
  gap: 12px;
  height: 100%;
  min-height: 0;
  padding-top: 12px;
  box-sizing: border-box;
}

.source-list-panel,
.source-detail-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  background: #fff;
  border: 1px solid #dcdfe6;
}

.source-panel-header,
.source-detail-header {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 52px;
  padding: 9px 12px;
  background: #fafafa;
  border-bottom: 1px solid #e4e7ed;
  box-sizing: border-box;
}

.source-panel-header > div:first-child,
.source-detail-header > div:first-child,
.view-list-header > div {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}

.source-panel-header strong,
.source-detail-header strong,
.view-list-header strong {
  color: #303133;
  font-size: 14px;
  font-weight: 600;
}

.source-panel-header > div:first-child > span,
.source-detail-header > div:first-child > span,
.view-list-header > div > span {
  overflow: hidden;
  color: #909399;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-panel-actions,
.source-detail-actions {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

.source-table {
  flex: 1;
  min-height: 0;
}

.source-descriptions {
  flex: none;
  margin: 12px;
}

.source-descriptions :deep(.el-descriptions__label) {
  width: 128px;
  color: #606266;
  font-weight: 500;
}

.source-descriptions :deep(.el-descriptions__content) {
  color: #303133;
  word-break: break-all;
}

.view-list-header {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 0 12px 8px;
  padding-left: 8px;
  border-left: 3px solid #409eff;
}

.source-detail-panel :deep(.el-table) {
  flex: 1;
  min-height: 170px;
  margin: 0 12px 12px;
}

.source-empty {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 13px;
}

@media (max-width: 1180px) {
  .source-workspace {
    grid-template-columns: 1fr;
    grid-template-rows: minmax(320px, 1fr) minmax(440px, auto);
    height: auto;
    min-height: 820px;
    overflow-y: auto;
  }
}

.section-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 54px;
  padding: 8px 0;
}

.filter-toolbar {
  gap: 16px;
}

.filter-fields {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.inline-switch-row {
  display: flex;
  align-items: center;
  gap: 18px;
  min-height: 32px;
}

.toolbar-actions,
.sync-dialog-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.sync-dialog-toolbar {
  margin-bottom: 12px;
}

.sync-dialog-toolbar .toolbar-tip {
  margin-left: auto;
}

.toolbar-tip {
  color: #606266;
  font-size: 13px;
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  padding-top: 12px;
}

.source-pagination {
  padding-top: 8px;
}

.table-action-buttons {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  justify-content: center;
  gap: 8px;
  white-space: nowrap;
}

.table-action-buttons :deep(.el-button) {
  margin-left: 0;
  padding: 0;
  white-space: nowrap;
}

.form-section-title {
  margin: 4px 0 12px;
  padding-left: 8px;
  border-left: 3px solid #409eff;
  font-size: 14px;
  font-weight: 600;
}

:deep(.el-tabs__header) {
  margin-bottom: 0;
}

:deep(.el-tabs__content) {
  height: calc(100% - 41px);
  overflow: visible;
}

:deep(.el-tab-pane) {
  height: 100%;
}

:deep(.el-table .cell) {
  line-height: 20px;
}
</style>
