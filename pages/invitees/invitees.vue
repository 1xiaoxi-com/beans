<template>
	<view class="page">
		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>还没有邀请好友</text>
			<button class="btn" @tap="goInvite">去邀请</button>
		</view>
		<view v-else class="list">
			<view v-for="(item, index) in list" :key="index" class="row">
				<image v-if="item.avatar" class="avatar" :src="resolveUrl(item.avatar)" mode="aspectFill"></image>
				<view v-else class="avatar avatar-empty"><uni-icons type="person" size="22" color="#fff"></uni-icons></view>
				<view class="info">
					<text class="name">{{ item.nickname }}</text>
					<text class="time">{{ item.bindTime }} 注册</text>
				</view>
				<view class="right">
					<text class="tag" :class="{ arrived: item.arrived }">{{ item.arrived ? '已到店' : '未到店' }}</text>
					<text class="rebate">返利 ¥{{ money(item.rebate) }}</text>
				</view>
			</view>
		</view>
		<uni-load-more v-if="list.length" :status="loading ? 'loading' : (finished ? 'noMore' : 'more')" @click.native="loadMore" />
	</view>
</template>

<script>
	import { listInvitees } from '@/api/member.js'
	import { resolveUrl } from '@/utils/request.js'

	// 我的邀请（PRD 7.6.4）：不展示被邀请人的手机号和消费明细，昵称已由后端脱敏
	export default {
		data() {
			return { list: [], pageNum: 1, pageSize: 20, total: 0, loading: false }
		},
		computed: {
			finished() { return this.list.length >= this.total }
		},
		onShow() {
			this.pageNum = 1
			this.list = []
			this.load()
		},
		onReachBottom() { this.loadMore() },
		methods: {
			resolveUrl,
			money(value) { return Number(value || 0).toFixed(2) },
			goInvite() { uni.navigateTo({ url: '/pages/invite/invite' }) },
			async load() {
				if (this.loading) return
				this.loading = true
				try {
					const res = await listInvitees({ pageNum: this.pageNum, pageSize: this.pageSize })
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
	.btn {
		@include btn-reset;
		margin-top: 8rpx;
		height: 72rpx; line-height: 72rpx; padding: 0 56rpx;
		font-size: 26rpx; font-weight: 600;
		border-radius: 36rpx;
		@include btn-primary;

		&::after { border: none; }
	}

	.list { padding: 0 28rpx; @include card; }
	.row { padding: 24rpx 0; display: flex; align-items: center; gap: 20rpx; border-bottom: 1rpx solid $c-line; }
	.row:last-child { border-bottom: none; }
	.avatar { flex-shrink: 0; width: 84rpx; height: 84rpx; border-radius: 50%; }
	.avatar-empty { background: $grad-primary; display: flex; align-items: center; justify-content: center; }
	.info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
	.name { font-size: 28rpx; font-weight: 600; color: $c-title; }
	.time { font-size: 22rpx; color: $c-sub; }
	.right { flex-shrink: 0; display: flex; flex-direction: column; align-items: flex-end; gap: 8rpx; }
	.tag { font-size: 22rpx; color: $c-sub; background: $c-fill; padding: 2rpx 14rpx; border-radius: 16rpx; }
	.tag.arrived { color: $c-success; background: #E9FBEF; }
	.rebate { font-size: 24rpx; color: $c-warn; }
</style>
