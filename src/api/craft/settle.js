import request from '@/utils/request'

export function previewSettle(seatId) { return request({ url: `/craft/settle/preview/${seatId}`, method: 'get' }) }
export function submitSettle(data) { return request({ url: '/craft/settle', method: 'post', data }) }
export function listSettle(query) { return request({ url: '/craft/settle/list', method: 'get', params: query }) }
export function getSettle(id) { return request({ url: `/craft/settle/${id}`, method: 'get' }) }
export function revokeSettle(id, reason) { return request({ url: `/craft/settle/${id}/revoke`, method: 'post', data: { reason } }) }
