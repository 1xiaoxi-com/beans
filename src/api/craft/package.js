import request from '@/utils/request'

export function listPackage(query) { return request({ url: '/craft/package/list', method: 'get', params: query }) }
export function getPackage(id) { return request({ url: `/craft/package/${id}`, method: 'get' }) }
export function addPackage(data) { return request({ url: '/craft/package', method: 'post', data }) }
export function updatePackage(data) { return request({ url: '/craft/package', method: 'put', data }) }
export function delPackage(ids) { return request({ url: `/craft/package/${ids}`, method: 'delete' }) }
export function matchPackage(minutes) { return request({ url: '/craft/package/match', method: 'get', params: { minutes } }) }
