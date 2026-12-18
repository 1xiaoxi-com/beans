<template>
	<view class="page">
		<!-- 积分余额（PRD 7.9） -->
		<view class="asset" @tap="goPoints">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<view class="asset-left">
				<text class="asset-label">可用积分</text>
				<text class="asset-num">{{ points }}</text>
			</view>
			<view class="asset-links">
				<view class="asset-link" hover-class="asset-link-hover" @tap.stop="goPoints">
					<text>积分明细</text>
					<uni-icons type="right" size="12" color="#fff"></uni-icons>
				</view>
				<view class="asset-link" hover-class="asset-link-hover" @tap.stop="goOrders">
					<text>兑换记录</text>
					<uni-icons type="right" size="12" color="#fff"></uni-icons>
				</view>
			</view>
		</view>
		<view class="tip">
			<uni-icons type="info-filled" size="16" color="#4DA3FF"></uni-icons>
			<text class="tip-text">积分可兑换门店实物，兑换后到店出示会员码领取，不支持快递</text>
		</view>

		<view v-if="!goods.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>门店还没有上架兑换商品</text>
		</view>

		<view class="grid">
			<view v-for="g in goods" :key="g.goodsId" class="card" :class="{ off: !!g.disabledReason }" hover-class="pressed" @tap="confirm(g)">
				<image v-if="g.image" class="cover" :src="resolveUrl(g.image)" mode="aspectFill"></image>
				<view v-else class="cover cover-empty"><uni-icons type="gift-filled" size="42" color="#C3D6F0"></uni-icons></view>
				<view class="body">
					<text class="name">{{ g.name }}</text>
					<view class="row">
						<text class="points">{{ g.points }}<text class="unit"> 积分</text></text>
						<text class="stock">{{ g.stock > 0 ? '剩 ' + g.stock : '已兑完' }}</text>
					</view>
					<view class="tags">
						<text v-if="g.limitPerMember" class="tag">每人限 {{ g.limitPerMember }} 件</text>
						<text v-if="g.disabledReason" class="tag warn">{{ g.disabledReason }}</text>
						<text v-else class="tag ok">可兑换</text>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import { getGoods, exchange } from '@/api/exchange.js'
	import { resolveUrl } from '@/utils/request.js'
	import { requirePhone } from '@/utils/phone.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'

	// 积分兑换（PRD 7.9）：扣积分生成待领取兑换单，到店出示会员码由店员核销
	export default {
		data() {
			// 兑换后的领取有效天数读后台规则，接口没带时按 30 天
			return { points: 0, goods: [], expireDays: 30, loading: false, exchanging: false }
		},
		onShow() {
			preloadTemplates()
			this.load()
		},
		onPullDownRefresh() {
			this.load().finally(() => uni.stopPullDownRefresh())
		},
		methods: {
			resolveUrl,
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const res = await getGoods()
					this.points = res.points
					this.goods = res.goods
					if (res.expireDays) this.expireDays = res.expireDays
				} catch (e) {} finally {
					this.loading = false
				}
			},
			confirm(g) {
				if (g.disabledReason) return uni.showToast({ title: g.disabledReason, icon: 'none' })
				if (!requirePhone('兑换商品')) return
				uni.showModal({
					title: '确认兑换',
					content: `用 ${g.points} 积分兑换「${g.name}」？兑换后 ${this.expireDays} 天内到店出示会员码领取，领取前可取消并退回积分。`,
					confirmText: '兑换',
					success: (res) => {
						if (!res.confirm) return
						requestSubscribe(['EXCHANGE_EXPIRE'])
						this.submit(g)
					}
				})
			},
			async submit(g) {
				if (this.exchanging) return
				this.exchanging = true
				try {
					await exchange(g.goodsId)
					uni.showToast({ title: '兑换成功，请到店领取', icon: 'none' })
					this.load()
				} catch (e) {} finally {
					this.exchanging = false
				}
			},
			goPoints() { uni.navigateTo({ url: '/pages/points/points' }) },
			goOrders() { uni.navigateTo({ url: '/pages/exchange-orders/exchange-orders' }) }
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page {
		min-height: 100vh;
		padding: 0 24rpx 48rpx;
		box-sizing: border-box;
		@include page-top-fade;
	}

	.pressed { opacity: .8; }

	.asset {
		margin-top: 16rpx;
		padding: 36rpx 32rpx;
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 24rpx;
		@include hero-card;

		&-left { min-width: 0; display: flex; flex-direction: column; gap: 6rpx; }
		&-label { font-size: 24rpx; opacity: .9; }
		&-num { font-size: 72rpx; font-weight: 700; line-height: 1.15; }
		&-links { flex-shrink: 0; display: flex; flex-direction: column; gap: 16rpx; }
		&-link {
			height: 56rpx;
			padding: 0 18rpx 0 24rpx;
			display: flex;
			align-items: center;
			gap: 6rpx;
			font-size: 24rpx;
			background: rgba(255, 255, 255, .2);
			border-radius: 28rpx;
		}
		&-link-hover { background: rgba(255, 255, 255, .34); }
	}
	.hero-bg { @include card-bg; }

	.tip {
		margin: 20rpx 8rpx 0;
		display: flex;
		align-items: flex-start;
		gap: 10rpx;

		&-text { flex: 1; font-size: 22rpx; line-height: 32rpx; color: $c-sub; }
	}

	.empty {
		padding: 140rpx 0;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 28rpx;
		font-size: 26rpx;
		color: $c-sub;

		&-img { @include empty-img; }
	}

	.grid { margin-top: 8rpx; display: flex; flex-wrap: wrap; justify-content: space-between; }
	.card {
		width: 341rpx;
		margin-top: 20rpx;
		overflow: hidden;
		@include card;

		&.off { opacity: .6; }
	}
	.cover { display: block; width: 341rpx; height: 280rpx; background: #E8F0FB; }
	.cover-empty { display: flex; align-items: center; justify-content: center; }
	.body { padding: 20rpx 20rpx 24rpx; }
	.name { display: block; font-size: 28rpx; font-weight: 600; color: $c-title; @include ellipsis; }
	.row { margin-top: 10rpx; display: flex; align-items: baseline; justify-content: space-between; }
	.points { font-size: 36rpx; font-weight: 700; color: $c-accent; }
	.unit { font-size: 22rpx; font-weight: 400; }
	.stock { font-size: 22rpx; color: $c-sub; }
	.tags { margin-top: 12rpx; display: flex; flex-wrap: wrap; gap: 8rpx; }
	.tag {
		padding: 2rpx 12rpx;
		font-size: 20rpx;
		color: $c-sub;
		background: $c-fill;
		border-radius: 12rpx;

		&.ok { color: $c-success; background: #E9FBEF; }
		&.warn { color: $c-accent; background: #FFF1E8; }
	}
</style>
