// 统一请求封装（基于 uni.request，Promise 化）
// 后端就绪后，所有页面都通过本文件发起 HTTP 请求，不要在页面里直接调 uni.request
// 后端为若依：成功 code === 200；列表接口直接返回 { rows, total }，其余接口返回 data

import { config, isBackendReady } from '@/config/index.js'

const TOKEN_KEY = 'beanapp_token'
// 小程序用户令牌请求头，与后端 app.token.header 一致
const TOKEN_HEADER = 'App-Token'

export function getToken() {
	try { return uni.getStorageSync(TOKEN_KEY) || '' } catch (e) { return '' }
}

export function setToken(t) {
	try { uni.setStorageSync(TOKEN_KEY, t || '') } catch (e) {}
}

// 令牌失效时的回调，由 utils/auth.js 注册（清理本地登录态）
let onUnauthorized = null
export function setUnauthorizedHandler(fn) { onUnauthorized = fn }

// 后端资源路径（如头像 /profile/avatar/...）补全为完整 URL
export function resolveUrl(path) {
	if (!path) return ''
	return /^(https?:|wxfile:)/.test(path) ? path : config.baseUrl + path
}

function handleResponse(res, showErr, resolve, reject) {
	const body = res.data || {}
	if (res.statusCode === 200 && body.code === 200) {
		resolve(body.rows !== undefined ? { rows: body.rows, total: body.total } : body.data)
		return
	}
	if (body.code === 401 && onUnauthorized) onUnauthorized()
	const msg = body.msg || body.message || `请求失败 (${res.statusCode})`
	if (showErr) uni.showToast({ title: msg, icon: 'none' })
	reject({ statusCode: res.statusCode, code: body.code, message: msg, raw: body })
}

function failToast(err, showErr) {
	const msg = (err && err.errMsg) || '网络异常'
	if (showErr) uni.showToast({ title: msg, icon: 'none' })
}

function backendNotReady(showErr) {
	const msg = '后端接口未配置（config/index.js）'
	if (showErr) uni.showToast({ title: msg, icon: 'none' })
	return Promise.reject(new Error(msg))
}

// 微信会把 GET 参数里的 undefined / null 拼成字符串 "undefined" / "null" 发给后端，发出前去掉没有值的参数
function cleanQuery(data) {
	const query = {}
	Object.keys(data || {}).forEach((key) => {
		if (data[key] !== undefined && data[key] !== null) query[key] = data[key]
	})
	return query
}

/**
 * 统一请求
 * @param {Object} options
 * @param {string} options.url        路径或完整 URL（以 http 开头则不拼 baseUrl）
 * @param {string} [options.method]   GET | POST | PUT | DELETE，默认 POST
 * @param {Object} [options.data]     请求体
 * @param {Object} [options.header]   额外 header
 * @param {boolean} [options.showErr] 失败时是否自动 toast，默认 true
 * @returns {Promise<any>} 后端约定的 data 字段；列表接口为 { rows, total }
 */
export function request({ url, method = 'POST', data = {}, header = {}, showErr = true } = {}) {
	if (!isBackendReady()) return backendNotReady(showErr)

	const fullUrl = /^https?:\/\//.test(url) ? url : (config.baseUrl + url)

	const finalHeader = {
		'content-type': 'application/json',
		...header
	}
	const token = getToken()
	if (token) finalHeader[TOKEN_HEADER] = token

	return new Promise((resolve, reject) => {
		uni.request({
			url: fullUrl,
			method,
			data: method === 'GET' ? cleanQuery(data) : data,
			header: finalHeader,
			success: (res) => handleResponse(res, showErr, resolve, reject),
			fail: (err) => {
				failToast(err, showErr)
				reject(err)
			}
		})
	})
}

/**
 * 上传文件（multipart/form-data）
 * @param {Object} options
 * @param {string} options.url        接口路径
 * @param {string} options.filePath   本地临时文件路径
 * @param {string} [options.name]     文件字段名，默认 file
 * @param {boolean} [options.showErr] 失败时是否自动 toast，默认 true
 */
export function upload({ url, filePath, name = 'file', showErr = true } = {}) {
	if (!isBackendReady()) return backendNotReady(showErr)

	const header = {}
	const token = getToken()
	if (token) header[TOKEN_HEADER] = token

	return new Promise((resolve, reject) => {
		uni.uploadFile({
			url: config.baseUrl + url,
			filePath,
			name,
			header,
			success: (res) => {
				// uploadFile 返回的 data 是字符串
				let body = {}
				try { body = JSON.parse(res.data) } catch (e) {}
				handleResponse({ statusCode: res.statusCode, data: body }, showErr, resolve, reject)
			},
			fail: (err) => {
				failToast(err, showErr)
				reject(err)
			}
		})
	})
}
