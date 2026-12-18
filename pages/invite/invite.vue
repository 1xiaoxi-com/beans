<template>
	<view class="page">
		<view class="hero">
			<image class="hero-bg" src="/static/img/invite-hero.jpg" mode="aspectFill"></image>
			<text class="hero-title">邀请有礼</text>
			<text class="hero-sub">好友通过你的邀请码进入小程序，到店消费后你获得返利金，可到店消费抵扣</text>
		</view>

		<!-- 统计 -->
		<view class="stat">
			<view class="stat-item" @tap="goInvitees">
				<text class="stat-num">{{ stats.invited || 0 }}</text>
				<text class="stat-label">已邀请</text>
			</view>
			<view class="stat-divider"></view>
			<view class="stat-item" @tap="goInvitees">
				<text class="stat-num">{{ stats.arrived || 0 }}</text>
				<text class="stat-label">已到店</text>
			</view>
			<view class="stat-divider"></view>
			<view class="stat-item" @tap="goInvitees">
				<text class="stat-num">¥{{ money(stats.rebate_total) }}</text>
				<text class="stat-label">累计返利</text>
			</view>
		</view>

		<!-- 分享海报：底图 + 门店名 + 头像昵称 + 小程序码 + 邀请码。这里是和画布同比例的预览，保存到相册的图由 savePoster 画 -->
		<view class="poster">
			<canvas canvas-id="poster" id="poster" class="poster-canvas" :style="{ width: POSTER_W + 'px', height: POSTER_H + 'px' }"></canvas>
			<view class="poster-card">
				<image class="poster-bg" src="/static/img/poster-bg.jpg" mode="aspectFill"></image>
				<text class="poster-store">{{ store.name }}</text>
				<view class="poster-member">
					<image v-if="avatar" class="poster-avatar" :src="avatar" mode="aspectFill"></image>
					<text class="poster-name">{{ posterName }} 邀请你一起来拼豆</text>
				</view>
				<image v-if="qrUrl" class="poster-qr" :src="qrUrl" mode="aspectFit"></image>
				<view v-else class="poster-qr poster-qr-empty"><text>{{ qrError || '小程序码生成中' }}</text></view>
				<text class="poster-code">邀请码 {{ info.inviteCode || '' }}</text>
				<text class="poster-tip">微信扫码进入小程序，到店消费即可获得积分</text>
			</view>
			<view class="actions">
				<button class="btn btn-ghost" :disabled="!qrUrl" @tap="savePoster">保存海报</button>
				<button class="btn btn-primary" open-type="share">分享给好友</button>
			</view>
		</view>

		<!-- 规则 -->
		<view class="rules">
			<view class="rules-head">
				<view class="rules-bead"></view>
				<text class="rules-title">邀请规则</text>
			</view>
			<text class="rule">1. 好友通过你的邀请码或分享卡片首次进入小程序，即成为你邀请的好友，关系绑定后不可更改。</text>
			<text class="rule">2. 好友首次到店开台消费，你获得 {{ money(rules.firstReward) }} 元返利金，好友获得 {{ rules.newcomerPoints || 0 }} 积分新人礼。</text>
			<text class="rule">3. 好友之后每次到店消费，你获得本次套餐储值价 {{ rateText }}% 的返利金。</text>
			<text class="rule">4. 返利金计入余额，可到店消费抵扣，不能提现。只有你直接邀请的好友消费才产生返利。</text>
			<text class="rule">5. 好友不需要和你一起到店。如发现刷单行为，门店有权暂停或取消相关返利。</text>
		</view>

		<view class="link" @tap="goInvitees">
			<text>查看我邀请的好友</text>
			<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
		</view>
	</view>
</template>

<script>
	import { STORE } from '@/common/data.js'
	import { getInvite, getInviteQrcode } from '@/api/member.js'
	import { getHomeContent } from '@/api/home.js'
	import { authState } from '@/utils/auth.js'
	import { resolveUrl } from '@/utils/request.js'
	import { saveToAlbum } from '@/utils/album.js'

	// 海报画布尺寸（px），和底图一样是 2:3，绘制后导出为图片保存到相册
	const POSTER_W = 300
	const POSTER_H = 450
	const POSTER_BG = '/static/img/poster-bg.jpg'

	export default {
		data() {
			return {
				POSTER_W,
				POSTER_H,
				auth: authState,
				store: STORE,
				info: {},
				stats: {},
				rules: {},
				qrUrl: '',
				qrError: ''
			}
		},
		computed: {
			member() { return this.auth.member || {} },
			avatar() { return this.member.avatar ? resolveUrl(this.member.avatar) : '' },
			rateText() { return Number(this.rules.rate || 0) },
			// 海报上的昵称：太长会把后面的邀请语挤出海报，超过 8 个字时截断
			posterName() {
				const chars = Array.from(this.member.nickname || '微信用户')
				return chars.length > 8 ? chars.slice(0, 7).join('') + '…' : chars.join('')
			}
		},
		onShow() {
			this.load()
			this.loadStore()
		},
		// 转发卡片：页面路径携带邀请码（PRD 7.6.1）
		onShareAppMessage() {
			return {
				title: `${this.member.nickname || '好友'}邀请你来${this.store.name}拼豆`,
				path: this.info.sharePath || '/pages/login/login',
				imageUrl: '/static/img/share-cover.jpg'
			}
		},
		methods: {
			money(value) { return Number(value || 0).toFixed(2) },
			goInvitees() { uni.navigateTo({ url: '/pages/invitees/invitees' }) },
			// 海报、转发标题里的门店名：读后台配置，接口失败时用本地默认值
			async loadStore() {
				try {
					const res = await getHomeContent(false)
					if (res.store && res.store.name) this.store = Object.assign({}, this.store, res.store)
				} catch (e) {}
			},
			async load() {
				try {
					const res = await getInvite()
					this.info = res
					this.stats = res.stats || {}
					this.rules = res.rules || {}
				} catch (e) {}
				if (this.qrUrl) return
				try {
					const qr = await getInviteQrcode()
					this.qrUrl = resolveUrl(qr.url)
				} catch (e) {
					this.qrError = (e && e.message) || '小程序码暂时无法生成'
				}
			},
			downloadImage(url) {
				return new Promise((resolve, reject) => {
					if (!url) return resolve('')
					uni.downloadFile({ url, success: res => res.statusCode === 200 ? resolve(res.tempFilePath) : reject(new Error('图片下载失败')), fail: reject })
				})
			},
			async savePoster() {
				uni.showLoading({ title: '生成海报中' })
				try {
					const [qr, avatar] = await Promise.all([this.downloadImage(this.qrUrl), this.downloadImage(this.avatar).catch(() => '')])
					const ctx = uni.createCanvasContext('poster', this)
					const cx = POSTER_W / 2
					// 底图上方四分之一是吉祥物，文字从它下面开始排；各项的位置和页面上的预览（.poster-card）一致
					ctx.setFillStyle('#ffffff')
					ctx.fillRect(0, 0, POSTER_W, POSTER_H)
					ctx.drawImage(POSTER_BG, 0, 0, POSTER_W, POSTER_H)
					ctx.setTextAlign('center')
					ctx.setFillStyle('#007AFF')
					ctx.font = 'bold 18px sans-serif'
					ctx.fillText(this.store.name, cx, 136)
					// 头像（裁成圆形）和邀请语作为一组居中
					const words = `${this.posterName} 邀请你一起来拼豆`
					ctx.font = 'normal 14px sans-serif'
					const AVATAR = 30
					let x = cx - (ctx.measureText(words).width + (avatar ? AVATAR + 8 : 0)) / 2
					if (avatar) {
						ctx.save()
						ctx.beginPath()
						ctx.arc(x + AVATAR / 2, 164, AVATAR / 2, 0, Math.PI * 2)
						ctx.clip()
						ctx.drawImage(avatar, x, 149, AVATAR, AVATAR)
						ctx.restore()
						x += AVATAR + 8
					}
					ctx.setTextAlign('left')
					ctx.setFillStyle('#1F2329')
					ctx.fillText(words, x, 169)
					ctx.drawImage(qr, cx - 80, 191, 160, 160)
					// 邀请码：浅蓝色的胶囊底，左右两个半圆加中间一段
					const code = `邀请码 ${this.info.inviteCode || ''}`
					const half = ctx.measureText(code).width / 2 + 2
					ctx.beginPath()
					ctx.arc(cx - half, 376, 12, Math.PI / 2, Math.PI * 1.5)
					ctx.arc(cx + half, 376, 12, Math.PI * 1.5, Math.PI / 2)
					ctx.closePath()
					ctx.setFillStyle('#EAF3FF')
					ctx.fill()
					ctx.setTextAlign('center')
					ctx.setFillStyle('#007AFF')
					ctx.fillText(code, cx, 381)
					ctx.setFillStyle('#86909C')
					ctx.font = 'normal 12px sans-serif'
					ctx.fillText('微信扫码进入小程序，到店消费即可获得积分', cx, 409)
					await new Promise(resolve => ctx.draw(false, resolve))
					const file = await new Promise((resolve, reject) => uni.canvasToTempFilePath({ canvasId: 'poster', success: res => resolve(res.tempFilePath), fail: reject }, this))
					uni.hideLoading()
					saveToAlbum(file)
				} catch (e) {
					uni.hideLoading()
					uni.showToast({ title: '海报生成失败，请重试', icon: 'none' })
				}
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.hero { padding: 40rpx 32rpx; display: flex; flex-direction: column; gap: 14rpx; @include hero-card; }
	.hero-bg { @include bg-fill; }
	.hero-title { font-size: 44rpx; font-weight: 700; }
	// 底图的右半边是两颗拼豆和礼物盒，说明文字只占左半边
	.hero-sub { max-width: 330rpx; font-size: 24rpx; opacity: .92; line-height: 36rpx; }

	.stat { margin-top: 24rpx; padding: 32rpx 0; display: flex; align-items: center; @include card; }
	.stat-item { flex: 1; min-width: 0; display: flex; flex-direction: column; align-items: center; gap: 8rpx; }
	.stat-num { font-size: 38rpx; font-weight: 700; line-height: 1.2; color: $c-title; }
	.stat-label { font-size: 22rpx; color: $c-sub; }
	.stat-divider { width: 1rpx; height: 48rpx; background: $c-line; }

	.poster { position: relative; margin-top: 24rpx; padding: 28rpx; overflow: hidden; @include card; }
	/* 画布只用于导出图片，移出可视区域 */
	.poster-canvas { position: absolute; left: -9999px; top: 0; }
	// 海报预览和画布同比例（300×450px，1px 对应 1.6rpx），各项的位置跟 savePoster 里画的一致，改一边要同时改另一边
	.poster-card { position: relative; z-index: 0; width: 480rpx; height: 720rpx; margin: 0 auto; padding-top: 186rpx; display: flex; flex-direction: column; align-items: center; box-sizing: border-box; background: #fff; border-radius: 24rpx; box-shadow: 0 8rpx 28rpx rgba(31, 78, 150, .14); overflow: hidden; }
	.poster-bg { @include bg-fill; }
	.poster-store { font-size: 30rpx; font-weight: 700; line-height: 42rpx; color: $c-primary; }
	.poster-member { margin-top: 10rpx; height: 48rpx; display: flex; align-items: center; gap: 12rpx; }
	.poster-avatar { flex-shrink: 0; width: 48rpx; height: 48rpx; border-radius: 50%; }
	.poster-name { font-size: 22rpx; color: $c-title; }
	.poster-qr { margin-top: 20rpx; width: 256rpx; height: 256rpx; }
	.poster-qr-empty { display: flex; align-items: center; justify-content: center; padding: 0 24rpx; box-sizing: border-box; text-align: center; font-size: 24rpx; line-height: 36rpx; color: $c-sub; background: $c-fill; border-radius: 24rpx; }
	.poster-code { margin-top: 20rpx; padding: 4rpx 22rpx; font-size: 22rpx; line-height: 30rpx; color: $c-primary; background: $c-primary-soft; border-radius: 20rpx; }
	.poster-tip { margin-top: 14rpx; font-size: 19rpx; color: $c-sub; }
	.actions { margin-top: 28rpx; display: flex; gap: 20rpx; }
	.btn {
		@include btn-reset;
		flex: 1;
		height: 84rpx; line-height: 84rpx;
		font-size: 28rpx; font-weight: 600;
		border-radius: 42rpx;

		&::after { border: none; }
	}
	.btn-ghost { @include btn-soft; }
	.btn-primary { @include btn-primary; }

	.rules { margin-top: 24rpx; padding: 28rpx; display: flex; flex-direction: column; gap: 12rpx; @include card; }
	.rules-head { margin-bottom: 4rpx; display: flex; align-items: center; }
	.rules-bead { margin-right: 12rpx; @include bead; }
	.rules-title { font-size: 30rpx; font-weight: 700; color: $c-title; }
	.rule { font-size: 24rpx; color: $c-text; line-height: 38rpx; }

	.link { margin-top: 24rpx; padding: 30rpx 28rpx; display: flex; align-items: center; justify-content: space-between; font-size: 28rpx; color: $c-title; @include card; }
</style>
