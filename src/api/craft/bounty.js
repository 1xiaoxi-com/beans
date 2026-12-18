import request from '@/utils/request'

export function listBounty(query) { return request({ url: '/craft/bounty/list', method: 'get', params: query }) }
export function getBounty(id) { return request({ url: `/craft/bounty/${id}`, method: 'get' }) }
export function approveBounty(id) { return request({ url: `/craft/bounty/${id}/approve`, method: 'post' }) }
export function rejectBounty(id, reason) { return request({ url: `/craft/bounty/${id}/reject`, method: 'post', data: { reason } }) }
export function closeBounty(id, reason) { return request({ url: `/craft/bounty/${id}/close`, method: 'post', data: { reason } }) }
/** kind = PRODUCT_IN 成品寄存 / PRODUCT_OUT 当面验收交付 / MATERIAL_IN 材料寄存 / MATERIAL_OUT 材料领取 */
export function depositBounty(id, data) { return request({ url: `/craft/bounty/${id}/deposit`, method: 'post', data }) }
export function rejectOnSite(id, data) { return request({ url: `/craft/bounty/${id}/reject-onsite`, method: 'post', data }) }
export function listAppeal(query) { return request({ url: '/craft/bounty/appeal/list', method: 'get', params: query }) }
export function arbitrate(appealId, data) { return request({ url: `/craft/bounty/appeal/${appealId}/arbitrate`, method: 'post', data }) }

export function liveRank(board, periodType) { return request({ url: '/craft/honor/rank/live', method: 'get', params: { board, periodType } }) }
export function rankPeriods() { return request({ url: '/craft/honor/rank/periods', method: 'get' }) }
export function rankArchive(periodKey) { return request({ url: '/craft/honor/rank/archive', method: 'get', params: { periodKey } }) }
export function settleRank() { return request({ url: '/craft/honor/rank/settle', method: 'post' }) }
export function grantRankReward(id) { return request({ url: `/craft/honor/rank/${id}/grant`, method: 'post' }) }
export function revokeRankReward(id) { return request({ url: `/craft/honor/rank/${id}/revoke`, method: 'post' }) }
export function listTitle(query) { return request({ url: '/craft/honor/title/list', method: 'get', params: query }) }
export function saveTitle(data) { return request({ url: '/craft/honor/title', method: 'post', data }) }
export function deleteTitle(id) { return request({ url: `/craft/honor/title/${id}`, method: 'delete' }) }
export function listMemberTitle(query) { return request({ url: '/craft/honor/member-title/list', method: 'get', params: query }) }
export function grantTitle(memberId, titleId) { return request({ url: '/craft/honor/member-title/grant', method: 'post', data: { memberId, titleId } }) }
export function revokeTitle(id) { return request({ url: `/craft/honor/member-title/${id}/revoke`, method: 'post' }) }
