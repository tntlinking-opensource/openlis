import axios from 'axios'

export function verifyReviewer(data) {
  return axios.post('/api/auth/verify-reviewer', data)
}
