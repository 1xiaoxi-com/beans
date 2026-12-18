// 拼豆悬赏、排行榜、称号接口（后端 /app/bounty/**）
import { request, upload } from '@/utils/request.js'

/** 上传图片（参考图、进度照片、申诉证据），返回 { url } */
export function uploadBountyImage(filePath) {
	return upload({ url: '/app/bounty/upload', filePath })
}

/** 悬赏大厅：{ difficulty, beadSize, minReward, maxReward, sort: NEW|REWARD|DEADLINE, pageNum, pageSize } */
export function listHall(query, showErr = true) {
	return request({ url: '/app/bounty/hall', method: 'GET', data: query, showErr })
}

/** 我的悬赏：role = PUBLISHER 我发布的 / TAKER 我接的；status 逗号分隔 */
export function listMine(query) {
	return request({ url: '/app/bounty/mine', method: 'GET', data: query })
}

export function getBounty(id) {
	return request({ url: '/app/bounty/' + id, method: 'GET' })
}

export function publishBounty(data) {
	return request({ url: '/app/bounty', method: 'POST', data })
}

/** 审核驳回后修改并重新提交 */
export function resubmitBounty(id, data) {
	return request({ url: `/app/bounty/${id}/resubmit`, method: 'POST', data })
}

/** 发布页显示的规则数字：{ minReward }。取不到时页面用默认值，所以失败不提示 */
export function getBountyRules() {
	return request({ url: '/app/bounty/rules', method: 'GET', showErr: false })
}

/** 悬赏操作：cancel / apply / withdraw-apply / select / start / abandon / request-cancel / accept / agree-extend / extend / progress / appeal / evidence / review */
export function bountyAction(id, action, data = {}) {
	return request({ url: `/app/bounty/${id}/${action}`, method: 'POST', data })
}

/** 排行榜：board = TAKER / PUBLISHER，periodType = MONTH / QUARTER / ALL */
export function getRank(board, periodType) {
	return request({ url: '/app/bounty/rank', method: 'GET', data: { board, periodType } })
}

export function getTitles() {
	return request({ url: '/app/bounty/titles', method: 'GET' })
}

/** 佩戴称号，id 为空恢复默认 */
export function wearTitle(id) {
	return request({ url: '/app/bounty/titles/wear', method: 'POST', data: { id } })
}
