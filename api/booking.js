// 到店预约接口（后端 /app/booking/**）
import { request } from '@/utils/request.js'

/** 可预约日期、各时段剩余拼豆台位、单次最多人数 */
export function getOptions(date) {
	return request({ url: '/app/booking/options', method: 'GET', data: { date } })
}

/**
 * 提交预约
 * @param {{bizType:'BEAD'|'NAIL', date:string, slot:string, people:number}} data
 */
export function submitBooking(data) {
	return request({ url: '/app/booking', method: 'POST', data })
}

/** 我的预约（按预约组合并） */
export function listMyBookings(showErr = true) {
	return request({ url: '/app/booking/mine', method: 'GET', showErr })
}

/** 取消预约（同一次预约的全部台位一起取消） */
export function cancelBooking(groupNo) {
	return request({ url: `/app/booking/${groupNo}/cancel`, method: 'POST' })
}
