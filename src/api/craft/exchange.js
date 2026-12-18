import request from '@/utils/request'

// 兑换商品
export function listGoods(query) { return request({ url: '/craft/exchange/goods/list', method: 'get', params: query }) }
export function getGoods(goodsId) { return request({ url: `/craft/exchange/goods/${goodsId}`, method: 'get' }) }
export function addGoods(data) { return request({ url: '/craft/exchange/goods', method: 'post', data }) }
export function updateGoods(data) { return request({ url: '/craft/exchange/goods', method: 'put', data }) }
export function delGoods(ids) { return request({ url: `/craft/exchange/goods/${ids}`, method: 'delete' }) }

// 兑换订单
export function listExchangeOrder(query) { return request({ url: '/craft/exchange/order/list', method: 'get', params: query }) }
export function pickOrder(orderId) { return request({ url: `/craft/exchange/order/${orderId}/pick`, method: 'post' }) }
export function cancelOrder(orderId, reason) { return request({ url: `/craft/exchange/order/${orderId}/cancel`, method: 'post', data: { reason } }) }
