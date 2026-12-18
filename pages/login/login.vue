<template>
	<view class="page">
		<!-- 整屏底图：上半截是干净的浅蓝色，拼豆和指甲油在屏幕下方 -->
		<image class="bg" src="/static/img/login-bg.jpg" mode="aspectFill"></image>
		<view class="brand">
			<image class="logo" src="/static/img/logo.png" mode="aspectFit"></image>
			<text class="brand-name">燃尽了豆</text>
			<text class="brand-sub">拼豆 · 美甲手作体验馆</text>
		</view>

		<view class="state" :class="{ failed: !loading }">
			<template v-if="loading">
				<view class="spinner"></view>
				<text class="state-text">正在登录...</text>
			</template>
			<template v-else>
				<view class="state-icon">
					<uni-icons type="info-filled" size="46" color="#FF9F0A"></uni-icons>
				</view>
				<text class="state-text error">{{ error }}</text>
				<button class="btn" :loading="retrying" :disabled="retrying" @tap="start">重新登录</button>
				<text class="state-tip">如果多次失败，请检查网络后重新进入小程序</text>
			</template>
		</view>
	</view>
</template>

<script>
	import { ensureLogin, leaveLogin, setEntryQuery } from '@/utils/auth.js'

	// 小程序入口页：静默登录完成后进入首页，或回到登录失效前所在的页面
	export default {
		data() {
			return {
				loading: true,
				retrying: false,
				error: '',
				redirect: ''
			}
		},
		onLoad(options) {
			this.redirect = (options && options.redirect) || ''
			setEntryQuery(options)
			this.start()
		},
		methods: {
			async start() {
				this.error = ''
				this.loading = true
				this.retrying = true
				try {
					await ensureLogin()
					leaveLogin(this.redirect)
				} catch (e) {
					// 接口错误已由 request 统一提示，这里展示可重试的状态
					this.error = (e && e.message) || '登录失败，请重试'
					this.loading = false
				} finally {
					this.retrying = false
				}
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	// 底图是整屏的 login-bg.jpg；渐变是图片显示出来之前的底色，取图片上、中、下三处的颜色
	.page {
		position: relative;
		z-index: 0;
		min-height: 100vh;
		display: flex;
		flex-direction: column;
		align-items: center;
		background: linear-gradient(180deg, #A5DDFF 0%, #EAF6FF 62%, #FBEEDD 100%);
		overflow: hidden;
	}

	.bg { @include bg-fill; }

	// 图片里的拼豆和指甲油从屏幕高度的六成处开始，品牌和登录状态排在它上面
	.brand {
		margin-top: 150rpx;
		display: flex;
		flex-direction: column;
		align-items: center;

		&-name { margin-top: 20rpx; font-size: 48rpx; font-weight: 700; letter-spacing: 4rpx; color: $c-title; }
		&-sub { margin-top: 12rpx; font-size: 26rpx; color: $c-text; }
	}

	.logo { width: 260rpx; height: 260rpx; }

	.state {
		margin-top: 80rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		padding: 0 72rpx;

		&-icon { margin-bottom: 20rpx; }
		&-text { font-size: 26rpx; color: $c-text; text-align: center; line-height: 38rpx; }
		&-tip { margin-top: 24rpx; font-size: 22rpx; color: $c-sub; text-align: center; }

		// 登录失败时内容多，矮一点的屏幕上会排到拼豆和指甲油上面：垫一块半透明的白底
		&.failed { margin: 56rpx 48rpx 0; padding: 40rpx 40rpx 36rpx; background: rgba(255, 255, 255, .86); border-radius: 32rpx; }
	}

	.state-text.error { color: #E64340; }

	.spinner {
		width: 48rpx;
		height: 48rpx;
		margin-bottom: 24rpx;
		border: 4rpx solid rgba(255, 255, 255, .8);
		border-top-color: $c-primary;
		border-radius: 50%;
		animation: spin .8s linear infinite;
	}

	@keyframes spin {
		to { transform: rotate(360deg); }
	}

	.btn {
		margin-top: 36rpx;
		height: 88rpx;
		line-height: 88rpx;
		padding: 0 80rpx;
		font-size: 28rpx;
		font-weight: 600;
		color: #fff;
		background: $grad-primary;
		border-radius: 44rpx;
		box-shadow: 0 12rpx 26rpx rgba(0, 122, 255, .26);

		&::after { border: none; }
		&[disabled] { opacity: .6; }
	}
</style>
