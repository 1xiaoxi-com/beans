<template>
	<view class="page">
		<view class="asset">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<text class="asset-label">可用积分</text>
			<text class="asset-num">{{ assets.points }}</text>
			<view class="asset-more">
				<text class="asset-chip">冻结 {{ assets.frozenPoints }}</text>
				<text class="asset-chip">累计获得 {{ assets.totalEarned }}</text>
			</view>
			<text class="asset-tip">积分永久有效，可用于兑换商品和发布悬赏，不能兑现或转赠</text>
		</view>

		<view class="list">
			<view class="list-head"><view class="list-bead"></view><text class="list-title">积分明细</text></view>
			<view v-if="!list.length && !loading" class="empty">
				<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
				<text>还没有积分记录，到店开台消费即可获得</text>
			</view>
			<view v-for="item in list" :key="item.id" class="row">
				<view class="row-left">
					<text class="row-title">{{ item.title }}</text>
					<text class="row-time">{{ item.time }}</text>
				</view>
				<view class="row-right">
					<text class="row-change" :class="item.change < 0 ? 'minus' : 'plus'">{{ item.change > 0 ? '+' : '' }}{{ item.change }}</text>
					<text class="row-balance">余额 {{ item.balance }}</text>
				</view>
			</view>
		</view>
		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { getAssets, listPoints } from '@/api/member.js'

	export default {
		data() {
			return {
				assets: { points: 0, frozenPoints: 0, totalEarned: 0 },
				list: [],
				pageNum: 1,
				pageSize: 20,
				total: 0,
				loading: false
			}
		},
		computed: {
			finished() { return this.list.length >= this.total }
		},
		onShow() {
			this.pageNum = 1
			this.list = []
			this.loadAssets()
			this.load()
		},
		onReachBottom() { this.loadMore() },
		methods: {
			async loadAssets() {
				try { this.assets = await getAssets(false) } catch (e) {}
			},
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const res = await listPoints({ pageNum: this.pageNum, pageSize: this.pageSize })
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

	.asset { padding: 40rpx 32rpx 32rpx; display: flex; flex-direction: column; @include hero-card; }
	.hero-bg { @include card-bg; }
	.asset-label { font-size: 24rpx; opacity: .9; }
	.asset-num { margin-top: 4rpx; font-size: 76rpx; font-weight: 700; line-height: 1.15; }
	.asset-more { margin-top: 24rpx; display: flex; flex-wrap: wrap; gap: 16rpx; }
	.asset-chip { padding: 6rpx 20rpx; font-size: 22rpx; background: rgba(255, 255, 255, .18); border-radius: 20rpx; }
	.asset-tip { margin-top: 24rpx; font-size: 22rpx; opacity: .8; line-height: 32rpx; }

	.list { margin-top: 24rpx; padding: 0 28rpx 12rpx; @include card; }
	.list-head { padding: 28rpx 0 12rpx; display: flex; align-items: center; }
	.list-bead { margin-right: 12rpx; @include bead; }
	.list-title { font-size: 30rpx; font-weight: 700; color: $c-title; }
	.empty { @include empty-state(90rpx); }
	.empty-img { @include empty-img; }
	.row { padding: 24rpx 0; display: flex; align-items: center; justify-content: space-between; gap: 24rpx; border-bottom: 1rpx solid $c-line; }
	.row:last-child { border-bottom: none; }
	.row-left { min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
	.row-title { font-size: 28rpx; color: $c-title; }
	.row-time { font-size: 22rpx; color: $c-sub; }
	.row-right { flex-shrink: 0; display: flex; flex-direction: column; align-items: flex-end; gap: 8rpx; }
	.row-change { font-size: 32rpx; font-weight: 700; }
	.plus { color: $c-success; }
	.minus { color: $c-minus; }
	.row-balance { font-size: 22rpx; color: $c-sub; }
</style>
