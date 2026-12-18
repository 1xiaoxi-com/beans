<template>
	<view class="page">
		<view class="card">
			<text class="label">可提现金额（元）</text>
			<text class="amount">{{ money(preview.withdrawable) }}</text>
			<view class="calc">
				<view class="calc-row"><text>本金余额</text><text>¥{{ money(preview.principal) }}</text></view>
				<view class="calc-row"><text>扣回已使用的赠送金</text><text>− ¥{{ money(preview.giftUsed) }}</text></view>
				<view class="calc-row" v-if="Number(preview.rebateDebt)"><text>抵扣返利金欠额</text><text>− ¥{{ money(preview.rebateDebt) }}</text></view>
				<view class="calc-row" v-if="Number(preview.giftForfeit)"><text>提现后清零的赠送金</text><text>¥{{ money(preview.giftForfeit) }}</text></view>
				<view class="calc-row" v-if="Number(preview.estimatedClawedPoints)"><text>预计扣回充值赠送积分</text><text>− {{ preview.estimatedClawedPoints }} 积分</text></view>
			</view>
			<view v-if="willNegativePoints" class="neg-warn">
				<text class="neg-warn-title">积分变负风险提示</text>
				<text class="neg-warn-text">当前可用 {{ preview.currentPoints }} 积分，本次提现预计扣回 {{ preview.estimatedClawedPoints }} 积分，提现后积分将变为 {{ preview.pointsAfterWithdraw }}。负积分期间无法兑换商品与发布悬赏，后续消费所得积分将优先抵扣欠额。</text>
			</view>
			<text class="tip">只能提现本金，每次提取全部可提现金额。提现后剩余赠送金清零，并按提现金额比例扣回充值时赠送的积分。申请后由门店审核，审核期间可随时撤回。</text>
			<text class="link" @tap="openAgreement">查看《储值协议》中的提现规则</text>
			<button class="btn" :disabled="!canApply || submitting" :loading="submitting" @tap="apply">{{ buttonText }}</button>
		</view>

		<view class="list">
			<view class="list-head"><view class="list-bead"></view><text class="list-title">提现记录</text></view>
			<view v-if="!list.length" class="empty">暂无提现记录</view>
			<view v-for="item in list" :key="item.id" class="row">
				<view class="row-left">
					<text class="row-title">¥{{ money(item.amount) }}</text>
					<text class="row-time">{{ item.applyTime }} 申请</text>
					<text v-if="item.status !== 'PENDING' && item.status !== 'REJECTED' && item.status !== 'CANCELLED' && item.clawedPoints" class="row-sub">扣回 {{ item.clawedPoints }} 积分</text>
					<text v-if="item.rejectReason" class="row-sub reject">驳回原因：{{ item.rejectReason }}</text>
				</view>
				<view class="row-right">
					<text class="status" :class="item.status">{{ STATUS[item.status] || item.status }}</text>
					<text v-if="item.status === 'PENDING'" class="cancel-btn" @tap="cancel(item)">撤回申请</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import { getWithdrawPreview, applyWithdraw, cancelWithdraw, listWithdraw } from '@/api/wallet.js'
	import { requirePhone } from '@/utils/phone.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'

	const STATUS = { PENDING: '审核中', PAYING: '打款中', COMPLETED: '已到账', REJECTED: '已驳回', CANCELLED: '已撤回' }

	// 本金提现（PRD 7.5.2）
	export default {
		data() {
			return { STATUS, preview: {}, list: [], submitting: false }
		},
		computed: {
			canApply() { return !this.preview.pending && Number(this.preview.withdrawable) > 0 },
			willNegativePoints() { return Number(this.preview.withdrawable) > 0 && Number(this.preview.estimatedClawedPoints) > 0 && Number(this.preview.pointsAfterWithdraw) < 0 },
			buttonText() {
				if (this.preview.pending) return '已有提现在处理中'
				if (!(Number(this.preview.withdrawable) > 0)) return '暂无可提现金额'
				return `申请提现 ¥${this.money(this.preview.withdrawable)}`
			}
		},
		onShow() {
			preloadTemplates()
			this.load()
		},
		methods: {
			money(value) { return Number(value || 0).toFixed(2) },
			openAgreement() { uni.navigateTo({ url: '/pages/agreement/agreement?code=STORED' }) },
			async load() {
				try { this.preview = await getWithdrawPreview() } catch (e) {}
				try { this.list = (await listWithdraw({ pageNum: 1, pageSize: 20 })).rows } catch (e) {}
			},
			apply() {
				if (!requirePhone('申请提现')) return
				const claw = Number(this.preview.estimatedClawedPoints || 0)
				const after = Number(this.preview.pointsAfterWithdraw || 0)
				let content = `提现 ¥${this.money(this.preview.withdrawable)}。提现后剩余赠送金清零`
				content += claw > 0 ? `，并预计扣回 ${claw} 充值赠送积分。` : '。'
				if (this.willNegativePoints) {
					content += `\n\n【重要提醒】扣回后你的积分将变为 ${after}（负积分），期间将无法兑换商品和发布悬赏！确定继续提现吗？`
				} else {
					content += '审核期间申请金额将被冻结，待审核状态支持自行撤回。'
				}
				uni.showModal({
					title: this.willNegativePoints ? '负积分风险二次确认' : '确认申请提现',
					content,
					confirmText: this.willNegativePoints ? '知晓并提现' : '确认提现',
					success: async (res) => {
						if (!res.confirm) return
						requestSubscribe(['WITHDRAW'])
						this.submitting = true
						try {
							await applyWithdraw()
							uni.showToast({ title: '已提交，等待门店审核', icon: 'none' })
							this.load()
						} catch (e) {} finally { this.submitting = false }
					}
				})
			},
			cancel(item) {
				uni.showModal({
					title: '撤回提现申请',
					content: `确定撤回 ¥${this.money(item.amount)} 的提现申请吗？撤回后冻结本金将立即解冻，可继续正常消费。`,
					confirmText: '确认撤回',
					success: async (res) => {
						if (!res.confirm) return
						try {
							await cancelWithdraw(item.id)
							uni.showToast({ title: '已撤回，本金已解冻', icon: 'none' })
							this.load()
						} catch (e) {}
					}
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.card { padding: 36rpx 28rpx 32rpx; display: flex; flex-direction: column; @include card; }
	.label { font-size: 24rpx; color: $c-sub; }
	.amount { margin-top: 4rpx; font-size: 72rpx; font-weight: 700; line-height: 1.15; color: $c-title; }
	.calc { margin-top: 28rpx; padding: 22rpx 24rpx; background: $c-fill; border-radius: 20rpx; display: flex; flex-direction: column; gap: 14rpx; }
	.calc-row { display: flex; justify-content: space-between; gap: 24rpx; font-size: 24rpx; color: $c-text; }
	.neg-warn { margin-top: 20rpx; padding: 20rpx 24rpx; background: #FFF2F0; border: 1rpx solid #FFCCC7; border-radius: 18rpx; display: flex; flex-direction: column; gap: 6rpx; }
	.neg-warn-title { font-size: 24rpx; font-weight: 700; color: #CF1322; }
	.neg-warn-text { font-size: 22rpx; color: #CF1322; line-height: 34rpx; }
	.tip { margin-top: 24rpx; font-size: 22rpx; color: $c-sub; line-height: 34rpx; }
	.link { margin-top: 12rpx; font-size: 24rpx; color: $c-primary; }
	.btn {
		@include btn-reset;
		margin-top: 36rpx;
		height: 92rpx; line-height: 92rpx;
		font-size: 30rpx; font-weight: 600;
		border-radius: 46rpx;
		@include btn-primary;

		&::after { border: none; }
	}
	.btn[disabled] { color: #fff; background: #B8C7D9; box-shadow: none; }

	.list { margin-top: 24rpx; padding: 0 28rpx 12rpx; @include card; }
	.list-head { padding: 28rpx 0 12rpx; display: flex; align-items: center; }
	.list-bead { margin-right: 12rpx; @include bead; }
	.list-title { font-size: 30rpx; font-weight: 700; color: $c-title; }
	.empty { padding: 60rpx 0 72rpx; text-align: center; font-size: 24rpx; color: $c-sub; }
	.row { padding: 24rpx 0; display: flex; align-items: center; justify-content: space-between; gap: 24rpx; border-bottom: 1rpx solid $c-line; }
	.row:last-child { border-bottom: none; }
	.row-left { min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
	.row-title { font-size: 32rpx; font-weight: 700; color: $c-title; }
	.row-time, .row-sub { font-size: 22rpx; color: $c-sub; }
	.reject { color: $c-minus; }
	.row-right { flex-shrink: 0; display: flex; flex-direction: column; align-items: flex-end; gap: 10rpx; }
	.status { flex-shrink: 0; font-size: 24rpx; padding: 4rpx 18rpx; border-radius: 18rpx; color: $c-primary; background: $c-primary-soft; }
	.status.COMPLETED { color: $c-success; background: #E9FBEF; }
	.status.REJECTED, .status.CANCELLED { color: $c-sub; background: $c-fill; }
	.cancel-btn { font-size: 22rpx; color: $c-minus; padding: 4rpx 14rpx; border: 1rpx solid $c-minus; border-radius: 20rpx; }
</style>
