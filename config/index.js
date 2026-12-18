// 后端接口环境配置
// 接入真实后端时，把 baseUrl 改为线上域名（必须 HTTPS，且加入微信小程序 request 合法域名白名单）
// 多环境切换：开发联调时改 ENV，或直接在 HBuilderX「运行」菜单里切

const ENV = 'prod' // dev | trial | prod

const ENVS = {
	dev: {
		baseUrl: 'http://127.0.0.1:8080', // 本地若依后端；开发者工具需勾选「不校验合法域名」，真机调试改为电脑局域网 IP
		merchantId: '' // 微信支付商户号（mch_id），从微信支付商户平台获取
	},
	trial: {
		baseUrl: 'https://xj.bsbase.cn/prod-api',
		merchantId: ''
	},
	prod: {
		baseUrl: 'https://xj.bsbase.cn/prod-api',
		merchantId: ''
	}
}

export const config = ENVS[ENV] || ENVS.dev

export function isBackendReady() {
	return !!config.baseUrl
}
