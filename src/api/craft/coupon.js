import request from '@/utils/request'

export function listCoupon(query) {
  return request({ url: '/craft/coupon/list', method: 'get', params: query })
}

export function addCoupon(data) {
  return request({ url: '/craft/coupon', method: 'post', data })
}

export function updateCoupon(data) {
  return request({ url: '/craft/coupon', method: 'put', data })
}

export function delCoupon(id) {
  return request({ url: `/craft/coupon/${id}`, method: 'delete' })
}

export function listCouponRecords(query) {
  return request({ url: '/craft/coupon/records', method: 'get', params: query })
}

export function grantCoupon(data) {
  return request({ url: '/craft/coupon/grant', method: 'post', data })
}

export function verifyCoupon(data) {
  return request({ url: '/craft/coupon/verify', method: 'post', data })
}

export function listUsableCoupons(memberId, bizType) {
  return request({ url: '/craft/coupon/usable', method: 'get', params: { memberId, bizType } })
}
