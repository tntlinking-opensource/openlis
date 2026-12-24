import axios from 'axios'

export function fetchPatientApplications(params) {
  return axios.get('/api/patient-application/list', { params })
}

export function savePatientApplication(data) {
  return axios.post('/api/patient-application/save', data)
}

export function deletePatientApplication(id) {
  return axios.delete(`/api/patient-application/${id}`)
}

export function fetchPatientApplicationItems(applicationId) {
  return axios.get(`/api/patient-application/${applicationId}/items`)
}

export function addPatientApplicationItems(applicationId, comboIds) {
  return axios.post(`/api/patient-application/${applicationId}/items`, { comboIds })
}

export function deletePatientApplicationItem(itemId) {
  return axios.delete(`/api/patient-application/items/${itemId}`)
}

export function updateItemPrintBarcode(itemId, enabled) {
  return axios.put(`/api/patient-application/items/${itemId}/print-barcode`, { enabled })
}

export function fetchPatientApplicationCombos(params) {
  return axios.get('/api/patient-application/combos', { params })
}

export function fetchPatientApplicationComboCategories() {
  return axios.get('/api/patient-application/combo-categories')
}
