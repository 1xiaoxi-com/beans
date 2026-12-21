// 优惠券接口（后端 /app/coupon/**）
import { request } from '@/utils/request.js'

export function getCouponCenter() {
	return request({ url: '/app/coupon/center', method: 'GET' })
}

export function claimCoupon(couponId) {
	return request({ url: `/app/coupon/${couponId}/claim`, method: 'POST' })
}

export function listMyCoupons(status) {
	return request({ url: '/app/coupon/mine', method: 'GET', data: status ? { status } : {} })
}

export function getUsableCouponCount() {
	return request({ url: '/app/coupon/count', method: 'GET', showErr: false })
}
