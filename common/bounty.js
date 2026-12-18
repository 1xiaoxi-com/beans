// 悬赏展示文案，与后端状态常量一致
export const STATUS = {
	REVIEWING: '待审核', OPEN: '待接单', MAKING: '制作中', ACCEPTING: '待验收', APPEALING: '申诉中',
	DONE: '已完成', REJECTED: '已拒绝', CANCELLED: '已取消', EXPIRED: '已过期'
}
export const DIFFICULTY = { EASY: '入门', MEDIUM: '进阶', HARD: '高难' }
export const DIFFICULTY_OPTIONS = [{ value: 'EASY', label: '入门' }, { value: 'MEDIUM', label: '进阶' }, { value: 'HARD', label: '高难' }]
export const BEAD_SIZES = ['2.6mm', '5.0mm']
export const PRODUCT_FORMS = ['挂件', '冰箱贴', '框画', '摆件', '杯垫', '其他']
export const APPEAL_TYPES = [
	{ value: 'MISMATCH', label: '成品不符' }, { value: 'OVERDUE', label: '超时未交付' },
	{ value: 'MATERIAL', label: '材料损坏或遗失' }, { value: 'OTHER', label: '其他' }
]
export const REVIEW_TAGS = ['做工精细', '按时交付', '沟通顺畅', '还原度高', '爽快守信']

/** 截止时间文案：剩余天数或小时 */
export function deadlineText(deadline) {
	if (!deadline) return ''
	const ms = new Date(String(deadline).replace(/-/g, '/')).getTime() - Date.now()
	if (ms <= 0) return '已截止'
	const hours = Math.floor(ms / 3600000)
	return hours >= 24 ? `${Math.floor(hours / 24)} 天后截止` : `${Math.max(hours, 1)} 小时后截止`
}
