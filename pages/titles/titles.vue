<template>
	<view class="page">
		<view class="level">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<text class="level-label">累计悬赏经验值</text>
			<text class="level-num">{{ exp }}</text>
			<view v-if="next" class="bar"><view class="bar-in" :style="{ width: progress + '%' }"></view></view>
			<text class="level-tip">{{ next ? `再获得 ${next.need} 经验升级为「${next.name}」` : '已达到最高等级' }}</text>
		</view>

		<view class="card">
			<view class="card-head">
				<view class="card-bead"></view>
				<text class="card-title">我的称号</text>
				<text class="reset" @tap="wear(null)">恢复默认</text>
			</view>
			<text class="tip">选择一个佩戴，展示在悬赏大厅、排行榜、首页和「我的」。未选择时显示最高等级称号</text>
			<view v-if="!titles.length" class="empty">完成悬赏获得经验值即可解锁等级称号</view>
			<view v-for="t in titles" :key="t.id" class="row" @tap="wear(t.id)">
				<text class="badge" :style="{ color: t.color, borderColor: t.color }">{{ t.titleName }}</text>
				<view class="meta">
					<text class="sub">{{ TYPE[t.type] }} · {{ t.grantTime }} 获得</text>
					<text class="sub">{{ t.expireTime ? t.expireTime + ' 到期' : '永久有效' }}</text>
				</view>
				<view class="radio" :class="{ on: wornId === t.id }"><uni-icons v-if="wornId === t.id" type="checkmarkempty" size="14" color="#fff"></uni-icons></view>
			</view>
		</view>
	</view>
</template>

<script>
	import { getTitles, wearTitle } from '@/api/bounty.js'
	import { getProfile } from '@/api/auth.js'
	import { setMember } from '@/utils/auth.js'

	const TYPE = { LEVEL: '等级称号', HONOR: '荣誉称号', ASSIGNED: '门店授予' }

	// 我的称号（PRD 7.8.2、7.11）：已获得称号、佩戴设置、下一等级进度
	export default {
		data() {
			return { TYPE, exp: 0, next: null, titles: [], wornId: null }
		},
		computed: {
			progress() { return this.next ? Math.min(100, Math.round(this.exp / this.next.threshold * 100)) : 100 }
		},
		onShow() { this.load() },
		methods: {
			async load() {
				try {
					const res = await getTitles()
					this.exp = res.exp
					this.next = res.nextLevel
					this.titles = res.titles || []
					this.wornId = res.wornId
				} catch (e) {}
			},
			async wear(id) {
				if (id === this.wornId) return
				try {
					await wearTitle(id)
					this.wornId = id
					uni.showToast({ title: id ? '已佩戴' : '已恢复默认', icon: 'none' })
					try { setMember(await getProfile(false)) } catch (e) {}
				} catch (e) {}
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.level { padding: 36rpx 32rpx; display: flex; flex-direction: column; @include hero-card; }
	.hero-bg { @include card-bg; }
	.level-label { font-size: 24rpx; opacity: .9; }
	.level-num { margin-top: 4rpx; font-size: 68rpx; font-weight: 700; line-height: 1.15; }
	.bar { margin-top: 24rpx; height: 14rpx; background: rgba(255, 255, 255, .28); border-radius: 7rpx; overflow: hidden; }
	.bar-in { height: 14rpx; background: #fff; border-radius: 7rpx; }
	.level-tip { margin-top: 16rpx; font-size: 22rpx; opacity: .9; }

	.card { margin-top: 24rpx; padding: 28rpx 28rpx 8rpx; @include card; }
	.card-head { display: flex; align-items: center; }
	.card-bead { margin-right: 12rpx; @include bead; }
	.card-title { flex: 1; font-size: 30rpx; font-weight: 700; color: $c-title; }
	.reset { font-size: 24rpx; color: $c-primary; }
	.tip { display: block; margin-top: 12rpx; font-size: 22rpx; color: $c-sub; line-height: 34rpx; }
	.empty { padding: 60rpx 0 72rpx; text-align: center; font-size: 24rpx; color: $c-sub; }
	.row { padding: 26rpx 0; display: flex; align-items: center; gap: 20rpx; border-bottom: 1rpx solid $c-line; }
	.row:last-child { border-bottom: none; }
	.badge { flex-shrink: 0; font-size: 24rpx; padding: 4rpx 18rpx; border: 1rpx solid; border-radius: 20rpx; }
	.meta { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4rpx; }
	.sub { font-size: 22rpx; color: $c-sub; }
	.radio { flex-shrink: 0; width: 40rpx; height: 40rpx; border: 2rpx solid $c-faint; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-sizing: border-box; }
	.radio.on { background: $c-primary; border-color: $c-primary; }
</style>
