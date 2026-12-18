import request from '@/utils/request'

export function listInbound(query) { return request({ url: '/craft/product/inbound/list', method: 'get', params: query }) }
export function getInboundSummary() { return request({ url: '/craft/product/inbound/summary', method: 'get' }) }
export function getInbound(id) { return request({ url: '/craft/product/inbound/' + id, method: 'get' }) }
export function addInbound(data) { return request({ url: '/craft/product/inbound', method: 'post', data }) }
export function updateInbound(data) { return request({ url: '/craft/product/inbound', method: 'put', data }) }
export function deleteInbound(id) { return request({ url: '/craft/product/inbound/' + id, method: 'delete' }) }
