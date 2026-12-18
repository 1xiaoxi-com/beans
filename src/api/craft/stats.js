import request from '@/utils/request'

export function getWorkbench() { return request({ url: '/craft/stats/workbench', method: 'get' }) }
export function getChannel(start, end) { return request({ url: '/craft/stats/channel', method: 'get', params: { start, end } }) }
export function getPackageMatch(start, end) { return request({ url: '/craft/stats/package', method: 'get', params: { start, end } }) }
export function getMemberStats(start, end) { return request({ url: '/craft/stats/member', method: 'get', params: { start, end } }) }
export function getPointsStats(start, end) { return request({ url: '/craft/stats/points', method: 'get', params: { start, end } }) }
