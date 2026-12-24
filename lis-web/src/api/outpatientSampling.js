import axios from 'axios'

export function fetchOutpatientOptions() {
  return axios.get('/api/outpatient-sampling/options')
}

export function fetchOutpatientSamplingList(params) {
  return axios.get('/api/outpatient-sampling/list', { params })
}

export function fetchOutpatientSamplingItems(params) {
  return axios.get('/api/outpatient-sampling/items', { params })
}

export function syncOutpatientApplications() {
  return axios.post('/api/outpatient-sampling/sync')
}

export function sampleOutpatientItems(data) {
  return axios.post('/api/outpatient-sampling/sample-items', data)
}

export function scanOutpatientSample(barcode) {
  return axios.get('/api/outpatient-sampling/scan', { params: { barcode } })
}

export function markOutpatientSampled(data) {
  return axios.post('/api/outpatient-sampling/sampling', data)
}

export function modifyOutpatientRegistration(sampleId, data) {
  return axios.put(`/api/outpatient-sampling/${sampleId}/registration`, data)
}

export function dispatchOutpatientSamples(data) {
  return axios.post('/api/outpatient-sampling/dispatch', data)
}

export function printOutpatientReport(sampleId, params) {
  return axios.post(`/api/sample/print/${sampleId}`, null, { params })
}

export function printOutpatientReports(data) {
  return axios.post('/api/sample/batch/print', data)
}

export function fetchOutpatientDetails(sampleId) {
  return axios.get(`/api/outpatient-sampling/${sampleId}/details`)
}
