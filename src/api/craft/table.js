import request from '@/utils/request'

export function listTable(query) {
  return request({ url: '/craft/table/list', method: 'get', params: query })
}

export function getTableLayout() {
  return request({ url: '/craft/table/layout', method: 'get' })
}

export function saveTableLayout(data) {
  return request({ url: '/craft/table/layout', method: 'put', data })
}

export function listTableBooking(query) {
  return request({ url: '/craft/table/booking/list', method: 'get', params: query })
}

export function addTableBooking(data) {
  return request({ url: '/craft/table/booking', method: 'post', data })
}

export function rescheduleTableBooking(id, params) {
  return request({ url: `/craft/table/booking/${id}`, method: 'put', params })
}

export function cancelTableBooking(id) {
  return request({ url: `/craft/table/booking/${id}/cancel`, method: 'post' })
}

// 美甲意向预约：电话确认（可指定/改派美甲师） / 取消（PRD 7.10）
export function confirmIntentBooking(id, data) {
  return request({ url: `/craft/table/booking/${id}/confirm`, method: 'post', data })
}

export function cancelIntentBooking(id) {
  return request({ url: `/craft/table/booking/${id}/cancel-intent`, method: 'post' })
}

export function openTable(data) {
  return request({ url: '/craft/table/open', method: 'post', data })
}

export function transferTableSeat(data) {
  return request({ url: '/craft/table/transfer', method: 'post', data })
}

export function updateTableTimer(data) {
  return request({ url: '/craft/table/timer', method: 'put', data })
}

export function voidTableSession(data) {
  return request({ url: '/craft/table/void', method: 'post', data })
}

export function listTableSession(query) {
  return request({ url: '/craft/table/session/list', method: 'get', params: query })
}
