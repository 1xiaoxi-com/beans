// 微信订阅消息授权（PRD 7.12）
// 一次授权只能发送一次，所以在用户点击相关按钮时顺带请求；必须在点击事件里同步调用，不能放在 await 之后。
// 模板 ID 在后台「业务规则 → 订阅消息」配置，没配置的场景直接跳过，不弹窗。
import { request } from '@/utils/request.js'

let templates = null

/** 进入页面时预先拉取模板 ID，保证点击时能同步发起授权 */
export function preloadTemplates() {
	if (templates) return Promise.resolve(templates)
	return request({ url: '/app/message/templates', method: 'GET', showErr: false })
		.then(res => { templates = res || {}; return templates })
		.catch(() => { templates = {}; return templates })
}

/**
 * 请求订阅授权；用户拒绝或不支持时静默忽略，不影响后续操作
 * @param {string[]} scenes 场景，如 ['BOUNTY_TAKEN', 'BOUNTY_ACCEPTING', 'BOUNTY_DONE']，微信一次最多 3 个
 */
export function requestSubscribe(scenes) {
	// #ifdef MP-WEIXIN
	if (!templates) return
	const ids = [...new Set(scenes.map(s => templates[s]).filter(Boolean))].slice(0, 3)
	if (!ids.length) return
	wx.requestSubscribeMessage({ tmplIds: ids, fail: () => {} })
	// #endif
}
