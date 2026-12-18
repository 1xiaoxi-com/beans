<template>
	<view class="page">
		<view class="intro">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<text class="intro-title">到店套餐</text>
			<text class="intro-sub">用会员储值价结算，比平台团购更省；开台结束后按实际时长自动匹配套餐、发放积分</text>
		</view>

		<view v-if="!list.length && !loading" class="empty">
			<image class="empty-img" src="/static/img/empty.png" mode="aspectFit"></image>
			<text>门店暂未上架套餐</text>
		</view>

		<view v-for="group in groups" :key="group.bizType" class="group">
			<view class="group-head">
				<view class="group-bead"></view>
				<text class="group-title">{{ group.label }}</text>
			</view>
			<view v-for="item in group.items" :key="item.id" class="card">
				<view class="card-main">
					<image class="cover" :src="item.coverUrl" mode="aspectFill"></image>
					<view class="card-info">
						<view class="card-head">
							<text class="name">{{ item.name }}</text>
							<text v-if="item.tag" class="tag">{{ item.tag }}</text>
						</view>
						<text v-if="item.description" class="desc">{{ item.description }}</text>
						<view class="price">
							<text class="stored">¥{{ money(item.storedPrice) }}</text>
							<text v-if="item.platformPrice" class="platform">平台价 ¥{{ money(item.platformPrice) }}</text>
						</view>
						<view class="meta">
							<text v-if="Number(item.saving) > 0" class="chip save">储值比平台省 ¥{{ money(item.saving) }}</text>
							<text class="chip">可得 {{ item.points }} 积分</text>
						</view>
					</view>
				</view>
				<view class="card-foot">
					<text class="foot-tip">套餐只能使用储值余额支付，到店由店员开台后结算</text>
					<button class="btn" @tap="goRecharge">充值后到店使用</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import { PACKAGE_COVERS } from '@/common/data.js'
	import { getPackages } from '@/api/home.js'
	import { resolveUrl } from '@/utils/request.js'

	export default {
		data() {
			return { list: [], loading: false }
		},
		computed: {
			groups() {
				const labels = { BEAD: '拼豆手作', NAIL: '美甲' }
				const map = new Map()
				this.list.forEach(item => {
					if (!map.has(item.bizType)) map.set(item.bizType, { bizType: item.bizType, label: labels[item.bizType] || item.bizType, items: [] })
					const group = map.get(item.bizType)
					// 封面：后台传了就用传的，没传时按项目用默认图
					const coverUrl = item.cover ? resolveUrl(item.cover) : (PACKAGE_COVERS[item.bizType] || PACKAGE_COVERS.BEAD)
					group.items.push({ ...item, coverUrl, tag: item.durationMinutes ? `${item.durationMinutes} 分钟` : '按次' })
				})
				return [...map.values()]
			}
		},
		onShow() { this.load() },
		methods: {
			money(value) { return Number(value || 0).toFixed(2) },
			goRecharge() { uni.navigateTo({ url: '/pages/recharge/recharge' }) },
			async load() {
				this.loading = true
				try { this.list = await getPackages() } catch (e) {} finally { this.loading = false }
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.intro { padding: 32rpx; display: flex; flex-direction: column; gap: 12rpx; @include hero-card; }
	.hero-bg { @include card-bg; }
	.intro-title { font-size: 36rpx; font-weight: 700; }
	.intro-sub { font-size: 24rpx; opacity: .9; line-height: 36rpx; }

	.empty { @include empty-state; }
	.empty-img { @include empty-img; }

	.group { margin-top: 40rpx; }
	.group-head { display: flex; align-items: center; padding: 0 4rpx; }
	.group-bead { margin-right: 12rpx; @include bead; }
	.group-title { font-size: 32rpx; font-weight: 700; color: $c-title; }

	.card { margin-top: 20rpx; overflow: hidden; @include card; }
	.card-main { padding: 28rpx; display: flex; gap: 24rpx; }
	.cover { flex-shrink: 0; width: 200rpx; height: 200rpx; background: #E8F0FB; border-radius: $radius-inner; }
	.card-info { flex: 1; min-width: 0; }
	.card-head { display: flex; align-items: center; gap: 12rpx; }
	.name { font-size: 32rpx; font-weight: 700; color: $c-title; }
	.tag { flex-shrink: 0; font-size: 20rpx; color: $c-primary; background: $c-primary-soft; padding: 2rpx 14rpx; border-radius: 16rpx; }
	.desc { display: block; margin-top: 12rpx; font-size: 24rpx; color: $c-sub; line-height: 34rpx; }
	.price { margin-top: 20rpx; display: flex; align-items: baseline; gap: 16rpx; }
	.stored { font-size: 44rpx; font-weight: 700; color: $c-accent; }
	.platform { font-size: 24rpx; color: $c-sub; text-decoration: line-through; }
	.meta { margin-top: 12rpx; display: flex; flex-wrap: wrap; gap: 10rpx; }
	.chip {
		padding: 4rpx 14rpx;
		font-size: 22rpx;
		color: $c-success;
		background: #E9FBEF;
		border-radius: 14rpx;

		&.save { color: #F2721E; background: #FFF1E8; }
	}
	.card-foot { padding: 20rpx 28rpx 24rpx; border-top: 1rpx solid $c-line; display: flex; align-items: center; justify-content: space-between; gap: 20rpx; }
	.foot-tip { flex: 1; font-size: 22rpx; color: $c-sub; line-height: 32rpx; }
	.btn {
		@include btn-reset;
		flex-shrink: 0;
		height: 68rpx; line-height: 68rpx; padding: 0 32rpx;
		font-size: 24rpx; font-weight: 600;
		border-radius: 34rpx;
		@include btn-primary;

		&::after { border: none; }
	}
</style>
