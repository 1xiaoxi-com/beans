import request from '@/utils/request'

export function listInvite(query) { return request({ url: '/craft/invite/list', method: 'get', params: query }) }
/** 按邀请人汇总：邀请人数、到店人数、累计返利 */
export function listInviterSummary(query) { return request({ url: '/craft/invite/summary', method: 'get', params: query }) }
export function listRebate(query) { return request({ url: '/craft/invite/rebate/list', method: 'get', params: query }) }
/** 疑似刷单审核：pass=true 补发，false 作废（必须填写原因） */
export function reviewInvite(inviteeId, pass, remark) { return request({ url: `/craft/invite/${inviteeId}/review`, method: 'post', data: { pass, remark } }) }
