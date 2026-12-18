// 积分兑换接口（后端 /app/exchange/**）
import { request } from '@/utils/request.js'

/** 可兑换商品：积分余额、商品列表（含是否可兑与原因） */
export function getGoods() {
	return request({ url: '/app/exchange/goods', method: 'GET' })
}

/** 兑换商品，返回兑换单 */
export function exchange(goodsId) {
	return request({ url: '/app/exchange/order', method: 'POST', data: { goodsId } })
}

/** 我的兑换：status = PENDING 待领取 / PICKED 已领取 / CLOSED 已取消和超时 */
export function listMyOrders(query) {
	return request({ url: '/app/exchange/order/list', method: 'GET', data: query })
}

/** 取消兑换，积分退回 */
export function cancelOrder(orderId) {
	return request({ url: `/app/exchange/order/${orderId}/cancel`, method: 'POST' })
}
