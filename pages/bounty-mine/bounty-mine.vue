<template>
	<view class="page">
		<view class="tabs">
			<text class="tab" :class="{ on: role === 'PUBLISHER' }" @tap="setRole('PUBLISHER')">我发布的</text>
			<text class="tab" :class="{ on: role === 'TAKER' }" @tap="setRole('TAKER')">我接的</text>
		</view>
		<scroll-view class="groups" scroll-x>
			<text v-for="g in GROUPS" :key="g.label" class="chip" :class="{ on: group === g.label }" @tap="setGroup(g.label)">{{ g.label }}</text>
		</scroll-view>

		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>{{ role === 'PUBLISHER' ? '还没有发布悬赏' : '还没有接过悬赏' }}</text>
		</view>
		<view v-for="item in list" :key="item.id" class="card" @tap="openDetail(item)">
			<image class="cover" :src="resolveUrl(item.images[0])" mode="aspectFill"></image>
			<view class="info">
				<view class="head">
					<text class="title">{{ item.title }}</text>
					<text class="status" :class="item.status">{{ statusText(item) }}</text>
				</view>
				<text class="sub">{{ item.reward }} 积分 · {{ DIFFICULTY[item.difficulty] }} · {{ item.productForm }}</text>
				<text class="sub">截止 {{ item.deadline }}</text>
				<text v-if="role === 'PUBLISHER' && item.status === 'OPEN'" class="sub hl">{{ item.applyCount }} 人申请</text>
			</view>
		</view>
		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { listMine } from '@/api/bounty.js'
	import { authState } from '@/utils/auth.js'
	import { resolveUrl } from '@/utils/request.js'
	import { STATUS, DIFFICULTY } from '@/common/bounty.js'

	// 我的悬赏（PRD 7.11）：我发布的、我接的，按状态分组
	const GROUPS = [
		{ label: '进行中', status: 'REVIEWING,OPEN,MAKING,ACCEPTING,APPEALING' },
		{ label: '已完成', status: 'DONE' },
		{ label: '已结束', status: 'REJECTED,CANCELLED,EXPIRED' },
		{ label: '全部', status: '' }
	]

	export default {
		data() {
			return { GROUPS, DIFFICULTY, auth: authState, role: 'PUBLISHER', group: '进行中', list: [], pageNum: 1, pageSize: 10, total: 0, loading: false }
		},
		computed: {
			finished() { return this.list.length >= this.total }
		},
		onLoad(options) { if (options.role === 'TAKER') this.role = 'TAKER' },
		onShow() { this.reload() },
		onPullDownRefresh() { this.reload().finally(() => uni.stopPullDownRefresh()) },
		onReachBottom() { this.loadMore() },
		methods: {
			resolveUrl,
			/** 我接的列表里包含仍在申请中的悬赏，状态显示为「申请中」 */
			statusText(item) {
				const me = this.auth.member && this.auth.member.memberId
				if (this.role === 'TAKER' && item.status === 'OPEN' && item.takerId !== me) return '申请中'
				return STATUS[item.status]
			},
			setRole(role) { this.role = role; this.reload() },
			setGroup(label) { this.group = label; this.reload() },
			reload() { this.pageNum = 1; this.list = []; return this.load() },
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const status = GROUPS.find(g => g.label === this.group).status
					const res = await listMine({ role: this.role, status: status || undefined, pageNum: this.pageNum, pageSize: this.pageSize })
					this.list = this.pageNum === 1 ? res.rows : this.list.concat(res.rows)
					this.total = res.total
				} catch (e) {} finally { this.loading = false }
			},
			loadMore() {
				if (this.loading || this.finished) return
				this.pageNum++
				this.load()
			},
			openDetail(item) { uni.navigateTo({ url: '/pages/bounty-detail/bounty-detail?id=' + item.id }) }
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
	.groups { margin-top: 24rpx; white-space: nowrap; }
	.chip {
		display: inline-block;
		margin-right: 12rpx;
		padding: 10rpx 28rpx;
		font-size: 24rpx;
		color: $c-text;
		background: #fff;
		border-radius: 28rpx;

		&.on { font-weight: 600; color: #fff; background: $c-primary; }
	}

	.empty { @include empty-state; }
	.empty-img { @include empty-img; }

	.card { margin-top: 20rpx; padding: 20rpx; display: flex; gap: 20rpx; @include card; }
	.cover { flex-shrink: 0; width: 168rpx; height: 168rpx; border-radius: 20rpx; background: #E8F0FB; }
	.info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
	.head { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; }
	.title { min-width: 0; font-size: 28rpx; font-weight: 600; color: $c-title; @include ellipsis; }
	.status { flex-shrink: 0; font-size: 22rpx; padding: 2rpx 14rpx; border-radius: 14rpx; color: $c-primary; background: $c-primary-soft; }
	.status.DONE { color: $c-success; background: #E9FBEF; }
	.status.APPEALING, .status.REJECTED { color: $c-minus; background: #FDECEC; }
	.status.CANCELLED, .status.EXPIRED { color: $c-sub; background: $c-fill; }
	.sub { font-size: 22rpx; color: $c-sub; }
	.hl { color: $c-accent; }
</style>
