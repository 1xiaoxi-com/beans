<template>
	<view class="page">
		<view class="asset">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<text class="asset-label">可用余额（元）</text>
			<text class="asset-num">{{ money(assets.balance) }}</text>
			<view class="parts">
				<view class="part"><text class="part-num">{{ money(assets.principal) }}</text><text class="part-label">本金</text></view>
				<view class="part"><text class="part-num">{{ money(assets.gift) }}</text><text class="part-label">赠送金</text></view>
				<view class="part"><text class="part-num">{{ money(assets.rebate) }}</text><text class="part-label">返利金</text></view>
			</view>
			<text class="asset-tip">余额只能到店消费，不能转给他人；消费时先扣赠送金，再扣返利金，最后扣本金。赠送金和返利金不能提现</text>
		</view>

		<view class="list">
			<view class="list-head"><view class="list-bead"></view><text class="list-title">余额明细</text></view>
			<view v-if="!list.length && !loading" class="empty">
				<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
				<text>还没有余额记录</text>
			</view>
			<view v-for="item in list" :key="item.id" class="row">
				<view class="row-left">
					<text class="row-title">{{ item.title }}</text>
					<text class="row-time">{{ item.time }}</text>
					<text class="row-parts">{{ partsText(item) }}</text>
				</view>
				<view class="row-right">
					<text class="row-change" :class="Number(item.change) < 0 ? 'minus' : 'plus'">{{ Number(item.change) > 0 ? '+' : '' }}{{ money(item.change) }}</text>
					<text class="row-balance">余额 {{ money(item.balance) }}</text>
				</view>
			</view>
		</view>
		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { getAssets, listBalance } from '@/api/member.js'

	export default {
		data() {
			return {
				assets: { balance: 0, principal: 0, gift: 0, rebate: 0 },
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
			money(value) { return Number(value || 0).toFixed(2) },
			/** 每条流水拆分到三部分，只列出有变动的部分 */
			partsText(item) {
				const parts = [['本金', item.principal], ['赠送金', item.gift], ['返利金', item.rebate]]
					.filter(([, v]) => Number(v))
					.map(([name, v]) => `${name} ${Number(v) > 0 ? '+' : ''}${this.money(v)}`)
				return parts.join('  ')
			},
			async loadAssets() {
				try { this.assets = await getAssets(false) } catch (e) {}
			},
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const res = await listBalance({ pageNum: this.pageNum, pageSize: this.pageSize })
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
	.asset-num { margin-top: 4rpx; font-size: 72rpx; font-weight: 700; line-height: 1.15; }
	.parts { margin-top: 28rpx; padding: 22rpx 0; display: flex; background: rgba(255, 255, 255, .15); border-radius: 24rpx; }
	.part { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 4rpx; }
	.part-num { font-size: 30rpx; font-weight: 700; }
	.part-label { font-size: 22rpx; opacity: .85; }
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
	.row-parts { font-size: 22rpx; color: $c-sub; }
	.row-right { flex-shrink: 0; display: flex; flex-direction: column; align-items: flex-end; gap: 8rpx; }
	.row-change { font-size: 32rpx; font-weight: 700; }
	.plus { color: $c-success; }
	.minus { color: $c-minus; }
	.row-balance { font-size: 22rpx; color: $c-sub; }
</style>
