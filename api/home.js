// 首页内容接口（后端 /app/home/**）

import { request } from '@/utils/request.js'

/**
 * 首页轮播图与公告（只返回已上架且在展示时间内的内容，已按排序号排好）
 * @returns {Promise<{
 *   banners: Array<{id:number, title:string, subTitle:string, tag:string, imageUrl:string, bgStart:string, bgEnd:string, linkType:'NONE'|'PAGE', linkUrl:string}>,
 *   notices: Array<{id:number, content:string, linkType:'NONE'|'PAGE', linkUrl:string}>
 * }>}
 */
export function getHomeContent(showErr = true) {
	return request({ url: '/app/home/content', method: 'GET', showErr })
}

/**
 * 小程序团购套餐
 * @returns {Promise<Array<{id:number, name:string, bizType:'BEAD'|'NAIL', durationMinutes:number|null,
 *   storedPrice:string, platformPrice:string|null, saving:string|null, points:number, cover:string, description:string}>>}
 */
export function getPackages(showErr = true) {
	return request({ url: '/app/home/packages', method: 'GET', showErr })
}
