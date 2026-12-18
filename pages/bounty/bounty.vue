<template>
	<view class="page">
		<!-- 入口：发布、我的悬赏、排行榜（PRD 5.1 悬赏 Tab） -->
		<view class="entries">
			<view class="publish" hover-class="pressed" @tap="goPublish">
				<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
				<text class="publish-title">发布悬赏</text>
				<text class="publish-sub">用积分请人代拼</text>
				<view class="publish-icon">
					<uni-icons type="plusempty" size="22" color="#007AFF"></uni-icons>
				</view>
			</view>
			<view class="entries-side">
				<view class="entry" hover-class="pressed" @tap="goMine">
					<view class="entry-icon mine"><uni-icons type="list" size="18" color="#007AFF"></uni-icons></view>
					<text class="entry-label">我的悬赏</text>
					<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
				</view>
				<view class="entry" hover-class="pressed" @tap="goRank">
					<view class="entry-icon rank"><uni-icons type="medal-filled" size="18" color="#FF9500"></uni-icons></view>
					<text class="entry-label">排行榜</text>
					<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
				</view>
			</view>
		</view>

		<!-- 排序与筛选（PRD 7.7.1） -->
		<view class="filter">
			<view class="sort">
				<text v-for="s in SORTS" :key="s.value" class="sort-tab" :class="{ on: sort === s.value }" @tap="setSort(s.value)">{{ s.label }}</text>
			</view>
			<scroll-view class="chips" scroll-x>
				<text class="chip" :class="{ on: !difficulty }" @tap="setFilter('difficulty', '')">全部难度</text>
				<text v-for="d in DIFFICULTY_OPTIONS" :key="d.value" class="chip" :class="{ on: difficulty === d.value }" @tap="setFilter('difficulty', d.value)">{{ d.label }}</text>
				<text class="chip-split"></text>
				<text v-for="b in BEAD_SIZES" :key="b" class="chip" :class="{ on: beadSize === b }" @tap="setFilter('beadSize', beadSize === b ? '' : b)">{{ b }}</text>
				<text class="chip-split"></text>
				<text v-for="r in REWARDS" :key="r.label" class="chip" :class="{ on: reward === r.label }" @tap="setFilter('reward', reward === r.label ? '' : r.label)">{{ r.label }}</text>
			</scroll-view>
		</view>

		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>暂时没有待接单的悬赏</text>
		</view>

		<view class="grid">
			<view v-for="item in list" :key="item.id" class="card" hover-class="pressed" @tap="openDetail(item)">
				<image class="cover" :src="resolveUrl(item.images[0])" mode="aspectFill"></image>
				<view class="body">
					<text class="title">{{ item.title }}</text>
					<view class="tags">
						<text class="tag">{{ DIFFICULTY[item.difficulty] }}</text>
						<text class="tag">{{ item.beadSize }}</text>
						<text class="tag">{{ item.productForm }}</text>
					</view>
					<view class="reward-row">
						<text class="reward">{{ item.reward }}<text class="unit"> 积分</text></text>
						<text class="apply">{{ item.applyCount }} 人申请</text>
					</view>
					<view class="publisher">
						<image v-if="item.publisherAvatar" class="avatar" :src="resolveUrl(item.publisherAvatar)" mode="aspectFill"></image>
						<view v-else class="avatar avatar-empty"></view>
						<text class="name">{{ item.publisherNickname }}</text>
						<text v-if="item.publisherTitle" class="badge" :style="{ color: item.publisherTitleColor, borderColor: item.publisherTitleColor }">{{ item.publisherTitle }}</text>
					</view>
					<text class="deadline">{{ deadlineText(item.deadline) }}</text>
				</view>
			</view>
		</view>
		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { listHall } from '@/api/bounty.js'
	import { resolveUrl } from '@/utils/request.js'
	import { DIFFICULTY, DIFFICULTY_OPTIONS, BEAD_SIZES, deadlineText } from '@/common/bounty.js'

	const SORTS = [{ value: 'NEW', label: '最新' }, { value: 'REWARD', label: '奖励最高' }, { value: 'DEADLINE', label: '即将截止' }]
	const REWARDS = [{ label: '100 以下', max: 99 }, { label: '100-300', min: 100, max: 300 }, { label: '300 以上', min: 301 }]

	// 悬赏大厅（PRD 7.7.1）：审核通过、待接单的悬赏；页面不提供私聊，不展示手机号
	export default {
		data() {
			return {
				SORTS, REWARDS, DIFFICULTY, DIFFICULTY_OPTIONS, BEAD_SIZES,
				sort: 'NEW', difficulty: '', beadSize: '', reward: '',
				list: [], pageNum: 1, pageSize: 10, total: 0, loading: false
			}
		},
		computed: {
			finished() { return this.list.length >= this.total }
		},
		onShow() { this.reload() },
		onPullDownRefresh() { this.reload().finally(() => uni.stopPullDownRefresh()) },
		onReachBottom() { this.loadMore() },
		methods: {
			resolveUrl,
			deadlineText,
			setSort(value) { this.sort = value; this.reload() },
			setFilter(key, value) { this[key] = value; this.reload() },
			reload() { this.pageNum = 1; this.list = []; return this.load() },
			async load() {
				if (this.loading) return
				this.loading = true
				const range = REWARDS.find(r => r.label === this.reward) || {}
				try {
					const res = await listHall({
						pageNum: this.pageNum, pageSize: this.pageSize, sort: this.sort,
						difficulty: this.difficulty || undefined, beadSize: this.beadSize || undefined,
						minReward: range.min, maxReward: range.max
					})
					this.list = this.pageNum === 1 ? res.rows : this.list.concat(res.rows)
					this.total = res.total
				} catch (e) {} finally { this.loading = false }
			},
			loadMore() {
				if (this.loading || this.finished) return
				this.pageNum++
				this.load()
			},
			openDetail(item) { uni.navigateTo({ url: '/pages/bounty-detail/bounty-detail?id=' + item.id }) },
			goPublish() { uni.navigateTo({ url: '/pages/bounty-publish/bounty-publish' }) },
			goMine() { uni.navigateTo({ url: '/pages/bounty-mine/bounty-mine' }) },
			goRank() { uni.navigateTo({ url: '/pages/rank/rank' }) }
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

	.entries { margin-top: 16rpx; display: flex; gap: 20rpx; }

	.publish {
		position: relative;
		flex: 1;
		min-width: 0;
		height: 208rpx;
		padding: 32rpx 28rpx;
		display: flex;
		flex-direction: column;
		gap: 10rpx;
		box-sizing: border-box;
		@include hero-card;

		&-title { font-size: 36rpx; font-weight: 700; }
		&-sub { font-size: 22rpx; opacity: .9; }
		&-icon {
			position: absolute; right: 24rpx; bottom: 24rpx;
			width: 64rpx; height: 64rpx;
			display: flex; align-items: center; justify-content: center;
			background: #fff;
			border-radius: 50%;
			box-shadow: 0 6rpx 14rpx rgba(0, 60, 140, .22);
		}
	}
	.hero-bg { @include card-bg; }

	.entries-side { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 20rpx; }
	.entry {
		flex: 1;
		padding: 0 20rpx 0 24rpx;
		display: flex;
		align-items: center;
		gap: 16rpx;
		@include card;

		&-icon {
			flex-shrink: 0;
			width: 56rpx; height: 56rpx;
			display: flex; align-items: center; justify-content: center;
			border-radius: 18rpx;

			&.mine { background: $c-primary-soft; }
			&.rank { background: #FFF4E0; }
		}
		&-label { flex: 1; font-size: 28rpx; font-weight: 600; color: $c-title; }
	}

	.filter {
		margin-top: 24rpx;
		padding: 20rpx 24rpx 24rpx;
		@include card;
	}
	.sort {
		padding: 6rpx;
		display: flex;
		background: $c-fill;
		border-radius: 20rpx;
	}
	.sort-tab {
		flex: 1;
		height: 60rpx;
		line-height: 60rpx;
		text-align: center;
		font-size: 26rpx;
		color: $c-text;
		border-radius: 16rpx;

		&.on { font-weight: 600; color: $c-primary; background: #fff; box-shadow: 0 4rpx 12rpx rgba(31, 78, 150, .1); }
	}
	.chips { margin-top: 20rpx; white-space: nowrap; }
	.chip {
		display: inline-block;
		margin-right: 12rpx;
		padding: 8rpx 22rpx;
		font-size: 22rpx;
		color: $c-text;
		background: $c-fill;
		border-radius: 24rpx;

		&.on { color: #fff; background: $c-primary; }
	}
	.chip-split { display: inline-block; width: 1rpx; height: 24rpx; margin-right: 12rpx; background: #DDE2EA; vertical-align: middle; }

	.empty {
		padding: 120rpx 0;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 28rpx;
		font-size: 26rpx;
		color: $c-sub;

		&-img { @include empty-img; }
	}

	.grid { margin-top: 4rpx; display: flex; flex-wrap: wrap; justify-content: space-between; }
	.card {
		width: 341rpx;
		margin-top: 20rpx;
		overflow: hidden;
		@include card;
	}
	.cover { display: block; width: 341rpx; height: 280rpx; background: #E8F0FB; }
	.body { padding: 20rpx 20rpx 24rpx; }
	.title { display: block; font-size: 28rpx; font-weight: 600; color: $c-title; @include ellipsis; }
	.tags { margin-top: 10rpx; display: flex; flex-wrap: wrap; gap: 8rpx; }
	.tag { font-size: 20rpx; color: $c-sub; padding: 2rpx 12rpx; background: $c-fill; border-radius: 12rpx; }
	.reward-row { margin-top: 14rpx; display: flex; align-items: baseline; justify-content: space-between; }
	.reward { font-size: 36rpx; font-weight: 700; color: $c-accent; }
	.unit { font-size: 22rpx; font-weight: 400; }
	.apply { font-size: 22rpx; color: $c-sub; }
	.publisher { margin-top: 14rpx; padding-top: 14rpx; display: flex; align-items: center; gap: 8rpx; border-top: 1rpx solid $c-line; }
	.avatar { width: 40rpx; height: 40rpx; border-radius: 50%; flex-shrink: 0; }
	.avatar-empty { background: #DBE6F3; }
	.name { min-width: 0; font-size: 22rpx; color: $c-text; @include ellipsis; }
	.badge { flex-shrink: 0; font-size: 18rpx; padding: 0 8rpx; border: 1rpx solid; border-radius: 12rpx; white-space: nowrap; }
	.deadline { display: block; margin-top: 10rpx; font-size: 20rpx; color: $c-sub; }
</style>
