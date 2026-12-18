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
			</view>
			<text class="tip">只能提现本金，每次提取全部可提现金额。提现后剩余赠送金清零，并按提现金额比例扣回充值时赠送的积分。申请后由门店审核，审核期间申请提现的金额会被冻结，其余余额仍可使用。</text>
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
					<text v-if="item.status !== 'PENDING' && item.status !== 'REJECTED' && item.clawedPoints" class="row-sub">扣回 {{ item.clawedPoints }} 积分</text>
					<text v-if="item.rejectReason" class="row-sub reject">驳回原因：{{ item.rejectReason }}</text>
				</view>
				<text class="status" :class="item.status">{{ STATUS[item.status] || item.status }}</text>
			</view>
		</view>
	</view>
</template>

<script>
	import { getWithdrawPreview, applyWithdraw, listWithdraw } from '@/api/wallet.js'
	import { requirePhone } from '@/utils/phone.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'

	const STATUS = { PENDING: '审核中', PAYING: '打款中', COMPLETED: '已到账', REJECTED: '已驳回' }

	// 本金提现（PRD 7.5.2）
	export default {
		data() {
			return { STATUS, preview: {}, list: [], submitting: false }
		},
		computed: {
			canApply() { return !this.preview.pending && Number(this.preview.withdrawable) > 0 },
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
				uni.showModal({
					title: '确认申请提现',
					content: `提现 ¥${this.money(this.preview.withdrawable)}。提现后剩余赠送金清零，并扣回相应的充值赠送积分。审核期间申请提现的金额会被冻结，其余余额仍可使用。`,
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
	.status { flex-shrink: 0; font-size: 24rpx; padding: 4rpx 18rpx; border-radius: 18rpx; color: $c-primary; background: $c-primary-soft; }
	.status.COMPLETED { color: $c-success; background: #E9FBEF; }
	.status.REJECTED { color: $c-sub; background: $c-fill; }
</style>
