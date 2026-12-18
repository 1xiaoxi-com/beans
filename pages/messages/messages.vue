<template>
	<view class="page">
		<view class="tabs">
			<scroll-view scroll-x class="tab-scroll">
				<text v-for="t in TABS" :key="t.value" class="tab" :class="{ on: type === t.value }" @tap="setType(t.value)">{{ t.label }}</text>
			</scroll-view>
			<text class="read-all" @tap="markAll">全部已读</text>
		</view>

		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>还没有消息</text>
		</view>

		<view v-for="item in list" :key="item.id" class="card" :class="{ unread: !item.read }" @tap="open(item)">
			<view class="head">
				<view class="head-left">
					<text class="type">{{ TYPE[item.type] || '通知' }}</text>
					<text class="dot" v-if="!item.read"></text>
				</view>
				<text class="time">{{ shortTime(item.time) }}</text>
			</view>
			<text class="title">{{ item.title }}</text>
			<text class="content">{{ item.content }}</text>
		</view>

		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { listMessages, readMessage, readAll } from '@/api/message.js'
	import { openPage } from '@/utils/nav.js'

	const TABS = [
		{ value: '', label: '全部' },
		{ value: 'BALANCE', label: '余额' },
		{ value: 'POINTS', label: '积分' },
		{ value: 'REBATE', label: '返利' },
		{ value: 'BOUNTY', label: '悬赏' },
		{ value: 'EXCHANGE', label: '兑换' }
	]
	const TYPE = { BALANCE: '余额', POINTS: '积分', REBATE: '返利', BOUNTY: '悬赏', EXCHANGE: '兑换' }

	// 消息中心（PRD 7.12）：余额、积分、返利、悬赏、兑换变动，点击跳转对应页面
	export default {
		data() {
			return { TABS, TYPE, type: '', list: [], pageNum: 1, pageSize: 20, total: 0, loading: false }
		},
		computed: {
			finished() { return this.list.length >= this.total }
		},
		onShow() { this.reload() },
		onPullDownRefresh() { this.reload().finally(() => uni.stopPullDownRefresh()) },
		onReachBottom() { this.loadMore() },
		methods: {
			setType(value) { if (this.type !== value) { this.type = value; this.reload() } },
			reload() { this.pageNum = 1; this.list = []; return this.load() },
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const res = await listMessages({ pageNum: this.pageNum, pageSize: this.pageSize, type: this.type || undefined })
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
			shortTime(value) {
				if (!value) return ''
				return String(value).replace('T', ' ').replace(/-/g, '/').slice(5, 16)
			},
			async open(item) {
				if (!item.read) {
					item.read = true
					try { await readMessage(item.id) } catch (e) {}
				}
				if (!item.linkUrl) return
				// 消息里的跳转地址都是普通页面，不是底部 Tab
				openPage(item.linkUrl)
			},
			markAll() {
				if (!this.list.length) return
				uni.showModal({
					title: '全部已读',
					content: '把所有消息标记为已读？',
					success: async (res) => {
						if (!res.confirm) return
						try {
							await readAll()
							this.list.forEach(x => { x.read = true })
							uni.showToast({ title: '已全部标为已读', icon: 'none' })
						} catch (e) {}
					}
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.tabs { display: flex; align-items: center; justify-content: space-between; padding-bottom: 24rpx; }
	.tab-scroll { flex: 1; min-width: 0; white-space: nowrap; }
	.tab {
		display: inline-block;
		margin-right: 12rpx;
		padding: 10rpx 26rpx;
		font-size: 24rpx;
		color: $c-text;
		background: #fff;
		border-radius: 28rpx;

		&.on { font-weight: 600; color: #fff; background: $c-primary; }
	}
	.read-all { flex-shrink: 0; margin-left: 16rpx; font-size: 24rpx; color: $c-primary; }

	.empty { @include empty-state; }
	.empty-img { @include empty-img; }

	.card { margin-bottom: 20rpx; padding: 28rpx; @include card; }
	.head { display: flex; align-items: center; justify-content: space-between; }
	.head-left { display: flex; align-items: center; gap: 12rpx; }
	.type { padding: 2rpx 14rpx; font-size: 20rpx; color: $c-primary; background: $c-primary-soft; border-radius: 12rpx; }
	.dot { width: 14rpx; height: 14rpx; background: $c-danger; border-radius: 50%; }
	.time { font-size: 22rpx; color: $c-sub; }
	// 已读的消息标题放淡，未读的加粗并带红点
	.title { display: block; margin-top: 16rpx; font-size: 28rpx; color: $c-text; }
	.unread .title { font-weight: 700; color: $c-title; }
	.content { display: block; margin-top: 8rpx; font-size: 24rpx; color: $c-sub; line-height: 36rpx; }
</style>
