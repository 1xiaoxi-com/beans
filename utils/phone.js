// 需要先绑定手机号的操作（PRD 7.1 第 3 条：充值、使用余额、申请提现、兑换商品、发布或接取悬赏）
import { authState } from '@/utils/auth.js'

/**
 * 已绑定返回 true；未绑定时弹出说明，确认后跳到「我的」页绑定，返回 false
 * @param {string} action 操作名称，如「充值」
 */
export function requirePhone(action) {
	const member = authState.member
	if (member && member.phoneBound) return true
	uni.showModal({
		title: '请先绑定手机号',
		content: `${action}前需要绑定手机号，用于门店核对身份和到账通知`,
		confirmText: '去绑定',
		success: (res) => { if (res.confirm) uni.switchTab({ url: '/pages/mine/mine' }) }
	})
	return false
}
