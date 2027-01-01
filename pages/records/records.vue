<template>
	<view class="page">
		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>还没有消费记录，到店开台消费后会显示在这里</text>
		</view>
		<view v-for="item in list" :key="item.id" class="card">
			<view class="head">
				<view class="head-left">
					<text class="type" :class="item.bizType === 'NAIL' ? 'nail' : 'bead'">{{ item.bizType === 'NAIL' ? '美甲' : '拼豆' }}</text>
					<text class="seat">{{ item.seatName }}</text>
				</view>
				<text class="points" v-if="item.points > 0">+{{ item.points }} 积分</text>
				<text class="points muted" v-else>未计分</text>
			</view>
			<view class="row"><text class="label">套餐</text><text class="value">{{ (item.packages || []).join('、') || '未匹配套餐' }}</text></view>
			<view class="row"><text class="label">开台时间</text><text class="value">{{ item.openTime }}</text></view>
			<view class="row"><text class="label">实际时长</text><text class="value">{{ minutesText(item.actualMinutes) }}</text></view>
			<view class="row"><text class="label">支付渠道</text><text class="value">{{ channelText(item.payChannel) }}</text></view>
			<view class="row" v-if="Number(item.couponDiscount) > 0"><text class="label">优惠券抵扣</text><text class="value">-¥{{ Number(item.couponDiscount).toFixed(2) }}<text v-if="item.couponName">（{{ item.couponName }}）</text></text></view>
			<view class="row" v-if="Number(item.deductAmount) > 0"><text class="label">储值扣款</text><text class="value">¥{{ Number(item.deductAmount).toFixed(2) }}</text></view>
			<view class="row" v-if="Number(item.cashAmount) > 0"><text class="label">现场补差</text><text class="value">¥{{ Number(item.cashAmount).toFixed(2) }}</text></view>
			<view class="row"><text class="label">消费单号</text><text class="value">{{ item.settleNo }}</text></view>
			<text v-if="item.status === 'REVOKED'" class="revoked">该结算已撤销，储值扣款已退回，积分已冲回</text>
		</view>
		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { listSettlements } from '@/api/member.js'

	const CHANNEL_TEXT = { STORED: '储值余额', MEITUAN: '美团团购', DOUYIN: '抖音团购', ONSITE: '现场支付' }

	export default {
		data() {
			return { list: [], pageNum: 1, pageSize: 10, total: 0, loading: false }
		},
		computed: {
			finished() { return this.list.length >= this.total }
		},
		onShow() {
			this.pageNum = 1
			this.list = []
			this.load()
		},
		async onPullDownRefresh() {
			this.pageNum = 1
			await this.load()
			uni.stopPullDownRefresh()
		},
		onReachBottom() { this.loadMore() },
		methods: {
			channelText(value) { return CHANNEL_TEXT[value] || value || '—' },
			minutesText(minutes) {
				return minutes >= 60 ? `${Math.floor(minutes / 60)} 小时 ${minutes % 60} 分` : `${minutes} 分钟`
			},
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const res = await listSettlements({ pageNum: this.pageNum, pageSize: this.pageSize })
					this.list = this.pageNum === 1 ? res.rows : this.list.concat(res.rows)
					this.total = res.total
				} finally {
					this.loading = false
				}
			},
			loadMore() {
				if (this.loading || this.finished) return
				this.pageNum++
				this.load()
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.empty { @include empty-state; }
	.empty-img { @include empty-img; }

	.card { margin-bottom: 24rpx; padding: 28rpx; @include card; }
	.head { display: flex; align-items: center; justify-content: space-between; padding-bottom: 20rpx; border-bottom: 1rpx solid $c-line; }
	.head-left { display: flex; align-items: center; gap: 16rpx; }
	.type { font-size: 22rpx; font-weight: 600; padding: 4rpx 16rpx; border-radius: 18rpx; }
	.type.bead { color: $c-primary; background: $c-primary-soft; }
	.type.nail { color: #F0507F; background: #FFEAF1; }
	.seat { font-size: 28rpx; font-weight: 600; color: $c-title; }
	.points { font-size: 28rpx; font-weight: 700; color: $c-success; }
	.points.muted { color: $c-faint; font-weight: 400; font-size: 24rpx; }
	.row { display: flex; justify-content: space-between; gap: 24rpx; padding-top: 16rpx; }
	.label { flex-shrink: 0; font-size: 24rpx; color: $c-sub; }
	.value { font-size: 24rpx; color: $c-title; text-align: right; }
	.revoked { display: block; margin-top: 20rpx; padding: 14rpx 20rpx; font-size: 22rpx; color: #D48806; background: #FFF7E6; border-radius: 16rpx; }
</style>
