import axios from 'axios'

export function fetchDoctorReportPatients(data) {
  return axios.post('/api/doctor-report/patients', data)
}

export function fetchPatientReports(data) {
  return axios.post('/api/doctor-report/reports', data)
}

export function fetchDoctorReportResults(id, params) {
  return axios.get(`/api/doctor-report/reports/${id}/results`, { params })
}

export function fetchDoctorReportPreview(id) {
  return axios.get(`/api/doctor-report/reports/${id}/preview`)
}

export function fetchDoctorReportOptions() {
  return axios.get('/api/doctor-report/options')
}

export function fetchHisDoctorReport(params) {
  return axios.get('/api/open/his/report/by-order-item', { params })
}
