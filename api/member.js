// 会员中心接口（后端 /app/member/**）
import { request } from '@/utils/request.js'

/** 刷新会员码：返回 code 与二维码 / 条形码 base64 图片，60 秒后过期 */
export function refreshMemberCode() {
	return request({ url: '/app/member/code', method: 'POST', showErr: false })
}

/** 会员码页轮询：当前展示的码是不是刚被店员扫过，返回 { used }。扫过后的 60 秒内 used 为 true */
export function memberCodeStatus(code) {
	return request({ url: '/app/member/code/status', method: 'GET', data: { code }, showErr: false })
}

/** 资产：可用积分、冻结积分、累计获得 */
export function getAssets(showErr = true) {
	return request({ url: '/app/member/assets', method: 'GET', showErr })
}

/** 积分明细（分页） */
export function listPoints(query) {
	return request({ url: '/app/member/points', method: 'GET', data: query })
}

/** 消费记录（分页） */
export function listSettlements(query) {
	return request({ url: '/app/member/settlements', method: 'GET', data: query })
}

/** 余额明细（分页） */
export function listBalance(query) {
	return request({ url: '/app/member/balance', method: 'GET', data: query })
}

/** 邀请好友：邀请码、分享路径、统计、规则 */
export function getInvite(showErr = true) {
	return request({ url: '/app/member/invite', method: 'GET', showErr })
}

/** 邀请小程序码地址（小程序发布线上版本后才能生成） */
export function getInviteQrcode() {
	return request({ url: '/app/member/invite/qrcode', method: 'GET', showErr: false })
}

/** 我邀请的好友（分页） */
export function listInvitees(query) {
	return request({ url: '/app/member/invitees', method: 'GET', data: query })
}
