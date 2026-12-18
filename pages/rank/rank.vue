<template>
	<view class="page">
		<view class="tabs">
			<text class="tab" :class="{ on: board === 'TAKER' }" @tap="setBoard('TAKER')">接单榜</text>
			<text class="tab" :class="{ on: board === 'PUBLISHER' }" @tap="setBoard('PUBLISHER')">发布榜</text>
		</view>
		<view class="periods">
			<text v-for="p in PERIODS" :key="p.value" class="chip" :class="{ on: periodType === p.value }" @tap="setPeriod(p.value)">{{ p.label }}</text>
		</view>
		<text class="rule">{{ board === 'TAKER' ? '按完成悬赏获得的经验值排名' : '按发布并完成的悬赏数排名' }}，只统计已完成的悬赏。月榜前三名有积分奖励和当月荣誉称号</text>

		<!-- 我的排名 -->
		<view class="mine">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<text class="mine-label">我的排名</text>
			<text class="mine-rank">{{ mine ? '第 ' + mine.rank + ' 名' : '未上榜' }}</text>
			<text v-if="mine" class="mine-value">{{ board === 'TAKER' ? mine.exp + ' 经验' : mine.doneCount + ' 单' }}</text>
		</view>

		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>本周期还没有完成的悬赏</text>
		</view>
		<view v-if="list.length" class="list">
			<view v-for="r in list" :key="r.memberId" class="row">
				<text class="rank" :class="'r' + r.rank">{{ r.rank }}</text>
				<image v-if="r.avatar" class="avatar" :src="resolveUrl(r.avatar)" mode="aspectFill"></image>
				<view v-else class="avatar avatar-empty"></view>
				<view class="who">
					<text class="name">{{ r.nickname }}</text>
					<text v-if="r.title" class="badge" :style="{ color: r.titleColor, borderColor: r.titleColor }">{{ r.title }}</text>
				</view>
				<view class="value">
					<text class="main">{{ board === 'TAKER' ? r.exp : r.doneCount }}</text>
					<text class="sub">{{ board === 'TAKER' ? `经验 · ${r.doneCount} 单` : `单 · ${r.exp} 经验` }}</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import { getRank } from '@/api/bounty.js'
	import { resolveUrl } from '@/utils/request.js'

	const PERIODS = [{ value: 'MONTH', label: '月榜' }, { value: 'QUARTER', label: '季榜' }, { value: 'ALL', label: '总榜' }]

	// 悬赏排行榜（PRD 7.8.1）：前三名金银铜样式，显示我的排名
	export default {
		data() {
			return { PERIODS, board: 'TAKER', periodType: 'MONTH', list: [], mine: null, loading: false }
		},
		onShow() { this.load() },
		onPullDownRefresh() { this.load().finally(() => uni.stopPullDownRefresh()) },
		methods: {
			resolveUrl,
			setBoard(board) { this.board = board; this.load() },
			setPeriod(p) { this.periodType = p; this.load() },
			async load() {
				this.loading = true
				try {
					const res = await getRank(this.board, this.periodType)
					this.list = res.list || []
					this.mine = res.mine
				} catch (e) {} finally { this.loading = false }
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.tabs { padding: 8rpx; display: flex; @include card; }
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
	.periods { margin-top: 24rpx; display: flex; gap: 12rpx; }
	.chip {
		padding: 10rpx 30rpx;
		font-size: 24rpx;
		color: $c-text;
		background: #fff;
		border-radius: 28rpx;

		&.on { font-weight: 600; color: #fff; background: $c-primary; }
	}
	.rule { display: block; margin: 20rpx 4rpx 0; font-size: 22rpx; color: $c-sub; line-height: 34rpx; }

	.mine { margin-top: 24rpx; padding: 28rpx 32rpx; display: flex; align-items: baseline; gap: 16rpx; @include hero-card; }
	.hero-bg { @include card-bg; }
	.mine-label { font-size: 24rpx; opacity: .9; }
	.mine-rank { font-size: 36rpx; font-weight: 700; }
	.mine-value { margin-left: auto; font-size: 24rpx; opacity: .9; }

	.empty { @include empty-state(100rpx); }
	.empty-img { @include empty-img; }

	.list { margin-top: 24rpx; padding: 0 28rpx; @include card; }
	.row { padding: 22rpx 0; display: flex; align-items: center; gap: 18rpx; border-bottom: 1rpx solid $c-line; }
	.row:last-child { border-bottom: none; }
	.rank {
		flex-shrink: 0;
		width: 52rpx;
		height: 52rpx;
		line-height: 52rpx;
		text-align: center;
		font-size: 26rpx;
		font-weight: 700;
		color: $c-sub;
		border-radius: 50%;

		// 前三名：金、银、铜
		&.r1 { color: #fff; background: linear-gradient(135deg, #FFD76A 0%, #F5A623 100%); }
		&.r2 { color: #fff; background: linear-gradient(135deg, #D7DEE6 0%, #A9B4C0 100%); }
		&.r3 { color: #fff; background: linear-gradient(135deg, #EDB98A 0%, #D08A52 100%); }
	}
	.avatar { flex-shrink: 0; width: 76rpx; height: 76rpx; border-radius: 50%; }
	.avatar-empty { background: #DBE6F3; }
	.who { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 6rpx; }
	.name { font-size: 28rpx; font-weight: 600; color: $c-title; @include ellipsis; }
	.badge { align-self: flex-start; font-size: 20rpx; padding: 0 10rpx; border: 1rpx solid; border-radius: 14rpx; }
	.value { flex-shrink: 0; display: flex; flex-direction: column; align-items: flex-end; }
	.main { font-size: 34rpx; font-weight: 700; color: $c-accent; }
	.sub { font-size: 20rpx; color: $c-sub; }
</style>
