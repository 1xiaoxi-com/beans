import request from '@/utils/request'

// 轮播图
export function listBanner(query) { return request({ url: '/craft/content/banner/list', method: 'get', params: query }) }
export function getBanner(id) { return request({ url: '/craft/content/banner/' + id, method: 'get' }) }
export function addBanner(data) { return request({ url: '/craft/content/banner', method: 'post', data }) }
export function updateBanner(data) { return request({ url: '/craft/content/banner', method: 'put', data }) }
export function changeBannerStatus(id, status) { return request({ url: `/craft/content/banner/${id}/status`, method: 'put', data: { status } }) }
export function deleteBanner(id) { return request({ url: '/craft/content/banner/' + id, method: 'delete' }) }

// 公告
export function listNotice(query) { return request({ url: '/craft/content/notice/list', method: 'get', params: query }) }
export function getNotice(id) { return request({ url: '/craft/content/notice/' + id, method: 'get' }) }
export function addNotice(data) { return request({ url: '/craft/content/notice', method: 'post', data }) }
export function updateNotice(data) { return request({ url: '/craft/content/notice', method: 'put', data }) }
export function changeNoticeStatus(id, status) { return request({ url: `/craft/content/notice/${id}/status`, method: 'put', data: { status } }) }
export function deleteNotice(id) { return request({ url: '/craft/content/notice/' + id, method: 'delete' }) }

// 小程序可跳转的页面，与 beanApp/pages.json 保持一致
export const MINI_PAGES = [
  { label: '首页', value: '/pages/index/index' },
  { label: '预约', value: '/pages/booking/booking' },
  { label: '我的', value: '/pages/mine/mine' },
  { label: '到店套餐', value: '/pages/packages/packages' },
  { label: '会员码', value: '/pages/code/code' },
  { label: '我的积分', value: '/pages/points/points' },
  { label: '消费记录', value: '/pages/records/records' },
  { label: '邀请有礼', value: '/pages/invite/invite' },
  { label: '充值', value: '/pages/recharge/recharge' },
  { label: '悬赏大厅', value: '/pages/bounty/bounty' },
  { label: '积分兑换', value: '/pages/exchange/exchange' },
  { label: '兑换记录', value: '/pages/exchange-orders/exchange-orders' },
  { label: '消息中心', value: '/pages/messages/messages' }
]

// 展示状态：上架后还要看展示时间段，与后端 /app/home/content 的过滤规则一致
export function displayState(row) {
  if (row.status !== '0') return { label: '已下架', type: 'info' }
  const now = Date.now()
  if (row.startTime && new Date(row.startTime.replace(/-/g, '/')).getTime() > now) return { label: '未开始', type: 'warning' }
  if (row.endTime && new Date(row.endTime.replace(/-/g, '/')).getTime() <= now) return { label: '已过期', type: 'danger' }
  return { label: '展示中', type: 'success' }
}
