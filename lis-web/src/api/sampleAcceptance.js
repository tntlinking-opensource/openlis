import axios from 'axios'

export function scanAcceptanceSample(barcode) {
  return axios.get('/api/sample-acceptance/scan', { params: { barcode } })
}

export function receiveSample(data) {
  return axios.post('/api/sample-acceptance/receive', data)
}

export function fetchAcceptedSamples(params) {
  return axios.get('/api/sample-acceptance/accepted-list', { params })
}

export function fetchReceiveList(params) {
  return axios.get('/api/sample-acceptance/receive-list', { params })
}

export function fetchSentOutSamples(params) {
  return axios.get('/api/sample-acceptance/sent-out-list', { params })
}

export function cancelReceiveSamples(data) {
  return axios.post('/api/sample-acceptance/cancel-receive', data)
}

export function rejectAcceptanceSample(data) {
  return axios.post('/api/sample-acceptance/reject', data)
}

export function rejectAcceptanceSamples(data) {
  return axios.post('/api/sample-acceptance/reject-batch', data)
}

export function fetchRejectedSamples(params) {
  return axios.get('/api/sample-acceptance/rejected-list', { params })
}

export function fetchRejectPhoto(rejectId) {
  return axios.get(`/api/sample-acceptance/reject-photo/${rejectId}`)
}

export function fetchSampleInstrumentRoutes(sampleId) {
  return axios.get(`/api/sample-acceptance/routes/${sampleId}`)
}

export function fetchAcceptanceOptions() {
  return axios.get('/api/sample-acceptance/options')
}
