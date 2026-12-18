import request from '@/utils/request'

export function listRechargePackage(query) { return request({ url: '/craft/recharge/package/list', method: 'get', params: query }) }
export function addRechargePackage(data) { return request({ url: '/craft/recharge/package', method: 'post', data }) }
export function updateRechargePackage(data) { return request({ url: '/craft/recharge/package', method: 'put', data }) }
export function delRechargePackage(ids) { return request({ url: `/craft/recharge/package/${ids}`, method: 'delete' }) }
export function listRechargeOrder(query) { return request({ url: '/craft/recharge/order/list', method: 'get', params: query }) }
export function offlineRecharge(data) { return request({ url: '/craft/recharge/offline', method: 'post', data }) }
export function listAgreement() { return request({ url: '/craft/recharge/agreement', method: 'get' }) }
export function updateAgreement(code, content) { return request({ url: `/craft/recharge/agreement/${code}`, method: 'put', data: { content } }) }

export function listWithdraw(query) { return request({ url: '/craft/withdraw/list', method: 'get', params: query }) }
export function approveWithdraw(id) { return request({ url: `/craft/withdraw/${id}/approve`, method: 'post' }) }
export function rejectWithdraw(id, reason) { return request({ url: `/craft/withdraw/${id}/reject`, method: 'post', data: { reason } }) }
export function retryWithdrawRefund(itemId) { return request({ url: `/craft/withdraw/item/${itemId}/retry`, method: 'post' }) }
export function offlineWithdrawItem(itemId, data) { return request({ url: `/craft/withdraw/item/${itemId}/offline`, method: 'post', data }) }
