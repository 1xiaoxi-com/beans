// 充值、提现、协议接口（后端 /app/wallet/**）
import { request } from '@/utils/request.js'

/** 充值套餐 { packages, payEnabled }；payEnabled 为 false 时在线充值尚未开放 */
export function getRechargePackages() {
	return request({ url: '/app/wallet/packages', method: 'GET' })
}

/** 充值下单：只传套餐 id，返回 { orderNo, timeStamp, nonceStr, package, signType, paySign } */
export function createRechargeOrder(packageId) {
	return request({ url: '/app/wallet/recharge/order', method: 'POST', data: { packageId } })
}

/** 查询充值订单：status 为 PENDING / PAID / CLOSED；待支付时后端会向微信查单补单 */
export function getRechargeOrder(orderNo) {
	return request({ url: '/app/wallet/recharge/order/' + orderNo, method: 'GET' })
}

/** 协议正文：USER / PRIVACY / STORED / BOUNTY */
export function getAgreement(code) {
	return request({ url: '/app/wallet/agreement/' + code, method: 'GET' })
}

/** 提现预览：本金、扣回已用赠送金、返利金欠额、可提现金额、将清零的赠送金 */
export function getWithdrawPreview() {
	return request({ url: '/app/wallet/withdraw/preview', method: 'GET' })
}

/** 申请提现（固定为全部可提现金额） */
export function applyWithdraw() {
	return request({ url: '/app/wallet/withdraw', method: 'POST' })
}

/** 撤回待审核的提现申请 */
export function cancelWithdraw(withdrawId) {
	return request({ url: `/app/wallet/withdraw/${withdrawId}/cancel`, method: 'POST' })
}

/** 提现记录（分页） */
export function listWithdraw(query) {
	return request({ url: '/app/wallet/withdraw/list', method: 'GET', data: query })
}
