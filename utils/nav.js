// 页面跳转：后台配置的跳转路径可能是底部 Tab 页，也可能是普通页面，打开方式不同

// 底部 Tab 页只能用 switchTab 打开，与 pages.json 的 tabBar 保持一致
export const TAB_PAGES = ['pages/index/index', 'pages/exchange/exchange', 'pages/bounty/bounty', 'pages/mine/mine']

function splitUrl(url) {
	const [path] = String(url || '').split('?')
	return path.replace(/^\//, '')
}

export function isTabPage(url) {
	return TAB_PAGES.includes(splitUrl(url))
}

/**
 * 打开小程序页面，如 /pages/bounty/bounty 或 /pages/detail/detail?id=1
 * Tab 页不能带参数，参数会被忽略
 * @param {string} url
 * @param {boolean} [replace] 普通页面是否清空页面栈后打开（reLaunch），默认 navigateTo
 */
export function openPage(url, replace = false) {
	if (!url) return
	if (isTabPage(url)) {
		uni.switchTab({ url: '/' + splitUrl(url) })
		return
	}
	const target = url.startsWith('/') ? url : '/' + url
	if (replace) {
		uni.reLaunch({ url: target })
		return
	}
	uni.navigateTo({
		url: target,
		fail: () => uni.showToast({ title: '页面暂未开放', icon: 'none' })
	})
}

/** 后台配置的内容（轮播图、公告）点击跳转 */
export function openLink(item) {
	if (item && item.linkType === 'PAGE' && item.linkUrl) openPage(item.linkUrl)
}
