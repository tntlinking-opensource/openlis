import axios from 'axios'

export function fetchInterfaceDataSources(params) {
  return axios.get('/api/interface/datasources', { params })
}

export function saveInterfaceDataSource(data) {
  return axios.post('/api/interface/datasources/save', data)
}

export function deleteInterfaceDataSource(id) {
  return axios.delete(`/api/interface/datasources/${id}`)
}

export function testInterfaceDataSource(id) {
  return axios.post(`/api/interface/datasources/${id}/test`)
}

export function testInterfaceDataSourceConfig(data) {
  return axios.post('/api/interface/datasources/test', data)
}

export function searchHisCombos(params) {
  return axios.get('/api/interface/combos/search', { params })
}

export function fetchInterfaceMirrorData(type, params) {
  return axios.get(`/api/interface/mirror/${type}`, { params })
}

export function fetchInterfaceCandidates(type, params) {
  return axios.get(`/api/interface/candidates/${type}`, { params })
}

export function syncInterfaceMirrorData(type, data) {
  return axios.post(`/api/interface/mirror/${type}/sync`, data)
}

export function saveInterfaceMirrorData(type, data) {
  return axios.post(`/api/interface/mirror/${type}/save`, data)
}

export function deleteInterfaceMirrorData(type, id) {
  return axios.delete(`/api/interface/mirror/${type}/${id}`)
}

export function fetchInterfaceTasks(params) {
  return axios.get('/api/interface/tasks', { params })
}

export function saveInterfaceTask(data) {
  return axios.post('/api/interface/tasks/save', data)
}

export function toggleInterfaceTask(id, enabled) {
  return axios.post(`/api/interface/tasks/${id}/toggle`, null, { params: { enabled } })
}

export function runInterfaceTask(id) {
  return axios.post(`/api/interface/tasks/${id}/run`)
}

export function deleteInterfaceTask(id) {
  return axios.delete(`/api/interface/tasks/${id}`)
}

export function fetchInterfaceSyncConfigs(params) {
  return axios.get('/api/interface/sync-configs', { params })
}

export function saveInterfaceSyncConfig(data) {
  return axios.post('/api/interface/sync-configs/save', data)
}

export function fetchInterfaceOrderRetries(params) {
  return axios.get('/api/interface/order-retries', { params })
}

export function retryInterfaceOrder(id) {
  return axios.post(`/api/interface/order-retries/${id}/retry`)
}

export function ignoreInterfaceOrder(id) {
  return axios.post(`/api/interface/order-retries/${id}/ignore`)
}

export function fetchInterfaceTaskLogs(params) {
  return axios.get('/api/interface/logs/tasks', { params })
}

export function fetchInterfaceSyncLogs(params) {
  return axios.get('/api/interface/logs/sync', { params })
}
