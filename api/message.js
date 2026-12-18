// 站内消息接口（后端 /app/message/**）
import { request } from '@/utils/request.js'

/** 未读数 */
export function getUnread() {
	return request({ url: '/app/message/unread', method: 'GET', showErr: false })
}

/** 消息列表：type 可选 BALANCE / POINTS / REBATE / BOUNTY / EXCHANGE */
export function listMessages(query) {
	return request({ url: '/app/message/list', method: 'GET', data: query })
}

/** 单条已读 */
export function readMessage(id) {
	return request({ url: `/app/message/${id}/read`, method: 'POST', showErr: false })
}

/** 全部已读 */
export function readAll() {
	return request({ url: '/app/message/readAll', method: 'POST' })
}
