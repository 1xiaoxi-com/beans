import request from '@/utils/request'

export function listRule() { return request({ url: '/craft/rule', method: 'get' }) }
export function updateRule(data) { return request({ url: '/craft/rule', method: 'put', data }) }
