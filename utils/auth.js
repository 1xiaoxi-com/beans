// 登录态管理：令牌 + 用户资料，全局共享（各页面直接读取 authState）
// 本小程序没有游客态：入口页是登录页，进入即静默登录（uni.login 不需要用户授权）；
// 令牌失效或账号停用时会被带回登录页重新登录，登录后回到原来的页面。

import { reactive } from 'vue'
import { getToken, setToken, setUnauthorizedHandler } from '@/utils/request.js'
import { loginByCode, getProfile, logout as logoutApi } from '@/api/auth.js'
import { openPage } from '@/utils/nav.js'

const MEMBER_KEY = 'beanapp_member'
const LOGIN_PAGE = 'pages/login/login'
const HOME_PAGE = 'pages/index/index'

function readMember() {
	try { return uni.getStorageSync(MEMBER_KEY) || null } catch (e) { return null }
}

export const authState = reactive({
	token: getToken(),
	member: readMember()
})

export function isLoggedIn() {
	return !!authState.token
}

export function setMember(member) {
	authState.member = member || null
	try { uni.setStorageSync(MEMBER_KEY, member || '') } catch (e) {}
}

function clearLocal() {
	authState.token = ''
	setToken('')
	setMember(null)
}

function currentPage() {
	const pages = getCurrentPages()
	return pages.length ? pages[pages.length - 1] : null
}

/** 当前页面的完整地址（含参数），用于登录后返回 */
function currentUrl() {
	const page = currentPage()
	if (!page || page.route === LOGIN_PAGE) return ''
	const options = page.options || {}
	const query = Object.keys(options).map(k => `${k}=${encodeURIComponent(options[k])}`).join('&')
	return '/' + page.route + (query ? '?' + query : '')
}

let redirecting = false

/** 跳转到登录页并记住当前页面；已在登录页或正在跳转时不重复跳转 */
export function goLogin() {
	const page = currentPage()
	if (redirecting || (page && page.route === LOGIN_PAGE)) return
	redirecting = true
	const back = currentUrl()
	uni.reLaunch({
		url: '/' + LOGIN_PAGE + (back ? '?redirect=' + encodeURIComponent(back) : ''),
		complete: () => { redirecting = false }
	})
}

/** 登录完成后回到原页面，没有则回首页 */
export function leaveLogin(redirect) {
	openPage(redirect ? decodeURIComponent(redirect) : '/' + HOME_PAGE, true)
}

setUnauthorizedHandler(() => {
	clearLocal()
	goLogin()
})

function wxLoginCode() {
	return new Promise((resolve, reject) => {
		uni.login({
			provider: 'weixin',
			success: (res) => res.code ? resolve(res.code) : reject(new Error('未获取到登录凭证')),
			fail: () => reject(new Error('微信登录失败，请退出小程序后重试'))
		})
	})
}

/**
 * 解析注册来源：二维码 scene（invite_xxx / store_xxx）与分享路径参数（inviteCode）。
 * 只在首次注册时由后端记录，之后不再改变。
 */
// 登录页 onLoad 收到的参数（热启动时从分享卡片进入，启动参数里没有邀请码）
let pageQuery = {}
export function setEntryQuery(query) { pageQuery = query || {} }

function detectSource() {
	let query = {}
	try {
		const options = uni.getLaunchOptionsSync ? uni.getLaunchOptionsSync() : {}
		query = (options && options.query) || {}
	} catch (e) {}
	query = Object.assign({}, query, pageQuery)
	const scene = query.scene ? decodeURIComponent(query.scene) : ''
	if (scene.startsWith('invite_')) return { source: 'INVITE', scene: scene.replace(/^invite_/, '') || null }
	if (scene.startsWith('store_')) return { source: 'STORE_QR', scene: scene.replace(/^store_/, '') || null }
	if (query.inviteCode) return { source: 'INVITE', scene: query.inviteCode }
	if (query.from === 'share') return { source: 'SHARE', scene: null }
	return { source: 'DIRECT', scene: null }
}

/** 微信静默登录：首次进入自动注册，不需要用户点击授权 */
export async function login() {
	const code = await wxLoginCode()
	const { source, scene } = detectSource()
	const res = await loginByCode(code, source, scene)
	authState.token = res.token
	setToken(res.token)
	setMember(res.member)
	return res.member
}

let pending = null

/**
 * 确保处于登录状态：已有令牌则刷新资料，失效或无令牌则静默登录。
 * 并发调用共用同一次登录（后端每次登录会作废旧令牌，重复登录会互相顶掉）。
 * 登录失败时抛出异常，由登录页展示重试。
 */
export function ensureLogin() {
	if (!pending) pending = doEnsureLogin().finally(() => { pending = null })
	return pending
}

async function doEnsureLogin() {
	if (isLoggedIn()) {
		try {
			setMember(await getProfile(false))
			return
		} catch (e) {
			// 令牌失效时 401 处理已清除本地登录态，继续静默登录；网络异常等其它错误直接抛出
			if (isLoggedIn()) throw e
		}
	}
	await login()
}

/** 退出登录（当前没有游客态，退出后会立即重新登录，仅用于排查问题） */
export async function logout() {
	try { await logoutApi() } catch (e) {}
	clearLocal()
}
