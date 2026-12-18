<template>
	<view class="page">
		<view class="tabs">
			<text v-for="t in TABS" :key="t.value" class="tab" :class="{ on: status === t.value }" @tap="setStatus(t.value)">{{ t.label }}</text>
		</view>

		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>还没有兑换记录</text>
		</view>

		<view v-for="item in list" :key="item.orderId" class="card">
			<view class="head">
				<text class="no">{{ item.orderNo }}</text>
				<text class="status" :class="item.status.toLowerCase()">{{ statusText(item) }}</text>
			</view>
			<view class="main">
				<image v-if="item.goodsImage" class="cover" :src="resolveUrl(item.goodsImage)" mode="aspectFill"></image>
				<view v-else class="cover cover-empty"><uni-icons type="gift-filled" size="30" color="#C3D6F0"></uni-icons></view>
				<view class="info">
					<text class="name">{{ item.goodsName }}</text>
					<text class="points">{{ item.points }} 积分</text>
					<text class="time">{{ item.status === 'PENDING' ? '请于 ' + shortTime(item.expireTime) + ' 前到店领取' : '兑换时间 ' + shortTime(item.createTime) }}</text>
				</view>
			</view>
			<view v-if="item.status === 'PENDING'" class="actions">
				<text class="btn ghost" @tap="cancel(item)">取消兑换</text>
				<text class="btn" @tap="goCode">出示会员码</text>
			</view>
			<text v-else-if="item.status === 'CANCELLED' || item.status === 'EXPIRED'" class="cancel-tip">{{ item.cancelReason || '已取消' }}，积分已退回</text>
		</view>

		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { listMyOrders, cancelOrder } from '@/api/exchange.js'
	import { resolveUrl } from '@/utils/request.js'

	const TABS = [
		{ value: 'PENDING', label: '待领取' },
		{ value: 'PICKED', label: '已领取' },
		{ value: 'CLOSED', label: '已取消' }
	]

	// 兑换记录（PRD 7.9、7.11）：领取前可取消，积分退回
	export default {
		data() {
			return { TABS, status: 'PENDING', list: [], pageNum: 1, pageSize: 20, total: 0, loading: false }
		},
		computed: {
			finished() { return this.list.length >= this.total }
		},
		onShow() { this.reload() },
		onPullDownRefresh() { this.reload().finally(() => uni.stopPullDownRefresh()) },
		onReachBottom() { this.loadMore() },
		methods: {
			resolveUrl,
			setStatus(value) { if (this.status !== value) { this.status = value; this.reload() } },
			reload() { this.pageNum = 1; this.list = []; return this.load() },
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const res = await listMyOrders({ pageNum: this.pageNum, pageSize: this.pageSize, status: this.status })
					this.list = this.pageNum === 1 ? res.rows : this.list.concat(res.rows)
					this.total = res.total
				} catch (e) {} finally {
					this.loading = false
				}
			},
			loadMore() {
				if (this.loading || this.finished) return
				this.pageNum++
				this.load()
			},
			statusText(item) {
				if (item.status === 'PENDING') return '待领取'
				if (item.status === 'PICKED') return '已领取'
				if (item.status === 'EXPIRED') return '已超时'
				return '已取消'
			},
			shortTime(value) {
				if (!value) return ''
				const text = String(value).replace('T', ' ').replace(/-/g, '/')
				return text.slice(5, 16)
			},
			cancel(item) {
				uni.showModal({
					title: '取消兑换',
					content: `确定取消「${item.goodsName}」的兑换吗？${item.points} 积分会退回。`,
					confirmText: '取消兑换',
					confirmColor: '#FF3B30',
					success: async (res) => {
						if (!res.confirm) return
						try {
							await cancelOrder(item.orderId)
							uni.showToast({ title: '已取消，积分已退回', icon: 'none' })
							this.reload()
						} catch (e) {}
					}
				})
			},
			goCode() { uni.navigateTo({ url: '/pages/code/code' }) }
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.tabs { margin-bottom: 24rpx; padding: 8rpx; display: flex; @include card; }
	.tab {
		flex: 1;
		height: 72rpx;
		line-height: 72rpx;
		text-align: center;
		font-size: 28rpx;
		color: $c-text;
		border-radius: 20rpx;

		&.on { font-weight: 600; color: $c-primary; background: $c-primary-soft; }
	}

	.empty { @include empty-state; }
	.empty-img { @include empty-img; }

	.card { margin-bottom: 20rpx; padding: 28rpx; @include card; }
	.head { display: flex; align-items: center; justify-content: space-between; }
	.no { font-size: 22rpx; color: $c-sub; }
	.status { font-size: 24rpx; font-weight: 600; }
	.status.pending { color: $c-warn; }
	.status.picked { color: $c-success; }
	.status.cancelled, .status.expired { color: $c-sub; }
	.main { margin-top: 20rpx; display: flex; gap: 20rpx; }
	.cover { flex-shrink: 0; width: 148rpx; height: 148rpx; border-radius: 20rpx; background: #E8F0FB; }
	.cover-empty { display: flex; align-items: center; justify-content: center; }
	.info { min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
	.name { font-size: 28rpx; font-weight: 600; color: $c-title; }
	.points { font-size: 28rpx; font-weight: 700; color: $c-accent; }
	.time { font-size: 22rpx; color: $c-sub; }
	.actions { margin-top: 24rpx; padding-top: 24rpx; display: flex; justify-content: flex-end; gap: 16rpx; border-top: 1rpx solid $c-line; }
	.btn {
		padding: 14rpx 32rpx;
		font-size: 24rpx;
		font-weight: 600;
		border-radius: 32rpx;
		@include btn-primary;

		&.ghost { font-weight: 400; color: $c-text; background: $c-fill; box-shadow: none; }
	}
	.cancel-tip { display: block; margin-top: 20rpx; padding: 14rpx 20rpx; font-size: 22rpx; color: $c-sub; background: $c-fill; border-radius: 16rpx; }
</style>
