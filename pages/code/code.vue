<template>
	<view class="page">
		<view class="card">
			<view class="member">
				<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
				<image v-if="avatar" class="avatar" :src="avatar" mode="aspectFill"></image>
				<view v-else class="avatar avatar-empty"><uni-icons type="person" size="30" color="#fff"></uni-icons></view>
				<view class="member-info">
					<text class="member-name">{{ member.nickname || '微信用户' }}</text>
					<text class="member-no">{{ member.memberNo || '' }}</text>
				</view>
			</view>

			<view class="code-box">
				<image v-if="code.qrImage" class="qr" :src="code.qrImage" mode="aspectFit" @tap="saveCode"></image>
				<view v-else class="qr qr-loading"><text>{{ error || '正在生成会员码' }}</text></view>
				<image v-if="code.barImage" class="bar" :src="code.barImage" mode="aspectFit"></image>
				<text class="code-text">{{ code.code }}</text>
				<view class="countdown">
					<text>{{ seconds > 0 ? `${seconds} 秒后自动刷新` : '正在刷新…' }}</text>
					<text class="refresh" @tap="load">立即刷新</text>
				</view>
			</view>

			<text class="tip">到店后向店员出示此码，用于开台、余额扣款和兑换核销。会员码 60 秒自动刷新，截图转发无效。</text>

			<button class="btn" @tap="saveCode">保存到相册</button>
		</view>
	</view>
</template>

<script>
	import { refreshMemberCode, memberCodeStatus } from '@/api/member.js'
	import { authState } from '@/utils/auth.js'
	import { resolveUrl } from '@/utils/request.js'
	import { saveToAlbum } from '@/utils/album.js'

	// 会员码有效期由后端下发，本地倒计时只用于自动刷新
	export default {
		data() {
			return {
				auth: authState,
				code: {},
				seconds: 0,
				error: '',
				timer: null,
				poll: null,
				shown: false,
				loading: false,
				checking: false
			}
		},
		computed: {
			member() { return this.auth.member || {} },
			avatar() { return this.member.avatar ? resolveUrl(this.member.avatar) : '' }
		},
		onShow() {
			this.shown = true
			this.load()
			// 展示会员码时调高屏幕亮度，离开页面恢复
			uni.setScreenBrightness({ value: 1, fail: () => {} })
		},
		onHide() {
			this.shown = false
			this.stopTimer()
			uni.setScreenBrightness({ value: -1, fail: () => {} })
		},
		onUnload() {
			this.shown = false
			this.stopTimer()
		},
		methods: {
			async load() {
				if (this.loading) return
				this.loading = true
				this.stopTimer()
				try {
					const res = await refreshMemberCode()
					// 请求回来时已经离开这个页面：不再启动倒计时和轮询
					if (!this.shown) return
					this.code = res
					this.error = ''
					this.seconds = res.expiresIn || 60
					this.timer = setInterval(() => {
						this.seconds--
						if (this.seconds <= 0) this.load()
					}, 1000)
					// 店员扫过之后这个码就作废了：每 2 秒问一次，被扫过就立即换新码，顾客不用自己点刷新
					this.poll = setInterval(() => this.checkUsed(), 2000)
				} catch (e) {
					this.error = (e && e.message) || '会员码生成失败，请重试'
					this.seconds = 0
				} finally {
					this.loading = false
				}
			},
			async checkUsed() {
				const code = this.code.code
				if (!code || this.checking) return
				this.checking = true
				try {
					const res = await memberCodeStatus(code)
					// 等结果的时候页面已经离开、或者码已经换过：这次结果作废
					if (!this.poll || code !== this.code.code) return
					if (res && res.used === true) {
						uni.showToast({ title: '会员码已使用，已换新码', icon: 'none' })
						this.load()
					}
				} catch (e) {
					// 查询失败不影响展示，倒计时到点照常刷新
				} finally {
					this.checking = false
				}
			},
			stopTimer() {
				if (this.timer) clearInterval(this.timer)
				if (this.poll) clearInterval(this.poll)
				this.poll = null
				this.timer = null
			},
			saveCode() {
				if (!this.code.qrImage) return
				// base64 图片需要先写入临时文件才能保存
				const filePath = `${uni.env.USER_DATA_PATH}/member-code.png`
				// eslint-disable-next-line no-undef
				const fs = uni.getFileSystemManager()
				const base64 = this.code.qrImage.split(',')[1]
				try {
					fs.writeFileSync(filePath, base64, 'base64')
				} catch (e) {
					uni.showToast({ title: '保存失败', icon: 'none' })
					return
				}
				saveToAlbum(filePath)
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.card { overflow: hidden; @include card; }

	// 卡片顶部的蓝色会员条，圆角和阴影由外层卡片负责
	.member { padding: 32rpx; display: flex; align-items: center; gap: 20rpx; @include hero-card; border-radius: 0; box-shadow: none; }
	.hero-bg { @include card-bg; }
	.avatar { flex-shrink: 0; width: 96rpx; height: 96rpx; border: 4rpx solid rgba(255, 255, 255, .65); border-radius: 50%; box-sizing: border-box; }
	.avatar-empty { background: rgba(255, 255, 255, .28); display: flex; align-items: center; justify-content: center; }
	.member-info { min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
	.member-name { font-size: 32rpx; font-weight: 700; }
	.member-no { font-size: 24rpx; opacity: .88; }

	.code-box { padding: 48rpx 32rpx 0; display: flex; flex-direction: column; align-items: center; }
	.qr { width: 420rpx; height: 420rpx; }
	.qr-loading { padding: 0 40rpx; display: flex; align-items: center; justify-content: center; text-align: center; color: $c-sub; font-size: 26rpx; background: $c-fill; border-radius: 24rpx; box-sizing: border-box; }
	.bar { width: 560rpx; height: 150rpx; margin-top: 24rpx; }
	.code-text { margin-top: 12rpx; font-size: 30rpx; letter-spacing: 4rpx; color: $c-title; }
	.countdown { margin-top: 24rpx; padding: 10rpx 28rpx; display: flex; align-items: center; gap: 20rpx; font-size: 24rpx; color: $c-sub; background: $c-fill; border-radius: 28rpx; }
	.refresh { font-weight: 600; color: $c-primary; }
	.tip { display: block; margin: 32rpx 32rpx 0; font-size: 24rpx; color: $c-sub; line-height: 36rpx; }
	.btn {
		@include btn-reset;
		margin: 32rpx 32rpx 40rpx;
		height: 84rpx; line-height: 84rpx;
		font-size: 28rpx; font-weight: 600;
		border-radius: 42rpx;
		@include btn-soft;

		&::after { border: none; }
	}
</style>
