import axios from 'axios'

export function fetchCollectDataOptions() {
  return axios.get('/api/query/collect/options')
}

export function fetchCollectDataList(params) {
  return axios.get('/api/query/collect/list', { params })
}

export function fetchCollectDataDetail(detailId) {
  return axios.get(`/api/query/collect/detail/${detailId}`)
}

export function fetchUnboundCollectorResults(params) {
  return axios.get('/api/collector/unbound', { params })
}

export function bindUnboundCollectorResult(cjid, payload) {
  return axios.post(`/api/collector/unbound/${cjid}/bind`, payload)
}

export function fetchUnboundCollectorDetail(cjid) {
  return axios.get(`/api/collector/unbound/${cjid}`)
}

export function unbindCollectorSample(brxxId, payload) {
  return axios.post(`/api/collector/sample/${brxxId}/unbind`, payload)
}

export function deleteUnboundCollectorResult(cjid) {
  return axios.delete(`/api/collector/unbound/${cjid}`)
}

export function fetchCollectorSampleImages(brxxId) {
  return axios.get(`/api/collector/sample/${brxxId}/images`)
}
