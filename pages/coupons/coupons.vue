<template>
	<view class="page">
		<view class="tabs">
			<view class="tab" :class="{ on: tab === 'mine' }" @tap="switchTab('mine')">我的优惠券（{{ mine.length }}）</view>
			<view class="tab" :class="{ on: tab === 'center' }" @tap="switchTab('center')">领券中心（{{ center.length }}）</view>
		</view>

		<!-- 我的优惠券 -->
		<template v-if="tab === 'mine'">
			<view v-if="!mine.length" class="empty">
				<text class="empty-text">暂无优惠券，去领券中心看看吧</text>
				<button class="empty-btn" @tap="switchTab('center')">前往领券中心</button>
			</view>
			<view v-for="c in mine" :key="c.memberCouponId" class="ticket" :class="c.status">
				<view class="ticket-left">
					<text class="ticket-val">{{ valueText(c) }}</text>
					<text class="ticket-cond">{{ Number(c.minAmount) > 0 ? `满¥${money(c.minAmount)}可用` : '无门槛' }}</text>
				</view>
				<view class="ticket-right">
					<view class="ticket-head">
						<text class="ticket-name">{{ c.couponName }}</text>
						<text class="ticket-biz">{{ BIZ[c.bizType] || '通用' }}</text>
					</view>
					<text class="ticket-time">有效期至 {{ String(c.expireTime || '').slice(0, 16) }}</text>
					<view class="ticket-foot">
						<text v-if="c.status === 'UNUSED'" class="ticket-code" @tap="copyCode(c.couponCode)">券码：{{ c.couponCode }}（点击复制）</text>
						<text v-else class="ticket-status">{{ STATUS[c.status] || c.status }}</text>
					</view>
				</view>
			</view>
		</template>

		<!-- 领券中心 -->
		<template v-else>
			<view v-if="!center.length" class="empty">
				<text class="empty-text">门店暂未上架可领优惠券</text>
			</view>
			<view v-for="c in center" :key="c.id" class="ticket" :class="{ USED: !c.canClaim }">
				<view class="ticket-left">
					<text class="ticket-val">{{ valueText(c) }}</text>
					<text class="ticket-cond">{{ Number(c.minAmount) > 0 ? `满¥${money(c.minAmount)}可用` : '无门槛' }}</text>
				</view>
				<view class="ticket-right">
					<view class="ticket-head">
						<text class="ticket-name">{{ c.name }}</text>
						<text class="ticket-biz">{{ BIZ[c.bizType] || '通用' }}</text>
					</view>
					<text class="ticket-time">领取后 {{ c.validDays }} 天有效 · 每人限领 {{ c.perLimit }} 张</text>
					<text v-if="c.remark" class="ticket-remark">{{ c.remark }}</text>
					<view class="ticket-foot">
						<text class="ticket-status">已领 {{ c.myClaimed }} 张</text>
						<button class="claim-btn" :disabled="!c.canClaim || claimingId === c.id" :loading="claimingId === c.id" @tap="claim(c)">
							{{ c.soldOut ? '已领完' : (c.canClaim ? '立即领取' : '已达上限') }}
						</button>
					</view>
				</view>
			</view>
		</template>
	</view>
</template>

<script>
	import { getCouponCenter, claimCoupon, listMyCoupons } from '@/api/coupon.js'

	const BIZ = { ALL: '全场通用', BEAD: '拼豆专用', NAIL: '美甲专用' }
	const STATUS = { UNUSED: '待使用', USED: '已使用', EXPIRED: '已过期' }

	export default {
		data() {
			return { BIZ, STATUS, tab: 'mine', mine: [], center: [], claimingId: null }
		},
		onShow() { this.loadAll() },
		onPullDownRefresh() { this.loadAll().finally(() => uni.stopPullDownRefresh()) },
		methods: {
			money(v) { return Number(v || 0).toFixed(0) },
			valueText(c) { return c.type === 'DISCOUNT' ? `${c.discountRate}折` : `¥${Number(c.discountAmount || 0)}` },
			switchTab(t) { this.tab = t },
			async loadAll() {
				try { this.mine = await listMyCoupons() } catch (e) {}
				try { this.center = await getCouponCenter() } catch (e) {}
			},
			async claim(c) {
				if (!c.canClaim || this.claimingId) return
				this.claimingId = c.id
				try {
					const res = await claimCoupon(c.id)
					uni.showToast({ title: '领取成功！到店出示券码即可核销', icon: 'none' })
					await this.loadAll()
					if (res && res.couponCode) this.tab = 'mine'
				} catch (e) {} finally { this.claimingId = null }
			},
			copyCode(code) {
				uni.setClipboardData({ data: code, success: () => uni.showToast({ title: '券码已复制，请出示给店员核销', icon: 'none' }) })
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; padding-top: 16rpx; }
	.tabs { display: flex; background: #fff; border-radius: 24rpx; padding: 8rpx; margin-bottom: 24rpx; box-shadow: 0 4rpx 16rpx rgba(31, 78, 150, .06); }
	.tab { flex: 1; text-align: center; height: 72rpx; line-height: 72rpx; font-size: 26rpx; color: $c-sub; border-radius: 18rpx; }
	.tab.on { color: #fff; font-weight: 600; background: $grad-primary; }

	.empty { padding: 120rpx 32rpx; display: flex; flex-direction: column; align-items: center; gap: 24rpx; }
	.empty-text { font-size: 26rpx; color: $c-sub; }
	.empty-btn { @include btn-reset; padding: 0 44rpx; height: 76rpx; line-height: 76rpx; font-size: 26rpx; font-weight: 600; border-radius: 38rpx; @include btn-primary; &::after { border: none; } }

	.ticket { margin-bottom: 22rpx; display: flex; overflow: hidden; @include card; }
	.ticket.USED, .ticket.EXPIRED { opacity: .62; }
	.ticket-left {
		width: 210rpx; flex-shrink: 0;
		background: linear-gradient(135deg, #FF7A45, #FF4D4F);
		color: #fff; padding: 28rpx 16rpx;
		display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8rpx;
	}
	.ticket.USED .ticket-left, .ticket.EXPIRED .ticket-left { background: #B8C4D4; }
	.ticket-val { font-size: 46rpx; font-weight: 700; line-height: 1.1; }
	.ticket-cond { font-size: 20rpx; opacity: .92; }
	.ticket-right { flex: 1; min-width: 0; padding: 24rpx; display: flex; flex-direction: column; gap: 10rpx; }
	.ticket-head { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; }
	.ticket-name { font-size: 28rpx; font-weight: 700; color: $c-title; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
	.ticket-biz { flex-shrink: 0; font-size: 20rpx; color: $c-primary; background: $c-primary-soft; padding: 2rpx 12rpx; border-radius: 12rpx; }
	.ticket-time, .ticket-remark { font-size: 22rpx; color: $c-sub; }
	.ticket-foot { margin-top: 6rpx; display: flex; align-items: center; justify-content: space-between; gap: 12rpx; }
	.ticket-code { font-size: 22rpx; font-weight: 600; color: $c-primary; background: $c-primary-soft; padding: 6rpx 16rpx; border-radius: 14rpx; }
	.ticket-status { font-size: 22rpx; color: $c-sub; }
	.claim-btn {
		@include btn-reset;
		height: 56rpx; line-height: 56rpx; padding: 0 26rpx;
		font-size: 24rpx; font-weight: 600; border-radius: 28rpx;
		@include btn-primary;
		&::after { border: none; }
	}
	.claim-btn[disabled] { color: #fff; background: #C9D3E0; box-shadow: none; }
</style>
