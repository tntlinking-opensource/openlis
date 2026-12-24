import axios from 'axios'

export function fetchInpatientOptions() {
  return axios.get('/api/inpatient-sampling/options')
}

export function fetchInpatientApplications(params) {
  return axios.get('/api/inpatient-sampling/applications', { params })
}

export function fetchInpatientSamplingItems(params) {
  return axios.get('/api/inpatient-sampling/items', { params })
}

export function sampleInpatientItems(data) {
  return axios.post('/api/inpatient-sampling/sample-items', data)
}

export function prepareInpatientBarcodes(data) {
  return axios.post('/api/inpatient-sampling/prepare-barcodes', data)
}

export function fetchSamplingApplications(params) {
  return axios.get('/api/inpatient-sampling/sampling-applications', { params })
}

export function syncInpatientApplications(data = {}) {
  return axios.post('/api/inpatient-sampling/sync', data)
}

export function printInpatientBarcodes(ids) {
  return axios.post(
    '/api/inpatient-sampling/print-barcodes',
    { ids },
    { responseType: 'blob' }
  )
}

export function registerInpatientSampling(id, data) {
  return axios.post(`/api/inpatient-sampling/${id}/register`, data)
}

export function registerInpatientSample(sampleId, data) {
  return axios.post(`/api/inpatient-sampling/samples/${sampleId}/register`, data)
}

export function registerInpatientSamples(sampleIds, data) {
  return axios.post('/api/inpatient-sampling/samples/register-batch', { sampleIds, ...data })
}

export function scanRegisterInpatientSampling(data) {
  return axios.post('/api/inpatient-sampling/scan-register', data)
}

export function modifyInpatientRegistration(id, data) {
  return axios.put(`/api/inpatient-sampling/${id}/registration`, data)
}

export function modifyInpatientSampleRegistration(sampleId, data) {
  return axios.put(`/api/inpatient-sampling/samples/${sampleId}/registration`, data)
}

export function splitInpatientTubes(id, tubeCount) {
  return axios.post(`/api/inpatient-sampling/${id}/split-tubes`, { tubeCount })
}

export function appendInpatientItems(id, items) {
  return axios.post(`/api/inpatient-sampling/${id}/items`, { items })
}

export function fetchInpatientReport(id) {
  return axios.get(`/api/inpatient-sampling/${id}/report`)
}

export function fetchInpatientSampleReport(sampleId) {
  return axios.get(`/api/inpatient-sampling/samples/${sampleId}/report`)
}
