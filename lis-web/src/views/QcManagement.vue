<template>
  <div class="qc-management">
    <div class="qc-tabs">
      <button 
        class="qc-tab" 
        :class="{ active: activeTab === 'setup' }" 
        @click="switchTab('setup')"
      >
        质控设置
      </button>
      <button 
        class="qc-tab" 
        :class="{ active: activeTab === 'entry' }" 
        @click="switchTab('entry')"
      >
        质控录入
      </button>
<!--      <button
        class="qc-tab" 
        :class="{ active: activeTab === 'analysis' }" 
        @click="switchTab('analysis')"
      >
        质控分析
      </button>-->
      <button
        class="qc-tab"
        :class="{ active: activeTab === 'chart' }"
        @click="switchTab('chart')"
      >
        质控图
      </button>
      <button 
        class="qc-tab"
        :class="{ active: activeTab === 'evaluation' }" 
        @click="switchTab('evaluation')"
      >
        质控评价
      </button>
      <button
        class="qc-tab"
        :class="{ active: activeTab === 'lot' }"
        @click="switchTab('lot')"
      >
        换批管理
      </button>
    </div>

    <!-- 质控设置 -->
    <div v-show="activeTab === 'setup'" class="tab-content">
      <div class="qc-setup-main">
        <!-- 左侧：质控品列表 -->
        <section class="sm-panel sm-left">
          <header class="sm-panel-header">
            <span>质控品</span>
            <el-button type="primary" size="small" @click="showProductDialog()">新增</el-button>
          </header>
          <div class="sm-panel-body">
            <div class="search-bar">
              <input 
                type="text" 
                v-model="productKeyword" 
                placeholder="搜索质控品..." 
                @keyup.enter="loadProducts"
              />
              <el-button size="small" @click="loadProducts">搜索</el-button>
            </div>
            <div class="list-container">
              <div 
                v-for="item in productList" 
                :key="item.zkpid"
                class="list-item"
                :class="{ selected: selectedProduct?.zkpid === item.zkpid }"
                @click="selectProduct(item)"
              >
                <div class="item-main">
                  <span class="item-title">{{ item.zwmc }}</span>
                  <span class="item-sub">{{ item.ph }}</span>
                </div>
                <div class="item-tags">
                  <span v-if="item.sybz" class="tag-active">使用中</span>
                  <span v-else class="tag-inactive">停用</span>
                </div>
              </div>
              <div v-if="productList.length === 0" class="empty-tip">
                暂无质控品，请新增
              </div>
            </div>
          </div>
        </section>

        <!-- 中间：已选质控品 + 质控项目管理 -->
        <section class="sm-panel sm-center">
          <div class="center-tabs">
            <button 
              class="center-tab" 
              :class="{ active: setupSubTab === 'projects' }"
              @click="switchSetupSubTab('projects')"
            >
              质控项目
            </button>
            <button 
              class="center-tab" 
              :class="{ active: setupSubTab === 'rules' }"
              @click="switchSetupSubTab('rules')"
            >
              规则设置
            </button>
            <button
              class="center-tab"
              :class="{ active: setupSubTab === 'bottles' }"
              @click="switchSetupSubTab('bottles')"
            >
              质控瓶信息
            </button>
          </div>
          
          <div class="sm-panel-body">
            <!-- 质控项目管理 -->
            <div v-show="setupSubTab === 'projects'" v-if="selectedProduct" class="project-section">
              <div class="section-header">
                <span>已选：{{ selectedProduct.zwmc }} ({{ selectedProduct.ph }})</span>
                <div>
                  <el-button type="primary" size="small" @click="showAddProjectDialog()">添加项目</el-button>
                  <el-button size="small" @click="loadProductProjects">刷新</el-button>
                </div>
              </div>
              <table class="data-table project-inline-table">
                <thead>
                  <tr>
                    <th>项目编码</th>
                    <th>项目名称</th>
                    <th>单位</th>
                    <th>类型</th>
                    <th>靶值</th>
                    <th>在控低值</th>
                    <th>在控高值</th>
                    <th>标准差 / 定性值范围（低→高）</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="item in productProjectList" :key="item.zkxmid">
                    <td>{{ item.xmdm || item.xmid }}</td>
                    <td>{{ item.xmmc }}</td>
                    <td>{{ item.xmdw }}</td>
                    <td>
                      <el-select v-model="item.dx_lx" size="small" class="project-inline-control" @change="handleInlineProjectTypeChange(item)">
                        <el-option :value="0" label="定量" />
                        <el-option :value="1" label="定性" />
                      </el-select>
                    </td>
                    <td>
                      <el-select
                        v-if="item.dx_lx === 1"
                        v-model="item.bz"
                        size="small"
                        filterable
                        class="project-inline-control"
                        @change="saveProjectRow(item)"
                      >
                        <el-option v-for="value in qualitativeScaleOptionsFor(item)" :key="`target-${item.zkxmid}-${value}`" :label="value" :value="value" />
                      </el-select>
                      <el-input
                        v-else
                        v-model="item.bz"
                        size="small"
                        class="project-inline-control"
                        placeholder="靶值"
                        @blur="saveProjectRow(item)"
                        @keyup.enter="saveProjectRow(item)"
                      />
                    </td>
                    <td>
                      <el-select
                        v-if="item.dx_lx === 1"
                        v-model="item.zkdz"
                        size="small"
                        filterable
                        class="project-inline-control"
                        @change="saveProjectRow(item)"
                      >
                        <el-option v-for="value in qualitativeScaleOptionsFor(item)" :key="`low-${item.zkxmid}-${value}`" :label="value" :value="value" />
                      </el-select>
                      <el-input
                        v-else
                        v-model="item.zkdz"
                        size="small"
                        class="project-inline-control"
                        placeholder="低值"
                        @blur="saveProjectRow(item)"
                        @keyup.enter="saveProjectRow(item)"
                      />
                    </td>
                    <td>
                      <el-select
                        v-if="item.dx_lx === 1"
                        v-model="item.zkgz"
                        size="small"
                        filterable
                        class="project-inline-control"
                        @change="saveProjectRow(item)"
                      >
                        <el-option v-for="value in qualitativeScaleOptionsFor(item)" :key="`high-${item.zkxmid}-${value}`" :label="value" :value="value" />
                      </el-select>
                      <el-input
                        v-else
                        v-model="item.zkgz"
                        size="small"
                        class="project-inline-control"
                        placeholder="高值"
                        @blur="saveProjectRow(item)"
                        @keyup.enter="saveProjectRow(item)"
                      />
                    </td>
                    <td>
                      <el-input
                        v-if="item.dx_lx === 0"
                        v-model="item.bzc"
                        size="small"
                        class="project-inline-control"
                        placeholder="标准差"
                        @blur="saveProjectRow(item)"
                        @keyup.enter="saveProjectRow(item)"
                      />
                      <div v-else class="qualitative-inline-editor">
                        <el-select
                          v-model="item.qualitativeValues"
                          multiple
                          filterable
                          allow-create
                          default-first-option
                          size="small"
                          class="project-inline-control"
                          placeholder="选择或输入定性值"
                          @change="handleInlineQualitativeChange(item)"
                        >
                          <el-option v-for="value in qualitativeScaleOptionsFor(item)" :key="`scale-${item.zkxmid}-${value}`" :label="value" :value="value" />
                        </el-select>
                        <div v-if="item.qualitativeValues?.length" class="qualitative-order-list">
                          <div v-for="(value, index) in item.qualitativeValues" :key="`order-${item.zkxmid}-${value}`" class="qualitative-order-item">
                            <span class="qualitative-order-index">{{ index + 1 }}</span>
                            <span class="qualitative-order-value">{{ value }}</span>
                            <button type="button" class="qualitative-order-btn" :disabled="index === 0" title="上移" @click="moveQualitativeValue(item, index, -1)">↑</button>
                            <button type="button" class="qualitative-order-btn" :disabled="index === item.qualitativeValues.length - 1" title="下移" @click="moveQualitativeValue(item, index, 1)">↓</button>
                          </div>
                        </div>
                      </div>
                    </td>
                    <td class="project-action-cell">
                      <span class="project-save-state">{{ projectSaveState(item) }}</span>
                      <el-button type="danger" size="small" @click="handleDeleteProject(item.zkxmid)">删除</el-button>
                    </td>
                  </tr>
                  <tr v-if="productProjectList.length === 0">
                    <td colspan="9" class="empty-cell">暂无质控项目，请添加</td>
                  </tr>
                </tbody>
              </table>
            </div>
            
            <!-- 规则设置：自定义质控规则套 -->
            <div v-show="setupSubTab === 'rules'" class="rules-section qc-rules-layout">
              <div class="qc-ruleset-list">
                <div class="section-header compact">
                  <span>质控规则套</span>
                  <el-button type="primary" size="small" @click="openRuleSetDialog()">新增</el-button>
                </div>
                <div class="list-container">
                  <div v-for="set in ruleSetList" :key="set.gztid" class="list-item"
                    :class="{ selected: selectedRuleSet && selectedRuleSet.gztid === set.gztid }"
                    @click="selectRuleSet(set)">
                    <div class="item-main">
                      <span class="item-title">{{ set.gztmc }}</span>
                      <span class="item-sub">{{ set.gztbh || ('套ID ' + set.gztid) }} · {{ set.ruleCount || 0 }} 条</span>
                    </div>
                    <div class="item-tags">
                      <span v-if="set.sybz" class="tag-active">启用</span>
                      <span v-else class="tag-inactive">停用</span>
                    </div>
                  </div>
                  <div v-if="ruleSetList.length === 0" class="empty-tip">暂无规则套，请新增</div>
                </div>
              </div>
              <div class="qc-rule-detail">
                <div class="section-header compact">
                  <span>{{ selectedRuleSet ? selectedRuleSet.gztmc : '规则明细' }}</span>
                  <div v-if="selectedRuleSet">
                    <el-button type="primary" size="small" @click="openRuleDialog()">添加规则</el-button>
                    <el-button size="small" @click="openRuleSetDialog(selectedRuleSet)">修改</el-button>
                    <el-button type="danger" size="small" @click="handleDeleteRuleSet(selectedRuleSet.gztid)">删除</el-button>
                  </div>
                </div>
                <table class="data-table">
                  <thead>
                    <tr>
                      <th style="width:70px;">序号</th>
                      <th style="width:110px;">规则名称</th>
                      <th>规则描述</th>
                      <th style="width:80px;">状态</th>
                      <th style="width:130px;">操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="(rule, idx) in ruleList" :key="rule.gzid">
                      <td>{{ idx + 1 }}</td>
                      <td>{{ rule.gzmc }}</td>
                      <td>{{ rule.gzms }}</td>
                      <td><span :class="rule.sybz ? 'tag-active' : 'tag-inactive'">{{ rule.sybz ? '启用' : '停用' }}</span></td>
                      <td>
                        <el-button size="small" @click="openRuleDialog(rule)">修改</el-button>
                        <el-button type="danger" size="small" @click="handleDeleteRule(rule.gzid)">删除</el-button>
                      </td>
                    </tr>
                    <tr v-if="ruleList.length === 0">
                      <td colspan="5" class="empty-cell">{{ selectedRuleSet ? '该规则套暂无规则，请添加' : '请先选择规则套' }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <!-- 质控瓶信息：按瓶记录批次、开瓶日期、有效期和启停状态 -->
            <div v-show="setupSubTab === 'bottles'" class="bottle-section">
              <div class="section-header">
                <span>已选：{{ selectedProduct?.zwmc || '-' }} - 质控瓶及历史批次</span>
                <div>
                  <el-button type="primary" size="small" :disabled="!selectedProduct" @click="openBottleDialog()">新增批次/质控瓶</el-button>
                  <el-button size="small" :disabled="!selectedProduct" @click="loadBottles">刷新</el-button>
                </div>
              </div>
              <el-table
                v-loading="bottleLoading"
                :data="bottleList"
                border
                size="small"
                max-height="490"
                style="width:100%"
              >
                <el-table-column prop="qc_batch" label="质控批号" width="130" show-overflow-tooltip />
                <el-table-column prop="bottle_no" label="瓶号" width="90" show-overflow-tooltip>
                  <template #default="{ row }">{{ row.bottle_no || '-' }}</template>
                </el-table-column>
                <el-table-column prop="qc_level" label="水平" width="80">
                  <template #default="{ row }">{{ row.qc_level || '-' }}</template>
                </el-table-column>
                <el-table-column prop="open_date" label="开瓶日期" width="105">
                  <template #default="{ row }">{{ dateOnly(row.open_date) || '-' }}</template>
                </el-table-column>
                <el-table-column prop="expiry_date" label="到期日期" width="105">
                  <template #default="{ row }">{{ dateOnly(row.expiry_date) || '-' }}</template>
                </el-table-column>
                <el-table-column label="试剂" min-width="145" show-overflow-tooltip>
                  <template #default="{ row }">
                    {{ row.reagent_name || '-' }}<span v-if="row.reagent_batch"> / {{ row.reagent_batch }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="状态" width="86">
                  <template #default="{ row }">
                    <el-tag :type="bottleStatusTag(row.status)" size="small">{{ bottleStatusLabel(row.status) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="activate_time" label="启用时间" width="150">
                  <template #default="{ row }">{{ dateTimeInput(row.activate_time) || '-' }}</template>
                </el-table-column>
                <el-table-column prop="stop_time" label="停用时间" width="150">
                  <template #default="{ row }">{{ dateTimeInput(row.stop_time) || '-' }}</template>
                </el-table-column>
                <el-table-column label="操作" width="245" fixed="right">
                  <template #default="{ row }">
                    <el-button v-if="row.status === 'PENDING'" type="success" link size="small" @click="handleActivateBottle(row)">启用</el-button>
                    <el-button v-if="row.status === 'ACTIVE'" type="warning" link size="small" @click="handleStopBottle(row)">停用</el-button>
                    <el-button link size="small" @click="openBottleDetail(row)">详情</el-button>
                    <el-button v-if="row.status === 'PENDING'" link size="small" @click="openBottleDialog(row)">编辑</el-button>
                    <el-button v-if="row.status === 'PENDING'" type="danger" link size="small" @click="handleDeleteBottle(row)">删除</el-button>
                  </template>
                </el-table-column>
                <template #empty>
                  <span>{{ selectedProduct ? '暂无质控瓶，请新增批次或质控瓶' : '请先在左侧选择质控品' }}</span>
                </template>
              </el-table>
            </div>
            
            <div v-if="!selectedProduct" class="empty-tip">
              请先在左侧选择质控品
            </div>
          </div>
        </section>

        <!-- 右侧：操作按钮 -->
        <section class="sm-panel sm-right">
          <header class="sm-panel-header">操作</header>
          <div class="sm-panel-body">
            <div class="action-buttons">
              <el-button type="primary" @click="showProductDialog(selectedProduct)">修改</el-button>
              <el-button type="danger" @click="handleDeleteProduct(selectedProduct?.zkpid)">删除</el-button>
            </div>
            <div class="product-info" v-if="selectedProduct">
              <h4>质控品信息</h4>
              <div class="info-row">
                <label>名称:</label>
                <span>{{ selectedProduct.zwmc || '-' }}</span>
              </div>
              <div class="info-row">
                <label>质控水平:</label>
                <span>{{ selectedProduct.sp || '-' }}</span>
              </div>
              <div class="info-row">
                <label>批号:</label>
                <span>{{ selectedProduct.ph || '-' }}</span>
              </div>
              <div class="info-row">
                <label>启用日期:</label>
                <span>{{ formatDate(selectedProduct.qyrq) || '-' }}</span>
              </div>
              <div class="info-row">
                <label>失效日期:</label>
                <span>{{ formatDate(selectedProduct.sxrq) || '-' }}</span>
              </div>
              <div class="info-row">
                <label>供应商:</label>
                <span>{{ selectedProduct.gysmc || '-' }}</span>
              </div>
              <div class="info-row">
                <label>标本编号:</label>
                <span>{{ selectedProduct.zbbh || '-' }}</span>
              </div>
              <div class="info-row">
                <label>检验方法:</label>
                <span>{{ selectedProduct.jyff || '-' }}</span>
              </div>
              <div class="info-row">
                <label>仪器名称:</label>
                <span>{{ selectedProduct.sbmc || '-' }}</span>
              </div>
              <div class="info-row">
                <label>质控规则:</label>
                <span>{{ selectedProduct.gztmc || '-' }}</span>
              </div>
              <div class="info-row">
                <label>质控频率:</label>
                <span>{{ formatFrequency(selectedProduct) }}</span>
              </div>
              <div class="info-row">
                <label>下次质控:</label>
                <span>{{ formatDateTime(selectedProduct.xczksj) || '-' }}</span>
              </div>
              <div class="info-row">
                <label>质控查询:</label>
                <span>{{ formatDateTime(selectedProduct.zkcxsj) || '-' }}</span>
              </div>
              <div class="info-row">
                <label>质控试剂:</label>
                <span>{{ selectedProduct.sjmc || '-' }}</span>
              </div>
              <div class="info-row">
                <label>试剂批号:</label>
                <span>{{ selectedProduct.sjph || '-' }}</span>
              </div>
              <div class="info-row">
                <label>生产厂家:</label>
                <span>{{ selectedProduct.sccj || '-' }}</span>
              </div>
              <div class="info-row">
                <label>使用状态:</label>
                <span>{{ selectedProduct.sybz ? '使用中' : '未使用' }}</span>
              </div>
              <div class="info-row">
                <label>停用状态:</label>
                <span>{{ selectedProduct.tybz ? '已停用' : '正常' }}</span>
              </div>
              <div class="info-row">
                <label>创建时间:</label>
                <span>{{ formatDateTime(selectedProduct.syrq) || '-' }}</span>
              </div>
              <div class="info-row">
                <label>说明:</label>
                <span>{{ selectedProduct.zkpsm || '-' }}</span>
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>

    <!-- 质控录入 -->
    <div v-show="activeTab === 'entry'" class="tab-content">
      <div class="qc-entry-main">
        <!-- 顶部筛选 -->
        <div class="filter-bar lis-search-panel lis-search-row">
          <div class="filter-group lis-search-field">
            <label>质控品:</label>
            <select v-model="entryProductFilter" @change="onEntryProductChange">
              <option :value="null">全部</option>
              <option v-for="p in productList" :key="p.zkpid" :value="p.zkpid">
                {{ p.zwmc || p.zkpmc || `${p.sccj || ''}质控品${p.zkpid}` }} ({{ p.ph || '' }})
              </option>
            </select>
          </div>
          <div class="filter-group lis-search-field">
            <label>检验项目:</label>
            <select v-model="entryProjectFilter" @change="loadEntryData">
              <option :value="null">全部</option>
              <option v-for="p in entryProjectOptions" :key="p.zkxmid" :value="p.zkxmid">
                {{ p.xmmc }}
              </option>
            </select>
          </div>
          <div class="filter-group lis-search-field lis-search-date">
            <label>日期:</label>
            <input type="date" v-model="entryDate" @change="loadEntryData" />
          </div>
          <div class="lis-search-actions">
            <el-button @click="loadEntryData">刷新</el-button>
            <el-button type="primary" @click="showEntryDialog()">录入结果</el-button>
          </div>
        </div>

        <!-- 录入列表 -->
        <div class="entry-content">
          <table class="data-table">
            <thead>
              <tr>
                <th>序号</th>
                <th>质控品</th>
                <th>检验项目</th>
                <th>原始结果</th>
                <th>用户结果</th>
                <th>金标准</th>
                <th>状态</th>
                <th>失控</th>
                <th>录入时间</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(item, index) in entryList" :key="item.id">
                <td>{{ index + 1 }}</td>
                <td>{{ item.zkpmc }}</td>
                <td>{{ item.xmmc }}</td>
                <td>{{ item.yssj }}</td>
                <td class="result-cell">{{ item.yhsj }}</td>
                <td>{{ item.jssj }}</td>
                <td>
                  <span :class="item.sybz ? 'text-success' : 'text-danger'">
                    {{ item.sybz ? '有效' : '无效' }}
                  </span>
                </td>
                <td>
                  <span :class="item.skbz ? 'text-danger bold' : 'text-success'">
                    {{ item.skbz ? '失控' : '在控' }}
                  </span>
                </td>
                <td>{{ formatDate(item.syrq) }}</td>
                <td>
                  <el-button type="danger" size="small" @click="handleDeleteEntry(item.id)">删除</el-button>
                </td>
              </tr>
              <tr v-if="entryList.length === 0">
                <td colspan="10" class="empty-cell">暂无质控数据</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- 质控分析 -->
    <div v-show="activeTab === 'analysis'" class="tab-content">
      <div class="qc-analysis-main">
        <!-- 顶部筛选 -->
        <div class="filter-bar lis-search-panel lis-search-row">
          <div class="filter-group lis-search-field">
            <label>质控品:</label>
            <el-select v-model="analysisProductFilter" placeholder="全部" clearable filterable size="small" style="width:200px;" @change="onAnalysisProductChange" :teleported="false">
              <el-option v-for="p in analysisProductList" :key="p.zkpid" :label="p.label" :value="p.zkpid" />
            </el-select>
          </div>
          <div class="filter-group lis-search-field">
            <label>项目:</label>
            <el-select v-model="analysisProjectFilter" placeholder="全部" clearable filterable size="small" style="width:200px;" @change="loadAnalysisData" :teleported="false">
              <el-option v-for="p in analysisProjectOptions" :key="p.zkxmid" :label="p.xmmc || `项目${p.zkxmid}`" :value="p.zkxmid" />
            </el-select>
          </div>
          <div class="filter-group lis-search-field lis-search-date">
            <label>日期:</label>
            <input type="date" v-model="analysisBegDate" @change="loadAnalysisData" />
            <span>至</span>
            <input type="date" v-model="analysisEndDate" @change="loadAnalysisData" />
          </div>
          <div class="lis-search-actions">
            <el-button @click="loadAnalysisData">刷新</el-button>
            <el-button type="primary" @click="showAnalysisEntryDialog()">录入</el-button>
          </div>
        </div>

        <!-- 统计卡片 -->
        <div class="stats-cards">
          <div class="stat-card">
            <div class="stat-label">总次数</div>
            <div class="stat-value">{{ analysisStats.total }}</div>
          </div>
          <div class="stat-card success">
            <div class="stat-label">有效</div>
            <div class="stat-value">{{ analysisStats.valid }}</div>
          </div>
          <div class="stat-card danger">
            <div class="stat-label">失控</div>
            <div class="stat-value">{{ analysisStats.invalid }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">失控率</div>
            <div class="stat-value" :class="analysisStats.invalid > 0 ? 'text-danger' : ''">
              {{ analysisStats.invalidRate }}%
            </div>
          </div>
        </div>

          <!-- 分析内容 -->
          <div class="analysis-content">
          <div class="analysis-tabs">
            <button 
              :class="{ active: analysisSubTab === 'data' }"
              @click="analysisSubTab = 'data'"
            >
              质控数据
            </button>
            <button 
              :class="{ active: analysisSubTab === 'chart' }"
              @click="analysisSubTab = 'chart'"
            >
              L-J质控图
            </button>
            <button 
              :class="{ active: analysisSubTab === 'zscore' }"
              @click="analysisSubTab = 'zscore'; renderZScoreChart()"
            >
              Z分数图
            </button>
            <button 
              :class="{ active: analysisSubTab === 'summary' }"
              @click="analysisSubTab = 'summary'; loadSummaryData()"
            >
              汇总统计
            </button>
          </div>

          <!-- 数据表格 -->
          <div v-show="analysisSubTab === 'data'" class="analysis-data">
            <table class="data-table">
              <thead>
                <tr>
                  <th>日期</th>
                  <th>项目</th>
                  <th>靶值</th>
                  <th>检测结果</th>
                  <th v-if="isAnalysisQualitative">在控范围</th>
                  <th v-if="!isAnalysisQualitative">偏倚</th>
                  <th v-if="!isAnalysisQualitative">偏倚%</th>
                  <th>Westgard规则</th>
                  <th>状态</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in analysisData" :key="item.id" 
                    :class="item.skbz ? 'row-danger' : ''">
                  <td>{{ formatDate(item.syrq) }}</td>
                  <td>{{ item.xmmc }}</td>
                  <td>{{ item.target_bz }}</td>
                  <td class="result-cell">{{ item.yhsj }}</td>
                  <td v-if="isAnalysisQualitative">{{ item.zkdz || '-' }} ~ {{ item.zkgz || '-' }}</td>
                  <td v-if="!isAnalysisQualitative">{{ calcBias(item) }}</td>
                  <td v-if="!isAnalysisQualitative">{{ calcBiasPercent(item) }}%</td>
                  <td>
                    <span v-if="item.westgardRules" class="text-danger bold" style="font-size:11px;">
                      {{ item.westgardRules }}
                    </span>
                    <span v-else>-</span>
                  </td>
                  <td>
                    <span :class="item.skbz ? 'text-danger bold' : 'text-success'">
                      {{ item.skbz ? '失控' : '在控' }}
                    </span>
                  </td>
                </tr>
                <tr v-if="analysisData.length === 0">
                  <td :colspan="isAnalysisQualitative ? 7 : 8" class="empty-cell">暂无数据</td>
                </tr>
              </tbody>
            </table>
          </div>

          <!-- L-J质控图 + 失控记录 -->
          <div v-show="analysisSubTab === 'chart'" class="analysis-chart-wrapper">
            <div class="chart-area">
              <div v-if="chartData.length === 0" class="empty-tip">暂无数据</div>
              <div v-else>
                <div class="chart-header">
                  <span>{{ currentAnalysisProject?.xmmc || '' }} - Levey-Jennings质控图</span>
                </div>
                <div id="qcChart" style="width: 100%; height: 350px;"></div>
              </div>
            </div>
            <div class="ooc-area">
              <div class="ooc-section">
                <strong>失控记录</strong>
                <table class="data-table" style="font-size:12px;">
                  <thead>
                    <tr><th>日期</th><th>结果</th><th>偏倚SD</th></tr>
                  </thead>
                  <tbody>
                    <tr v-for="r in outOfControlRecords" :key="r.id" class="row-danger">
                      <td>{{ formatDate(r.syrq) }}</td>
                      <td>{{ r.yhsj }}</td>
                      <td>{{ calcSdOffset(r) }}</td>
                    </tr>
                    <tr v-if="outOfControlRecords.length === 0"><td colspan="3" class="empty-cell">无失控记录</td></tr>
                  </tbody>
                </table>
              </div>
              <div class="ooc-section">
                <div style="margin-bottom:6px;"><strong>失控处理:</strong></div>
                <el-input v-model="oocHandling" type="textarea" :rows="3" placeholder="输入失控处理措施..." />
                <el-button type="primary" size="small" style="margin-top:6px;" @click="saveOocHandling">保存处理措施</el-button>
              </div>
              <div class="ooc-section">
                <div style="margin-bottom:6px;"><strong>质控评价:</strong></div>
                <el-input v-model="qcEvalText" type="textarea" :rows="3" placeholder="输入质控评价..." />
                <el-button type="primary" size="small" style="margin-top:6px;" @click="saveQcEval">保存评价</el-button>
              </div>
            </div>
          </div>

          <!-- Z分数图 -->
          <div v-show="analysisSubTab === 'zscore'" class="analysis-chart">
            <div v-if="zScoreData.length === 0" class="empty-tip">请选择质控项目后查看Z分数图</div>
            <div v-else>
              <div class="chart-header"><span>Z分数图</span></div>
              <div id="zScoreFullChart" style="width: 100%; height: 450px;"></div>
            </div>
          </div>

          <!-- 汇总统计 -->
          <div v-show="analysisSubTab === 'summary'" class="analysis-summary">
            <div class="filter-bar" style="margin-bottom:12px;">
              <el-button type="success" size="small" @click="doQcExport">导出分析数据</el-button>
              <el-button type="primary" size="small" @click="loadSummaryData">刷新统计</el-button>
            </div>
            <div v-if="summaryStats.total === 0" style="text-align:center;color:#909399;padding:40px;">
              暂无数据，请选择质控品和项目后查看
            </div>
            <template v-else>
              <div style="display:flex;gap:12px;margin-bottom:16px;flex-wrap:wrap;">
                <el-card shadow="hover" style="flex:1;min-width:120px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">在控率</div>
                  <div style="font-size:22px;font-weight:bold;" :style="{color: inControlColor}">
                    {{ inControlRate }}%
                  </div>
                  <div style="margin-top:6px;height:6px;background:#ebeef5;border-radius:3px;">
                    <div :style="{width: inControlRate + '%', height: '100%', borderRadius: '3px', background: inControlColor}"></div>
                  </div>
                </el-card>
                <el-card shadow="hover" style="flex:1;min-width:100px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">总次数</div>
                  <div style="font-size:22px;font-weight:bold;color:#409eff;">{{ summaryStats.total || 0 }}</div>
                </el-card>
                <el-card shadow="hover" style="flex:1;min-width:100px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">有效/失控</div>
                  <div style="font-size:22px;font-weight:bold;">
                    <span style="color:#67c23a;">{{ summaryStats.valid || 0 }}</span>
                    <span style="color:#dcdfe6;margin:0 4px;">/</span>
                    <span style="color:#f56c6c;">{{ summaryStats.invalid || 0 }}</span>
                  </div>
                </el-card>
                <el-card shadow="hover" style="flex:1;min-width:100px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">均值</div>
                  <div style="font-size:22px;font-weight:bold;color:#303133;">{{ formatNum(summaryStats.mean_val) }}</div>
                </el-card>
                <el-card shadow="hover" style="flex:1;min-width:100px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">标准差(SD)</div>
                  <div style="font-size:22px;font-weight:bold;color:#e6a23c;">{{ formatNum(summaryStats.sd_val) }}</div>
                </el-card>
                <el-card shadow="hover" style="flex:1;min-width:100px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">变异系数(CV%)</div>
                  <div style="font-size:22px;font-weight:bold;color:#e6a23c;">{{ formatNum(summaryStats.cv_val) }}%</div>
                </el-card>
                <el-card shadow="hover" style="flex:1;min-width:100px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">最小值</div>
                  <div style="font-size:22px;font-weight:bold;color:#303133;">{{ formatNum(summaryStats.min_val) }}</div>
                </el-card>
                <el-card shadow="hover" style="flex:1;min-width:100px;text-align:center;">
                  <div style="font-size:12px;color:#909399;margin-bottom:4px;">最大值</div>
                  <div style="font-size:22px;font-weight:bold;color:#303133;">{{ formatNum(summaryStats.max_val) }}</div>
                </el-card>
              </div>
              <div style="display:flex;gap:16px;">
                <el-card shadow="hover" style="flex:1;">
                  <div style="height:280px;" id="cvTrendChart"></div>
                </el-card>
                <el-card shadow="hover" style="flex:1;">
                  <div style="height:280px;" id="zScoreChart"></div>
                </el-card>
              </div>
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- 质控图 -->
    <div v-show="activeTab === 'chart'" class="tab-content qc-chart-tab">
      <QcChartModule :active="activeTab === 'chart'" />
    </div>

    <!-- 质控评价 -->
    <div v-show="activeTab === 'evaluation'" class="tab-content">
      <div class="filter-bar lis-search-panel lis-search-row">
        <div class="filter-group lis-search-field">
          <label>质控品</label>
        <el-select v-model="evalFilter.zkpid" placeholder="选择质控品" clearable size="small" style="width:200px;" @change="loadEvaluations">
          <el-option v-for="p in productList" :key="p.zkpid" :label="p.zwmc || p.zkpmc || `${p.sccj || ''}质控品${p.zkpid}`" :value="p.zkpid" />
        </el-select>
        </div>
        <div class="lis-search-actions">
          <el-button type="primary" size="small" @click="openEvalDialog">新增评价</el-button>
        </div>
      </div>
      <el-table :data="evaluations" border size="small" style="width:100%;">
        <el-table-column prop="zkpmc" label="质控品" width="150" />
        <el-table-column prop="pjlx" label="评价类型" width="110" />
        <el-table-column prop="xmmc" label="质控项目" min-width="130" show-overflow-tooltip />
        <el-table-column prop="pjmd" label="评价目的" min-width="150" />
        <el-table-column prop="pjjg" label="评价结果" min-width="150" />
        <el-table-column prop="pjjsyj" label="技术依据" min-width="150" />
        <el-table-column prop="pjczy" label="参与人" width="120" />
        <el-table-column prop="pjrq" label="评价日期" width="110" />
        <el-table-column label="操作" width="70" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="handleDeleteEval(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 评价对话框 -->
    <el-dialog v-model="showEvalDialog" title="新增质控评价" width="500px">
      <el-form :model="evalForm" label-width="90px">
        <el-form-item label="评价类型" required>
          <el-radio-group v-model="evalForm.pjlx">
            <el-radio-button label="质控评价" />
            <el-radio-button label="失控评价" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="质控品" required>
          <el-select v-model="evalForm.zkpid" placeholder="选择质控品" style="width:100%;" @change="onEvalProductChange">
            <el-option v-for="p in productList" :key="p.zkpid" :label="p.zwmc || p.zkpmc || `${p.sccj || ''}质控品${p.zkpid}`" :value="p.zkpid" />
          </el-select>
        </el-form-item>
        <el-form-item label="质控项目">
          <el-select v-model="evalForm.zkxmid" clearable filterable placeholder="选择质控项目" style="width:100%;">
            <el-option v-for="p in evalProjects" :key="p.zkxmid" :label="p.xmmc || p.xmzwmc || `项目${p.zkxmid}`" :value="p.zkxmid" />
          </el-select>
        </el-form-item>
        <el-form-item label="评价目的">
          <el-input v-model="evalForm.pjmd" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="评价结果">
          <el-input v-model="evalForm.pjjg" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="技术依据">
          <el-input v-model="evalForm.pjjsyj" />
        </el-form-item>
        <el-form-item label="参与人">
          <el-input v-model="evalForm.pjczy" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEvalDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAddEval">确定</el-button>
      </template>
    </el-dialog>

    <!-- 质控品编辑对话框 -->
    <el-dialog v-model="productDialogVisible" :title="editingProduct ? '编辑质控品' : '新增质控品'" width="860px">
      <el-form :model="productForm" label-width="110px">
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="质控品名称" required>
              <el-input v-model="productForm.zwmc" placeholder="中文名" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="启用日期">
              <el-date-picker v-model="productForm.qyrq" type="date" value-format="YYYY-MM-DD" placeholder="启用日期" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控水平">
              <el-select v-model="productForm.sp" clearable filterable allow-create placeholder="低值 / 中值 / 高值" style="width:100%">
                <el-option label="低值" value="低值" />
                <el-option label="中值" value="中值" />
                <el-option label="高值" value="高值" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="批号" required>
              <el-input v-model="productForm.ph" placeholder="批号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="失效日期">
              <el-date-picker v-model="productForm.sxrq" type="date" value-format="YYYY-MM-DD" placeholder="失效日期" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="供应商名称">
              <el-input v-model="productForm.gysmc" placeholder="供应商名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控标本编号">
              <el-input v-model="productForm.zbbh" placeholder="质控标本编号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="检验方法">
              <el-input v-model="productForm.jyff" placeholder="检验方法" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="仪器名称">
              <el-select v-model="productForm.sb_djid" clearable filterable placeholder="选择仪器" style="width:100%" :teleported="false">
                <el-option v-for="i in instrumentOptions" :key="i.sb_djid" :label="i.sbmc" :value="i.sb_djid" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控规则">
              <el-select v-model="productForm.gztid" clearable filterable placeholder="选择质控规则套" style="width:100%" :teleported="false">
                <el-option v-for="s in ruleSetList" :key="s.gztid" :label="s.gztmc" :value="s.gztid" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控频率(次)">
              <el-input-number v-model="productForm.zkplcs" :min="0" :step="1" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控频率(天)">
              <el-input-number v-model="productForm.zkplts" :min="0" :step="1" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="下次质控时间">
              <el-date-picker v-model="productForm.xczksj" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="下次质控时间" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="质控查询时间">
              <el-date-picker v-model="productForm.zkcxsj" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="质控查询时间" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="英文名">
              <el-input v-model="productForm.ywmc" placeholder="英文名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="生产厂家">
              <el-input v-model="productForm.sccj" placeholder="生产厂家" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否使用">
              <el-switch v-model="productForm.sybz" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否停用">
              <el-switch v-model="productForm.tybz" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="质控试剂">
              <div class="rule-template-row">
                <el-select v-model="productForm.sjid" clearable filterable placeholder="选择未失效试剂" :teleported="false">
                  <el-option
                    v-for="r in availableReagents"
                    :key="r.sjid"
                    :label="r.sjmc + ' / 批号 ' + r.ph"
                    :value="r.sjid"
                  />
                </el-select>
                <el-button @click="openReagentDialog">维护</el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="说明">
              <el-input v-model="productForm.zkpsm" type="textarea" :rows="2" placeholder="说明" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="productDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveProduct">保存</el-button>
      </template>
    </el-dialog>

    <!-- 质控试剂维护对话框 -->
    <el-dialog v-model="reagentDialogVisible" title="质控试剂维护" width="920px" append-to-body>
      <div class="reagent-toolbar">
        <el-input v-model="reagentForm.sjmc" placeholder="试剂名称" style="width:180px" />
        <el-input v-model="reagentForm.ph" placeholder="试剂批号" style="width:140px" />
        <el-date-picker v-model="reagentForm.qyrq" type="date" value-format="YYYY-MM-DD" placeholder="启用日期" style="width:150px" />
        <el-date-picker v-model="reagentForm.sxrq" type="date" value-format="YYYY-MM-DD" placeholder="失效日期" style="width:150px" />
        <el-input v-model="reagentForm.sccj" placeholder="生产厂家" style="width:150px" />
        <el-button type="primary" @click="handleSaveReagent">{{ editingReagent ? '保存' : '添加' }}</el-button>
        <el-button v-if="editingReagent" @click="cancelReagentEdit">取消</el-button>
      </div>
      <el-table :data="reagentList" size="small" border style="width:100%;margin-top:12px" max-height="360">
        <el-table-column prop="sjmc" label="试剂名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="ph" label="批号" width="140" />
        <el-table-column prop="qyrq" label="启用日期" width="120" />
        <el-table-column prop="sxrq" label="失效日期" width="120" />
        <el-table-column prop="sccj" label="生产厂家" width="130" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="reagentState(row).type" size="small">{{ reagentState(row).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="editReagent(row)">修改</el-button>
            <el-button type="danger" size="small" @click="handleDeleteReagent(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="reagentList.length === 0" class="empty-tip" style="padding:20px 0;text-align:center;">暂无质控试剂</div>
      <template #footer>
        <el-button @click="cancelReagentEdit(); reagentDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
    <!-- 添加质控项目：只选择项目，定量/定性参数添加后维护 -->
    <el-dialog v-model="addProjectDialogVisible" title="添加质控项目" width="860px">
      <div class="project-picker-toolbar">
        <el-input
          v-model="availableProjectKeyword"
          placeholder="输入项目编码、项目名称或单位筛选"
          clearable
          style="width:360px"
        />
        <span class="project-picker-count">已选 {{ selectedProjectRows.length }} 项</span>
      </div>
      <el-table
        ref="projectTableRef"
        :data="filteredAvailableProjects"
        row-key="xmid"
        height="420"
        border
        size="small"
        @selection-change="handleProjectSelectionChange"
        @cell-click="handleProjectCellClick"
      >
        <el-table-column type="selection" width="48" reserve-selection />
        <el-table-column prop="xmdm" label="项目编码" width="150" show-overflow-tooltip />
        <el-table-column prop="xmzwmc" label="项目名称" min-width="230" show-overflow-tooltip />
        <el-table-column prop="xmdw" label="单位" width="100" show-overflow-tooltip />
      </el-table>
      <div class="empty-tip" style="padding-top: 8px; text-align:left; line-height:1.7;">
        可勾选多行，也可以直接点击整行切换选中；添加后直接在列表中维护定量或定性参数。
      </div>
      <template #footer>
        <el-button @click="addProjectDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="selectedProjectRows.length === 0" @click="handleSaveProject">
          添加已选项目
        </el-button>
      </template>
    </el-dialog>

    <!-- 质控录入对话框 -->
    <el-dialog v-model="entryDialogVisible" title="录入质控结果" width="550px">
      <el-form :model="entryForm" label-width="100px">
        <el-form-item label="选择质控品" required>
          <el-select v-model="entryForm.zkpid" placeholder="请选择质控品" style="width: 100%" @change="onEntryFormProductChange">
            <el-option v-for="p in productList" :key="p.zkpid" :label="(p.zwmc || p.zkpmc || `${p.sccj || ''}质控品${p.zkpid}`) + (p.ph ? ` (${p.ph})` : '')" :value="p.zkpid" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择项目" required>
          <el-select v-model="entryForm.zkxmid" placeholder="请先选择质控品" style="width: 100%" :disabled="!entryForm.zkpid">
            <el-option v-for="p in entryFormProjectOptions" :key="p.zkxmid" :label="p.xmmc + (p.xmdw ? ' (' + p.xmdw + ')' : '')" :value="p.zkxmid" />
          </el-select>
        </el-form-item>
        <el-form-item label="结果日期">
          <el-date-picker v-model="entryForm.resultDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="原始结果">
          <el-input v-model="entryForm.yssj" placeholder="原始结果" />
        </el-form-item>
        <el-form-item label="用户结果">
          <el-input v-model="entryForm.yhsj" placeholder="用户结果(系统自动判断失控)" />
        </el-form-item>
        <el-form-item label="金标准结果">
          <el-input v-model="entryForm.jssj" placeholder="金标准结果" />
        </el-form-item>
        <el-form-item label="是否有效">
          <el-switch v-model="entryForm.sybz" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="entryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveEntry">保存</el-button>
      </template>
    </el-dialog>

    <!-- 质控分析录入对话框 -->
    <el-dialog v-model="analysisEntryDialogVisible" title="录入质控结果" width="500px">
      <el-form :model="analysisEntryForm" label-width="100px">
        <el-form-item label="选择质控品" required>
          <el-select v-model="analysisEntryForm.zkpid" placeholder="请选择质控品" style="width: 100%" @change="onAnalysisEntryProductChange">
            <el-option v-for="p in productList" :key="p.zkpid" :label="(p.zwmc || p.zkpmc || `${p.sccj || ''}质控品${p.zkpid}`) + (p.ph ? ` (${p.ph})` : '')" :value="p.zkpid" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择项目" required>
          <el-select v-model="analysisEntryForm.zkxmid" placeholder="请先选择质控品" style="width: 100%" :disabled="!analysisEntryForm.zkpid">
            <el-option v-for="p in analysisEntryProjectOptions" :key="p.zkxmid" :label="p.xmmc + (p.xmdw ? ' (' + p.xmdw + ')' : '')" :value="p.zkxmid" />
          </el-select>
        </el-form-item>
        <el-form-item label="原始结果">
          <el-input v-model="analysisEntryForm.yssj" placeholder="原始结果" />
        </el-form-item>
        <el-form-item label="用户结果">
          <el-input v-model="analysisEntryForm.yhsj" placeholder="用户结果" />
        </el-form-item>
        <el-form-item label="金标准结果">
          <el-input v-model="analysisEntryForm.jssj" placeholder="金标准结果" />
        </el-form-item>
        <el-form-item label="是否有效">
          <el-switch v-model="analysisEntryForm.sybz" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="analysisEntryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveAnalysisEntry">保存</el-button>
      </template>
    </el-dialog>
  </div>
    <el-dialog v-model="ruleSetDialogVisible" :title="ruleSetForm.gztid ? '修改质控规则套' : '新增质控规则套'" width="520px">
      <el-form :model="ruleSetForm" label-width="100px">
        <el-form-item label="套编号">
          <el-input v-model="ruleSetForm.gztbh" placeholder="选填，例如 QC06" />
        </el-form-item>
        <el-form-item label="套名称" required>
          <el-input v-model="ruleSetForm.gztmc" placeholder="例如 1-3S/2-2S/R-4S/4-1S/10X" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="ruleSetForm.gzsm" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="ruleSetForm.xh" :min="0" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="ruleSetForm.sybz" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleSetDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveRuleSet">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="ruleDialogVisible" :title="ruleForm2.gzid ? '修改质控规则' : '添加质控规则'" width="560px">
      <el-form :model="ruleForm2" label-width="100px">
        <el-form-item label="常用规则">
          <div class="rule-template-row">
            <el-select v-model="selectedTemplate" placeholder="选择后自动填充" @change="applyRuleTemplate">
              <el-option v-for="t in ruleTemplates" :key="t.gzdm" :label="t.gzdm + ' - ' + t.gzms" :value="t.gzdm" />
            </el-select>
            <el-button @click="openRuleDictDialog">维护</el-button>
          </div>
        </el-form-item>
        <el-form-item label="规则名称" required>
          <el-input v-model="ruleForm2.gzmc" placeholder="例如 1-3S" />
        </el-form-item>
        <el-form-item label="规则代码">
          <el-input v-model="ruleForm2.gzdm" placeholder="默认与规则名称相同" />
        </el-form-item>
        <el-form-item label="规则描述">
          <el-input v-model="ruleForm2.gzms" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="ruleForm2.xh" :min="0" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="ruleForm2.sybz" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveRule">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="ruleDictDialogVisible" title="常用规则维护" width="760px" append-to-body>
      <div class="rule-dict-toolbar">
        <el-input v-model="ruleDictForm.gzdm" placeholder="规则代码" style="width:140px" />
        <el-input v-model="ruleDictForm.gzmc" placeholder="规则名称" style="width:180px" />
        <el-input v-model="ruleDictForm.gzms" placeholder="规则描述" style="flex:1" />
        <el-button type="primary" @click="handleAddRuleDict">添加</el-button>
      </div>
      <el-table :data="ruleDictList" size="small" border style="width:100%;margin-top:12px" max-height="360">
        <el-table-column prop="gzdm" label="规则代码" width="130" />
        <el-table-column prop="gzmc" label="规则名称" width="160" />
        <el-table-column prop="gzms" label="规则描述" min-width="240" show-overflow-tooltip />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" size="small" @click="handleDeleteRuleDict(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="ruleDictList.length === 0" class="empty-tip" style="padding:20px 0;text-align:center;">暂无常用规则</div>
      <template #footer>
        <el-button @click="ruleDictDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 质控品/试剂换批管理 -->
    <div v-show="activeTab === 'lot'" class="tab-content lot-change-tab">
      <div class="filter-bar lot-filter-bar">
        <div class="filter-group lot-filter-field">
          <label>质控品</label>
          <el-select v-model="lotFilter.zkpid" placeholder="全部质控品" clearable filterable size="small" style="width:220px">
            <el-option v-for="p in productList" :key="p.zkpid" :label="p.zwmc || p.zkpmc || `质控品${p.zkpid}`" :value="p.zkpid" />
          </el-select>
        </div>
        <div class="filter-group lot-filter-field">
          <label>状态</label>
          <el-select v-model="lotFilter.status" placeholder="全部状态" clearable size="small" style="width:150px">
            <el-option v-for="s in lotStatusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </div>
        <div class="filter-group lot-filter-field">
          <label>关键字</label>
          <el-input v-model="lotFilter.keyword" placeholder="换批单号 / 新批号" clearable size="small" style="width:220px" @keyup.enter="loadLotChanges" />
        </div>
        <div class="lis-search-actions">
          <el-button type="primary" size="small" @click="loadLotChanges">查询</el-button>
          <el-button size="small" @click="resetLotFilter">重置</el-button>
          <el-button type="success" size="small" @click="openLotChangeDialog()">新增换批单</el-button>
        </div>
      </div>

      <div class="lot-table-head">
        <span>换批记录</span>
        <span class="lot-tip">激活后自动关闭旧批号版本，历史质控结果保留原靶值快照</span>
      </div>

      <el-table :data="lotChangeList" border size="small" height="calc(100% - 118px)" v-loading="lotLoading">
        <el-table-column prop="change_no" label="换批单号" width="180" show-overflow-tooltip />
        <el-table-column prop="typeLabel" label="换批类型" width="150" />
        <el-table-column prop="product_name" label="质控品" min-width="150" show-overflow-tooltip />
        <el-table-column prop="instrument_name" label="仪器" min-width="130" show-overflow-tooltip />
        <el-table-column label="质控批号" min-width="210">
          <template #default="{ row }">
            <span>{{ row.old_qc_batch || '-' }}</span>
            <span class="lot-arrow">→</span>
            <strong>{{ row.new_qc_batch || '-' }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="试剂批号" min-width="180">
          <template #default="{ row }">
            <span>{{ row.old_reagent_batch || '-' }}</span>
            <span class="lot-arrow">→</span>
            <span>{{ row.new_reagent_batch || row.old_reagent_batch || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="plan_time" label="计划时间" width="160" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="lotStatusTag(row.status)" size="small">{{ row.statusLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reviewer_name" label="复核人" width="100" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openLotDetail(row)">详情</el-button>
            <el-button v-if="row.status === 'DRAFT'" link type="primary" size="small" @click="openLotChangeDialog(row)">编辑</el-button>
            <el-button v-if="row.status === 'DRAFT'" link type="success" size="small" @click="handleSubmitLotChange(row)">提交</el-button>
            <el-button v-if="row.status === 'DRAFT'" link type="danger" size="small" @click="handleDeleteLotChange(row)">删除</el-button>
            <template v-if="row.status === 'PENDING_REVIEW'">
              <el-button link type="success" size="small" @click="handleReviewLotChange(row, true)">通过</el-button>
              <el-button link type="danger" size="small" @click="handleReviewLotChange(row, false)">驳回</el-button>
            </template>
            <el-button v-if="row.status === 'APPROVED'" link type="warning" size="small" @click="handleActivateLotChange(row)">执行换批</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="lotDialogVisible" :title="editingLotChange ? '编辑换批单' : '新增换批单'" width="1180px" top="4vh" destroy-on-close>
      <el-form :model="lotForm" label-width="108px" size="small">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="换批类型" required>
              <el-select v-model="lotForm.changeType" style="width:100%" @change="onLotChangeTypeChange">
                <el-option v-for="t in lotTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="质控品" required>
              <el-select v-model="lotForm.zkpid" filterable style="width:100%" @change="onLotProductChange">
                <el-option v-for="p in productList" :key="p.zkpid" :label="p.zwmc || p.zkpmc || `质控品${p.zkpid}`" :value="p.zkpid" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="仪器">
              <el-select v-model="lotForm.sbDjid" clearable filterable style="width:100%">
                <el-option v-for="i in instrumentOptions" :key="i.sb_djid" :label="i.sbmc" :value="i.sb_djid" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item label="旧质控批号"><el-input v-model="lotForm.oldQcBatch" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="新质控批号" :required="!isReagentOnly"><el-input v-model="lotForm.newQcBatch" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="水平"><el-input v-model="lotForm.newQcLevel" placeholder="低值 / 中值 / 高值" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item label="旧启用日期"><el-date-picker v-model="lotForm.oldQcQyrq" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="新启用日期"><el-date-picker v-model="lotForm.newQcQyrq" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="新失效日期"><el-date-picker v-model="lotForm.newQcSxrq" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item label="旧瓶号"><el-input v-model="lotForm.oldBottleNo" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="新瓶号"><el-input v-model="lotForm.newBottleNo" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计划换批时间"><el-date-picker v-model="lotForm.planTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item label="旧试剂"><el-select v-model="lotForm.oldReagentId" clearable filterable style="width:100%"><el-option v-for="r in reagentList" :key="r.sjid" :label="`${r.sjmc} / ${r.ph}`" :value="r.sjid" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="新试剂"><el-select v-model="lotForm.newReagentId" clearable filterable style="width:100%"><el-option v-for="r in reagentList" :key="r.sjid" :label="`${r.sjmc} / ${r.ph}`" :value="r.sjid" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="新试剂批号"><el-input v-model="lotForm.newReagentBatch" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item label="换批原因"><el-input v-model="lotForm.changeReason" placeholder="如：新批号启用" /></el-form-item></el-col>
          <el-col :span="16"><el-form-item label="原因说明"><el-input v-model="lotForm.changeReasonDesc" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="lotForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>

      <div class="lot-item-head">
        <span>项目靶值比对</span>
        <span class="lot-tip">可选项目来自该质控品绑定仪器的组合项目；新靶值、SD、在控范围将写入新批号版本。</span>
      </div>
      <el-table :data="lotForm.items" border size="small" max-height="330">
        <el-table-column prop="xmmc" label="项目" min-width="150" show-overflow-tooltip />
        <el-table-column prop="xmdw" label="单位" width="80" />
        <el-table-column label="旧靶值" width="100"><template #default="{ row }"><el-input v-model="row.oldTargetBz" size="small" /></template></el-table-column>
        <el-table-column label="新靶值" width="100"><template #default="{ row }"><el-input v-model="row.newTargetBz" size="small" /></template></el-table-column>
        <el-table-column label="旧SD" width="90"><template #default="{ row }"><el-input v-model="row.oldTargetBzc" size="small" /></template></el-table-column>
        <el-table-column label="新SD" width="90"><template #default="{ row }"><el-input v-model="row.newTargetBzc" size="small" /></template></el-table-column>
        <el-table-column label="新在控低值" width="110"><template #default="{ row }"><el-input v-model="row.newZkdz" size="small" /></template></el-table-column>
        <el-table-column label="新在控高值" width="110"><template #default="{ row }"><el-input v-model="row.newZkgz" size="small" /></template></el-table-column>
        <el-table-column label="允许偏差%" width="105"><template #default="{ row }"><el-input v-model="row.allowedBias" size="small" /></template></el-table-column>
        <el-table-column label="通过" width="75"><template #default="{ row }"><el-checkbox v-model="row.passFlag" :true-label="1" :false-label="0" /></template></el-table-column>
        <el-table-column label="备注" min-width="120"><template #default="{ row }"><el-input v-model="row.remark" size="small" /></template></el-table-column>
      </el-table>
      <div v-if="lotForm.items.length === 0" class="empty-tip" style="padding:18px;text-align:center">请选择质控品加载需要比对的项目</div>
      <template #footer>
        <el-button @click="lotDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveLotChange">保存草稿</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="lotDetailVisible" title="换批单详情" width="1080px" top="5vh">
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="换批单号">{{ lotDetail.change_no }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ lotDetail.typeLabel }}</el-descriptions-item>
        <el-descriptions-item label="状态"><el-tag :type="lotStatusTag(lotDetail.status)" size="small">{{ lotDetail.statusLabel }}</el-tag></el-descriptions-item>
        <el-descriptions-item label="质控品">{{ lotDetail.product_name }}</el-descriptions-item>
        <el-descriptions-item label="仪器">{{ lotDetail.instrument_name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="计划时间">{{ lotDetail.plan_time || '-' }}</el-descriptions-item>
        <el-descriptions-item label="旧质控批号">{{ lotDetail.old_qc_batch || '-' }}</el-descriptions-item>
        <el-descriptions-item label="新质控批号">{{ lotDetail.new_qc_batch || '-' }}</el-descriptions-item>
        <el-descriptions-item label="瓶号">{{ lotDetail.old_bottle_no || '-' }} → {{ lotDetail.new_bottle_no || '-' }}</el-descriptions-item>
        <el-descriptions-item label="旧试剂">{{ lotDetail.old_reagent_name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="新试剂">{{ lotDetail.new_reagent_name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="试剂批号">{{ lotDetail.old_reagent_batch || '-' }} → {{ lotDetail.new_reagent_batch || '-' }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ lotDetail.operator_name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="复核人">{{ lotDetail.reviewer_name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="复核时间">{{ lotDetail.review_time || '-' }}</el-descriptions-item>
        <el-descriptions-item label="换批原因" :span="3">{{ lotDetail.change_reason || '-' }} {{ lotDetail.change_reason_desc || '' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="3">{{ lotDetail.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
      <div class="lot-item-head"><span>项目明细</span></div>
      <el-table :data="lotDetail.items || []" border size="small" max-height="310">
        <el-table-column prop="xmmc" label="项目" min-width="150" />
        <el-table-column prop="old_target_bz" label="旧靶值" width="90" />
        <el-table-column prop="new_target_bz" label="新靶值" width="90" />
        <el-table-column prop="old_target_bzc" label="旧SD" width="80" />
        <el-table-column prop="new_target_bzc" label="新SD" width="80" />
        <el-table-column prop="new_zkdz" label="新低值" width="90" />
        <el-table-column prop="new_zkgz" label="新高值" width="90" />
        <el-table-column prop="bias_value" label="偏差%" width="90" />
        <el-table-column prop="allowed_bias" label="允许%" width="80" />
        <el-table-column label="通过" width="70"><template #default="{ row }"><el-tag v-if="row.pass_flag === 1" type="success" size="small">是</el-tag><el-tag v-else-if="row.pass_flag === 0" type="danger" size="small">否</el-tag><span v-else>-</span></template></el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" />
      </el-table>
      <template #footer><el-button @click="lotDetailVisible = false">关闭</el-button></template>
    </el-dialog>

    <!-- 质控瓶/批次编辑 -->
    <el-dialog
      v-model="bottleDialogVisible"
      :title="editingBottle ? '编辑质控瓶' : '新增质控批次/质控瓶'"
      width="1120px"
      top="4vh"
      destroy-on-close
    >
      <el-form :model="bottleForm" label-width="92px" size="small">
        <el-row :gutter="18">
          <el-col :span="8">
            <el-form-item label="质控品">
              <el-input :value="selectedProduct?.zwmc || ''" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="质控批号" required>
              <el-input v-model="bottleForm.qcBatch" placeholder="新批次直接修改批号" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="瓶号">
              <el-input v-model="bottleForm.bottleNo" placeholder="同一批次第几瓶" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="8">
            <el-form-item label="质控水平">
              <el-select v-model="bottleForm.qcLevel" clearable filterable allow-create placeholder="低值 / 中值 / 高值" style="width:100%">
                <el-option label="低值" value="低值" />
                <el-option label="中值" value="中值" />
                <el-option label="高值" value="高值" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="开瓶日期">
              <el-date-picker v-model="bottleForm.openDate" type="date" value-format="YYYY-MM-DD" placeholder="开瓶日期" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="到期日期">
              <el-date-picker v-model="bottleForm.expiryDate" type="date" value-format="YYYY-MM-DD" placeholder="到期日期" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="18">
          <el-col :span="8">
            <el-form-item label="关联试剂">
              <el-select v-model="bottleForm.reagentId" clearable filterable placeholder="选择有效试剂" style="width:100%" @change="onBottleReagentChange">
                <el-option v-for="r in availableReagents" :key="r.sjid" :label="r.sjmc + (r.ph ? ' / ' + r.ph : '')" :value="r.sjid" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="试剂批号">
              <el-input v-model="bottleForm.reagentBatch" placeholder="试剂批号" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="备注">
              <el-input v-model="bottleForm.remark" placeholder="备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <div class="bottle-item-head">
        <span>项目靶值快照</span>
        <span>启用后，本瓶的项目靶值、SD 和在控范围将作为后续质控结果版本</span>
      </div>
      <el-table :data="bottleForm.items" border size="small" max-height="340" style="width:100%">
        <el-table-column prop="xmid" label="项目编码" width="105" />
        <el-table-column prop="xmmc" label="项目名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="xmdw" label="单位" width="75" />
        <el-table-column label="靶值" width="105"><template #default="{ row }"><el-input v-model="row.targetBz" size="small" /></template></el-table-column>
        <el-table-column label="标准差" width="100"><template #default="{ row }"><el-input v-model="row.targetBzc" size="small" /></template></el-table-column>
        <el-table-column label="在控低值" width="105"><template #default="{ row }"><el-input v-model="row.zkdz" size="small" /></template></el-table-column>
        <el-table-column label="在控高值" width="105"><template #default="{ row }"><el-input v-model="row.zkgz" size="small" /></template></el-table-column>
        <el-table-column label="批均值" width="100"><template #default="{ row }"><el-input v-model="row.batchMean" size="small" /></template></el-table-column>
        <el-table-column label="批SD" width="95"><template #default="{ row }"><el-input v-model="row.batchSd" size="small" /></template></el-table-column>
        <el-table-column label="备注" min-width="120"><template #default="{ row }"><el-input v-model="row.remark" size="small" /></template></el-table-column>
        <template #empty><span>当前质控品还没有配置项目，请先在“质控项目”页签添加项目</span></template>
      </el-table>
      <template #footer>
        <el-button @click="bottleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="bottleSaving" @click="handleSaveBottle">保存</el-button>
      </template>
    </el-dialog>

    <!-- 质控瓶详情 -->
    <el-dialog v-model="bottleDetailVisible" title="质控瓶详情" width="1040px" top="5vh">
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="质控批号">{{ bottleDetail.qc_batch || '-' }}</el-descriptions-item>
        <el-descriptions-item label="瓶号">{{ bottleDetail.bottle_no || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态"><el-tag :type="bottleStatusTag(bottleDetail.status)" size="small">{{ bottleStatusLabel(bottleDetail.status) }}</el-tag></el-descriptions-item>
        <el-descriptions-item label="质控水平">{{ bottleDetail.qc_level || '-' }}</el-descriptions-item>
        <el-descriptions-item label="开瓶日期">{{ dateOnly(bottleDetail.open_date) || '-' }}</el-descriptions-item>
        <el-descriptions-item label="到期日期">{{ dateOnly(bottleDetail.expiry_date) || '-' }}</el-descriptions-item>
        <el-descriptions-item label="关联试剂">{{ bottleDetail.reagent_name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="试剂批号">{{ bottleDetail.reagent_batch || '-' }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ bottleDetail.operator_name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="启用时间">{{ dateTimeInput(bottleDetail.activate_time) || '-' }}</el-descriptions-item>
        <el-descriptions-item label="停用时间">{{ dateTimeInput(bottleDetail.stop_time) || '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ bottleDetail.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
      <div class="bottle-item-head"><span>项目靶值快照</span></div>
      <el-table :data="bottleDetail.items || []" border size="small" max-height="330" style="width:100%">
        <el-table-column prop="xmid" label="项目编码" width="105" />
        <el-table-column prop="xmmc" label="项目名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="xmdw" label="单位" width="80" />
        <el-table-column prop="target_bz" label="靶值" width="100" />
        <el-table-column prop="target_bzc" label="标准差" width="90" />
        <el-table-column prop="zkdz" label="在控低值" width="100" />
        <el-table-column prop="zkgz" label="在控高值" width="100" />
        <el-table-column prop="batch_mean" label="批均值" width="95" />
        <el-table-column prop="batch_sd" label="批SD" width="90" />
        <el-table-column prop="remark" label="备注" min-width="120" />
      </el-table>
      <template #footer><el-button @click="bottleDetailVisible = false">关闭</el-button></template>
    </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted, watch, computed, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import axios from 'axios'
import QcChartModule from '@/components/QcChartModule.vue'
import { fetchQcProducts, addQcProduct, updateQcProduct, deleteQcProduct, fetchQcInstruments, fetchQcReagents, addQcReagent, updateQcReagent, deleteQcReagent, fetchDailyResults, addDailyResult, deleteDailyResult, fetchQcProjects, addQcProjects, deleteQcProject, fetchAllProjects, updateQcProject, fetchAvailableProjects, fetchQcAnalysis, fetchEvaluations, addEvaluation, deleteEvaluation, fetchProcessingRecords, saveProcessingRecord, fetchZScoreMulti, fetchRuleSets, addRuleSet, updateRuleSet, deleteRuleSet, fetchRuleSetRules, addRuleSetRule, updateRuleSetRule, deleteRuleSetRule, fetchRuleTemplates, fetchRuleDictionary, addRuleDictionary, deleteRuleDictionary } from '@/api/qc'
import { fetchQcLotChanges, getQcLotChange, addQcLotChange, updateQcLotChange, deleteQcLotChange, submitQcLotChange, reviewQcLotChange, activateQcLotChange } from '@/api/qc'
import { fetchQcBottles, getQcBottle, addQcBottle, updateQcBottle, deleteQcBottle, activateQcBottle, stopQcBottle } from '@/api/qc'

const route = useRoute()
const router = useRouter()

const activeTab = ref('setup')
const setupSubTab = ref('projects')

const switchTab = (tab) => {
  activeTab.value = tab
  router.push('/main/qc?tab=' + tab)
  if (tab === 'lot') {
    nextTick(() => loadLotChanges())
  }
}

watch(() => route.query.tab, (newTab) => {
  if (newTab && ['setup', 'entry', 'analysis', 'chart', 'evaluation', 'lot'].includes(newTab)) {
    activeTab.value = newTab
    if (newTab === 'analysis') {
      nextTick(() => loadAnalysisData())
    }
  }
}, { immediate: true })

// ============ 质控品管理 ============
const productList = ref([])
const productKeyword = ref('')
const productDialogVisible = ref(false)
const editingProduct = ref(null)
const selectedProduct = ref(null)
const evaluations = ref([])
const showEvalDialog = ref(false)
const evalProjects = ref([])
const evalFilter = reactive({ zkpid: null })
const evalForm = reactive({ zkpid: null, pjlx: '质控评价', zkxmid: null, pjmd: '', pjjg: '', pjjsyj: '', pjczy: '' })
const productForm = reactive({
  zwmc: '',
  ywmc: '',
  ph: '',
  sccj: '',
  zkpsm: '',
  sjid: null,
  sb_djid: null,
  gztid: null,
  qyrq: '',
  sxrq: '',
  sp: '',
  gysmc: '',
  zbbh: '',
  jyff: '',
  zkplcs: null,
  xczksj: '',
  zkplts: null,
  tybz: false,
  zkcxsj: '',
  sybz: true
})
const instrumentOptions = ref([])
const availableReagents = ref([])
const reagentList = ref([])
const reagentDialogVisible = ref(false)
const editingReagent = ref(null)
const reagentForm = reactive({ sjmc: '', ph: '', qyrq: '', sxrq: '', sccj: '', bz: '', sybz: true })

// ============ 换批管理 ============
const lotStatusOptions = [
  { value: 'DRAFT', label: '草稿' },
  { value: 'PENDING_REVIEW', label: '待复核' },
  { value: 'APPROVED', label: '复核通过' },
  { value: 'REJECTED', label: '已驳回' },
  { value: 'ACTIVE', label: '已生效' },
  { value: 'CLOSED', label: '已关闭' }
]
const lotTypeOptions = [
  { value: 'SAME_QC_LOT', label: '同质控品批号换瓶' },
  { value: 'NEW_QC_LOT', label: '新质控品批号' },
  { value: 'SAME_REAGENT_LOT', label: '同试剂批号换瓶' },
  { value: 'NEW_REAGENT_LOT', label: '新试剂批号' }
]
const lotFilter = reactive({ zkpid: null, status: '', keyword: '' })
const lotChangeList = ref([])
const lotLoading = ref(false)
const lotDialogVisible = ref(false)
const lotDetailVisible = ref(false)
const editingLotChange = ref(null)
const lotDetail = ref({})
const isReagentOnly = computed(() => ['SAME_REAGENT_LOT', 'NEW_REAGENT_LOT'].includes(lotForm.changeType))
const createBlankLotForm = () => ({
  changeType: 'NEW_QC_LOT',
  zkpid: null,
  sbDjid: null,
  oldQcBatch: '',
  newQcBatch: '',
  oldQcLevel: '',
  newQcLevel: '',
  oldQcQyrq: '',
  newQcQyrq: '',
  oldQcSxrq: '',
  newQcSxrq: '',
  oldBottleNo: '',
  newBottleNo: '',
  oldReagentId: null,
  newReagentId: null,
  oldReagentBatch: '',
  newReagentBatch: '',
  changeReason: '',
  changeReasonDesc: '',
  planTime: '',
  remark: '',
  items: []
})
const lotForm = reactive(createBlankLotForm())

const lotStatusTag = (status) => {
  if (status === 'ACTIVE') return 'success'
  if (status === 'APPROVED') return 'warning'
  if (status === 'REJECTED') return 'danger'
  if (status === 'PENDING_REVIEW') return 'primary'
  return 'info'
}

const resetLotFilter = () => {
  Object.assign(lotFilter, { zkpid: null, status: '', keyword: '' })
  loadLotChanges()
}

const loadLotChanges = async () => {
  lotLoading.value = true
  try {
    const res = await fetchQcLotChanges({
      zkpid: lotFilter.zkpid || undefined,
      status: lotFilter.status || undefined,
      keyword: lotFilter.keyword || undefined
    })
    lotChangeList.value = res.data || []
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '加载换批记录失败')
  } finally {
    lotLoading.value = false
  }
}

const resetLotForm = () => {
  Object.assign(lotForm, createBlankLotForm())
}

const onLotChangeTypeChange = () => {
  if (isReagentOnly.value) {
    lotForm.newQcBatch = lotForm.oldQcBatch
  }
}

const onLotProductChange = async () => {
  const product = productList.value.find(p => p.zkpid === lotForm.zkpid)
  if (!product) return
  lotForm.sbDjid = product.sb_djid || null
  lotForm.oldQcBatch = product.ph || ''
  lotForm.newQcBatch = product.ph || ''
  lotForm.oldQcLevel = product.sp || ''
  lotForm.newQcLevel = product.sp || ''
  lotForm.oldQcQyrq = dateOnly(product.qyrq)
  lotForm.oldQcSxrq = dateOnly(product.sxrq)
  lotForm.oldReagentId = product.sjid || null
  const reagent = reagentList.value.find(r => r.sjid === product.sjid)
  lotForm.oldReagentBatch = reagent?.ph || ''
  lotForm.newReagentBatch = reagent?.ph || ''
  try {
    const res = await fetchQcProjects(lotForm.zkpid)
    lotForm.items = (res.data || []).map(row => ({
      zkxmid: row.zkxmid,
      xmmc: row.xmmc || row.xmzwmc || `项目${row.xmid}`,
      xmdw: row.xmdw || '',
      qcLevel: row.bc || lotForm.newQcLevel || '',
      oldTargetBz: row.bz || '',
      newTargetBz: row.bz || '',
      oldTargetBzc: row.bzc || '',
      newTargetBzc: row.bzc || '',
      oldZkdz: row.zkdz || '',
      newZkdz: row.zkdz || '',
      oldZkgz: row.zkgz || '',
      newZkgz: row.zkgz || '',
      allowedBias: '5',
      passFlag: null,
      remark: ''
    }))
  } catch (e) {
    lotForm.items = []
    ElMessage.error('加载质控项目失败')
  }
}

const openLotChangeDialog = async (row = null) => {
  await Promise.all([loadProducts(), loadInstruments(), loadReagents()])
  editingLotChange.value = row || null
  if (row) {
    const res = await getQcLotChange(row.change_id)
    const detail = res.data || {}
    Object.assign(lotForm, createBlankLotForm(), {
      changeType: detail.change_type,
      zkpid: detail.zkpid,
      sbDjid: detail.sb_djid,
      oldQcBatch: detail.old_qc_batch || '',
      newQcBatch: detail.new_qc_batch || '',
      oldQcLevel: detail.old_qc_level || '',
      newQcLevel: detail.new_qc_level || '',
      oldQcQyrq: dateOnly(detail.old_qc_qyrq),
      newQcQyrq: dateOnly(detail.new_qc_qyrq),
      oldQcSxrq: dateOnly(detail.old_qc_sxrq),
      newQcSxrq: dateOnly(detail.new_qc_sxrq),
      oldBottleNo: detail.old_bottle_no || '',
      newBottleNo: detail.new_bottle_no || '',
      oldReagentId: detail.old_reagent_id || null,
      newReagentId: detail.new_reagent_id || null,
      oldReagentBatch: detail.old_reagent_batch || '',
      newReagentBatch: detail.new_reagent_batch || '',
      changeReason: detail.change_reason || '',
      changeReasonDesc: detail.change_reason_desc || '',
      planTime: dateTimeInput(detail.plan_time),
      remark: detail.remark || '',
      items: (detail.items || []).map(item => ({
        zkxmid: item.zkxmid,
        xmmc: item.xmmc || `项目${item.xmid}`,
        xmdw: item.xmdw || '',
        qcLevel: item.qc_level || '',
        oldTargetBz: item.old_target_bz || '',
        newTargetBz: item.new_target_bz || '',
        oldTargetBzc: item.old_target_bzc || '',
        newTargetBzc: item.new_target_bzc || '',
        oldZkdz: item.old_zkdz || '',
        newZkdz: item.new_zkdz || '',
        oldZkgz: item.old_zkgz || '',
        newZkgz: item.new_zkgz || '',
        allowedBias: item.allowed_bias || '',
        passFlag: item.pass_flag,
        remark: item.remark || ''
      }))
    })
  } else {
    resetLotForm()
  }
  lotDialogVisible.value = true
}

const handleSaveLotChange = async () => {
  if (!lotForm.zkpid) return ElMessage.warning('请选择质控品')
  if (!isReagentOnly.value && !lotForm.newQcBatch) return ElMessage.warning('请填写新质控品批号')
  if (!lotForm.items.length) return ElMessage.warning('该质控品没有可换批的项目')
  try {
    if (editingLotChange.value) {
      await updateQcLotChange(editingLotChange.value.change_id, { ...lotForm })
      ElMessage.success('换批草稿已保存')
    } else {
      await addQcLotChange({ ...lotForm })
      ElMessage.success('换批单已创建')
    }
    lotDialogVisible.value = false
    loadLotChanges()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '保存失败')
  }
}

const handleSubmitLotChange = async (row) => {
  try {
    await ElMessageBox.confirm(`确定提交换批单 ${row.change_no} 复核？`, '提交复核', { type: 'warning' })
    await submitQcLotChange(row.change_id, {})
    ElMessage.success('已提交复核')
    loadLotChanges()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.response?.data?.message || '提交失败')
  }
}

const handleReviewLotChange = async (row, approved) => {
  try {
    let conclusionRemark = ''
    if (approved) {
      await ElMessageBox.confirm(`确认通过换批单 ${row.change_no}？`, '复核通过', { type: 'warning' })
    } else {
      const result = await ElMessageBox.prompt('请输入驳回原因', '驳回换批单', { inputValidator: v => !!v || '驳回原因不能为空' })
      conclusionRemark = result.value
    }
    await reviewQcLotChange(row.change_id, { approved, conclusionRemark })
    ElMessage.success(approved ? '复核已通过' : '已驳回')
    loadLotChanges()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.response?.data?.message || '复核失败')
  }
}

const handleActivateLotChange = async (row) => {
  try {
    await ElMessageBox.confirm(`确定执行换批单 ${row.change_no}？执行后旧批号版本将关闭，新批号立即生效。`, '执行换批', { type: 'warning' })
    await activateQcLotChange(row.change_id, {})
    ElMessage.success('换批已生效')
    loadLotChanges()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.response?.data?.message || '换批失败')
  }
}

const handleDeleteLotChange = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除换批单 ${row.change_no}？`, '删除换批单', { type: 'warning' })
    await deleteQcLotChange(row.change_id)
    ElMessage.success('删除成功')
    loadLotChanges()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.response?.data?.message || '删除失败')
  }
}

const openLotDetail = async (row) => {
  try {
    const res = await getQcLotChange(row.change_id)
    lotDetail.value = res.data || {}
    lotDetailVisible.value = true
  } catch (e) {
    ElMessage.error('加载换批单详情失败')
  }
}

const loadProducts = async () => {
  try {
    const res = await fetchQcProducts({ keyword: productKeyword.value })
    productList.value = res.data || []
  } catch (e) {
    ElMessage.error('加载质控品失败')
  }
}

const loadInstruments = async () => {
  try {
    const res = await fetchQcInstruments()
    instrumentOptions.value = res.data || []
  } catch (e) {
    instrumentOptions.value = []
  }
}

const localDateText = () => {
  const date = new Date()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

const reagentState = (row) => {
  if (!row.sybz) return { text: '停用', type: 'info' }
  if (row.sxrq && row.sxrq < localDateText()) return { text: '已失效', type: 'danger' }
  if (row.qyrq && row.qyrq > localDateText()) return { text: '未启用', type: 'warning' }
  return { text: '有效', type: 'success' }
}

const loadAvailableReagents = async () => {
  try {
    const res = await fetchQcReagents({ available: true })
    availableReagents.value = res.data || []
  } catch (e) {
    availableReagents.value = []
  }
}

const loadReagents = async () => {
  try {
    const res = await fetchQcReagents()
    reagentList.value = res.data || []
  } catch (e) {
    reagentList.value = []
    ElMessage.error('加载质控试剂失败')
  }
}

const loadEvaluations = async () => {
  try {
    const res = await fetchEvaluations({ zkpid: evalFilter.zkpid || undefined })
    evaluations.value = res.data || []
  } catch (e) {
    evaluations.value = []
  }
}

const loadEvalProjects = async (zkpid) => {
  evalProjects.value = []
  if (!zkpid) return
  try {
    const res = await fetchQcProjects(zkpid)
    evalProjects.value = res.data || []
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '加载质控项目失败')
  }
}

const openEvalDialog = async () => {
  const operator = currentOperatorPayload()
  Object.assign(evalForm, {
    zkpid: evalFilter.zkpid || selectedProduct.value?.zkpid || productList.value[0]?.zkpid || null,
    pjlx: '质控评价',
    zkxmid: null,
    pjmd: '',
    pjjg: '',
    pjjsyj: '',
    pjczy: operator.operatorName || operator.operatorId || 'admin'
  })
  await loadEvalProjects(evalForm.zkpid)
  showEvalDialog.value = true
}

const onEvalProductChange = async () => {
  evalForm.zkxmid = null
  await loadEvalProjects(evalForm.zkpid)
}

const handleAddEval = async () => {
  if (!evalForm.zkpid || !evalForm.pjlx) {
    ElMessage.warning('请选择质控品和评价类型')
    return
  }
  try {
    const res = await addEvaluation({ ...evalForm })
    if (res.data?.success) {
      ElMessage.success('评价成功')
      showEvalDialog.value = false
      Object.assign(evalForm, { zkpid: null, pjlx: '质控评价', zkxmid: null, pjmd: '', pjjg: '', pjjsyj: '', pjczy: '' })
      loadEvaluations()
    } else {
      ElMessage.error(res.data?.message || '评价失败')
    }
  } catch (e) {
    ElMessage.error('评价失败')
  }
}

const handleDeleteEval = async (id) => {
  try {
    const res = await deleteEvaluation(id)
    if (res.data?.success) {
      ElMessage.success('删除成功')
      loadEvaluations()
    } else {
      ElMessage.error(res.data?.message || '删除失败')
    }
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

const selectProduct = (item) => {
  selectedProduct.value = item
  loadProductProjects()
  loadBottles()
}

const dateOnly = (value) => value ? String(value).substring(0, 10) : ''
const dateTimeInput = (value) => value ? String(value).replace('T', ' ').substring(0, 19) : ''
const flagValue = (value) => value === true || value === 1 || value === '1' || value === 'true'
const formatDateTime = (value) => dateTimeInput(value)
const formatFrequency = (row) => {
  const times = row?.zkplcs
  const days = row?.zkplts
  if (times === null && days === null) return '-'
  if (times !== null && times !== undefined && days !== null && days !== undefined) return `${times} 次 / ${days} 天`
  if (times !== null && times !== undefined) return `${times} 次`
  if (days !== null && days !== undefined) return `${days} 天`
  return '-'
}

const showProductDialog = async (item = null) => {
  await Promise.all([
    loadAvailableReagents(),
    loadInstruments(),
    ruleSetList.value.length === 0 ? loadRuleSets() : Promise.resolve()
  ])
  editingProduct.value = item
  if (item) {
    const reagentAvailable = item.sjid && availableReagents.value.some(r => r.sjid === item.sjid)
    Object.assign(productForm, {
      zwmc: item.zwmc || '',
      ywmc: item.ywmc || '',
      ph: item.ph || '',
      sccj: item.sccj || '',
      zkpsm: item.zkpsm || '',
      sjid: reagentAvailable ? item.sjid : null,
      sb_djid: item.sb_djid ?? null,
      gztid: item.gztid ?? null,
      qyrq: dateOnly(item.qyrq),
      sxrq: dateOnly(item.sxrq),
      sp: item.sp || '',
      gysmc: item.gysmc || '',
      zbbh: item.zbbh || '',
      jyff: item.jyff || '',
      zkplcs: item.zkplcs ?? null,
      xczksj: dateTimeInput(item.xczksj),
      zkplts: item.zkplts ?? null,
      tybz: flagValue(item.tybz),
      zkcxsj: dateTimeInput(item.zkcxsj),
      sybz: item.sybz ?? true
    })
  } else {
    Object.assign(productForm, {
      zwmc: '', ywmc: '', ph: '', sccj: '', zkpsm: '', sjid: null,
      sb_djid: null, gztid: null, qyrq: '', sxrq: '', sp: '', gysmc: '', zbbh: '', jyff: '',
      zkplcs: null, xczksj: '', zkplts: null, tybz: false, zkcxsj: '', sybz: true
    })
  }
  productDialogVisible.value = true
}

const handleSaveProduct = async () => {
  if (!productForm.zwmc || !productForm.ph) {
    return ElMessage.warning('请填写必填项')
  }
  try {
    if (editingProduct.value) {
      await updateQcProduct(editingProduct.value.zkpid, productForm)
      ElMessage.success('修改成功')
    } else {
      const res = await addQcProduct(productForm)
      if (res.data.success) {
        ElMessage.success(res.data.message || '添加成功')
      } else {
        ElMessage.error(res.data.message || '添加失败')
      }
    }
    productDialogVisible.value = false
    loadProducts()
  } catch (e) {
    console.error('保存质控品失败:', e)
    ElMessage.error(e.response?.data?.message || e.message || '操作失败')
  }
}

const openReagentDialog = async () => {
  cancelReagentEdit()
  await loadReagents()
  reagentDialogVisible.value = true
}

const editReagent = (row) => {
  editingReagent.value = row
  Object.assign(reagentForm, {
    sjmc: row.sjmc || '',
    ph: row.ph || '',
    qyrq: row.qyrq || '',
    sxrq: row.sxrq || '',
    sccj: row.sccj || '',
    bz: row.bz || '',
    sybz: row.sybz !== 0
  })
}

const cancelReagentEdit = () => {
  editingReagent.value = null
  Object.assign(reagentForm, { sjmc: '', ph: '', qyrq: '', sxrq: '', sccj: '', bz: '', sybz: true })
}

const handleSaveReagent = async () => {
  if (!reagentForm.sjmc || !reagentForm.ph || !reagentForm.qyrq || !reagentForm.sxrq) {
    return ElMessage.warning('请填写试剂名称、批号、启用日期和失效日期')
  }
  try {
    if (editingReagent.value) {
      await updateQcReagent(editingReagent.value.sjid, { ...reagentForm })
      ElMessage.success('保存成功')
    } else {
      await addQcReagent({ ...reagentForm })
      ElMessage.success('新增成功')
    }
    cancelReagentEdit()
    await loadReagents()
    await loadAvailableReagents()
    await loadProducts()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '保存失败')
  }
}

const handleDeleteReagent = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该试剂？已被质控品引用的试剂不能删除。', '提示', { type: 'warning' })
    await deleteQcReagent(row.sjid)
    if (productForm.sjid === row.sjid) {
      productForm.sjid = null
    }
    ElMessage.success('删除成功')
    await loadReagents()
    await loadAvailableReagents()
    await loadProducts()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.response?.data?.message || e.message || '删除失败')
    }
  }
}
const handleDeleteProduct = async (zkpid) => {
  if (!zkpid) return
  try {
    await ElMessageBox.confirm('确定要删除该质控品吗?', '提示', { type: 'warning' })
    await deleteQcProduct(zkpid)
    ElMessage.success('删除成功')
    if (selectedProduct.value?.zkpid === zkpid) {
      selectedProduct.value = null
    }
    loadProducts()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

// ============ 质控项目管理 ============
const productProjectList = ref([])
const addProjectDialogVisible = ref(false)
const availableProjects = ref([])
const projectTableRef = ref(null)
const availableProjectKeyword = ref('')
const selectedProjectRows = ref([])
const filteredAvailableProjects = computed(() => {
  const keyword = availableProjectKeyword.value.trim().toLowerCase()
  if (!keyword) return availableProjects.value
  return availableProjects.value.filter(item =>
    [item.xmdm, item.xmzwmc, item.xmdw]
      .some(value => String(value ?? '').toLowerCase().includes(keyword))
  )
})
const projectRowSaving = reactive({})
const projectRowSaved = reactive({})
const defaultQualitativeValues = ['-', '+/-', '1+', '2+', '3+', '4+']

const normalizeQualitativeValue = (value) => String(value ?? '')
  .trim()
  .replace(/＋/g, '+')
  .replace(/－|﹣/g, '-')

const parseQualitativeScale = (value) => {
  const list = Array.isArray(value) ? value : String(value ?? '').split(/[|,，;；\\r\\n]+/)
  const result = []
  list.forEach(item => {
    const normalized = normalizeQualitativeValue(item)
    if (normalized && !result.includes(normalized)) result.push(normalized)
  })
  return result
}

const qualitativeScaleOptionsFor = (item) => {
  const result = []
  const append = (value) => {
    const normalized = normalizeQualitativeValue(value)
    if (normalized && !result.includes(normalized)) result.push(normalized)
  }
  ;(item.qualitativeValues || []).forEach(append)
  defaultQualitativeValues.forEach(append)
  ;[item.bz, item.zkdz, item.zkgz].forEach(append)
  parseQualitativeScale(item.dx_fanwei).forEach(append)
  return result
}

// ============ 质控瓶及历史批次 ============
const bottleList = ref([])
const bottleLoading = ref(false)
const bottleSaving = ref(false)
const bottleDialogVisible = ref(false)
const bottleDetailVisible = ref(false)
const editingBottle = ref(null)
const bottleDetail = ref({})
const createBlankBottleForm = () => ({
  bottleId: null,
  zkpid: null,
  sbDjid: null,
  qcBatch: '',
  qcLevel: '',
  bottleNo: '',
  openDate: '',
  expiryDate: '',
  reagentId: null,
  reagentBatch: '',
  remark: '',
  items: []
})
const bottleForm = reactive(createBlankBottleForm())

const bottleStatusLabel = (status) => ({
  PENDING: '待启用',
  ACTIVE: '使用中',
  STOPPED: '已停用',
  EXPIRED: '已失效'
}[status] || status || '-')

const bottleStatusTag = (status) => ({
  PENDING: 'warning',
  ACTIVE: 'success',
  STOPPED: 'info',
  EXPIRED: 'danger'
}[status] || 'info')

const switchSetupSubTab = (tab) => {
  setupSubTab.value = tab
  if (tab === 'projects') {
    loadProductProjects()
  } else if (tab === 'bottles') {
    loadBottles()
  }
}

const loadBottles = async () => {
  if (!selectedProduct.value?.zkpid) {
    bottleList.value = []
    return
  }
  bottleLoading.value = true
  try {
    const res = await fetchQcBottles({ zkpid: selectedProduct.value.zkpid })
    bottleList.value = res.data || []
  } catch (e) {
    bottleList.value = []
    ElMessage.error(e.response?.data?.message || '加载质控瓶信息失败')
  } finally {
    bottleLoading.value = false
  }
}

const currentOperatorPayload = () => {
  let user = {}
  try {
    user = JSON.parse(localStorage.getItem('user') || '{}')
  } catch (e) {
    user = {}
  }
  return {
    operatorId: user.czydm || user.username || user.code || '',
    operatorName: user.czyxm || user.name || user.displayName || user.username || ''
  }
}

const mapBottleItem = (item = {}) => ({
  zkxmid: item.zkxmid,
  xmid: item.xmid,
  xmmc: item.xmmc || item.xmzwmc || '',
  xmdw: item.xmdw || '',
  targetBz: item.targetBz ?? item.target_bz ?? item.bz ?? '',
  targetBzc: item.targetBzc ?? item.target_bzc ?? item.bzc ?? '',
  zkdz: item.zkdz ?? '',
  zkgz: item.zkgz ?? '',
  batchMean: item.batchMean ?? item.batch_mean ?? '',
  batchSd: item.batchSd ?? item.batch_sd ?? '',
  remark: item.remark || ''
})

const openBottleDialog = async (row) => {
  if (!selectedProduct.value) {
    ElMessage.warning('请先选择质控品')
    return
  }
  await loadAvailableReagents()
  try {
    if (row) {
      const res = await getQcBottle(row.bottle_id)
      const detail = res.data || {}
      if (detail.status !== 'PENDING') {
        ElMessage.warning('只有待启用状态的质控瓶可以修改')
        return
      }
      editingBottle.value = detail
      Object.assign(bottleForm, {
        bottleId: detail.bottle_id,
        zkpid: detail.zkpid,
        sbDjid: detail.sb_djid,
        qcBatch: detail.qc_batch || '',
        qcLevel: detail.qc_level || '',
        bottleNo: detail.bottle_no || '',
        openDate: dateOnly(detail.open_date),
        expiryDate: dateOnly(detail.expiry_date),
        reagentId: detail.reagent_id || null,
        reagentBatch: detail.reagent_batch || '',
        remark: detail.remark || '',
        items: (detail.items || []).map(mapBottleItem)
      })
    } else {
      editingBottle.value = null
      const res = await fetchQcProjects(selectedProduct.value.zkpid)
      const projects = res.data || []
      if (projects.length === 0) {
        ElMessage.warning('当前质控品还没有配置项目，请先添加质控项目')
        return
      }
      Object.assign(bottleForm, {
        ...createBlankBottleForm(),
        zkpid: selectedProduct.value.zkpid,
        sbDjid: selectedProduct.value.sb_djid,
        qcBatch: selectedProduct.value.ph || '',
        qcLevel: selectedProduct.value.sp || '',
        openDate: localDateText(),
        expiryDate: dateOnly(selectedProduct.value.sxrq),
        reagentId: selectedProduct.value.sjid || null,
        items: projects.map(mapBottleItem)
      })
    }
    bottleDialogVisible.value = true
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '加载质控瓶详情失败')
  }
}

const onBottleReagentChange = (reagentId) => {
  const reagent = availableReagents.value.find(item => item.sjid === reagentId)
  if (reagent?.ph) {
    bottleForm.reagentBatch = reagent.ph
  }
}

const handleSaveBottle = async () => {
  if (!bottleForm.qcBatch) {
    ElMessage.warning('请填写质控批号')
    return
  }
  if (!bottleForm.items?.length) {
    ElMessage.warning('当前质控品没有可保存的项目靶值')
    return
  }
  bottleSaving.value = true
  try {
    const payload = {
      ...bottleForm,
      zkpid: selectedProduct.value.zkpid,
      sbDjid: selectedProduct.value.sb_djid,
      ...currentOperatorPayload()
    }
    const res = editingBottle.value
      ? await updateQcBottle(editingBottle.value.bottle_id, payload)
      : await addQcBottle(payload)
    ElMessage.success(res.data?.message || '保存成功')
    bottleDialogVisible.value = false
    await loadBottles()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '保存质控瓶失败')
  } finally {
    bottleSaving.value = false
  }
}

const handleActivateBottle = async (row) => {
  try {
    await ElMessageBox.confirm(
      `启用批次 ${row.qc_batch}${row.bottle_no ? ' / ' + row.bottle_no : ''} 后，当前使用中的旧瓶会自动停用，确定启用？`,
      '启用质控瓶',
      { type: 'warning' }
    )
    const res = await activateQcBottle(row.bottle_id, currentOperatorPayload())
    ElMessage.success(res.data?.message || '启用成功')
    await loadBottles()
    await loadProducts()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.response?.data?.message || '启用质控瓶失败')
    }
  }
}

const handleStopBottle = async (row) => {
  try {
    await ElMessageBox.confirm(`确定停用批次 ${row.qc_batch}${row.bottle_no ? ' / ' + row.bottle_no : ''}？`, '停用质控瓶', { type: 'warning' })
    const res = await stopQcBottle(row.bottle_id, currentOperatorPayload())
    ElMessage.success(res.data?.message || '停用成功')
    await loadBottles()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.response?.data?.message || '停用质控瓶失败')
    }
  }
}

const handleDeleteBottle = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除待启用的质控瓶 ${row.qc_batch}${row.bottle_no ? ' / ' + row.bottle_no : ''}？`, '删除质控瓶', { type: 'warning' })
    const res = await deleteQcBottle(row.bottle_id)
    ElMessage.success(res.data?.message || '删除成功')
    await loadBottles()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.response?.data?.message || '删除质控瓶失败')
    }
  }
}

const openBottleDetail = async (row) => {
  try {
    const res = await getQcBottle(row.bottle_id)
    bottleDetail.value = res.data || {}
    bottleDetailVisible.value = true
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '加载质控瓶详情失败')
  }
}

const loadProductProjects = async () => {
  if (!selectedProduct.value) return
  try {
    const res = await fetchQcProjects(selectedProduct.value.zkpid)
    productProjectList.value = (res.data || []).map(item => {
      const dxLx = Number(item.dx_lx) === 1 ? 1 : 0
      const qualitativeValues = parseQualitativeScale(item.dx_fanwei)
      return {
        ...item,
        dx_lx: dxLx,
        qualitativeValues: dxLx === 1 && qualitativeValues.length === 0
          ? [...defaultQualitativeValues]
          : qualitativeValues
      }
    })
  } catch (e) {
    console.error(e)
  }
}

const showAddProjectDialog = async () => {
  if (!selectedProduct.value) return ElMessage.warning('请先选择质控品')
  const sbDjid = selectedProduct.value.sb_djid
  try {
    const res = await fetchAvailableProjects(selectedProduct.value.zkpid, sbDjid)
    availableProjects.value = res.data || []
    availableProjectKeyword.value = ''
    selectedProjectRows.value = []
    addProjectDialogVisible.value = true
    nextTick(() => projectTableRef.value?.clearSelection())
  } catch (e) {
    ElMessage.error('加载可选项目失败')
  }
}

const handleProjectSelectionChange = (rows) => {
  selectedProjectRows.value = rows
}

const handleProjectCellClick = (row, column) => {
  if (column?.type === 'selection') return
  projectTableRef.value?.toggleRowSelection(row)
}

const handleSaveProject = async () => {
  const xmids = selectedProjectRows.value
    .map(item => Number(item.xmid))
    .filter(xmid => Number.isInteger(xmid) && xmid > 0)
  if (xmids.length === 0) return ElMessage.warning('请选择需要添加的项目')
  try {
    const res = await addQcProjects({
      zkpid: selectedProduct.value.zkpid,
      xmids
    })
    const data = res.data || res
    if (data.success === false) {
      return ElMessage.warning(data.message || '添加失败')
    }
    ElMessage.success(data.message || `已添加 ${xmids.length} 个项目`)
    addProjectDialogVisible.value = false
    projectTableRef.value?.clearSelection()
    selectedProjectRows.value = []
    await loadProductProjects()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '添加失败')
  }
}

const buildInlineProjectPayload = (item) => {
  const dxLx = Number(item.dx_lx) === 1 ? 1 : 0
  if (dxLx === 1) {
    const values = (item.qualitativeValues || [])
      .map(normalizeQualitativeValue)
      .filter(Boolean)
    if (values.length < 2) {
      ElMessage.warning('请至少维护两个定性值')
      return null
    }
    if (!item.bz || !item.zkdz || !item.zkgz) {
      ElMessage.warning('请选择定性靶值、在控低值和在控高值')
      return null
    }
    const lowIndex = values.indexOf(normalizeQualitativeValue(item.zkdz))
    const highIndex = values.indexOf(normalizeQualitativeValue(item.zkgz))
    const targetIndex = values.indexOf(normalizeQualitativeValue(item.bz))
    if (lowIndex < 0 || highIndex < 0 || targetIndex < 0) {
      ElMessage.warning('靶值或在控范围必须来自已维护的定性值')
      return null
    }
    if (lowIndex > highIndex) {
      ElMessage.warning('在控低值不能高于在控高值')
      return null
    }
    if (targetIndex < lowIndex || targetIndex > highIndex) {
      ElMessage.warning('定性靶值应位于在控低值和在控高值之间')
      return null
    }
    item.qualitativeValues = values
    item.bz = normalizeQualitativeValue(item.bz)
    item.zkdz = normalizeQualitativeValue(item.zkdz)
    item.zkgz = normalizeQualitativeValue(item.zkgz)
    item.dx_fanwei = values.join('|')
    return {
      bz: item.bz,
      bzc: '',
      zkdz: item.zkdz,
      zkgz: item.zkgz,
      dx_lx: 1,
      dx_fanwei: item.dx_fanwei
    }
  }

  if (!String(item.bz ?? '').trim()) {
    ElMessage.warning('请输入靶值')
    return null
  }
  item.dx_fanwei = ''
  return {
    bz: item.bz,
    bzc: item.bzc || '',
    zkdz: item.zkdz || '',
    zkgz: item.zkgz || '',
    dx_lx: 0,
    dx_fanwei: ''
  }
}

const projectSaveState = (item) => {
  if (projectRowSaving[item.zkxmid]) return '保存中'
  return projectRowSaved[item.zkxmid] || ''
}

const saveProjectRow = async (item) => {
  if (!item?.zkxmid || projectRowSaving[item.zkxmid]) return
  const payload = buildInlineProjectPayload(item)
  if (!payload) return
  projectRowSaving[item.zkxmid] = true
  projectRowSaved[item.zkxmid] = ''
  try {
    await updateQcProject(item.zkxmid, payload)
    projectRowSaved[item.zkxmid] = '已保存'
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '保存失败')
  } finally {
    projectRowSaving[item.zkxmid] = false
    window.setTimeout(() => {
      if (projectRowSaved[item.zkxmid] === '已保存') projectRowSaved[item.zkxmid] = ''
    }, 1500)
  }
}

const handleInlineProjectTypeChange = async (item) => {
  if (Number(item.dx_lx) === 1) {
    const existing = (item.qualitativeValues || []).map(normalizeQualitativeValue).filter(Boolean)
    item.qualitativeValues = existing.length ? existing : [...defaultQualitativeValues]
    if (!item.bz) item.bz = '2+'
    if (!item.zkdz) item.zkdz = '1+'
    if (!item.zkgz) item.zkgz = '3+'
  } else {
    item.qualitativeValues = []
    item.dx_fanwei = ''
  }
  await saveProjectRow(item)
}

const handleInlineQualitativeChange = async (item) => {
  item.qualitativeValues = (item.qualitativeValues || [])
    .map(normalizeQualitativeValue)
    .filter(Boolean)
  await saveProjectRow(item)
}

const moveQualitativeValue = async (item, index, offset) => {
  const values = item.qualitativeValues || []
  const targetIndex = index + offset
  if (targetIndex < 0 || targetIndex >= values.length) return
  const nextValues = [...values]
  const [moved] = nextValues.splice(index, 1)
  nextValues.splice(targetIndex, 0, moved)
  item.qualitativeValues = nextValues
  await saveProjectRow(item)
}

const handleDeleteProject = async (zkxmid) => {
  try {
    await ElMessageBox.confirm('确定要删除该项目吗?', '提示', { type: 'warning' })
    await deleteQcProject(zkxmid)
    ElMessage.success('删除成功')
    loadProductProjects()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

// ============ 质控规则套（自定义质控规则） ============
const ruleSetList = ref([])
const selectedRuleSet = ref(null)
const ruleList = ref([])
const ruleSetDialogVisible = ref(false)
const ruleDialogVisible = ref(false)
const ruleTemplates = ref([])
const selectedTemplate = ref(null)
const ruleSetForm = reactive({ gztid: null, gztbh: '', gztmc: '', gzsm: '', xh: 0, sybz: true })
const ruleForm2 = reactive({ gzid: null, gzdm: '', gzmc: '', gzms: '', xh: 0, sybz: true })
const ruleDictDialogVisible = ref(false)
const ruleDictList = ref([])
const ruleDictForm = reactive({ gzdm: '', gzmc: '', gzms: '' })

const loadRuleSets = async () => {
  try {
    const res = await fetchRuleSets()
    ruleSetList.value = res.data || []
    if (ruleSetList.value.length > 0) {
      const keep = selectedRuleSet.value && ruleSetList.value.find(s => s.gztid === selectedRuleSet.value.gztid)
      await selectRuleSet(keep || ruleSetList.value[0])
    } else {
      selectedRuleSet.value = null
      ruleList.value = []
    }
  } catch (e) {
    ElMessage.error('加载质控规则套失败')
  }
}

const selectRuleSet = async (set) => {
  selectedRuleSet.value = set
  await loadRuleList()
}

const loadRuleList = async () => {
  if (!selectedRuleSet.value) {
    ruleList.value = []
    return
  }
  try {
    const res = await fetchRuleSetRules(selectedRuleSet.value.gztid)
    ruleList.value = res.data || []
  } catch (e) {
    ruleList.value = []
  }
}

const loadRuleTemplates = async () => {
  try {
    const res = await fetchRuleTemplates()
    ruleTemplates.value = res.data || []
  } catch (e) {
    ruleTemplates.value = []
  }
}

const loadRuleDictionary = async () => {
  try {
    const res = await fetchRuleDictionary()
    ruleDictList.value = res.data || []
  } catch (e) {
    ruleDictList.value = []
    ElMessage.error('加载常用规则失败')
  }
}

const openRuleDictDialog = async () => {
  Object.assign(ruleDictForm, { gzdm: '', gzmc: '', gzms: '' })
  await loadRuleDictionary()
  ruleDictDialogVisible.value = true
}

const handleAddRuleDict = async () => {
  if (!ruleDictForm.gzdm) {
    ElMessage.warning('请填写规则代码')
    return
  }
  try {
    await addRuleDictionary({ ...ruleDictForm })
    ElMessage.success('新增成功')
    Object.assign(ruleDictForm, { gzdm: '', gzmc: '', gzms: '' })
    await loadRuleDictionary()
    await loadRuleTemplates()
  } catch (e) {
    ElMessage.error((e.response && e.response.data && e.response.data.message) || '新增失败')
  }
}

const handleDeleteRuleDict = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该常用规则？已配置在规则套中的规则不会受到影响。', '提示', { type: 'warning' })
    await deleteRuleDictionary(row.djid)
    if (selectedTemplate.value === row.gzdm) {
      selectedTemplate.value = null
    }
    ElMessage.success('删除成功')
    await loadRuleDictionary()
    await loadRuleTemplates()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error((e.response && e.response.data && e.response.data.message) || '删除失败')
    }
  }
}

const openRuleSetDialog = (set) => {
  if (set) {
    Object.assign(ruleSetForm, {
      gztid: set.gztid, gztbh: set.gztbh || '', gztmc: set.gztmc || '',
      gzsm: set.gzsm || '', xh: set.xh || 0, sybz: !!set.sybz
    })
  } else {
    Object.assign(ruleSetForm, {
      gztid: null, gztbh: '', gztmc: '', gzsm: '', xh: ruleSetList.value.length + 1, sybz: true
    })
  }
  ruleSetDialogVisible.value = true
}

const handleSaveRuleSet = async () => {
  if (!ruleSetForm.gztmc) {
    ElMessage.warning('请填写规则套名称')
    return
  }
  try {
    if (ruleSetForm.gztid) {
      await updateRuleSet(ruleSetForm.gztid, { ...ruleSetForm })
    } else {
      await addRuleSet({ ...ruleSetForm })
    }
    ElMessage.success('保存成功')
    ruleSetDialogVisible.value = false
    await loadRuleSets()
  } catch (e) {
    ElMessage.error((e.response && e.response.data && e.response.data.message) || '保存失败')
  }
}

const handleDeleteRuleSet = async (gztid) => {
  try {
    await ElMessageBox.confirm('删除规则套会同时删除其下所有规则，确定删除？', '提示', { type: 'warning' })
    await deleteRuleSet(gztid)
    ElMessage.success('删除成功')
    selectedRuleSet.value = null
    await loadRuleSets()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const openRuleDialog = (rule) => {
  if (rule) {
    Object.assign(ruleForm2, {
      gzid: rule.gzid, gzdm: rule.gzdm || '', gzmc: rule.gzmc || '',
      gzms: rule.gzms || '', xh: rule.xh || 0, sybz: !!rule.sybz
    })
  } else {
    Object.assign(ruleForm2, {
      gzid: null, gzdm: '', gzmc: '', gzms: '', xh: ruleList.value.length + 1, sybz: true
    })
  }
  selectedTemplate.value = null
  ruleDialogVisible.value = true
}

const applyRuleTemplate = (code) => {
  const tpl = ruleTemplates.value.find(x => x.gzdm === code)
  if (tpl) {
    ruleForm2.gzdm = tpl.gzdm
    ruleForm2.gzmc = tpl.gzmc
    ruleForm2.gzms = tpl.gzms
  }
}

const handleSaveRule = async () => {
  if (!ruleForm2.gzmc) {
    ElMessage.warning('请填写规则名称')
    return
  }
  if (!selectedRuleSet.value) {
    ElMessage.warning('请先选择规则套')
    return
  }
  try {
    if (ruleForm2.gzid) {
      await updateRuleSetRule(ruleForm2.gzid, { ...ruleForm2 })
    } else {
      await addRuleSetRule(selectedRuleSet.value.gztid, { ...ruleForm2 })
    }
    ElMessage.success('保存成功')
    ruleDialogVisible.value = false
    await loadRuleList()
    await loadRuleSets()
    await loadRuleTemplates()
  } catch (e) {
    ElMessage.error((e.response && e.response.data && e.response.data.message) || '保存失败')
  }
}

const handleDeleteRule = async (gzid) => {
  try {
    await ElMessageBox.confirm('确定删除该规则？', '提示', { type: 'warning' })
    await deleteRuleSetRule(gzid)
    ElMessage.success('删除成功')
    await loadRuleList()
    await loadRuleSets()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// ============ 质控录入 ============
const entryList = ref([])
const entryProductFilter = ref(null)
const entryProjectFilter = ref(null)
const entryDate = ref(new Date().toISOString().slice(0, 10))
const entryDialogVisible = ref(false)
const entryProjectOptions = ref([])
const entryFormProjectOptions = ref([])
const entryForm = reactive({
  zkpid: null, zkxmid: null, yssj: '', yhsj: '', jssj: '', sybz: true, resultDate: ''
})

const onEntryProductChange = async () => {
  entryProjectFilter.value = null
  await loadEntryData()
  if (entryProductFilter.value) {
    try {
      const res = await fetchQcProjects(entryProductFilter.value)
      entryProjectOptions.value = res.data || []
    } catch (e) {}
  } else {
    entryProjectOptions.value = []
  }
}

const loadEntryData = async () => {
  try {
    const params = { date: entryDate.value }
    if (entryProductFilter.value) params.zkpid = entryProductFilter.value
    const res = await fetchDailyResults(params)
    let data = res.data || []
    if (entryProjectFilter.value) {
      data = data.filter(d => d.zkxmid === entryProjectFilter.value)
    }
    entryList.value = data
  } catch (e) {
    ElMessage.error('加载质控数据失败')
  }
}

const showEntryDialog = () => {
  entryForm.zkpid = null
  entryForm.zkxmid = null
  entryForm.resultDate = new Date().toISOString().slice(0, 10)
  entryForm.yssj = ''
  entryForm.yhsj = ''
  entryForm.jssj = ''
  entryForm.sybz = true
  entryFormProjectOptions.value = []
  entryDialogVisible.value = true
}

const onEntryFormProductChange = async () => {
  if (entryForm.zkpid) {
    try {
      const res = await fetchQcProjects(entryForm.zkpid)
      entryFormProjectOptions.value = res.data || []
    } catch (e) {}
  } else {
    entryFormProjectOptions.value = []
  }
}

const handleSaveEntry = async () => {
  if (!entryForm.zkpid || !entryForm.zkxmid) {
    return ElMessage.warning('请选择质控品和项目')
  }
  try {
    const res = await addDailyResult(entryForm)
    if (res.data.success) {
      ElMessage.success(res.data.message || '保存成功')
      entryDialogVisible.value = false
      loadEntryData()
    } else {
      ElMessage.warning(res.data.message || '保存失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  }
}

const handleDeleteEntry = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除该记录吗?', '提示', { type: 'warning' })
    await deleteDailyResult(id)
    ElMessage.success('删除成功')
    loadEntryData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

// ============ 质控分析 ============
const analysisProductFilter = ref(null)
const analysisProjectFilter = ref(null)
const analysisProjectOptions = ref([])
const analysisBegDate = ref('')
const analysisEndDate = ref('')
const analysisSubTab = ref('data')
const analysisEntryDialogVisible = ref(false)
const analysisEntryProjectOptions = ref([])
const analysisEntryForm = reactive({
  zkpid: null, zkxmid: null, yssj: '', yhsj: '', jssj: '', sybz: true
})
const analysisData = ref([])
const analysisStats = reactive({ total: 0, valid: 0, invalid: 0, invalidRate: '0.0' })

// 趋势图数据 - 根据选中的质控品和项目过滤
const chartData = computed(() => {
  let data = analysisData.value
  
  // 调试：打印原始数据
  console.log('chartData原始数据条数:', data.length)
  console.log('选中的质控品:', analysisProductFilter.value, '项目:', analysisProjectFilter.value)
  if (data.length > 0) {
    console.log('chartData第一项zkpid类型:', typeof data[0].zkpid, 'zkxmid类型:', typeof data[0].zkxmid)
  }
  
  // 转换为数字进行比较（防止类型不匹配）
  const productId = analysisProductFilter.value ? Number(analysisProductFilter.value) : null
  const projectId = analysisProjectFilter.value ? Number(analysisProjectFilter.value) : null
  
  // 如果选择了质控品，只显示该质控品的数据
  if (productId) {
    data = data.filter(item => Number(item.zkpid) === productId)
  }
  // 如果选择了项目，只显示该项目的数据
  if (projectId) {
    data = data.filter(item => Number(item.zkxmid) === projectId)
  }
  
  console.log('chartData过滤后数据条数:', data.length)
  if (data.length > 0) {
    console.log('chartData第一项:', JSON.stringify(data[0]))
  }
  
  return data.slice(0, 30) // 最多显示30个点
})

const analysisProductList = ref([])

const loadAnalysisProducts = async () => {
  try {
    const res = await axios.get('/api/qc/products-with-data')
    analysisProductList.value = res.data || []
  } catch (e) { console.error(e) }
}

const onAnalysisProductChange = async () => {
  analysisProjectFilter.value = null
  if (analysisProductFilter.value) {
    try {
      const res = await fetchQcProjects(analysisProductFilter.value)
      const all = res.data || []
      analysisProjectOptions.value = all.filter(p => p.bz || p.bzc).map(p => {
        if (!p.xmmc) {
          const type = p.dx_lx === 1 ? '定性' : '定量'
          p.xmmc = p.dx_lx === 1
            ? `${type} 靶值${p.bz || '-'} 范围${p.zkdz || '-'}~${p.zkgz || '-'}`
            : `${type} 靶值${p.bz || '-'} SD${p.bzc || '-'}`
        }
        return p
      })
    } catch (e) {}
  } else {
    analysisProjectOptions.value = []
  }
  await loadAnalysisData()
}

const loadAnalysisData = async () => {
  try {
    const params = {}
    if (analysisProductFilter.value) params.zkpid = analysisProductFilter.value
    if (analysisProjectFilter.value) params.zkxmid = analysisProjectFilter.value
    if (analysisBegDate.value) params.begDate = analysisBegDate.value
    if (analysisEndDate.value) params.endDate = analysisEndDate.value
    if (!analysisBegDate.value && !analysisEndDate.value) {
      params.days = 365
    }
    
    const res = await fetchQcAnalysis(params)
    const result = res.data || {}
    analysisStats.total = result.total || 0
    analysisStats.valid = result.valid || 0
    analysisStats.invalid = result.invalid || 0
    analysisStats.invalidRate = result.invalidRate || '0.0'
    analysisData.value = result.data || []
    if (analysisProjectFilter.value) loadProcessingRecords()
  } catch (e) {
    console.error(e)
  }
}

const showAnalysisEntryDialog = () => {
  analysisEntryForm.zkpid = null
  analysisEntryForm.zkxmid = null
  analysisEntryForm.yssj = ''
  analysisEntryForm.yhsj = ''
  analysisEntryForm.jssj = ''
  analysisEntryForm.sybz = true
  analysisEntryProjectOptions.value = []
  analysisEntryDialogVisible.value = true
}

const onAnalysisEntryProductChange = async () => {
  if (analysisEntryForm.zkpid) {
    try {
      const res = await fetchQcProjects(analysisEntryForm.zkpid)
      analysisEntryProjectOptions.value = res.data || []
    } catch (e) {}
  } else {
    analysisEntryProjectOptions.value = []
  }
}

const handleSaveAnalysisEntry = async () => {
  if (!analysisEntryForm.zkpid || !analysisEntryForm.zkxmid) {
    return ElMessage.warning('请选择质控品和项目')
  }
  try {
    const res = await addDailyResult(analysisEntryForm)
    if (res.data.success) {
      ElMessage.success(res.data.message || '保存成功')
      analysisEntryDialogVisible.value = false
      loadAnalysisData()
    } else {
      ElMessage.warning(res.data.message || '保存失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  }
}

const currentAnalysisProject = computed(() => {
  if (!analysisProjectFilter.value) return null
  return analysisProjectOptions.value.find(p => p.zkxmid === analysisProjectFilter.value)
})

const isAnalysisQualitative = computed(() => Number(currentAnalysisProject.value?.dx_lx) === 1)

const calcBias = (item) => {
  if (!item.yhsj || !item.target_bz) return '-'
  const yhsj = parseFloat(item.yhsj)
  const bz = parseFloat(item.target_bz)
  if (isNaN(yhsj) || isNaN(bz) || bz === 0) return '-'
  return (yhsj - bz).toFixed(2)
}

const calcBiasPercent = (item) => {
  if (!item.yhsj || !item.target_bz) return '-'
  const yhsj = parseFloat(item.yhsj)
  const bz = parseFloat(item.target_bz)
  if (isNaN(yhsj) || isNaN(bz) || bz === 0) return '-'
  return ((yhsj - bz) / bz * 100).toFixed(1)
}

const getChartY = (item) => {
  const yhsjVal = item.yhsj
  const bzVal = item.target_bz
  const bzcVal = item.target_bzc
  
  if (!yhsjVal || !bzVal) {
    console.log('Chart DEBUG: yhsj=', yhsjVal, 'target_bz=', bzVal)
    return 50
  }
  
  const yhsj = parseFloat(yhsjVal)
  const bz = parseFloat(bzVal)
  const bzc = bzcVal ? parseFloat(bzcVal) : 0
  
  if (isNaN(yhsj) || isNaN(bz)) {
    console.log('Chart DEBUG: yhsj isNaN=', isNaN(yhsj), 'bz isNaN=', isNaN(bz))
    return 50
  }
  
  // 如果没有标准差(bzc)，使用默认范围计算
  if (!bzc || bzc === 0 || isNaN(bzc)) {
    // 使用固定的百分比范围
    const percent = bz > 0 ? ((yhsj - bz) / bz) * 100 : 0
    // 将-50%到+50%的范围映射到5%到95%的位置
    const y = 50 - percent * 0.9
    return Math.max(5, Math.min(95, y))
  }
  
  // 使用SD计算：(实测值 - 靶值) / 标准差
  const sd = (yhsj - bz) / bzc
  
  // 调试打印
  console.log(`Chart: yhsj=${yhsj}(${typeof yhsj}), bz=${bz}(${typeof bz}), bzc=${bzc}(${typeof bzc}), sd=${sd.toFixed(2)}`)
  
  // 将SD值(-3到+3)映射到Y轴位置(5%到95%)
  // +3SD = 5%, -3SD = 95%, 0SD = 50%
  const y = 50 - sd * 15
  const result = Math.max(5, Math.min(95, y))
  console.log(`Chart: y=${result.toFixed(2)}%`)
  return result
}

// ECharts 图表实例
let qcChartInstance = null

// 渲染趋势图
const renderQcChart = () => {
  if (chartData.value.length === 0) return
  
  const data = chartData.value
  const firstItem = data[0]
  const bz = firstItem.target_bz ? parseFloat(firstItem.target_bz) : null
  const bzc = firstItem.target_bzc ? parseFloat(firstItem.target_bzc) : null
  
  const xData = data.map(item => {
    const d = new Date(item.syrq)
    return `${d.getMonth() + 1}/${d.getDate()}`
  })
  
  const yData = data.map(item => item.yhsj ? parseFloat(item.yhsj) : null)

  const inControlData = yData.map((v, i) => data[i].skbz ? null : v)
  const oocData = yData.map((v, i) => data[i].skbz ? v : null)
  const ruleLabels = data.map(item => item.westgardRules || '')

  const series = [
    {
      name: '在控',
      type: 'line',
      data: inControlData,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: { color: '#409eff' },
      itemStyle: { color: '#67c23a' },
      connectNulls: true
    },
    {
      name: '失控',
      type: 'scatter',
      data: oocData,
      symbol: 'triangle',
      symbolSize: 14,
      itemStyle: { color: '#f56c6c', borderColor: '#c0392b', borderWidth: 2 },
      label: {
        show: true,
        position: 'top',
        formatter: (params) => ruleLabels[params.dataIndex] || '',
        fontSize: 10,
        color: '#f56c6c',
        fontWeight: 'bold'
      }
    }
  ]
  
  if (bz != null && bzc != null && !isNaN(bz) && !isNaN(bzc) && bzc > 0) {
    const lines = [
      { name: '靶值', offset: 0, color: '#000000', type: 'solid' },
      { name: '+1SD', offset: 1, color: '#999999', type: 'dashed' },
      { name: '-1SD', offset: -1, color: '#999999', type: 'dashed' },
      { name: '+2SD', offset: 2, color: '#e6a23c', type: 'solid' },
      { name: '-2SD', offset: -2, color: '#e6a23c', type: 'solid' },
      { name: '+3SD', offset: 3, color: '#f56c6c', type: 'dashed' },
      { name: '-3SD', offset: -3, color: '#f56c6c', type: 'dashed' }
    ]
    
    lines.forEach(l => {
      const yArr = xData.map(() => bz + l.offset * bzc)
      series.push({
        name: l.name,
        type: 'line',
        data: yArr,
        showSymbol: false,
        lineStyle: { type: l.type, color: l.color, width: 1 },
        label: { show: true, position: 'end', fontSize: 10, color: l.color }
      })
    })
  }
  
  const chartDom = document.getElementById('qcChart')
  if (!chartDom) return
  
  if (!qcChartInstance) {
    qcChartInstance = echarts.init(chartDom)
  }
  
  qcChartInstance.setOption({
    title: { 
      text: currentAnalysisProject.value?.xmmc ? `${currentAnalysisProject.value.xmmc} - Levey-Jennings质控图` : '质控趋势图',
      left: 'center', textStyle: { fontSize: 14 }
    },
    tooltip: { 
      trigger: 'axis',
      formatter: (params) => {
        let html = params[0] ? params[0].name + '<br/>' : ''
        params.forEach(p => {
          if (p.value == null) return
          const di = p.dataIndex
          const d = data[di]
          if (p.seriesName === '失控') {
            html += `<span style="color:#f56c6c;font-weight:bold">${p.seriesName}: ${p.value}</span>`
            if (d.westgardRules) html += ` (${d.westgardRules})`
            if (d.westgardMessages) html += `<br/><span style="font-size:11px;color:#999">${d.westgardMessages}</span>`
            html += '<br/>'
          } else if (p.seriesName === '在控') {
            html += `${p.seriesName}: ${p.value}<br/>`
          }
        })
        return html
      }
    },
    legend: { top: 30, selected: { '+1SD': false, '-1SD': false } },
    grid: { top: 70, left: 60, right: 30, bottom: 30 },
    xAxis: { type: 'category', data: xData },
    yAxis: { type: 'value', name: firstItem.xmdw || '' },
    series: series
  }, true)
}

// 监听趋势图数据变化
watch(chartData, (newData) => {
  if (newData.length > 0 && analysisSubTab.value === 'chart') {
    // 延迟等待DOM渲染
    setTimeout(() => {
      renderQcChart()
    }, 100)
  }
}, { deep: true })

// 监听tab切换
watch(analysisSubTab, (newTab) => {
  if (newTab === 'chart' && chartData.value.length > 0) {
    setTimeout(() => {
      renderQcChart()
    }, 100)
  }
})

const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  return d.toLocaleDateString('zh-CN')
}

const formatDateShort = (date) => {
  if (!date) return ''
  const d = new Date(date)
  return `${d.getMonth() + 1}/${d.getDate()}`
}

// ============ 失控处理 & Z分数图 ============
const outOfControlRecords = computed(() => analysisData.value.filter(r => r.skbz))
const oocHandling = ref('')
const qcEvalText = ref('')
let zScoreFullChartInstance = null

const calcSdOffset = (item) => {
  if (!item.yhsj || !item.target_bz || !item.target_bzc) return '-'
  const yhsj = parseFloat(item.yhsj)
  const bz = parseFloat(item.target_bz)
  const bzc = parseFloat(item.target_bzc)
  if (isNaN(yhsj) || isNaN(bz) || isNaN(bzc) || bzc === 0) return '-'
  return ((yhsj - bz) / bzc).toFixed(2) + 'SD'
}

const saveOocHandling = async () => {
  if (!analysisProjectFilter.value) return ElMessage.warning('请先选择质控项目')
  try {
    await saveProcessingRecord({
      zkxmid: analysisProjectFilter.value,
      zkcl: oocHandling.value,
      czydm_clr: '',
      ksrq: analysisBegDate.value || null,
      jsrq: analysisEndDate.value || null
    })
    ElMessage.success('保存成功')
  } catch (e) { ElMessage.error('保存失败') }
}

const saveQcEval = async () => {
  if (!analysisProductFilter.value) return ElMessage.warning('请先选择质控品')
  try {
    await addEvaluation({
      zkpid: analysisProductFilter.value,
      pjmd: '月度质控评价',
      pjjg: qcEvalText.value,
      pjjsyj: '',
      pjczy: ''
    })
    ElMessage.success('评价已保存')
  } catch (e) { ElMessage.error('保存失败') }
}

const loadProcessingRecords = async () => {
  if (!analysisProjectFilter.value) return
  try {
    const res = await fetchProcessingRecords({ zkxmid: analysisProjectFilter.value })
    const records = res.data || []
    if (records.length > 0 && records[0].zkcl) {
      oocHandling.value = records.map(r => r.zkcl).join('\n')
    }
  } catch (e) {}
}

const renderZScoreChart = async () => {
  if (!analysisProductFilter.value) {
    zScoreData.value = []
    return
  }
  try {
    const res = await fetchZScoreMulti({
      zkpid: analysisProductFilter.value,
      begDate: analysisBegDate.value || undefined,
      endDate: analysisEndDate.value || undefined
    })
    const multiData = res.data || []
    if (multiData.length === 0) {
      zScoreData.value = []
      return
    }
    const allDates = new Set()
    multiData.forEach(series => {
      (series.data || []).forEach(d => {
        if (d.syrq) allDates.add(formatDateShort(d.syrq))
      })
    })
    const xData = Array.from(allDates)
    const colors = ['#409eff', '#e6a23c', '#9b59b6']
    const seriesList = multiData.map((s, idx) => ({
      name: s.label || ('系列' + (idx + 1)),
      type: 'scatter',
      data: (s.data || []).map(d => [formatDateShort(d.syrq), Number(d.zscore || 0)]),
      symbolSize: 8,
      itemStyle: { color: colors[idx % colors.length] }
    }))
    seriesList.push({
      type: 'line',
      data: [],
      markLine: {
        silent: true,
        data: [
          { yAxis: 2, lineStyle: { color: '#e6a23c', type: 'dashed' }, label: { formatter: '+2SD' } },
          { yAxis: -2, lineStyle: { color: '#e6a23c', type: 'dashed' }, label: { formatter: '-2SD' } },
          { yAxis: 3, lineStyle: { color: '#f56c6c', type: 'dashed' }, label: { formatter: '+3SD' } },
          { yAxis: -3, lineStyle: { color: '#f56c6c', type: 'dashed' }, label: { formatter: '-3SD' } },
          { yAxis: 0, lineStyle: { color: '#000', type: 'solid' }, label: { formatter: '靶值' } }
        ]
      }
    })
    nextTick(() => {
      const dom = document.getElementById('zScoreFullChart')
      if (!dom) return
      if (!zScoreFullChartInstance) zScoreFullChartInstance = echarts.init(dom)
      zScoreFullChartInstance.setOption({
        title: { text: 'Z分数图（高/中/低浓度叠加）', left: 'center', textStyle: { fontSize: 14 } },
        tooltip: {
          trigger: 'item',
          formatter: p => p.seriesName ? `${p.seriesName}<br/>${p.data[0]}<br/>Z-score: ${Number(p.data[1]).toFixed(2)}` : ''
        },
        legend: { top: 30 },
        grid: { top: 70, left: 60, right: 30, bottom: 30 },
        xAxis: { type: 'category', data: xData },
        yAxis: { type: 'value', name: 'Z-score', min: -4, max: 4 },
        series: seriesList
      }, true)
    })
  } catch (e) {
    console.error('Z分数加载失败:', e)
  }
}

// ============ 汇总统计 ============
const cvTrendData = ref([])
const zScoreData = ref([])
const summaryStats = reactive({ total: 0, valid: 0, invalid: 0, mean_val: 0, sd_val: 0, cv_val: 0, min_val: 0, max_val: 0 })
let cvTrendChart = null, zScoreChart = null

const formatNum = (v) => {
  if (v == null || v === '') return '-'
  return Number(v).toFixed(2)
}

const inControlRate = computed(() => {
  const total = summaryStats.total || 0
  if (total === 0) return '0.0'
  const valid = summaryStats.valid || 0
  return ((valid / total) * 100).toFixed(1)
})

const inControlColor = computed(() => {
  const rate = parseFloat(inControlRate.value)
  if (rate >= 95) return '#67c23a'
  if (rate >= 80) return '#e6a23c'
  return '#f56c6c'
})

const loadSummaryData = async () => {
  try {
    const params = {}
    if (analysisProjectFilter.value) params.zkxmid = analysisProjectFilter.value
    if (analysisProductFilter.value) params.zkpid = analysisProductFilter.value
    if (analysisBegDate.value) params.begDate = analysisBegDate.value
    if (analysisEndDate.value) params.endDate = analysisEndDate.value

    const [statsRes, cvRes, zRes] = await Promise.all([
      axios.get('/api/qc/stats', { params }),
      axios.get('/api/qc/cv-trend', { params }),
      axios.get('/api/qc/z-score', { params })
    ])
    const statsData = statsRes.data?.data || statsRes.data || {}
    Object.assign(summaryStats, statsData)
    cvTrendData.value = cvRes.data?.data || cvRes.data || []
    zScoreData.value = zRes.data?.data || zRes.data || []
    await nextTick()
    renderSummaryCharts()
  } catch (e) { console.error(e) }
}

const renderSummaryCharts = () => {
  const cvDom = document.getElementById('cvTrendChart')
  if (cvDom && cvTrendData.value.length > 0) {
    if (!cvTrendChart) cvTrendChart = echarts.init(cvDom)
    cvTrendChart.setOption({
      title: { text: 'CV趋势(按月)', left: 'center', textStyle: { fontSize: 13 } },
      tooltip: { trigger: 'axis', formatter: p => `${p[0].name}<br/>CV: ${p[0].value}%<br/>SD: ${Number(cvTrendData.value[p[0].dataIndex]?.sd || 0).toFixed(4)}<br/>均值: ${Number(cvTrendData.value[p[0].dataIndex]?.mean || 0).toFixed(4)}` },
      grid: { left: 50, right: 20, top: 40, bottom: 30 },
      xAxis: { type: 'category', data: cvTrendData.value.map(r => r.month) },
      yAxis: { type: 'value', name: 'CV%' },
      series: [{ type: 'line', data: cvTrendData.value.map(r => Number(r.cv || 0).toFixed(2)), smooth: true, itemStyle: { color: '#409eff' }, areaStyle: { color: 'rgba(64,158,255,0.1)' } }]
    })
  }
  const zDom = document.getElementById('zScoreChart')
  if (zDom && zScoreData.value.length > 0) {
    if (!zScoreChart) zScoreChart = echarts.init(zDom)
    zScoreChart.setOption({
      title: { text: 'Z-Score散点图', left: 'center', textStyle: { fontSize: 13 } },
      tooltip: { trigger: 'item', formatter: p => `${p.data[0]}<br/>Z-score: ${Number(p.data[1]).toFixed(2)}` },
      grid: { left: 50, right: 20, top: 40, bottom: 30 },
      xAxis: { type: 'category', data: zScoreData.value.map(r => r.syrq ? r.syrq.toString().substring(0, 10) : ''), axisLabel: { rotate: 30, fontSize: 10 } },
      yAxis: { type: 'value', name: 'Z-score', min: -4, max: 4 },
      series: [
        { type: 'scatter', data: zScoreData.value.map(r => {
          const z = Number(r.zscore || 0)
          return { value: [r.syrq ? r.syrq.toString().substring(0, 10) : '', z], itemStyle: { color: Math.abs(z) > 2 ? '#f56c6c' : '#409eff' } }
        }), symbolSize: 6 },
        { type: 'line', markLine: { silent: true, data: [
          { yAxis: 2, lineStyle: { color: '#e6a23c', type: 'dashed' }, label: { formatter: '+2s' } },
          { yAxis: -2, lineStyle: { color: '#e6a23c', type: 'dashed' }, label: { formatter: '-2s' } },
          { yAxis: 3, lineStyle: { color: '#f56c6c', type: 'dashed' }, label: { formatter: '+3s' } },
          { yAxis: -3, lineStyle: { color: '#f56c6c', type: 'dashed' }, label: { formatter: '-3s' } }
        ] } }
      ]
    })
  }
}

const doQcExport = () => {
  const params = []
  if (analysisProductFilter.value) params.push(`zkpid=${analysisProductFilter.value}`)
  if (analysisProjectFilter.value) params.push(`zkxmid=${analysisProjectFilter.value}`)
  if (analysisBegDate.value) params.push(`begDate=${analysisBegDate.value}`)
  if (analysisEndDate.value) params.push(`endDate=${analysisEndDate.value}`)
  window.open(`/api/qc/export-analysis?${params.join('&')}`, '_blank')
}

// ============ 初始化 ============
onMounted(() => {
  loadProducts()
  loadInstruments()
  loadAvailableReagents()
  loadEvaluations()
  loadAnalysisProducts()
  loadRuleSets()
  loadRuleTemplates()
  loadLotChanges()
})
</script>

<style scoped>
.qc-management {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  min-height: 0;
  overflow: hidden;
  width: 100%;
  box-sizing: border-box;
}

.page-header {
  padding: 15px 20px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
}

.page-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.qc-tabs {
  display: flex;
  background: #fff;
  padding: 0 20px;
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
}

.qc-tab {
  padding: 12px 20px;
  border: none;
  background: none;
  cursor: pointer;
  font-size: 14px;
  color: #606266;
  border-bottom: 2px solid transparent;
  transition: all 0.3s;
}

.qc-tab:hover {
  color: #409eff;
}

.qc-tab.active {
  color: #409eff;
  border-bottom-color: #409eff;
}

.qc-tab.disabled {
  color: #c0c4cc;
  cursor: not-allowed;
}

.tab-content {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 20px;
}

.qc-chart-tab {
  height: calc(100vh - 180px);
  min-height: 560px;
  padding: 0;
  overflow: hidden;
}

/* 三栏布局 - 自适应 */
.qc-setup-main {
  display: grid;
  grid-template-columns: 280px 1fr 260px;
  gap: 15px;
  height: calc(100vh - 180px);
  min-height: 0;
  width: 100%;
  box-sizing: border-box;
}

@media (max-width: 1200px) {
  .qc-setup-main {
    grid-template-columns: 220px 1fr 220px;
  }
}

@media (max-width: 900px) {
  .qc-setup-main {
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr auto;
  }
}

.qc-setup-main .sm-panel {
  min-width: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.sm-panel {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.05);
}

.sm-panel-header {
  padding: 12px 15px;
  border-bottom: 1px solid #f0f0f0;
  font-weight: 600;
  font-size: 14px;
  color: #303133;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sm-panel-body {
  flex: 1;
  overflow: auto;
  padding: 15px;
}

/* 搜索栏 */
.search-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 15px;
}

.search-bar input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  font-size: 13px;
}

.search-bar input:focus {
  border-color: #409eff;
  outline: none;
}

/* 列表项 */
.list-container {
  flex: 1;
  overflow: auto;
}

.list-item {
  padding: 12px;
  border: 1px solid #f0f0f0;
  border-radius: 6px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.list-item:hover {
  border-color: #409eff;
  background: #f5f7fa;
}

.list-item.selected {
  border-color: #409eff;
  background: #ecf5ff;
}

.item-main {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.item-title {
  font-weight: 500;
  color: #303133;
}

.item-sub {
  font-size: 12px;
  color: #909399;
}

.item-tags {
  display: flex;
  gap: 5px;
}

.tag-active {
  font-size: 11px;
  color: #67c23a;
  background: #f0f9eb;
  padding: 2px 8px;
  border-radius: 3px;
}

.tag-inactive {
  font-size: 11px;
  color: #909399;
  background: #f4f4f5;
  padding: 2px 8px;
  border-radius: 3px;
}

.empty-tip {
  text-align: center;
  color: #909399;
  padding: 40px 0;
  font-size: 14px;
}

/* 中间Tab */
.center-tabs {
  display: flex;
  border-bottom: 1px solid #f0f0f0;
}

.center-tab {
  flex: 1;
  padding: 10px;
  border: none;
  background: none;
  cursor: pointer;
  font-size: 13px;
  color: #606266;
  border-bottom: 2px solid transparent;
}

.center-tab:hover {
  color: #409eff;
}

.center-tab.active {
  color: #409eff;
  border-bottom-color: #409eff;
}

.bottle-section .section-header {
  margin-bottom: 10px;
}

.bottle-item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 14px 0 8px;
  padding: 8px 10px;
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  color: #606266;
  font-size: 13px;
}

.bottle-item-head span:last-child {
  color: #909399;
  font-size: 12px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  font-size: 13px;
  color: #606266;
}

/* 数据表格 */
.data-table {
  width: 100%;
  min-width: 0;
  border-collapse: collapse;
  font-size: 13px;
}

.data-table th {
  background: #f5f7fa;
  padding: 10px 8px;
  text-align: left;
  font-weight: 500;
  color: #606266;
  border-bottom: 1px solid #ebeef5;
}

.data-table td {
  padding: 10px 8px;
  border-bottom: 1px solid #ebeef5;
  color: #303133;
}

.data-table tr:hover {
  background: #f5f7fa;
}

.project-inline-table td {
  padding: 6px 8px;
  vertical-align: middle;
}

.project-inline-table {
  min-width: 920px;
}

.project-inline-control {
  width: 100%;
  min-width: 86px;
}

.qualitative-inline-editor {
  min-width: 220px;
}

.qualitative-order-list {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 5px;
}

.qualitative-order-item {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 1px 4px;
  border: 1px solid #dcdfe6;
  border-radius: 3px;
  background: #fff;
  font-size: 12px;
}

.qualitative-order-index {
  min-width: 14px;
  color: #909399;
  text-align: right;
}

.qualitative-order-value {
  color: #303133;
}

.qualitative-order-btn {
  width: 18px;
  height: 18px;
  padding: 0;
  border: 0;
  background: transparent;
  color: #409eff;
  cursor: pointer;
}

.qualitative-order-btn:disabled {
  color: #c0c4cc;
  cursor: not-allowed;
}

.project-action-cell {
  white-space: nowrap;
}

.project-save-state {
  display: inline-block;
  min-width: 42px;
  margin-right: 6px;
  color: #67c23a;
  font-size: 12px;
}

.data-table .row-danger {
  background: #fef0f0;
}

.inline-input {
  width: 70px;
  padding: 4px 8px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  font-size: 12px;
}

.result-cell {
  font-weight: 600;
  color: #409eff;
}

.empty-cell {
  text-align: center;
  color: #909399;
  padding: 30px 0;
}

/* 右侧操作 */
.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 20px;
}

.action-buttons .el-button {
  width: 100%;
}

.product-info h4 {
  font-size: 13px;
  color: #303133;
  margin: 0 0 10px 0;
  padding-bottom: 10px;
  border-bottom: 1px solid #f0f0f0;
}

.info-row {
  display: flex;
  margin-bottom: 8px;
  font-size: 12px;
}

.info-row label {
  width: 50px;
  color: #909399;
}

.info-row span {
  flex: 1;
  color: #606266;
}

/* 规则设置 */
.rules-list {
  margin-top: 10px;
}

.rule-item {
  margin-bottom: 20px;
}

.rule-label {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 10px;
  display: block;
}

.rule-checkboxes {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.rule-checkboxes label {
  font-size: 12px;
  color: #606266;
  cursor: pointer;
}

.rule-inputs {
  display: flex;
  gap: 15px;
}

.rule-inputs span {
  font-size: 12px;
  color: #606266;
}

.form-actions {
  margin-top: 20px;
  padding-top: 15px;
  border-top: 1px solid #f0f0f0;
}

/* 质控录入 */
.qc-entry-main, .qc-analysis-main {
  height: calc(100vh - 180px);
  display: flex;
  flex-direction: column;
  min-height: 0;
  width: 100%;
  box-sizing: border-box;
}

.analysis-chart-wrapper {
  display: flex;
  gap: 15px;
  min-height: 0;
  flex: 1;
}

.chart-area {
  flex: 3;
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  min-width: 0;
}

.ooc-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 250px;
  max-width: 350px;
}

.ooc-section {
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  flex: 1;
  min-height: 0;
  overflow: auto;
}

.ooc-section .data-table {
  font-size: 12px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 15px;
  flex-wrap: wrap;
  flex-shrink: 0;
  width: 100%;
  box-sizing: border-box;
}

.filter-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-group label {
  font-size: 13px;
  color: #606266;
}

.filter-group select,
.filter-group input {
  padding: 6px 10px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  font-size: 13px;
}

.entry-content,
.analysis-content {
  flex: 1;
  min-height: 0;
  background: #fff;
  border-radius: 8px;
  overflow: auto;
  padding: 15px;
}

/* 质控分析 */
.stats-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
  margin-bottom: 15px;
  flex-shrink: 0;
}

@media (max-width: 768px) {
  .stats-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

.stat-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
}

.stat-card.success {
  background: linear-gradient(135deg, #67c23a 0%, #85ce61 100%);
}

.stat-card.danger {
  background: linear-gradient(135deg, #f56c6c 0%, #f78989 100%);
}

.stat-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
}

.stat-card.success .stat-label,
.stat-card.danger .stat-label {
  color: rgba(255,255,255,0.8);
}

.stat-value {
  font-size: 28px;
  font-weight: 600;
  color: #303133;
}

.stat-card.success .stat-value,
.stat-card.danger .stat-value {
  color: #fff;
}

.analysis-tabs {
  display: flex;
  border-bottom: 1px solid #e4e7ed;
  margin-bottom: 15px;
}

.analysis-tabs button {
  padding: 10px 20px;
  border: none;
  background: none;
  cursor: pointer;
  font-size: 14px;
  color: #606266;
  border-bottom: 2px solid transparent;
}

.analysis-tabs button:hover {
  color: #409eff;
}

.analysis-tabs button.active {
  color: #409eff;
  border-bottom-color: #409eff;
}

/* 趋势图 */
.chart-container {
  padding: 20px;
  min-height: 300px;
  overflow: auto;
}

.chart-header {
  text-align: center;
  margin-bottom: 20px;
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.lj-chart {
  position: relative;
  height: 300px;
  min-width: 400px;
  border-left: 2px solid #303133;
  border-bottom: 2px solid #303133;
  margin: 20px 40px 40px 60px;
  overflow-x: auto;
}

.chart-y-axis {
  position: absolute;
  left: -60px;
  top: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  font-size: 11px;
  color: #909399;
}

.control-lines {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.line {
  position: absolute;
  width: 100%;
  font-size: 10px;
  color: #909399;
}

.line-3s { border-top: 1px dashed #f56c6c; }
.line-2s { border-top: 1px dashed #e6a23c; }
.line-1s { border-top: 1px dashed #409eff; }
.line-mean { border-top: 1px solid #67c23a; }
.line--1s { border-top: 1px dashed #409eff; }
.line--2s { border-top: 1px dashed #e6a23c; }
.line--3s { border-top: 1px dashed #f56c6c; }

.data-points {
  position: relative;
  width: 100%;
  height: 100%;
}

.data-point {
  position: absolute;
  width: 8px;
  height: 8px;
  background: #67c23a;
  border-radius: 50%;
  transform: translate(-50%, -50%);
}

.data-point.out-control {
  background: #f56c6c;
}

.chart-x-axis {
  display: flex;
  justify-content: space-between;
  margin-top: 10px;
  font-size: 10px;
  color: #909399;
}

/* 禁用提示 */
.disabled-content {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}

.disabled-tip {
  text-align: center;
  color: #909399;
}

.tip-icon {
  font-size: 48px;
  margin-bottom: 15px;
}

.disabled-tip p {
  font-size: 16px;
}

/* 文本样式 */
.text-success { color: #67c23a; }
.text-danger { color: #f56c6c; }
.text-warning { color: #e6a23c; }
.text-info { color: #409eff; }
.bold { font-weight: 600; }

/* 质控规则套布局 */
.rule-template-row {
  display: flex;
  gap: 8px;
  width: 100%;
}
.rule-template-row .el-select {
  flex: 1;
}
.rule-dict-toolbar {
  display: flex;
  gap: 8px;
  align-items: center;
}
.reagent-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}
.qc-rules-layout {
  display: flex;
  gap: 12px;
  align-items: stretch;
  min-height: 0;
  height: 100%;
}
.qc-rules-layout .qc-ruleset-list {
  width: 280px;
  flex: 0 0 280px;
  display: flex;
  flex-direction: column;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background: #fff;
  min-height: 0;
}
.qc-rules-layout .qc-rule-detail {
  flex: 1;
  display: flex;
  flex-direction: column;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background: #fff;
  min-height: 0;
  overflow: auto;
}
.qc-rules-layout .section-header.compact {
  padding: 8px 10px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

/* 换批管理 */
.lot-change-tab {
  padding: 12px;
  box-sizing: border-box;
  min-height: 0;
}
.lot-filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 18px;
  align-items: center;
  margin-bottom: 10px;
  padding: 10px 12px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background: #fff;
}
.lot-filter-field {
  display: flex;
  align-items: center;
  gap: 8px;
}
.lot-filter-field label {
  color: #606266;
  font-size: 13px;
  white-space: nowrap;
}
.lot-table-head,
.lot-item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 10px 0 8px;
  color: #303133;
  font-size: 14px;
  font-weight: 600;
}
.lot-item-head {
  margin-top: 16px;
}
.lot-tip {
  color: #909399;
  font-size: 12px;
  font-weight: 400;
}
.lot-arrow {
  margin: 0 6px;
  color: #909399;
}

.project-picker-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.project-picker-count {
  color: #409eff;
  font-size: 13px;
  white-space: nowrap;
}
</style>
