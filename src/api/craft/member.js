import request from '@/utils/request'

export function listMember(query) { return request({ url: '/craft/member/list', method: 'get', params: query }) }
export function changeMemberStatus(memberId, status) { return request({ url: `/craft/member/${memberId}/status`, method: 'put', data: { status } }) }
/** 识别会员：会员码（一次性）、会员号或手机号 */
export function lookupMember(keyword, settleSeatId) { return request({ url: '/craft/member/lookup', method: 'get', params: { keyword, settleSeatId } }) }
/** 门店物料二维码：name 是物料编号（字母、数字、下划线、短横线），返回 { name, url } */
export function getStoreQrcode(name) { return request({ url: '/craft/member/store-qrcode', method: 'get', params: { name } }) }
export function listMemberPoints(query) { return request({ url: '/craft/member/points/list', method: 'get', params: query }) }
export function getMemberAssets(memberId) { return request({ url: `/craft/member/${memberId}/assets`, method: 'get' }) }
/** 手工调整：target = PRINCIPAL / GIFT / REBATE / POINTS，amount 正数增加、负数扣减 */
export function adjustMember(memberId, data) { return request({ url: `/craft/member/${memberId}/adjust`, method: 'post', data }) }
export function listMemberBalance(query) { return request({ url: '/craft/member/balance/list', method: 'get', params: query }) }
