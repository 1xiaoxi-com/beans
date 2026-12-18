<template>
	<view class="page">
		<view class="balance">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<text class="balance-label">当前余额（元）</text>
			<text class="balance-num">{{ money(assets.balance) }}</text>
		</view>

		<view class="section-head">
			<view class="section-bead"></view>
			<text class="section-title">选择充值套餐</text>
		</view>
		<view v-if="!packages.length && !loading" class="empty">门店暂未上架充值套餐</view>
		<view class="packages">
			<view v-for="p in packages" :key="p.id" class="package" :class="{ active: selected === p.id }" @tap="selected = p.id">
				<text v-if="p.badge" class="badge">{{ p.badge }}</text>
				<text class="amount">¥{{ money(p.amount) }}</text>
				<text class="gift" v-if="Number(p.giftAmount)">送 ¥{{ money(p.giftAmount) }}</text>
				<text class="gift" v-if="p.giftPoints">送 {{ p.giftPoints }} 积分</text>
				<text class="total">到账 ¥{{ money(Number(p.amount) + Number(p.giftAmount)) }}</text>
			</view>
		</view>

		<view class="agree" @tap="agreed = !agreed">
			<view class="check" :class="{ on: agreed }"><uni-icons v-if="agreed" type="checkmarkempty" size="14" color="#fff"></uni-icons></view>
			<text>我已阅读并同意</text>
			<text class="link" @tap.stop="openAgreement">《储值协议》</text>
		</view>
		<text class="tip">充值金额计入本金，可申请提现；赠送金额和积分不可提现。余额只能到店消费，不能转让。</text>

		<button class="btn" :disabled="!payEnabled" @tap="pay">{{ payEnabled ? '立即充值' : '在线充值暂未开放，请到店充值' }}</button>
	</view>
</template>

<script>
	import { getRechargePackages, createRechargeOrder, getRechargeOrder } from '@/api/wallet.js'
	import { getAssets } from '@/api/member.js'
	import { requirePhone } from '@/utils/phone.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'

	// 充值（PRD 7.5.1）：只支持按套餐充值；payEnabled 为 false（商户号未配置）时按钮置灰
	export default {
		data() {
			return { packages: [], payEnabled: false, selected: null, agreed: false, loading: false, paying: false, assets: { balance: 0 } }
		},
		onLoad() {
			// 未绑定手机号时先引导绑定（PRD 7.1 验收第 3 条）
			requirePhone('充值')
		},
		onShow() {
			preloadTemplates()
			this.load()
		},
		methods: {
			money(value) { return Number(value || 0).toFixed(2) },
			openAgreement() { uni.navigateTo({ url: '/pages/agreement/agreement?code=STORED' }) },
			async load() {
				this.loading = true
				try {
					const res = await getRechargePackages()
					this.packages = res.packages || []
					this.payEnabled = !!res.payEnabled
					if (!this.selected && this.packages.length) this.selected = this.packages[0].id
				} catch (e) {} finally { this.loading = false }
				try { this.assets = await getAssets(false) } catch (e) {}
			},
			async pay() {
				if (this.paying) return
				if (!requirePhone('充值')) return
				if (!this.selected) return uni.showToast({ title: '请选择充值套餐', icon: 'none' })
				if (!this.agreed) return uni.showToast({ title: '请先阅读并同意《储值协议》', icon: 'none' })
				requestSubscribe(['RECHARGE'])
				this.paying = true
				try {
					const order = await createRechargeOrder(this.selected)
					try {
						await this.requestPay(order)
					} catch (e) {
						// 取消支付：订单留在待支付，15 分钟后由定时任务关闭
						uni.showToast({ title: '已取消支付', icon: 'none' })
						return
					}
					await this.confirmPaid(order.orderNo)
				} catch (e) {} finally { this.paying = false }
			},
			requestPay(order) {
				return new Promise((resolve, reject) => {
					uni.requestPayment({
						provider: 'wxpay',
						timeStamp: String(order.timeStamp),
						nonceStr: order.nonceStr,
						package: order.package,
						signType: order.signType,
						paySign: order.paySign,
						success: resolve,
						fail: reject
					})
				})
			},
			// 支付完成后轮询订单，最多约 10 秒；回调稍有延迟时后端查单也会补单
			async confirmPaid(orderNo) {
				uni.showLoading({ title: '确认到账中' })
				try {
					for (let i = 0; i < 5; i++) {
						const order = await getRechargeOrder(orderNo)
						if (order.status === 'PAID') {
							uni.hideLoading()
							uni.showToast({ title: '充值成功', icon: 'success' })
							this.load()
							return
						}
						await new Promise(r => setTimeout(r, 2000))
					}
					uni.hideLoading()
					uni.showModal({ title: '支付结果确认中', content: '已完成支付，到账可能有延迟，请稍后在「我的」页查看余额。', showCancel: false })
				} catch (e) {
					uni.hideLoading()
				}
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.balance { padding: 36rpx 32rpx; display: flex; flex-direction: column; @include hero-card; }
	.hero-bg { @include card-bg; }
	.balance-label { font-size: 24rpx; opacity: .9; }
	.balance-num { margin-top: 4rpx; font-size: 68rpx; font-weight: 700; line-height: 1.15; }

	.section-head { margin: 40rpx 4rpx 0; display: flex; align-items: center; }
	.section-bead { margin-right: 12rpx; @include bead; }
	.section-title { font-size: 32rpx; font-weight: 700; color: $c-title; }
	.empty { margin-top: 20rpx; padding: 64rpx 0; text-align: center; font-size: 24rpx; color: $c-sub; @include card; }

	.packages { display: flex; flex-wrap: wrap; justify-content: space-between; }
	.package {
		position: relative;
		width: 341rpx;
		margin-top: 20rpx;
		padding: 40rpx 24rpx 28rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 8rpx;
		border: 3rpx solid #fff;
		box-sizing: border-box;
		overflow: hidden;
		@include card;

		&.active { border-color: $c-primary; background: #F3F8FF; box-shadow: 0 10rpx 28rpx rgba(0, 122, 255, .16); }
	}
	.badge { position: absolute; top: 0; right: 0; padding: 4rpx 18rpx; font-size: 20rpx; color: #fff; background: linear-gradient(135deg, #FF9A5A 0%, #FF6A3D 100%); border-radius: 0 0 0 20rpx; }
	.amount { font-size: 48rpx; font-weight: 700; color: $c-title; }
	.active .amount { color: $c-primary; }
	.gift { font-size: 24rpx; color: #F2721E; }
	.total { margin-top: 4rpx; font-size: 22rpx; color: $c-sub; }

	.agree { margin-top: 36rpx; display: flex; align-items: center; gap: 12rpx; font-size: 26rpx; color: $c-text; }
	.check { flex-shrink: 0; width: 36rpx; height: 36rpx; border: 2rpx solid $c-faint; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-sizing: border-box; }
	.check.on { background: $c-primary; border-color: $c-primary; }
	.link { color: $c-primary; }
	.tip { display: block; margin-top: 16rpx; font-size: 22rpx; color: $c-sub; line-height: 34rpx; }
	.btn {
		@include btn-reset;
		margin-top: 48rpx;
		height: 92rpx; line-height: 92rpx;
		font-size: 30rpx; font-weight: 600;
		border-radius: 46rpx;
		@include btn-primary;

		&::after { border: none; }
	}
	.btn[disabled] { color: #fff; background: #B8C7D9; box-shadow: none; }
</style>
