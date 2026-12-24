import axios from 'axios'

export function fetchReportReviewList(data) {
  return axios.post('/api/report-review/list', data)
}

export function fetchReportReviewOptions() {
  return axios.get('/api/report-review/options')
}

export function fetchReportReviewDetail(id) {
  return axios.get(`/api/report-review/detail/${id}`)
}

export function fetchReportReviewResults(id, params) {
  return axios.get(`/api/report-review/results/${id}`, { params })
}

export function fetchReportReviewProcess(id) {
  return axios.get(`/api/report-review/process/${id}`)
}

export function fetchReportReviewHistory(id) {
  return axios.get(`/api/report-review/history/${id}`)
}

export function fetchPatientHistory(id) {
  return axios.get(`/api/report-review/patient-history/${id}`)
}

export function submitReportReview(id, data) {
  return axios.post(`/api/report-review/review/${id}`, data)
}

export function fetchAiInterpretation(id) {
  return axios.get(`/api/report-review/ai/${id}`)
}

export function createReportPdf(brxxIds) {
  return axios.post('/api/report/mergeToPdf', { brxxIds })
}
