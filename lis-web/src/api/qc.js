import axios from 'axios'

// 质控品管理
export function fetchQcProducts(params) {
  return axios.get('/api/qc/products', { params })
}

export function getQcProduct(zkpid) {
  return axios.get(`/api/qc/products/${zkpid}`)
}

export function addQcProduct(data) {
  return axios.post('/api/qc/products', data)
}

export function updateQcProduct(zkpid, data) {
  return axios.put(`/api/qc/products/${zkpid}`, data)
}

export function deleteQcProduct(zkpid) {
  return axios.delete(`/api/qc/products/${zkpid}`)
}

// 质控品可用仪器
export function fetchQcInstruments() {
  return axios.get('/api/qc/instruments')
}

// 质控试剂
export function fetchQcReagents(params) {
  return axios.get('/api/qc/reagents', { params })
}

export function addQcReagent(data) {
  return axios.post('/api/qc/reagents', data)
}

export function updateQcReagent(sjid, data) {
  return axios.put(`/api/qc/reagents/${sjid}`, data)
}

export function deleteQcReagent(sjid) {
  return axios.delete(`/api/qc/reagents/${sjid}`)
}

// 质控品/试剂换批管理
export function fetchQcLotChanges(params) {
  return axios.get('/api/qc/lot-changes', { params })
}

export function getQcLotChange(changeId) {
  return axios.get(`/api/qc/lot-changes/${changeId}`)
}

export function addQcLotChange(data) {
  return axios.post('/api/qc/lot-changes', data)
}

export function updateQcLotChange(changeId, data) {
  return axios.put(`/api/qc/lot-changes/${changeId}`, data)
}

export function deleteQcLotChange(changeId) {
  return axios.delete(`/api/qc/lot-changes/${changeId}`)
}

export function submitQcLotChange(changeId, data = {}) {
  return axios.post(`/api/qc/lot-changes/${changeId}/submit`, data)
}

export function reviewQcLotChange(changeId, data) {
  return axios.post(`/api/qc/lot-changes/${changeId}/review`, data)
}

export function activateQcLotChange(changeId, data = {}) {
  return axios.post(`/api/qc/lot-changes/${changeId}/activate`, data)
}

export function fetchQcLotVersions(params) {
  return axios.get('/api/qc/lot-versions', { params })
}

// 质控瓶信息（按瓶维护批次、开瓶日期、失效日期和启停状态）
export function fetchQcBottles(params) {
  return axios.get('/api/qc/bottles', { params })
}

export function getQcBottle(bottleId) {
  return axios.get(`/api/qc/bottles/${bottleId}`)
}

export function addQcBottle(data) {
  return axios.post('/api/qc/bottles', data)
}

export function updateQcBottle(bottleId, data) {
  return axios.put(`/api/qc/bottles/${bottleId}`, data)
}

export function deleteQcBottle(bottleId) {
  return axios.delete(`/api/qc/bottles/${bottleId}`)
}

export function activateQcBottle(bottleId, data = {}) {
  return axios.post(`/api/qc/bottles/${bottleId}/activate`, data)
}

export function stopQcBottle(bottleId, data = {}) {
  return axios.post(`/api/qc/bottles/${bottleId}/stop`, data)
}

// 日常质控结果
export function fetchDailyResults(params) {
  return axios.get('/api/qc/daily-results', { params })
}

export function addDailyResult(data) {
  return axios.post('/api/qc/daily-results', data)
}

export function updateDailyResult(id, data) {
  return axios.put(`/api/qc/daily-results/${id}`, data)
}

export function deleteDailyResult(id) {
  return axios.delete(`/api/qc/daily-results/${id}`)
}

// 质控评价
export function fetchEvaluations(params) {
  return axios.get('/api/qc/evaluations', { params })
}

export function addEvaluation(data) {
  return axios.post('/api/qc/evaluations', data)
}

export function deleteEvaluation(id) {
  return axios.delete(`/api/qc/evaluations/${id}`)
}

// 质控项目管理
export function fetchQcProjects(zkpid) {
  return axios.get('/api/qc/projects', { params: { zkpid } })
}

export function updateQcProject(zkxmid, data) {
  return axios.put(`/api/qc/projects/${zkxmid}`, data)
}

export function addQcProject(data) {
  return axios.post('/api/qc/projects', data)
}

export function addQcProjects(data) {
  return axios.post('/api/qc/projects/batch', data)
}

export function deleteQcProject(id) {
  return axios.delete(`/api/qc/projects/${id}`)
}

// 可用的检验项目（未绑定到该质控品的）
export function fetchAvailableProjects(zkpid, sbDjid) {
  return axios.get('/api/qc/available-projects', { params: { zkpid, sbDjid } })
}

// 质控分析（带失控判断）
export function fetchQcAnalysis(params) {
  return axios.get('/api/qc/analysis', { params })
}

// 失控处理记录
export function fetchProcessingRecords(params) {
  return axios.get('/api/qc/processing-records', { params })
}

export function saveProcessingRecord(data) {
  return axios.post('/api/qc/processing-records', data)
}

// 质控原始数据
export function fetchQcData(params) {
  return axios.get('/api/qc/qc-data', { params })
}

// Z分数多项目叠加（高/中/低浓度）
export function fetchZScoreMulti(params) {
  return axios.get('/api/qc/z-score-multi', { params })
}

// 所有检验项目
export function fetchAllProjects() {
  return axios.get('/api/qc/all-projects')
}
// ==================== 质控规则套 ====================
export function fetchRuleSets() {
  return axios.get('/api/qc/rule-sets')
}

export function addRuleSet(data) {
  return axios.post('/api/qc/rule-sets', data)
}

export function updateRuleSet(gztid, data) {
  return axios.put(`/api/qc/rule-sets/${gztid}`, data)
}

export function deleteRuleSet(gztid) {
  return axios.delete(`/api/qc/rule-sets/${gztid}`)
}

export function fetchRuleSetRules(gztid) {
  return axios.get(`/api/qc/rule-sets/${gztid}/rules`)
}

export function addRuleSetRule(gztid, data) {
  return axios.post(`/api/qc/rule-sets/${gztid}/rules`, data)
}

export function updateRuleSetRule(gzid, data) {
  return axios.put(`/api/qc/rules/${gzid}`, data)
}

export function deleteRuleSetRule(gzid) {
  return axios.delete(`/api/qc/rules/${gzid}`)
}

export function fetchRuleTemplates() {
  return axios.get('/api/qc/rule-templates')
}

export function fetchRuleDictionary() {
  return axios.get('/api/qc/rule-dict')
}

export function addRuleDictionary(data) {
  return axios.post('/api/qc/rule-dict', data)
}

export function deleteRuleDictionary(djid) {
  return axios.delete(`/api/qc/rule-dict/${djid}`)
}

// 常规检验：生成当前仪器的质控品样本
export function generateQcSamples(data) {
  return axios.post('/api/qc/samples/generate', data)
}

// 常规检验：将质控样本结果生成到质控图
export function generateQcResults(brxxId) {
  return axios.post(`/api/qc/samples/${brxxId}/generate-results`)
}
