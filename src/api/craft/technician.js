import request from '@/utils/request'

export function listTechnician(query) {
  return request({ url: '/craft/technician/list', method: 'get', params: query })
}

export function listTechnicianOptions() {
  return request({ url: '/craft/technician/options', method: 'get' })
}

export function addTechnician(data) {
  return request({ url: '/craft/technician', method: 'post', data })
}

export function updateTechnician(data) {
  return request({ url: '/craft/technician', method: 'put', data })
}

export function delTechnician(id) {
  return request({ url: `/craft/technician/${id}`, method: 'delete' })
}
