<template>
	<view class="page">
		<view class="card">
			<text class="title">{{ title }}</text>
			<text v-if="updateTime" class="time">更新于 {{ updateTime }}</text>
			<text class="content" user-select>{{ content }}</text>
		</view>
	</view>
</template>

<script>
	import { getAgreement } from '@/api/wallet.js'

	export default {
		data() {
			return { title: '', content: '', updateTime: '' }
		},
		async onLoad(options) {
			try {
				const res = await getAgreement(options.code)
				this.title = res.title
				this.content = res.content
				this.updateTime = res.updateTime
				uni.setNavigationBarTitle({ title: res.title })
			} catch (e) {}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.card { padding: 40rpx 32rpx; display: flex; flex-direction: column; @include card; }
	.title { font-size: 36rpx; font-weight: 700; color: $c-title; }
	.time { margin-top: 10rpx; font-size: 22rpx; color: $c-sub; }
	.content { margin-top: 32rpx; font-size: 26rpx; color: $c-text; line-height: 46rpx; white-space: pre-wrap; }
</style>
